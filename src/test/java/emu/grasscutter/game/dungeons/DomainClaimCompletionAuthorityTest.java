package emu.grasscutter.game.dungeons;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.GadgetData;
import emu.grasscutter.data.excels.dungeon.DungeonData;
import emu.grasscutter.data.excels.dungeon.DungeonPassConfigData;
import emu.grasscutter.data.excels.monster.MonsterData;
import emu.grasscutter.game.dungeons.challenge.WorldChallenge;
import emu.grasscutter.game.dungeons.challenge.trigger.KillMonsterCountTrigger;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.EntityMonster;
import emu.grasscutter.game.entity.gadget.GadgetRewardStatue;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.GadgetInteractReqOuterClass.GadgetInteractReq;
import emu.grasscutter.net.proto.GadgetInteractRspOuterClass.GadgetInteractRsp;
import emu.grasscutter.net.proto.InterOpTypeOuterClass.InterOpType;
import emu.grasscutter.net.proto.InteractTypeOuterClass.InteractType;
import emu.grasscutter.scripts.SceneScriptManager;
import emu.grasscutter.scripts.data.*;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual DungeonManager pass-condition handler and reward interaction paths. All metadata synthetic. */
@ExtendWith(ServerResourceFixture.class)
final class DomainClaimCompletionAuthorityTest {
    static final int DUNGEON=998101, RULE=998102, STATUE=998103;
    final GameServer server=TestPlayers.server();
    final TestPlayers.TestPlayer player=new TestPlayers.TestPlayer(server,998107);
    RecordingScene scene;
    DungeonManager dm;
    EntityGadget tree, worktop;
    GadgetRewardStatue statue;
    DungeonPassConfigData oldRule;
    GadgetData oldTree,oldWorktop;
    boolean oldScriptMode;

    @BeforeEach void setup() throws Exception {
        oldScriptMode=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        var field=GameServer.class.getDeclaredField("dungeonSystem");field.setAccessible(true);field.set(server,new DungeonSystem(server));
        scene=new RecordingScene(new World(player));
        player.setScene(scene);
        oldRule=GameData.getDungeonPassConfigDataMap().put(RULE,JsonUtils.decode(
                "{id:"+RULE+",logicType:'LOGIC_AND',conds:[{condType:'DUNGEON_COND_FINISH_CHALLENGE',param:[1,0,0]}]}",DungeonPassConfigData.class));
        dm=new DungeonManager(scene,JsonUtils.decode("{id:"+DUNGEON+",passCond:"+RULE+",type:'DUNGEON_DAILY_FIGHT',subType:'DUNGEON_SUB_TALENT',statueCostID:106,statueCostCount:20}",DungeonData.class));
        scene.setDungeonManager(dm);
        oldTree=GameData.getGadgetDataMap().put(STATUE,JsonUtils.decode("{id:"+STATUE+",type:'Gadget'}",GadgetData.class));
        oldWorktop=GameData.getGadgetDataMap().put(70350023,JsonUtils.decode("{id:70350023,type:'Gadget'}",GadgetData.class));
        tree=new EntityGadget(scene,STATUE,new Position());
        worktop=new EntityGadget(scene,70350023,new Position());worktop.setState(401);
        statue=new GadgetRewardStatue(tree);
        player.setProperty(PlayerProperty.PROP_PLAYER_RESIN,0);
        player.sent.clear();
    }
    @AfterEach void cleanup(){
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScriptMode;
        if(oldRule==null)GameData.getDungeonPassConfigDataMap().remove(RULE);else GameData.getDungeonPassConfigDataMap().put(RULE,oldRule);
        if(oldTree==null)GameData.getGadgetDataMap().remove(STATUE);else GameData.getGadgetDataMap().put(STATUE,oldTree);
        if(oldWorktop==null)GameData.getGadgetDataMap().remove(70350023);else GameData.getGadgetDataMap().put(70350023,oldWorktop);
    }
    static final class RecordingScene extends Scene {
        final List<BasePacket> sent=new ArrayList<>();
        private SceneScriptManager scripts;
        RecordingScene(World world){super(world,TestWorld.sceneData(998104,SceneType.SCENE_DUNGEON));}
        @Override public SceneScriptManager getScriptManager(){
            if(scripts==null)scripts=new SceneScriptManager(this){
                @Override public Future<?> callEvent(ScriptArgs args){return CompletableFuture.completedFuture(null);}
                @Override public void removeMonstersInGroup(SceneGroup group){}
            };
            return scripts;
        }
        @Override public void broadcastPacket(BasePacket packet){if(sent!=null)sent.add(packet);}
    }
    void assertUnfinished(){
        assertFalse(dm.isFinishedSuccessfully(),"interaction cannot fabricate successful challenge condition");
        assertFalse(dm.isEnded());
        assertArrayEquals(new int[]{0},dm.getFinishedConditions());
        assertEquals(0,player.getProperty(PlayerProperty.PROP_PLAYER_RESIN));
    }
    GadgetInteractReq start(EntityGadget target){
        return GadgetInteractReq.newBuilder().setGadgetEntityId(target.getId())
                .setOpType(InterOpType.InterOpType_INTER_OP_START).build();
    }
    void assertNoOpenUi() throws Exception {
        for(var packet:player.sent) if(packet.getOpcode()==PacketOpcodes.GadgetInteractRsp) {
            var response=GadgetInteractRsp.parseFrom(packet.getData());
            assertNotEquals(InteractType.InteractType_INTERACT_OPEN_STATUE,response.getInteractType());
        }
    }
    WorldChallenge challenge(int goal){
        var group=SceneGroup.of(998105);
        var c=new WorldChallenge(scene,group,1,998106,List.of(),300,goal,List.of(new KillMonsterCountTrigger()));
        scene.setChallenge(c);c.start();return c;
    }
    EntityMonster monster(WorldChallenge c){
        var data=JsonUtils.decode("{id:998110,hpBase:10}",MonsterData.class);
        var monster=new EntityMonster(scene,data,new Position(),new Position(),1){
            @Override public void initAbilities(){}
        };monster.setGroupId(c.getGroup().id);return monster;
    }
    @Test void openingTreeBeforeAnyChallengeDoesNotAwardDungeonCompletion() throws Exception {
        assertFalse(statue.onInteract(player,start(tree)));
        assertUnfinished();assertNoOpenUi();
    }
    @Test void finishRequestBeforeChallengeCannotFabricateCompletion() throws Exception {
        var req=GadgetInteractReq.newBuilder().setGadgetEntityId(tree.getId())
                .setOpType(InterOpType.InterOpType_INTER_OP_FINISH).build();
        assertFalse(statue.onInteract(player,req));assertUnfinished();assertNoOpenUi();
    }
    @Test void worktopClaimableVisualAloneCannotCompleteTheDungeon(){
        assertFalse(DomainRewardStatueHelper.tryClaimFromWorktop(player,worktop,start(worktop)));
        assertUnfinished();
    }
    @Test void activeChallengeRemainsActiveAfterEarlyClickThenRealSecondKillUnlocksUi() throws Exception {
        var c=challenge(2);c.onMonsterDeath(monster(c));
        assertTrue(c.inProgress());
        assertFalse(statue.onInteract(player,start(tree)));assertUnfinished();assertNoOpenUi();
        assertTrue(c.inProgress());
        c.onMonsterDeath(monster(c));
        assertTrue(c.isSuccess());assertTrue(dm.isFinishedSuccessfully());
        player.sent.clear();assertFalse(statue.onInteract(player,start(tree)));
        var replies=player.sent.stream().filter(p->p.getOpcode()==PacketOpcodes.GadgetInteractRsp).toList();
        assertFalse(replies.isEmpty());
        var rsp=GadgetInteractRsp.parseFrom(replies.getLast().getData());
        assertEquals(InteractType.InteractType_INTERACT_OPEN_STATUE,rsp.getInteractType());
        assertEquals(InterOpType.InterOpType_INTER_OP_START,rsp.getOpType());
        assertEquals(0,player.getProperty(PlayerProperty.PROP_PLAYER_RESIN));
    }
    @Test void failedChallengeCannotBeConvertedToSuccessByTreeClick() throws Exception {
        var c=challenge(1);c.fail();assertFalse(c.isSuccess());
        assertFalse(statue.onInteract(player,start(tree)));assertUnfinished();assertNoOpenUi();
    }
}
