package emu.grasscutter.game.entity;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.GadgetData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.*;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.AttackResultOuterClass.AttackResult;
import emu.grasscutter.scripts.SceneScriptManager;
import emu.grasscutter.scripts.constants.ScriptGadgetState;
import emu.grasscutter.scripts.data.ScriptArgs;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Two separate real scene registries/world counters, same numeric entity ID, actual Scene attack
 * and removal/cleanup. Procedural chest metadata; script/network boundaries recorded. */
@ExtendWith(ServerResourceFixture.class)
final class EnvironmentalSealIdentityTest {
    static final int CHEST=993001,GROUP=993002,CFG=1001;
    boolean oldScripts;GadgetData oldData;S a,b;EntityGadget ga,gb;
    static final class S extends Scene {
        final SceneScriptManager manager;final List<ScriptArgs> events=new ArrayList<>();
        S(int uid){
            super(TestWorld.create(host(uid)),TestWorld.sceneData(993003,SceneType.SCENE_WORLD));
            manager=new SceneScriptManager(this){
                @Override public Future<?> callEvent(ScriptArgs e){events.add(e);return CompletableFuture.completedFuture(null);}
            };
        }
        static Player host(int uid){var p=new Player();p.setUid(uid);return p;}
        @Override public SceneScriptManager getScriptManager(){return manager;}
        @Override public void broadcastPacket(BasePacket p){}
        EntityGadget chest(){
            var g=new EntityGadget(this,CHEST,new Position());g.setGroupId(GROUP);g.setConfigId(CFG);g.setState(ScriptGadgetState.ChestBramble);
            g.setFightProperty(FightProperty.FIGHT_PROP_MAX_HP,600);g.setFightProperty(FightProperty.FIGHT_PROP_BASE_HP,600);
            g.setFightProperty(FightProperty.FIGHT_PROP_CUR_HP,600);g.setLockHP(true);getEntities().put(g.getId(),g);return g;
        }
        void hit(EntityGadget g){handleAttack(AttackResult.newBuilder().setDefenseId(g.getId()).setElementType(ElementType.Fire.getValue()).setDamage(100).build());}
    }
    @BeforeEach void setup(){
        oldScripts=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        oldData=GameData.getGadgetDataMap().put(CHEST,JsonUtils.decode("{id:"+CHEST+",type:'Chest',jsonName:'fixture_Chest_Bramble'}",GadgetData.class));
        a=new S(993011);b=new S(993012);ga=a.chest();gb=b.chest();
        assertNotSame(a.getWorld(),b.getWorld());assertNotSame(ga,gb);assertEquals(ga.getId(),gb.getId());
        EnvironmentalSealHelper.clearEntityState(ga.getId());
    }
    @AfterEach void restore(){
        a.removeEntity(ga);b.removeEntity(gb);
        EnvironmentalSealHelper.clearEntityState(ga.getId());
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScripts;
        if(oldData==null)GameData.getGadgetDataMap().remove(CHEST);else GameData.getGadgetDataMap().put(CHEST,oldData);
    }
    float hp(EntityGadget g){return g.getFightProperty(FightProperty.FIGHT_PROP_CUR_HP);}
    @Test void twoWorldsWithSameIdBurnIndependently(){
        a.hit(ga);assertEquals(500f,hp(ga));b.hit(gb);assertEquals(500f,hp(gb));a.hit(ga);
        assertEquals(400f,hp(ga));assertEquals(500f,hp(gb));
    }
    @Test void completedSealInAnotherWorldDoesNotUnsealOrInvulnerablyHealLocalChest(){
        for(int i=0;i<6;i++)a.hit(ga);
        assertFalse(EnvironmentalSealHelper.isSealedWorldChest(ga));
        // The second chest's authored explicit seal is still present.
        assertEquals(ScriptGadgetState.ChestBramble,gb.getState());b.hit(gb);
        assertEquals(500f,hp(gb));assertTrue(EnvironmentalSealHelper.isSealedWorldChest(gb));assertTrue(b.events.isEmpty());
    }
    @Test void removingAnotherWorldsEntityDoesNotResetRemainingBurn(){
        a.hit(ga);b.removeEntity(gb);assertNull(b.getEntityById(gb.getId()));
        a.hit(ga);assertEquals(400f,hp(ga));assertSame(ga,a.getEntityById(ga.getId()));
    }
    @Test void legacyAmbiguousIdClearCannotResetTwoLiveSeals(){
        a.hit(ga);b.hit(gb);EnvironmentalSealHelper.clearEntityState(ga.getId());
        a.hit(ga);b.hit(gb);assertEquals(400f,hp(ga));assertEquals(400f,hp(gb));
    }
    @Test void ordinarySingleWorldSixHitsStillFinishExactlyOnce(){
        for(int i=0;i<6;i++)a.hit(ga);assertEquals(99999f,hp(ga));assertEquals(1,a.events.size());
        a.hit(ga);assertEquals(1,a.events.size());assertFalse(EnvironmentalSealHelper.isSealedWorldChest(ga));
    }
}
