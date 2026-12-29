package emu.grasscutter.game.dungeons;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.RewardPreviewData;
import emu.grasscutter.data.excels.GadgetData;
import emu.grasscutter.data.excels.dungeon.DungeonData;
import emu.grasscutter.data.excels.dungeon.DungeonPassConfigData;
import emu.grasscutter.game.dungeons.challenge.WorldChallenge;
import emu.grasscutter.game.dungeons.challenge.trigger.KillMonsterCountTrigger;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.EntityMonster;
import emu.grasscutter.game.entity.gadget.GadgetRewardStatue;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.*;
import emu.grasscutter.data.excels.monster.MonsterData;
import emu.grasscutter.net.proto.GadgetInteractReqOuterClass.GadgetInteractReq;
import emu.grasscutter.net.proto.InterOpTypeOuterClass.InterOpType;
import emu.grasscutter.scripts.SceneScriptManager;
import emu.grasscutter.scripts.data.*;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import java.util.concurrent.*;
import java.time.Instant;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real statue handler -> reward service -> persisted Player ledger, no external DB or rewards. */
@ExtendWith(ServerResourceFixture.class)
final class WeeklyBossClaimCalendarIntegrationTest {
    @Test void completedWeeklyBossInteractionPreservesFuturePaidLedgerAfterClockRollback() throws Exception {
        int id=998801, rule=998802, treeId=998803, previewId=998804, bossId=113003;
        var oldMode=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        var server=TestPlayers.server();
        var field=GameServer.class.getDeclaredField("dungeonSystem");field.setAccessible(true);
        var oldSystem=field.get(server);field.set(server,new DungeonSystem(server));
        var player=new TestPlayers.TestPlayer(server,998805);
        var scene=new Scene(new World(player),TestWorld.sceneData(998806,SceneType.SCENE_DUNGEON)){
            private SceneScriptManager scripts;
            @Override public SceneScriptManager getScriptManager(){
                if(scripts==null)scripts=new SceneScriptManager(this){
                    @Override public Future<?> callEvent(ScriptArgs args){return CompletableFuture.completedFuture(null);}
                    @Override public void removeMonstersInGroup(SceneGroup group){}
                };
                return scripts;
            }
        };
        player.setScene(scene);
        var oldRule=GameData.getDungeonPassConfigDataMap().put(rule,JsonUtils.decode(
                "{id:"+rule+",logicType:'LOGIC_AND',conds:[{condType:'DUNGEON_COND_FINISH_CHALLENGE',param:[1,0,0]}]}",DungeonPassConfigData.class));
        var preview=JsonUtils.decode("{id:"+previewId+",previewItems:[{id:"+bossId+",count:'1'}]}",RewardPreviewData.class);
        preview.onLoad();
        var oldPreview=GameData.getRewardPreviewDataMap().put(previewId,preview);
        var oldGadget=GameData.getGadgetDataMap().put(treeId,JsonUtils.decode("{id:"+treeId+",type:'Gadget'}",GadgetData.class));
        try {
            var data=JsonUtils.decode("{id:"+id+",passCond:"+rule+",type:'DUNGEON_BOSS',subType:'DUNGEON_SUB_BOSS',statueCostID:106,statueCostCount:60,passRewardPreviewID:"+previewId+"}",DungeonData.class);
            var dm=new DungeonManager(scene,data);scene.setDungeonManager(dm);
            var group=SceneGroup.of(998807);
            var challenge=new WorldChallenge(scene,group,1,998808,List.of(),300,1,List.of(new KillMonsterCountTrigger()));
            scene.setChallenge(challenge);challenge.start();
            var monster=new EntityMonster(scene,JsonUtils.decode("{id:998809,hpBase:10}",MonsterData.class),new Position(),new Position(),1){
                @Override public void initAbilities(){}
            };
            monster.setGroupId(group.id);challenge.onMonsterDeath(monster);
            assertTrue(dm.isFinishedSuccessfully());
            var future=Instant.now().plusSeconds(14*86400);
            var ledger=player.getWeeklyBossClaimState();
            ledger.recordPaidClaim(future,bossId,ledger.quote(future,bossId,60));
            player.setProperty(PlayerProperty.PROP_PLAYER_RESIN,160);
            var tree=new EntityGadget(scene,treeId,new Position());
            var statue=new GadgetRewardStatue(tree);
            assertFalse(statue.onInteract(player,GadgetInteractReq.newBuilder().setGadgetEntityId(tree.getId())
                    .setOpType(InterOpType.InterOpType_INTER_OP_FINISH).setResinCostTypeValue(1).build()));
            assertEquals(160,player.getProperty(PlayerProperty.PROP_PLAYER_RESIN));
            assertEquals(1,ledger.getTotalClaims(future));
            assertFalse(ledger.quote(future,bossId,60).allowed());
        } finally {
            field.set(server,oldSystem);
            Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldMode;
            if(oldRule==null)GameData.getDungeonPassConfigDataMap().remove(rule);else GameData.getDungeonPassConfigDataMap().put(rule,oldRule);
            if(oldPreview==null)GameData.getRewardPreviewDataMap().remove(previewId);else GameData.getRewardPreviewDataMap().put(previewId,oldPreview);
            if(oldGadget==null)GameData.getGadgetDataMap().remove(treeId);else GameData.getGadgetDataMap().put(treeId,oldGadget);
        }
    }
}
