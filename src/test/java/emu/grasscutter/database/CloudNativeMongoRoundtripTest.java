package emu.grasscutter.database;

import static org.junit.jupiter.api.Assertions.*;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import dev.morphia.Morphia;
import dev.morphia.mapping.MapperOptions;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.achievement.Achievement;
import emu.grasscutter.game.achievement.Achievements;
import emu.grasscutter.game.home.GameHome;
import emu.grasscutter.game.home.farm.HomeCrop;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.player.TeamManager;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.game.quest.GameMainQuest;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.game.quest.QuestGroupSuite;
import emu.grasscutter.net.proto.AchievementOuterClass.Achievement.Status;
import org.bson.Document;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** Owned synthetic loopback DB, no real player/account. Two JVM phases across process restart. */
@ExtendWith(ServerResourceFixture.class)
@EnabledIfSystemProperty(named = "qa.phase", matches = "write|read")
final class CloudNativeMongoRoundtripTest {
    static final String URI="mongodb://127.0.0.1:29018/?serverSelectionTimeoutMS=3000";
    static final String DB="teyvat_qa_cloud_native_fixture";
    static final int UID=991701;
    static final String HOME="qa-synthetic-home-fixture";

    @Test @SuppressWarnings("removal")
    void nativeRoundtrip() throws Exception {
        String phase=System.getProperty("qa.phase");
        assertTrue(Set.of("write","read").contains(phase));
        try(var client=MongoClients.create(URI)) {
            var db=client.getDatabase(DB);
            var build=db.runCommand(new Document("buildInfo",1));
            String expected=System.getProperty("qa.mongo.version","7.0.50");
            assertEquals(expected,build.getString("version"));
            var ds=Morphia.createDatastore(client,DB,MapperOptions.builder().storeEmpties(true).storeNulls(false).build());
            ds.getMapper().map(GameHome.class,HomeCrop.class,Achievements.class,Achievement.class,
                    Player.class,GameMainQuest.class,GameQuest.class,QuestGroupSuite.class);
            if(phase.equals("write")){
                assertEquals(0,db.getCollection("homes").countDocuments());
                var player=new Player();player.setUid(UID);
                var team=Player.class.getDeclaredField("teamManager");team.setAccessible(true);team.set(player,new TeamManager(player));
                player.getProperties().put(PlayerProperty.PROP_PLAYER_MCOIN.getId(),123);
                player.getProperties().put(PlayerProperty.PROP_PLAYER_HCOIN.getId(),77);
                player.getUnlockedSceneAreas(3).add(2);
                ds.save(player);
                var home=GameHome.create(UID);home.setId(HOME);home.setStoredCoin(71);home.setStoredFetterExp(12);
                var old=new HomeCrop(2007,456,1,99101,99102,1000);
                var marked=new HomeCrop(2007,456,2,99101,99102,1000);
                marked.setPickedPoints(Set.of(0));
                home.getCrops().add(old);home.getCrops().add(marked);ds.save(home);
                var entry=new Achievement(Status.Status_REWARD_TAKEN,99103,1,1,1000);
                var ach=Achievements.of().uid(UID).achievementList(new HashMap<>(Map.of(99103,entry)))
                    .finishedAchievementNum(1).takenGoalRewardIdList(new ArrayList<>(List.of(99104))).build();
                ds.save(ach);
                var quest=new GameMainQuest(player,99105);
                quest.getQuestVars()[2]=7;
                quest.getQuestGroupSuites().add(QuestGroupSuite.of().scene(3).group(133001001).suite(2).build());
                ds.save(quest);
                assertEquals(1,db.getCollection("players").countDocuments());
                assertEquals(1,db.getCollection("homes").countDocuments());
                assertEquals(1,db.getCollection("achievements").countDocuments());
                assertEquals(1,db.getCollection("quests").countDocuments());
            }
            validate(db,ds);
            if(phase.equals("read")){
                var copied=client.getDatabase(DB+"_copy");
                for(String coll:List.of("players","homes","achievements","quests")){
                    assertEquals(0,copied.getCollection(coll).countDocuments());
                    var documents=new ArrayList<Document>();db.getCollection(coll).find().into(documents);
                    copied.getCollection(coll).insertMany(documents);
                    assertEquals(documents,copied.getCollection(coll).find().into(new ArrayList<>()));
                }
                var copyStore=Morphia.createDatastore(client,DB+"_copy",MapperOptions.builder().storeEmpties(true).storeNulls(false).build());
                copyStore.getMapper().map(GameHome.class,HomeCrop.class,Achievements.class,Achievement.class,
                        Player.class,GameMainQuest.class,GameQuest.class,QuestGroupSuite.class);
                validate(copied,copyStore);
            }
            System.out.println("QA_NATIVE_MONGO7_PHASE_"+phase.toUpperCase()+"_PASS");
        }
    }
    private static void validate(MongoDatabase db,dev.morphia.Datastore ds){
        var pd=db.getCollection("players").find(new Document("_id",UID)).first();
        assertNotNull(pd);
        var player=MorphiaDocuments.fromDocument(ds,Player.class,pd);
        assertEquals(123,player.getCrystals());assertEquals(77,player.getPrimogems());
        assertTrue(player.getUnlockedSceneAreas(3).contains(2));
        var hd=db.getCollection("homes").find(new Document("_id",HOME)).first();assertNotNull(hd);
        var home=MorphiaDocuments.fromDocument(ds,GameHome.class,hd);
        assertEquals(71,home.getStoredCoin());assertEquals(12,home.getStoredFetterExp());
        assertEquals(2,home.getCrops().size());
        assertNull(home.getCrops().get(0).getPickedPoints());
        assertEquals(Set.of(0),home.getCrops().get(1).getPickedPoints());
        assertEquals(456,home.getCrops().get(1).getFieldGuid());
        var ad=db.getCollection("achievements").find(new Document("uid",UID)).first();assertNotNull(ad);
        var achievement=MorphiaDocuments.fromDocument(ds,Achievements.class,ad);
        assertTrue(achievement.getAchievementList().get(99103).hasClaimedReward());
        assertEquals(List.of(99104),achievement.getTakenGoalRewardIdList());
        var qd=db.getCollection("quests").find(new Document("ownerUid",UID)).first();assertNotNull(qd);
        var quest=MorphiaDocuments.fromDocument(ds,GameMainQuest.class,qd);
        assertEquals(7,quest.getQuestVars()[2]);
        assertEquals(2,quest.getQuestGroupSuites().getFirst().getSuite());
    }
}
