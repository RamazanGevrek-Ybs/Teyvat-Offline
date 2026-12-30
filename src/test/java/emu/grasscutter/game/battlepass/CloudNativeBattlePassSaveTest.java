package emu.grasscutter.game.battlepass;

import static org.junit.jupiter.api.Assertions.*;
import static emu.grasscutter.game.props.BattlePassMissionStatus.*;
import static emu.grasscutter.game.props.WatcherTriggerType.TRIGGER_LOGIN;
import com.mongodb.client.MongoClients;
import dev.morphia.Morphia;
import dev.morphia.mapping.MapperOptions;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.database.*;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.BattlePassMissionData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.utils.JsonUtils;
import java.time.*;
import java.util.*;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real mission trigger/claim/DB writer with synthetic mission definition; no game assets/account. */
@ExtendWith(ServerResourceFixture.class)
@EnabledIfSystemProperty(named="qa.phase",matches="write|read")
final class CloudNativeBattlePassSaveTest {
    static final String URI="mongodb://127.0.0.1:29018/?serverSelectionTimeoutMS=3000";
    static final String DB="teyvat_qa_cloud_bp_fixture";
    static final int UID=991802, DAILY=9918021, WEEKLY=9918022;
    static final class Session extends GameSession {Session(){super(null);}@Override public void send(BasePacket packet){}}
    static BattlePassMissionData mission(int id,String refresh){
        var m=JsonUtils.decode("""
                {"id":%d,"scheduleId":7200,"addPoint":1000,"progress":1,
                 "refreshType":"%s","triggerConfig":{"triggerType":"TRIGGER_LOGIN","paramList":[""]}}
                """.formatted(id,refresh),BattlePassMissionData.class);
        m.onLoad();return m;
    }
    @Test @SuppressWarnings("removal")
    void earnedProgressSurvivesRestartAndCannotClaimTwice() throws Exception {
        assertTrue(NaturalProfilePolicy.enabled());
        String phase=System.getProperty("qa.phase");
        try(var client=MongoClients.create(URI)){
            var db=client.getDatabase(DB);
            assertEquals(System.getProperty("qa.mongo.version"),db.runCommand(new Document("buildInfo",1)).getString("version"));
            var ds=Morphia.createDatastore(client,DB,MapperOptions.builder().storeEmpties(true).storeNulls(false).build());
            ds.getMapper().map(BattlePassManager.class,BattlePassMission.class,BattlePassReward.class);
            var field=DatabaseManager.class.getDeclaredField("gameDatastore");field.setAccessible(true);field.set(null,ds);
            var p=new Player();p.setUid(UID);p.setSession(new Session());
            var pass=DatabaseHelper.loadBattlePass(p);
            var f=Player.class.getDeclaredField("battlePassManager");f.setAccessible(true);f.set(p,pass);
            var data=GameData.getBattlePassMissionDataMap();
            var oldDaily=data.put(DAILY,mission(DAILY,"BATTLE_PASS_MISSION_REFRESH_DAILY"));
            var oldWeekly=data.put(WEEKLY,mission(WEEKLY,"BATTLE_PASS_MISSION_REFRESH_CYCLE_CROSS_SCHEDULE"));
            try{
                if(phase.equals("write")){
                    pass.startSeason(Instant.now().getEpochSecond());assertTrue(pass.isPaid());assertEquals(0,pass.getLevel());
                    new BattlePassSystem(null).triggerMission(p,TRIGGER_LOGIN,0,1);
                    assertEquals(MISSION_STATUS_FINISHED,pass.loadMissionById(DAILY).getStatus());
                    assertEquals(MISSION_STATUS_FINISHED,pass.loadMissionById(WEEKLY).getStatus());
                    pass.takeMissionPoint(List.of(DAILY,WEEKLY));
                }
                assertEquals(2,pass.getLevel());assertEquals(2000,pass.getCyclePoints());assertTrue(pass.isPaid());
                assertEquals(MISSION_STATUS_POINT_TAKEN,pass.loadMissionById(DAILY).getStatus());
                assertEquals(MISSION_STATUS_POINT_TAKEN,pass.loadMissionById(WEEKLY).getStatus());
                pass.takeMissionPoint(List.of(DAILY,WEEKLY));assertEquals(2,pass.getLevel());
                assertTrue(DatabaseHelper.shutdownWriters(Duration.ofSeconds(15)).completed());
                assertEquals(1,db.getCollection("battlepass").countDocuments());
                var doc=db.getCollection("battlepass").find(new Document("ownerUid",UID)).first();assertNotNull(doc);
                assertEquals(2,doc.getInteger("level"));assertEquals(2000,doc.getInteger("cyclePoints"));
                assertEquals(NaturalBattlePassSeason.configuredAnchor(),doc.getInteger("naturalSeasonAnchor"));
                assertEquals(pass.getSeasonBegin(),doc.getInteger("seasonBegin"));
                System.out.println("QA_REAL_BP_EARN_RESTART_"+phase.toUpperCase()+"_PASS");
            }finally{
                if(oldDaily==null)data.remove(DAILY);else data.put(DAILY,oldDaily);
                if(oldWeekly==null)data.remove(WEEKLY);else data.put(WEEKLY,oldWeekly);
            }
        }
    }
}
