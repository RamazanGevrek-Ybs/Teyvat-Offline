package emu.grasscutter.game.entity.gadget;

import static org.junit.jupiter.api.Assertions.*;
import com.google.protobuf.UnknownFieldSet;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.GadgetData;
import emu.grasscutter.game.entity.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.*;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.AttackResultOuterClass.AttackResult;
import emu.grasscutter.scripts.SceneScriptManager;
import emu.grasscutter.scripts.constants.*;
import emu.grasscutter.scripts.data.ScriptArgs;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real attack entry, defense remap, seal HP and state transitions; procedural chest metadata. */
@ExtendWith(ServerResourceFixture.class)
final class ChestSealSingleHitTest {
    static final int BRAMBLE=992901, NORMAL=992902, GROUP=992903, CFG=1001;
    boolean oldScripts;GadgetData oldB,oldN;S scene;EntityGadget chest;
    static final class S extends Scene {
        final SceneScriptManager manager;final List<ScriptArgs> events=new ArrayList<>();final List<BasePacket> packets=new ArrayList<>();
        S(Player p){
            super(TestWorld.create(p),TestWorld.sceneData(992904,SceneType.SCENE_WORLD));
            manager=new SceneScriptManager(this){
                @Override public Future<?> callEvent(ScriptArgs e){events.add(e);return CompletableFuture.completedFuture(null);}
            };
        }
        @Override public SceneScriptManager getScriptManager(){return manager;}
        @Override public void broadcastPacket(BasePacket p){packets.add(p);}
    }
    GadgetData data(int id,String name){return JsonUtils.decode("{id:"+id+",type:'Chest',jsonName:'"+name+"'}",GadgetData.class);}
    @BeforeEach void setup(){
        oldScripts=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        oldB=GameData.getGadgetDataMap().put(BRAMBLE,data(BRAMBLE,"fixture_Chest_Bramble"));
        oldN=GameData.getGadgetDataMap().put(NORMAL,data(NORMAL,"fixture_Chest_Normal"));
        var p=new Player();p.setUid(992911);scene=new S(p);p.setScene(scene);
    }
    @AfterEach void restore(){
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScripts;
        if(chest!=null)EnvironmentalSealHelper.clearEntityState(chest.getId());
        restore(BRAMBLE,oldB);restore(NORMAL,oldN);
    }
    void restore(int id,GadgetData d){if(d==null)GameData.getGadgetDataMap().remove(id);else GameData.getGadgetDataMap().put(id,d);}
    void chest(int id,int state){
        chest=new EntityGadget(scene,id,new Position());chest.setGroupId(GROUP);chest.setConfigId(CFG);chest.setState(state);
        chest.setLockHP(true);chest.setFightProperty(FightProperty.FIGHT_PROP_MAX_HP,600);
        chest.setFightProperty(FightProperty.FIGHT_PROP_BASE_HP,600);chest.setFightProperty(FightProperty.FIGHT_PROP_CUR_HP,600);
        EnvironmentalSealHelper.clearEntityState(chest.getId());scene.getEntities().put(chest.getId(),chest);
    }
    void hit(ElementType e,float damage){scene.handleAttack(AttackResult.newBuilder().setDefenseId(chest.getId()).setElementType(e.getValue()).setDamage(damage).build());}
    float hp(){return chest.getFightProperty(FightProperty.FIGHT_PROP_CUR_HP);}
    void stillPresent(){assertSame(chest,scene.getEntityById(chest.getId()));assertFalse(chest.isDead());}
    @Test void aFireHitConsumesOnlyOneHundredOfSixHundredSealHp(){
        chest(BRAMBLE,ScriptGadgetState.ChestBramble);hit(ElementType.Fire,100);
        assertEquals(500f,hp());assertEquals(ScriptGadgetState.ChestBramble,chest.getState());stillPresent();
        assertEquals(2,scene.packets.stream().filter(p->p.getOpcode()==PacketOpcodes.EntityFightPropUpdateNotify).count());
        assertTrue(scene.events.isEmpty());
    }
    @Test void sixEqualHitsNotThreeClearTheSealAndChestIsNotKilled(){
        chest(BRAMBLE,ScriptGadgetState.ChestBramble);
        for(int i=1;i<=5;i++){hit(ElementType.Fire,100);assertEquals(600f-100*i,hp());assertTrue(EnvironmentalSealHelper.isSealedWorldChest(chest));stillPresent();}
        hit(ElementType.Fire,100);assertEquals(ScriptGadgetState.Default,chest.getState());assertFalse(EnvironmentalSealHelper.isSealedWorldChest(chest));
        assertEquals(99999f,hp());assertTrue(chest.isLockHP());stillPresent();
        assertEquals(1,scene.events.size());assertEquals(EventType.EVENT_GADGET_STATE_CHANGE,scene.events.getFirst().type);
        assertEquals(ScriptGadgetState.ChestBramble,scene.events.getFirst().param3);
        hit(ElementType.Fire,100);assertEquals(1,scene.events.size());stillPresent();
    }
    @Test void incompatibleElementDoesNotResetChestHpOrLock(){
        chest(BRAMBLE,ScriptGadgetState.ChestBramble);hit(ElementType.Water,100);
        assertEquals(600f,hp());assertTrue(chest.isLockHP());assertTrue(scene.packets.isEmpty());assertTrue(scene.events.isEmpty());stillPresent();
    }
    @Test void remappedDefenseIdStillBurnsOnce(){
        chest(BRAMBLE,ScriptGadgetState.ChestBramble);
        var unknown=UnknownFieldSet.newBuilder().addField(999,UnknownFieldSet.Field.newBuilder().addVarint(chest.getId()).build()).build();
        // Synthetic unknown field, not claimed as an actual packet field number.
        scene.handleAttack(AttackResult.newBuilder().setDefenseId(0).setElementType(ElementType.Fire.getValue())
                .setDamage(100).setUnknownFields(unknown).build());
        assertEquals(500f,hp());assertTrue(scene.events.isEmpty());stillPresent();
    }
    @Test void ordinaryChestAndDirectDamageKeepPriorSingleHandling(){
        chest(NORMAL,ScriptGadgetState.Default);hit(ElementType.Fire,500);assertEquals(600f,hp());stillPresent();assertTrue(scene.events.isEmpty());
        EnvironmentalSealHelper.clearEntityState(chest.getId());scene.getEntities().remove(chest.getId());
        chest(BRAMBLE,ScriptGadgetState.ChestBramble);chest.damage(100,0,ElementType.Fire);
        assertEquals(500f,hp());stillPresent();
    }
    @Test void nonChestOreStillUsesExistingClampingAndHpPreparation(){
        GameData.getGadgetDataMap().put(NORMAL,JsonUtils.decode("{id:"+NORMAL+",type:'Gadget',jsonName:'fixture_Gather_Default_Ore'}",GadgetData.class));
        chest(NORMAL,ScriptGadgetState.Default);
        assertTrue(OreMiningHelper.isBreakableWorldObject(chest));
        var result=OreMiningHelper.fixAttackResult(scene,AttackResult.newBuilder().setDefenseId(chest.getId())
                .setElementType(ElementType.Fire.getValue()).setDamage(500).build());
        assertEquals(100f/6f+0.01f,result.getDamage(),0.001f);
        assertEquals(100f,hp());assertFalse(chest.isLockHP());stillPresent();
    }
    @Test void frozenAndRockSealsAcceptTheirExistingElementsAndTransitionOnce(){
        chest(NORMAL,ScriptGadgetState.ChestFrozen);hit(ElementType.Fire,100);assertEquals(ScriptGadgetState.ChestFrozen,chest.getState());
        hit(ElementType.Ice,100);assertEquals(ScriptGadgetState.Default,chest.getState());assertEquals(1,scene.events.size());stillPresent();
        chest.setState(ScriptGadgetState.ChestRock);hit(ElementType.Rock,100);assertEquals(ScriptGadgetState.Default,chest.getState());assertEquals(2,scene.events.size());stillPresent();
    }
}
