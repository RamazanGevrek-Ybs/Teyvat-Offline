package emu.grasscutter.game.city;

import static org.junit.jupiter.api.Assertions.*;
import com.google.protobuf.CodedOutputStream;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.ParentQuestState;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.CancelCityReputationRequestReqOuterClass.CancelCityReputationRequestReq;
import emu.grasscutter.net.proto.CancelCityReputationRequestRspOuterClass.CancelCityReputationRequestRsp;
import emu.grasscutter.net.proto.GetCityReputationInfoRspOuterClass.GetCityReputationInfoRsp;
import emu.grasscutter.server.packet.recv.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.utils.JsonUtils;
import java.io.ByteArrayOutputStream;
import java.time.ZonedDateTime;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class WeeklyReputationRewardAuthorityTest {
    static final int CITY=998811, ITEM=998812, REWARD=998813, REQUEST=998814, STEP=998815,PARENT=998816,GROUP=998817;
    final List<Runnable> restore=new ArrayList<>();
    TestPlayer player;GameSession session;CityReputationData city;GameItem material;GameMainQuest quest;
    <T> void row(Map<Integer,T> map,int id,T value){var old=map.put(id,value);restore.add(()->{if(old==null)map.remove(id);else map.put(id,old);});}
    RewardData reward(){return JsonUtils.decode("{rewardId:"+REWARD+",rewardItemList:[{id:"+ITEM+",count:3}]}",RewardData.class);}
    @BeforeEach void setup()throws Exception{
        row(GameData.getReputationCityDataMap(),CITY,JsonUtils.decode("{cityId:"+CITY+"}",ReputationCityData.class));
        row(GameData.getReputationLevelDataMap(),(CITY<<8)+2,JsonUtils.decode("{cityId:"+CITY+",level:2,requestGroupId:"+GROUP+",requestNum:3,requestAcceptNum:3}",ReputationLevelData.class));
        row(GameData.getReputationRequestDataMap(),REQUEST,JsonUtils.decode("{requestId:"+REQUEST+",groupId:"+GROUP+",questId:"+STEP+",rewardId:"+REWARD+"}",ReputationRequestData.class));
        row(GameData.getQuestDataMap(),STEP,JsonUtils.decode("{subId:"+STEP+",mainId:"+PARENT+"}",QuestData.class));
        row(GameData.getItemDataMap(),ITEM,JsonUtils.decode("{id:"+ITEM+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:20}",ItemData.class));
        row(GameData.getRewardDataMap(),REWARD,reward());
        player=new TestPlayer();city=new CityReputationData();city.setLevel(2);
        city.setRequestWeek(CityReputationManager.nextWeek(ZonedDateTime.now()).minusWeeks(1).toEpochSecond());
        city.setRequests(new ArrayList<>(List.of(REQUEST)));city.getAcceptedRequests().add(REQUEST);
        player.setCityReputation(new HashMap<>(Map.of(CITY,city)));
        quest=new GameMainQuest(){@Override public void delete(){}};
        var child=GameMainQuest.class.getDeclaredField("childQuests");child.setAccessible(true);child.set(quest,new HashMap<>());
        var parent=GameMainQuest.class.getDeclaredField("parentQuestId");parent.setAccessible(true);parent.setInt(quest,PARENT);
        setFinished(true);
        player.getQuestManager().getMainQuests().put(PARENT,quest);
        material=new GameItem(GameData.getItemDataMap().get(ITEM),10){@Override public void save(){}};
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(material);
        session=new GameSession(null){@Override public Player getPlayer(){return player;}@Override public void send(BasePacket p){player.sent.add(p);}};
    }
    void setFinished(boolean value)throws Exception{
        var f=GameMainQuest.class.getDeclaredField("isFinished");f.setAccessible(true);f.setBoolean(quest,value);
        var state=GameMainQuest.class.getDeclaredField("state");state.setAccessible(true);state.set(quest,value?ParentQuestState.PARENT_QUEST_STATE_FINISHED:ParentQuestState.PARENT_QUEST_STATE_NONE);
    }
    @AfterEach void restoreRows(){Collections.reverse(restore);restore.forEach(Runnable::run);}
    void finishCallback(){new CityReputationManager(player).onQuestFinished(PARENT);}
    GetCityReputationInfoRsp info()throws Exception{
        player.sent.clear();var bytes=new ByteArrayOutputStream();var out=CodedOutputStream.newInstance(bytes);out.writeUInt32(10,CITY);out.flush();
        new HandlerGetCityReputationInfoReq().handle(session,null,bytes.toByteArray());
        var p=player.sent.stream().filter(q->q.getOpcode()==PacketOpcodes.GetCityReputationInfoRsp).findFirst().orElseThrow();
        return GetCityReputationInfoRsp.parseFrom(p.getData());
    }
    void assertPending(){assertEquals(Set.of(REQUEST),city.getAcceptedRequests());assertTrue(city.getFinishedRequests().isEmpty());}
    void assertPaid(){assertTrue(city.getAcceptedRequests().isEmpty());assertEquals(Set.of(REQUEST),city.getFinishedRequests());}
    @Test void missingRewardRemainsPendingAndOfficerInfoRetries()throws Exception{
        GameData.getRewardDataMap().remove(REWARD);
        finishCallback();assertPending();assertEquals(10,material.getCount());
        assertFalse(info().getCityReputationInfo().getRequestInfo().getRequestInfoList(0).getIsTakenReward());
        GameData.getRewardDataMap().put(REWARD,reward());
        assertTrue(info().getCityReputationInfo().getRequestInfo().getRequestInfoList(0).getIsTakenReward());
        assertPaid();assertEquals(13,material.getCount());finishCallback();info();assertEquals(13,material.getCount());
    }
    @Test void fullInventoryRemainsPendingAndLoginRetries()throws Exception{
        material.setCount(20);finishCallback();assertPending();assertEquals(20,material.getCount());
        assertTrue(player.getInventory().payItem(ITEM,5));
        new CityReputationManager(player).sendLevels();assertPaid();assertEquals(18,material.getCount());
        new CityReputationManager(player).sendLevels();assertEquals(18,material.getCount());
    }
    @Test void incompleteQuestCannotTriggerOrRetryPayout()throws Exception{
        setFinished(false);finishCallback();info();new CityReputationManager(player).sendLevels();
        assertPending();assertEquals(10,material.getCount());
    }
    @Test void completedPendingRequestCannotBeCancelled()throws Exception{
        GameData.getRewardDataMap().remove(REWARD);
        player.sent.clear();
        new HandlerCancelCityReputationRequestReq().handle(session,null,CancelCityReputationRequestReq.newBuilder().setCityId(CITY).setRequestId(REQUEST).build().toByteArray());
        var rsp=player.sent.stream().filter(p->p.getOpcode()==PacketOpcodes.CancelCityReputationRequestRsp).findFirst().orElseThrow();
        assertNotEquals(0,CancelCityReputationRequestRsp.parseFrom(rsp.getData()).getRetcode());
        assertPending();assertSame(quest,player.getQuestManager().getMainQuestById(PARENT));assertEquals(10,material.getCount());
    }
    @Test void pendingReceiptSurvivesStateRoundTripAndNewWeek()throws Exception{
        GameData.getRewardDataMap().remove(REWARD);
        finishCallback();assertPending();
        city.setRequestWeek(city.getRequestWeek()-7*24*3600);
        city=new com.google.gson.Gson().fromJson(new com.google.gson.Gson().toJson(city),CityReputationData.class);
        player.getCityReputation().put(CITY,city);
        info();assertPending();assertTrue(city.getRequests().contains(REQUEST));
        GameData.getRewardDataMap().put(REWARD,reward());
        info();assertPaid();assertEquals(13,material.getCount());
        info();assertEquals(13,material.getCount());
    }
    @Test void incompleteRequestCanStillBeCancelled()throws Exception{
        setFinished(false);
        new HandlerCancelCityReputationRequestReq().handle(session,null,CancelCityReputationRequestReq.newBuilder().setCityId(CITY).setRequestId(REQUEST).build().toByteArray());
        assertTrue(city.getAcceptedRequests().isEmpty());assertTrue(city.getFinishedRequests().isEmpty());
        assertNull(player.getQuestManager().getMainQuestById(PARENT));assertEquals(10,material.getCount());
    }
    @Test void ordinaryCallbackGrantsOnce()throws Exception{
        finishCallback();assertPaid();assertEquals(13,material.getCount());finishCallback();info();assertEquals(13,material.getCount());
    }
    static final class TestPlayer extends Player{
        final List<BasePacket> sent=Collections.synchronizedList(new ArrayList<>());
        final QuestManager manager=new QuestManager(this);
        @Override public QuestManager getQuestManager(){return manager;}
        @Override public void sendPacket(BasePacket p){sent.add(p);}
        @Override public void save(){}
    }
}
