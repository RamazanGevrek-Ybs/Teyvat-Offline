package emu.grasscutter.scripts;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.gadget.platform.BaseRoute;
import emu.grasscutter.game.entity.gadget.platform.ConfigRoute;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.*;
import emu.grasscutter.scripts.data.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class EscortRestoreContractTest {
    private static final int GROUP=133209024, WORKTOP=24005, PLATFORM=24004, FENCE=24007;
    private static boolean oldScripts;
    @BeforeAll static void init()throws Exception {
        ScriptLoader.init();oldScripts=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
    }
    @AfterAll static void cleanup(){Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScripts;}
    static SceneGadget gadget(int cfg,int id){
        var g=new SceneGadget();g.config_id=cfg;g.gadget_id=id;g.persistent=false;g.isOneoff=false;return g;
    }
    static class Fixture {
        final TestWorld.TestPlayer player=new TestWorld.TestPlayer();
        final TestWorld world=TestWorld.create(player);
        final TestWorld.TestScene scene=new TestWorld.TestScene(world,3,SceneType.SCENE_WORLD);
        final SceneGroup group=SceneGroup.of(GROUP);
        final SceneGadget start=gadget(WORKTOP,70360001), platform=gadget(PLATFORM,70710438), fence=gadget(FENCE,70710408);
        final SceneGroupInstance instance=new SceneGroupInstance(group,player);
        final List<Integer> creates=new ArrayList<>();
        final List<ScriptArgs> events=new ArrayList<>();
        final SceneScriptManager scripts=new SceneScriptManager(scene){
            @Override public SceneGroupInstance getGroupInstanceById(int id){return id==GROUP?instance:null;}
            @Override public EntityGadget createGadget(int g,int b,SceneGadget data,int state){
                creates.add(data.config_id);return null; // capture actual production spawn-filter decision; no game assets
            }
            @Override public Future<?> callEvent(ScriptArgs args){events.add(args);return CompletableFuture.completedFuture(null);}
        };
        Fixture(){
            player.setUid(4242);
            platform.route_id=320900002;platform.persistent=true;platform.start_route=false;
            group.gadgets=Map.of(WORKTOP,start,PLATFORM,platform,FENCE,fence);
            group.monsters=Map.of();group.variables=List.of();
            var suite=new SceneSuite();suite.sceneGadgets=List.of(start,platform,fence);
            group.suites=List.of(suite);
            instance.setActiveSuiteId(1);
            for(String n:List.of("isObstacle0Available","isObstacle1Available","gadget1","gadget2","monster3"))
                instance.getCachedVariables().put(n,1);
        }
    }
    @Test void cleanRestoreCallsActualSpawnFilterAndRequestsStarter(){
        var f=new Fixture();assertEquals(1,f.scripts.restoreGroup(f.instance,0));
        assertEquals(List.of(WORKTOP,PLATFORM,FENCE),f.creates);
        assertEquals(1,f.events.size());assertNull(f.scene.getChallenge());
    }
    @Test void scriptTombstoneSurvivesColdRestoreAndPreventsStarterRequest(){
        var f=new Fixture();assertTrue(f.instance.markScriptGadgetDestroyed(WORKTOP));
        f.instance.getCachedVariables().put("gadget1",0);f.instance.getDeadEntities().add(FENCE);
        assertEquals(1,f.scripts.restoreGroup(f.instance,0));
        assertEquals(List.of(PLATFORM,FENCE),f.creates);
        assertTrue(f.instance.isScriptGadgetDestroyed(WORKTOP));
        assertEquals(0,f.instance.getCachedVariables().get("gadget1"));
        assertTrue(f.instance.getDeadEntities().contains(FENCE));
        assertNull(f.scene.getChallenge());
        // Authored controller route has no live start upon a fresh entity construction.
        var route=(ConfigRoute)BaseRoute.fromSceneGadget(f.platform);
        assertFalse(route.isStarted());assertEquals(0,route.getStartIndex());assertEquals(320900002,route.getRouteId());
    }
    @Test void unrelatedScriptTombstoneDoesNotBlockStarter(){
        var f=new Fixture();f.instance.markScriptGadgetDestroyed(99999);
        assertEquals(1,f.scripts.restoreGroup(f.instance,0));
        assertTrue(f.creates.contains(WORKTOP));assertTrue(f.instance.isScriptGadgetDestroyed(99999));
    }
    @Test void traceScopeRejectsWrongFlagUidSceneGroup(){
        assertTrue(QaEscortTrace.scoped(true,42,42,3,GROUP));
        assertFalse(QaEscortTrace.scoped(false,42,42,3,GROUP));
        assertFalse(QaEscortTrace.scoped(true,0,0,3,GROUP));
        assertFalse(QaEscortTrace.scoped(true,42,43,3,GROUP));
        assertFalse(QaEscortTrace.scoped(true,42,42,4,GROUP));
        assertFalse(QaEscortTrace.scoped(true,42,42,3,GROUP+1));
        assertFalse(QaEscortTrace.validSession("bad"));
        assertTrue(QaEscortTrace.validSession("0123456789abcdef0123456789abcdef"));
    }
    @Test void traceSnapshotIsReadOnlyAndDoesNotInventMissingAssets(){
        var f=new Fixture();f.instance.markScriptGadgetDestroyed(WORKTOP);
        f.instance.getCachedVariables().put("gadget1",0);
        var before=Map.copyOf(f.instance.getCachedVariables());var s=QaEscortTrace.snapshot(f.scene,f.instance);
        assertNotNull(s);assertEquals(1,s.tombstone());assertEquals(0,s.worktop());assertEquals(-1,s.option7());
        assertEquals(0,s.platform());assertEquals(-1,s.route());assertEquals(-1,s.challengeRunning());
        assertEquals(0,s.gadget1());assertEquals(before,f.instance.getCachedVariables());
        assertTrue(f.instance.isScriptGadgetDestroyed(WORKTOP));assertEquals(0,f.creates.size());
        assertNull(QaEscortTrace.snapshot(f.scene,new SceneGroupInstance(SceneGroup.of(GROUP+1),f.player)));
    }
    @Test void repeatedColdRestoreNeverClearsMarkerOrMutatesVariables(){
        var f=new Fixture();f.instance.markScriptGadgetDestroyed(WORKTOP);var before=Map.copyOf(f.instance.getCachedVariables());
        for(int i=0;i<2;i++){f.creates.clear();assertEquals(1,f.scripts.restoreGroup(f.instance,0));assertFalse(f.creates.contains(WORKTOP));}
        assertEquals(before,f.instance.getCachedVariables());assertTrue(f.instance.isScriptGadgetDestroyed(WORKTOP));
    }

    @Test void nativePlatformCallsRetainFailureWhenControllerAbsent(){
        var f=new Fixture();var lib=new ScriptLib();lib.setSceneScriptManager(f.scripts);lib.setCurrentGroup(f.group);
        try{assertEquals(1,lib.StartPlatform(PLATFORM));assertEquals(1,lib.StopPlatform(PLATFORM));}
        finally{lib.removeCurrentGroup();lib.removeSceneScriptManager();}
    }
    @Test void absentChallengeMetadataStillFailsExactlyAsUpstream(){
        var f=new Fixture();var lib=new ScriptLib();lib.setSceneScriptManager(f.scripts);lib.setCurrentGroup(f.group);
        var map=emu.grasscutter.data.GameData.getDungeonChallengeConfigDataMap();var old=map.remove(15);
        try{assertThrows(NullPointerException.class,()->lib.ActiveChallenge(666,15,300,26,888,1));assertNull(f.scene.getChallenge());}
        finally{if(old!=null)map.put(15,old);lib.removeCurrentGroup();lib.removeSceneScriptManager();}
    }
}
