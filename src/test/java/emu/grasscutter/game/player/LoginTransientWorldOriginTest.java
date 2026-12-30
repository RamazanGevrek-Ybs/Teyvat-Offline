package emu.grasscutter.game.player;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.scene.SceneData;
import emu.grasscutter.game.home.GameHome;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.scripts.ScriptLoader;
import emu.grasscutter.scripts.data.SceneConfig;
import emu.grasscutter.scripts.data.SceneMeta;
import java.lang.ref.SoftReference;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real Player.onLogin transient-scene recovery before world creation, synthetic resource metadata only. */
@ExtendWith(ServerResourceFixture.class)
class LoginTransientWorldOriginTest {
    static final Gson JSON=new Gson(); static final int WORLD=3, OTHER_WORLD=333, DUNGEON=20121, OTHER_DUNGEON=20122, TPS=20123, UNKNOWN=991222;
    static final int HOME=991223, OTHER_HOME=991224;
    @BeforeAll static void syntheticHomeRowsBeforeStaticInitialization(){
        // The standalone differential exercises the original static-ID branch. In the normal
        // test suite, initialize the static view before installing synthetic rows so unrelated
        // tests do not inherit a synthetic home ID; candidate uses authoritative SceneData too.
        if(Boolean.getBoolean("teyvat.qa.isolatedHomeIds")) {
            for(int id:new int[]{HOME,OTHER_HOME})GameData.getSceneDataMap().put(id,JSON.fromJson("{\"id\":"+id+",\"type\":\"SCENE_HOME_WORLD\"}",SceneData.class));
            assertTrue(GameHome.HOME_SCENE_IDS.containsAll(Set.of(HOME,OTHER_HOME)),"isolated process must initialize home IDs after synthetic rows");
        } else { GameHome.HOME_SCENE_IDS.size(); }
    }
    @AfterAll static void removeHomeRows(){
        if(Boolean.getBoolean("teyvat.qa.isolatedHomeIds")){GameData.getSceneDataMap().remove(HOME);GameData.getSceneDataMap().remove(OTHER_HOME);}
    }
    static final Position SAVED=new Position(70,80,90), BORN=new Position(10,20,30), BEGIN=new Position(42,43,44), VISION=new Position(52,53,54);
    Player p; Map<Integer,SceneData> oldData=new HashMap<>();Map<Integer,SoftReference<SceneMeta>> oldMeta=new HashMap<>();Map<Integer,SoftReference<SceneMeta>> cache;
    static class WorldBoundary extends RuntimeException {}
    @SuppressWarnings("unchecked")
    @BeforeEach void setup()throws Exception{
        var field=ScriptLoader.class.getDeclaredField("sceneMetaCache");field.setAccessible(true);cache=(Map<Integer,SoftReference<SceneMeta>>)field.get(null);
        for(int id:new int[]{WORLD,OTHER_WORLD,DUNGEON,OTHER_DUNGEON,TPS,UNKNOWN,HOME,OTHER_HOME}){oldData.put(id,GameData.getSceneDataMap().remove(id));oldMeta.put(id,cache.remove(id));}
        put(WORLD,"SCENE_WORLD",false,BORN,null,null);
        put(OTHER_WORLD,"SCENE_WORLD",false,null,BEGIN,null);
        put(DUNGEON,"SCENE_DUNGEON",false,BORN,null,null);
        put(OTHER_DUNGEON,"SCENE_DUNGEON",false,BORN,null,null);
        put(TPS,"SCENE_DUNGEON",true,BORN,null,null);
        put(HOME,"SCENE_HOME_WORLD",false,BORN,null,null);
        put(OTHER_HOME,"SCENE_HOME_WORLD",false,BORN,null,null);
        p=new Player(){
            @Override public void refillLegendaryKeys(boolean packet) {} // unrelated reward behavior
            @Override public GameServer getServer(){throw new WorldBoundary();}
        };
        var team=Player.class.getDeclaredField("teamManager");team.setAccessible(true);team.set(p,new TeamManager(p));
        p.setSceneId(DUNGEON);p.getPosition().set(new Position(100,101,102));
    }
    @AfterEach void restore(){
        for(var e:oldData.entrySet()){if(e.getValue()==null)GameData.getSceneDataMap().remove(e.getKey().intValue());else GameData.getSceneDataMap().put(e.getKey().intValue(),e.getValue());}
        for(var e:oldMeta.entrySet()){if(e.getValue()==null)cache.remove(e.getKey());else cache.put(e.getKey(),e.getValue());}
    }
    void put(int id,String type,boolean tps,Position born,Position begin,Position vision){
        var d=JSON.fromJson("{\"id\":"+id+",\"type\":\""+type+"\""+(tps?",\"specifiedAvatarList\":[10000134]":"")+"}",SceneData.class);GameData.getSceneDataMap().put(id,d);
        var m=new SceneMeta();var c=new SceneConfig();c.born_pos=born;c.begin_pos=begin;c.vision_anchor=vision;m.config=c;cache.put(id,new SoftReference<>(m));
    }
    void reachWorld(int scene,Position pos){
        var ex=assertThrows(WorldBoundary.class,p::onLogin);
        assertTrue(Arrays.stream(ex.getStackTrace()).anyMatch(x->x.getClassName().equals("emu.grasscutter.game.world.World")&&x.getMethodName().equals("<init>")),"stop exactly at world constructor");
        assertEquals(scene,p.getSceneId());assertTrue(pos.equal3d(p.getPosition()),"expected "+pos+" but was "+p.getPosition());
    }
    @Test void validWorldOriginAndSavedPositionUnchanged(){
        p.setPrevSceneForDungeon(OTHER_WORLD);p.setPrevPosForDungeon(SAVED);reachWorld(OTHER_WORLD,SAVED);
    }
    @Test void missingBornUsesExistingBeginAnchorOnDungeonLogout(){
        p.setPrevSceneForDungeon(OTHER_WORLD);p.setPrevPosForDungeon(null);reachWorld(OTHER_WORLD,BEGIN);
    }
    @Test void missingOriginDropsStalePositionRatherThanApplyingItToDefaultScene(){
        p.setPrevSceneForDungeon(0);p.setPrevPosForDungeon(SAVED);reachWorld(WORLD,BORN);
    }
    @Test void nonWorldDungeonOriginRejected(){
        p.setPrevSceneForDungeon(OTHER_DUNGEON);p.setPrevPosForDungeon(SAVED);reachWorld(WORLD,BORN);
    }
    @Test void unknownPositiveOriginRejected(){
        p.setPrevSceneForDungeon(UNKNOWN);p.setPrevPosForDungeon(SAVED);reachWorld(WORLD,BORN);
    }
    @Test void homeNullReturnPositionUsesAuthoredBeginAnchor(){
        p.setSceneId(HOME);p.setPrevScene(OTHER_WORLD);p.setPrevPosForHome(null);reachWorld(OTHER_WORLD,BEGIN);
    }
    @Test void homeToHomeOriginCannotLeavePlayerInAnotherTransientHome(){
        p.setSceneId(HOME);p.setPrevScene(OTHER_HOME);p.setPrevPosForHome(SAVED);reachWorld(WORLD,BORN);
    }
    @Test void homeViaDungeonUsesPersistedWorldOrigin(){
        p.setSceneId(HOME);p.setPrevScene(DUNGEON);p.setPrevPosForHome(SAVED);
        p.setPrevSceneForDungeon(OTHER_WORLD);p.setPrevPosForDungeon(BEGIN);reachWorld(OTHER_WORLD,BEGIN);
    }
    @Test void tpsRecoveryUsesVisionAnchorWhenBornMissing(){
        put(WORLD,"SCENE_WORLD",false,null,null,VISION);p.setSceneId(TPS);reachWorld(WORLD,VISION);
    }
    @Test void deserializedZeroDungeonPositionUsesAuthoredAnchor(){
        p.setPrevSceneForDungeon(OTHER_WORLD);p.setPrevPosForDungeon(new Position(0,0,0));reachWorld(OTHER_WORLD,BEGIN);
    }
    @Test void deserializedZeroHomePositionUsesAuthoredAnchor(){
        p.setSceneId(HOME);p.setPrevScene(OTHER_WORLD);p.setPrevPosForHome(new Position(0,0,0));reachWorld(OTHER_WORLD,BEGIN);
    }
    @Test void nonFiniteSavedPositionUsesWorldAnchor(){
        p.setPrevSceneForDungeon(OTHER_WORLD);p.setPrevPosForDungeon(new Position(Float.NaN,20,30));reachWorld(OTHER_WORLD,BEGIN);
    }
    @Test void missingWorldAnchorFailsBeforeChangingSceneOrPosition(){
        put(WORLD,"SCENE_WORLD",false,null,null,null);p.setPrevSceneForDungeon(0);p.setPrevPosForDungeon(null);
        var before=new Position(p.getPosition());assertThrows(IllegalStateException.class,p::onLogin);
        assertEquals(DUNGEON,p.getSceneId());assertTrue(before.equal3d(p.getPosition()));
    }
    @Test void ordinaryWorldLoginUntouched(){
        p.setSceneId(OTHER_WORLD);p.getPosition().set(SAVED);reachWorld(OTHER_WORLD,SAVED);
    }
}
