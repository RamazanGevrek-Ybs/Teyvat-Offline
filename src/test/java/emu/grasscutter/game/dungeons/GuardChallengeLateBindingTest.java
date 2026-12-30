package emu.grasscutter.game.dungeons;

import static emu.grasscutter.game.props.FightProperty.FIGHT_PROP_CUR_HP;
import static emu.grasscutter.game.props.FightProperty.FIGHT_PROP_MAX_HP;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.GadgetData;
import emu.grasscutter.game.dungeons.challenge.WorldChallenge;
import emu.grasscutter.game.dungeons.challenge.trigger.GuardTrigger;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.ChallengeDataNotifyOuterClass.ChallengeDataNotify;
import emu.grasscutter.scripts.ScriptLoader;
import emu.grasscutter.scripts.data.SceneGroup;
import emu.grasscutter.server.packet.send.PacketChallengeDataNotify;
import emu.grasscutter.server.packet.send.PacketDungeonChallengeFinishNotify;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
class GuardChallengeLateBindingTest {
    // Exact upstream factory example (KillAndGuardChallengeFactoryHandler) and prior lifecycle test.
    static final int GROUP=234101003, CFG=3030, CHALLENGE=188;
    static final int GADGET=991932, OTHER_GROUP=991932001;
    private GadgetData old;
    private RecordingScene scene;
    private WorldChallenge challenge;
    @BeforeAll static void initLua() throws Exception { ScriptLoader.init(); }
    @BeforeEach void create() {
        old=GameData.getGadgetDataMap().put(GADGET,JsonUtils.decode("{id:991932,type:'Gadget'}",GadgetData.class));
        var server=TestPlayers.server();
        var player=new TestPlayers.TestPlayer(server,991932);
        scene=new RecordingScene(new World(player));
        challenge=new WorldChallenge(scene,SceneGroup.of(GROUP),CHALLENGE,1,List.of(),0,2,List.of(new GuardTrigger(CFG)));
        scene.setChallenge(challenge);
    }
    @AfterEach void restore() {
        if(old==null) GameData.getGadgetDataMap().remove(GADGET);
        else GameData.getGadgetDataMap().put(GADGET,old);
    }
    private EntityGadget gadget(int group,int cfg,boolean registered) {
        var g=new EntityGadget(scene,GADGET,new Position());
        g.setGroupId(group); g.setConfigId(cfg);
        g.setFightProperty(FIGHT_PROP_MAX_HP,1000f); g.setFightProperty(FIGHT_PROP_CUR_HP,1000f);
        if(registered) scene.getEntities().put(g.getId(),g);
        return g;
    }
    private List<Integer> hpUpdates() throws Exception {
        var updates=new ArrayList<Integer>();
        for(var packet:scene.sent) if(packet instanceof PacketChallengeDataNotify)
            updates.add(ChallengeDataNotify.parseFrom(packet.getData()).getValue());
        return updates;
    }
    @Test void lateSpawnDamageBindsActualGuardAndLethalDamageFailsChallenge() throws Exception {
        challenge.start();
        assertNull(challenge.getGuardEntity());
        var guard=gadget(GROUP,CFG,true);
        guard.damage(500f);
        assertEquals(500f,guard.getFightProperty(FIGHT_PROP_CUR_HP));
        assertAll(
            ()->assertSame(guard,challenge.getGuardEntity()),
            ()->assertTrue(challenge.inProgress()),
            ()->assertEquals(50,challenge.getGuardEntityHpPercent()),
            ()->assertEquals(List.of(100,50),hpUpdates())
        );
        guard.damage(500f);
        assertFalse(challenge.inProgress());
        assertFalse(challenge.isSuccess());
        assertEquals(List.of(100,50,0),hpUpdates());
        assertEquals(1,scene.sent.stream().filter(p->p instanceof PacketDungeonChallengeFinishNotify).count());
    }
    @Test void firstLateHitCanBeLethal() throws Exception {
        challenge.start();
        var guard=gadget(GROUP,CFG,true);
        guard.damage(1000f);
        assertSame(guard,challenge.getGuardEntity());
        assertFalse(challenge.inProgress());
        assertFalse(challenge.isSuccess());
        assertEquals(List.of(100,0),hpUpdates());
    }
    @Test void wrongGroupAndWrongConfigNeverBind() throws Exception {
        challenge.start();
        gadget(OTHER_GROUP,CFG,true).damage(500f);
        gadget(GROUP,CFG+1,true).damage(500f);
        assertNull(challenge.getGuardEntity());
        assertTrue(challenge.inProgress());
        assertEquals(List.of(100),hpUpdates());
    }
    @Test void duplicateConfigHoldsUntilUniqueWithoutChoosingArbitrarily() throws Exception {
        challenge.start();
        var first=gadget(GROUP,CFG,true);
        var second=gadget(GROUP,CFG,true);
        first.damage(500f);
        assertNull(challenge.getGuardEntity());
        scene.getEntities().remove(second.getId());
        first.damage(250f);
        assertSame(first,challenge.getGuardEntity());
        assertEquals(List.of(100,25),hpUpdates());
    }
    @Test void staleUnregisteredCallbackCannotBind() throws Exception {
        challenge.start();
        var stale=gadget(GROUP,CFG,false);
        stale.setFightProperty(FIGHT_PROP_CUR_HP,0f);
        challenge.onGadgetDamage(stale); // explicit synthetic negative, never native authorized damage
        assertNull(challenge.getGuardEntity());
        assertTrue(challenge.inProgress());
        assertEquals(List.of(100),hpUpdates());
    }
    @Test void normallyBoundGuardStillWorksAndCannotBeReplacedByDuplicate() throws Exception {
        var guard=gadget(GROUP,CFG,true);
        challenge.start();
        var duplicate=gadget(GROUP,CFG,true);
        duplicate.damage(500f);
        assertSame(guard,challenge.getGuardEntity());
        assertEquals(List.of(100),hpUpdates());
        guard.damage(1000f);
        assertFalse(challenge.inProgress());
        assertEquals(List.of(100,0),hpUpdates());
    }
    private static final class RecordingScene extends TestWorld.TestScene {
        final List<BasePacket> sent=new ArrayList<>();
        RecordingScene(World world) { super(world,991930,SceneType.SCENE_DUNGEON); }
        @Override public void broadcastPacket(BasePacket packet) { sent.add(packet); }
    }
}
