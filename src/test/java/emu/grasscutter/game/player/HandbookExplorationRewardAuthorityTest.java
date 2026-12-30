package emu.grasscutter.game.player;

import static org.junit.jupiter.api.Assertions.*;
import com.google.protobuf.CodedOutputStream;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.TakeInvestigationRewardRspOuterClass.TakeInvestigationRewardRsp;
import emu.grasscutter.net.proto.TakeInvestigationTargetRewardRspOuterClass.TakeInvestigationTargetRewardRsp;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.*;
import emu.grasscutter.utils.JsonUtils;
import java.io.ByteArrayOutputStream;
import java.util.*;
import java.lang.reflect.Field;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class HandbookExplorationRewardAuthorityTest {
    static final int CHAPTER=998821,TARGET=998822,ITEM=998823,REWARD=998824,OPEN=998825;
    TestPlayer player;GameSession session;GameItem material;
    Map<Integer,Object> chapters,targetsById;Map<Integer,List<Object>> targets;
    Map<Integer,Object> savedChapters,savedTargetsById;Map<Integer,List<Object>> savedTargets;
    boolean oldLoaded;ItemData oldItem;RewardData oldReward;
    static Field field(String name)throws Exception{var f=InvestigationHandbookHelper.class.getDeclaredField(name);f.setAccessible(true);return f;}
    @BeforeEach @SuppressWarnings("unchecked") void setup()throws Exception{
        chapters=(Map<Integer,Object>)field("CHAPTERS_BY_ID").get(null);
        targetsById=(Map<Integer,Object>)field("TARGETS_BY_ID").get(null);
        targets=(Map<Integer,List<Object>>)field("TARGETS_BY_CHAPTER").get(null);
        savedChapters=new HashMap<>(chapters);savedTargetsById=new HashMap<>(targetsById);savedTargets=new HashMap<>(targets);
        chapters.clear();targets.clear();targetsById.clear();
        oldLoaded=field("loaded").getBoolean(null);field("loaded").setBoolean(null,true);
        setChapter(10,0);
        var type=Class.forName(InvestigationHandbookHelper.class.getName()+"$TargetDef");
        var target=new com.google.gson.Gson().fromJson("{id:"+TARGET+",investigationId:"+CHAPTER+",progress:1,rewardId:"+REWARD+",triggerType:'TRIGGER_UNLOCK_TRANS_POINT'}",type);
        targetsById.put(TARGET,target);targets.put(CHAPTER,List.of(target));
        oldItem=GameData.getItemDataMap().put(ITEM,JsonUtils.decode("{id:"+ITEM+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:1000}",ItemData.class));
        oldReward=GameData.getRewardDataMap().put(REWARD,JsonUtils.decode("{rewardId:"+REWARD+",rewardItemList:[{id:"+ITEM+",count:2}]}",RewardData.class));
        player=new TestPlayer();player.setProperty(PlayerProperty.PROP_PLAYER_LEVEL,5);
        // Existing unlocked waypoint is authoritative saved exploration state; do not set the handbook counter.
        player.getUnlockedScenePoints(3).add(998826);
        material=new GameItem(GameData.getItemDataMap().get(ITEM),10){@Override public void save(){}};
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(material);
        session=new GameSession(null){@Override public Player getPlayer(){return player;}@Override public void send(BasePacket p){player.sent.add(p);}};
    }
    void setChapter(int rank,int state)throws Exception{
        var type=Class.forName(InvestigationHandbookHelper.class.getName()+"$ChapterDef");
        chapters.put(CHAPTER,new com.google.gson.Gson().fromJson("{id:"+CHAPTER+",rewardId:"+REWARD+",unlockLevel:"+rank+",openStateId:"+state+"}",type));
    }
    @AfterEach void restore()throws Exception{
        chapters.clear();chapters.putAll(savedChapters);targets.clear();targets.putAll(savedTargets);targetsById.clear();targetsById.putAll(savedTargetsById);field("loaded").setBoolean(null,oldLoaded);
        if(oldItem==null)GameData.getItemDataMap().remove(ITEM);else GameData.getItemDataMap().put(ITEM,oldItem);
        if(oldReward==null)GameData.getRewardDataMap().remove(REWARD);else GameData.getRewardDataMap().put(REWARD,oldReward);
    }
    int claim(boolean target)throws Exception{
        player.sent.clear();var bytes=new ByteArrayOutputStream();var out=CodedOutputStream.newInstance(bytes);out.writeUInt32(target?2:13,target?TARGET:CHAPTER);out.flush();
        if(target)new HandlerTakeInvestigationTargetRewardReq().handle(session,null,bytes.toByteArray());
        else new HandlerTakeInvestigationRewardReq().handle(session,null,bytes.toByteArray());
        var packet=player.sent.stream().filter(p->p.getOpcode()==(target?PacketOpcodes.TakeInvestigationTargetRewardRsp:PacketOpcodes.TakeInvestigationRewardRsp)).findFirst().orElseThrow();
        return target?TakeInvestigationTargetRewardRsp.parseFrom(packet.getData()).getRetcode():TakeInvestigationRewardRsp.parseFrom(packet.getData()).getRetcode();
    }
    @Test void waypointProgressBeforeRankGateCannotClaimTarget()throws Exception{
        assertNotEquals(0,claim(true));assertEquals(10,material.getCount());
        assertEquals(1,player.getPlayerProgress().getInvestigationTargetProgress(TARGET));assertEquals(0,player.getPlayerProgress().getInvestigationTargetState(TARGET));
        player.setProperty(PlayerProperty.PROP_PLAYER_LEVEL,10);
        assertEquals(0,claim(true));assertEquals(16,material.getCount());assertEquals(0,claim(true));assertEquals(16,material.getCount());
    }
    @Test void lockedChapterWithPreviouslyReconciledWaypointCannotPay()throws Exception{
        InvestigationHandbookHelper.reconcileFromPlayerState(player);
        assertNotEquals(0,claim(false));assertEquals(10,material.getCount());assertEquals(0,player.getPlayerProgress().getInvestigationChapterState(CHAPTER));
        player.setProperty(PlayerProperty.PROP_PLAYER_LEVEL,10);assertEquals(0,claim(false));assertEquals(16,material.getCount());
    }
    @Test void openStateGateAppliesToBothNativeClaims()throws Exception{
        setChapter(1,OPEN);InvestigationHandbookHelper.reconcileFromPlayerState(player);
        assertNotEquals(0,claim(true));assertNotEquals(0,claim(false));assertEquals(10,material.getCount());
        player.getOpenStates().put(OPEN,1);assertEquals(0,claim(true));assertEquals(0,claim(false));assertEquals(22,material.getCount());
    }
    @Test void directChapterClaimReconcilesSavedWaypointWithoutPriorUiRefresh()throws Exception{
        player.setProperty(PlayerProperty.PROP_PLAYER_LEVEL,10);assertEquals(0,player.getPlayerProgress().getInvestigationTargetProgress(TARGET));
        assertEquals(0,claim(false));assertEquals(16,material.getCount());assertEquals(1,player.getPlayerProgress().getInvestigationTargetProgress(TARGET));
    }
    @Test void unlockedIncompleteChapterStillCannotClaim()throws Exception{
        player.setProperty(PlayerProperty.PROP_PLAYER_LEVEL,10);player.getUnlockedScenePoints(3).clear();
        assertNotEquals(0,claim(true));assertNotEquals(0,claim(false));assertEquals(10,material.getCount());
    }
    static final class TestPlayer extends Player{
        final List<BasePacket> sent=new ArrayList<>();
        @Override public void sendPacket(BasePacket p){sent.add(p);}
        @Override public void save(){}
    }
}
