package emu.grasscutter.game.dps;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.data.GameData;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.game.world.TestWorld;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerResourceFixture.class)
class NaturalDpsGuardTest {
    static class Fixture extends TestWorld.TestPlayer {
        int sceneReads;
        final List<String> feedback=new ArrayList<>();
        Fixture() {
            boolean oldScript=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
            Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
            try { setScene(new TestWorld.TestScene(TestWorld.create(this),3,SceneType.SCENE_WORLD)); }
            finally { Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScript; }
            sceneReads=0;
        }
        @Override public Scene getScene() { sceneReads++; return super.getScene(); }
        @Override public void dropMessage(Object message) { feedback.add(String.valueOf(message)); }
    }
    static void profile(String alias,Runnable op) {
        var d=Grasscutter.getConfig().databaseInfo;
        var oldGame=d.game.collection;
        var oldServer=d.server.collection;
        var monster=GameData.getMonsterDataMap().remove(21020201);
        try { d.game.collection=alias; d.server.collection=alias; op.run(); }
        finally {
            d.game.collection=oldGame; d.server.collection=oldServer;
            if(monster!=null) GameData.getMonsterDataMap().put(21020201,monster);
        }
    }
    @Test void permanentPrefixFreeChatNeverStartsOrStopsQaTool() {
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture();
            assertFalse(DPSMeter.handleChat(p,"dps30"));
            assertFalse(DPSMeter.handleChat(p,"dpsstop"));
            assertEquals(0,p.sceneReads); assertTrue(p.feedback.isEmpty());
        });
    }
    @Test void isolatedNaturalQaDirectApiCannotMutateSceneOrParty() {
        profile("teyvat_qa_natural_dps_fixture",()->{
            var p=new Fixture();
            DPSMeter.start(p,30,1);
            DPSMeter.stop(p);
            assertEquals(0,p.sceneReads); assertTrue(p.feedback.isEmpty());
        });
    }
    @Test void ordinaryQaRetainsCommandRoutingAndMissingResourceResponse() {
        profile("ordinary_dps_fixture",()->{
            var p=new Fixture();
            assertFalse(DPSMeter.handleChat(p,"ordinary conversation"));
            assertTrue(DPSMeter.handleChat(p,"dps30"));
            assertTrue(DPSMeter.handleChat(p,"dpsstop"));
            assertTrue(p.sceneReads>=2);
            assertEquals(2,p.feedback.size());
            assertTrue(p.feedback.get(0).contains("No target monster data"));
            assertTrue(p.feedback.get(1).contains("No DPS test is currently running"));
        });
    }
}
