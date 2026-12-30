package emu.grasscutter.game.entity.gadget;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.Configuration;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.GadgetData;
import emu.grasscutter.game.entity.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.*;
import emu.grasscutter.scripts.SceneScriptManager;
import emu.grasscutter.scripts.data.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real helper and scene scheduler, procedural metadata. Creation/publication boundary recorded. */
@ExtendWith(ServerResourceFixture.class)
final class MeltableIceTimerTest {
    static final int ICE=992601, PUZZLE=992602, GROUP=992603, CONFIG=992604;
    static final Gson JSON=new Gson();
    GadgetData oldIce,oldPuzzle; boolean oldScripts;
    S scene; int ticks;
    static final class S extends Scene {
        final SceneGroup group=SceneGroup.of(GROUP);
        SceneGroupInstance instance;
        final SceneScriptManager scripts;
        final List<Integer> created=new ArrayList<>();
        boolean loaded=true;
        S(Player p){
            super(TestWorld.create(p),TestWorld.sceneData(3,SceneType.SCENE_WORLD));
            instance=new SceneGroupInstance(group,p);
            scripts=new SceneScriptManager(this){
                @Override public SceneGroupInstance getGroupInstanceById(int id){return loaded&&id==GROUP?instance:null;}
                @Override public EntityGadget createGadget(int groupId,int blockId,SceneGadget meta){
                    assertEquals(GROUP,groupId);created.add(meta.config_id);
                    return ice(ICE,meta.config_id);
                }
                @Override public void addEntity(GameEntity e){getEntities().put(e.getId(),e);}
            };
        }
        @Override public SceneScriptManager getScriptManager(){return scripts;}
        EntityGadget ice(int id,int config){
            EntityGadget e=new EntityGadget(this,id,new Position(1,2,3));SceneGadget meta=new SceneGadget();
            meta.config_id=config;e.setMetaGadget(meta);e.setGroupId(GROUP);e.setConfigId(config);return e;
        }
        void shatter(EntityGadget e){getEntities().remove(e.getId());instance.getDeadEntities().add(e.getConfigId());MeltableIceHelper.onShattered(e);}
    }
    @BeforeEach void setup(){
        oldScripts=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        oldIce=GameData.getGadgetDataMap().put(ICE,JSON.fromJson("{id:"+ICE+",type:'Gadget',jsonName:'SceneObj_Area_Zd_Property_Ani_Prop_MeltableIce_02'}",GadgetData.class));
        oldPuzzle=GameData.getGadgetDataMap().put(PUZZLE,JSON.fromJson("{id:"+PUZZLE+",type:'Gadget',jsonName:'fixture_non_refreezing_ice'}",GadgetData.class));
        Player host=new Player();host.setUid(992611);scene=new S(host);
        ticks=(int)Math.ceil(10000d/Math.max(1, Configuration.GAME_INFO.tickRateMs));
        assertTrue(ticks>=2);
    }
    @AfterEach void restore(){
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScripts;
        restore(ICE,oldIce);restore(PUZZLE,oldPuzzle);
    }
    void restore(int id,GadgetData old){if(old==null)GameData.getGadgetDataMap().remove(id);else GameData.getGadgetDataMap().put(id,old);}
    void tick(int n){for(int i=0;i<n;i++)scene.getScheduler().runTasks();}
    @Test void refreezesOnceAfterExactDelay(){
        scene.shatter(scene.ice(ICE,CONFIG));tick(ticks-1);assertTrue(scene.created.isEmpty());
        tick(1);assertEquals(List.of(CONFIG),scene.created);assertFalse(scene.instance.getDeadEntities().contains(CONFIG));
        tick(ticks);assertEquals(List.of(CONFIG),scene.created);
    }
    @Test void newerShatterOwnsItsFullDelayEvenWithCachedGroupIdentity(){
        scene.shatter(scene.ice(ICE,CONFIG));int half=ticks/2;tick(half);
        // A refresh can recreate the same placement while retaining the cached group instance.
        EntityGadget next=scene.ice(ICE,CONFIG);
        scene.getEntities().put(next.getId(),next);scene.shatter(next);
        tick(ticks-half);assertTrue(scene.created.isEmpty(),"old generation must not refreeze newly broken ice");
        assertTrue(scene.instance.getDeadEntities().contains(CONFIG));
        tick(half);assertEquals(List.of(CONFIG),scene.created);
        assertFalse(scene.instance.getDeadEntities().contains(CONFIG));
    }
    @Test void distinctPlacementsRemainIndependent(){
        int half=ticks/2;scene.shatter(scene.ice(ICE,CONFIG));tick(half);
        scene.shatter(scene.ice(ICE,CONFIG+1));tick(ticks-half);
        assertEquals(List.of(CONFIG),scene.created);tick(half);assertEquals(List.of(CONFIG,CONFIG+1),scene.created);
    }
    @Test void anUnloadedGroupAndNonRefreezingPuzzleAreNotRecreated(){
        scene.shatter(scene.ice(ICE,CONFIG));scene.shatter(scene.ice(PUZZLE,CONFIG+1));scene.loaded=false;tick(ticks);
        assertTrue(scene.created.isEmpty());assertTrue(scene.instance.getDeadEntities().contains(CONFIG));assertTrue(scene.instance.getDeadEntities().contains(CONFIG+1));
    }
    @Test void alreadyPresentPlacementIsNotDuplicated(){
        scene.shatter(scene.ice(ICE,CONFIG));var loaded=scene.ice(ICE,CONFIG);
        scene.getEntities().put(loaded.getId(),loaded);tick(ticks);assertTrue(scene.created.isEmpty());
        assertSame(loaded,scene.getEntities().get(loaded.getId()));
    }
}
