package emu.grasscutter.database;

import static org.junit.jupiter.api.Assertions.*;
import com.mongodb.client.MongoClients;
import dev.morphia.Morphia;
import dev.morphia.mapping.MapperOptions;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.player.TeamManager;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.QuestGlobalVarNotifyOuterClass.QuestGlobalVarNotify;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketQuestGlobalVarNotify;
import emu.grasscutter.utils.JsonUtils;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;

/** Uses real Player.save and async writer, synthetic transport only, never a real account. */
@ExtendWith(ServerResourceFixture.class)
@EnabledIfSystemProperty(named="qa.phase", matches="write|read")
final class CloudNativeQuestSaveTest {
    static final String URI="mongodb://127.0.0.1:29018/?serverSelectionTimeoutMS=3000";
    static final String DB="teyvat_qa_cloud_quest_fixture";
    static final int UID=991799, KEY=9917991;
    static final class RecordingSession extends GameSession {
        final List<BasePacket> notices=new ArrayList<>();
        RecordingSession(){super(null);}
        @Override public void send(BasePacket p){if(p instanceof PacketQuestGlobalVarNotify) notices.add(p);}
    }
    @Test @SuppressWarnings("removal")
    void realAsyncQuestWriteSurvivesRestart() throws Exception {
        String phase=System.getProperty("qa.phase");
        try(var client=MongoClients.create(URI)){
            var db=client.getDatabase(DB);
            assertEquals(System.getProperty("qa.mongo.version"),db.runCommand(new Document("buildInfo",1)).getString("version"));
            var ds=Morphia.createDatastore(client,DB,MapperOptions.builder().storeEmpties(true).storeNulls(false).build());
            ds.getMapper().map(Player.class);
            if(phase.equals("write")){
                assertEquals(0,db.getCollection("players").countDocuments());
                var field=DatabaseManager.class.getDeclaredField("gameDatastore");field.setAccessible(true);field.set(null,ds);
                var player=new Player();player.setUid(UID);
                var team=Player.class.getDeclaredField("teamManager");team.setAccessible(true);team.set(player,new TeamManager(player));
                var session=new RecordingSession();player.setSession(session);
                ds.save(player);
                var quest=new GameQuest(new GameMainQuest(player,991799),JsonUtils.decode("{subId:99179901,mainId:991799,finishCond:[],failCond:[]}",QuestData.class));
                var a=new QuestData.QuestExecParam();a.setType(QuestExec.QUEST_EXEC_SET_QUEST_GLOBAL_VAR);a.setParam(new String[]{Integer.toString(KEY),"5"});
                new QuestSystem(null).triggerExec(quest,a,a.getParam());
                QuestManager.eventExecutor.submit(()->{}).get(5,TimeUnit.SECONDS);
                QuestManager.eventExecutor.submit(()->{}).get(5,TimeUnit.SECONDS);
                assertEquals(5,player.getQuestGlobalVariables().get(KEY));
                assertTrue(session.notices.stream().anyMatch(p->{try{return QuestGlobalVarNotify.parseFrom(p.getData()).getVarListList().stream().anyMatch(v->v.getKey()==KEY&&v.getValue()==5);}catch(Exception e){throw new RuntimeException(e);}}));
                assertTrue(DatabaseHelper.shutdownWriters(Duration.ofSeconds(15)).completed());
            }
            var stored=db.getCollection("players").find(new Document("_id",UID)).first();
            assertNotNull(stored);
            var raw=stored.get("questGlobalVariables",Document.class);
            assertNotNull(raw,"quest global map absent");
            assertEquals(5,raw.getInteger(Integer.toString(KEY)),"real async quest save missing after drained writer or restart");
            if (phase.equals("read")){
                var field=DatabaseManager.class.getDeclaredField("gameDatastore");field.setAccessible(true);field.set(null,ds);
                var persisted=MorphiaDocuments.fromDocument(ds,Player.class,stored);
                assertEquals(5,persisted.getQuestGlobalVariables().get(KEY));
                assertTrue(DatabaseHelper.shutdownWriters(Duration.ofSeconds(15)).completed());
            }
            assertEquals(1,db.getCollection("players").countDocuments());
            System.out.println("QA_REAL_ASYNC_QUEST_WRITE_"+phase.toUpperCase()+"_PASS");
        }
    }
}
