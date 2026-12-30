package emu.grasscutter.game.hangout;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.CoopRewardOuterClass.CoopReward;
import emu.grasscutter.net.proto.TakeCoopRewardRspOuterClass.TakeCoopRewardRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual HangoutManager request, real Inventory admission/virtual effect, no native DB/client. */
@ExtendWith(ServerResourceFixture.class)
public class HangoutRewardAdmissionTest {
    static final Gson JSON=new Gson();
    static final int CHAPTER=991281, REWARD_CONFIG=991282, REWARD=991283, MAT=991284, WEAPON=991285, MISSING=991286, PRIMO=201;
    CoopRewardData oldCoop;RewardData oldReward;Map<Integer,ItemData> oldItems=new HashMap<>();RecordingPlayer player;HangoutManager manager;
    static class RecordingPlayer extends Player {
        final List<BasePacket> packets=new CopyOnWriteArrayList<>();
        final List<Map<Integer,HangoutRecord>> saves=new CopyOnWriteArrayList<>();
        Inventory alternate;
        @Override public Inventory getInventory(){return alternate==null?super.getInventory():alternate;}
        @Override public void save(){var copy=new HashMap<Integer,HangoutRecord>();getHangouts().forEach((k,v)->copy.put(k,v.copy()));saves.add(copy);}
        @Override public void sendPacket(BasePacket packet){packets.add(packet);}
    }
    static class RecordingInventory extends Inventory {
        int calls;int quantity;boolean partial;boolean throwAfter;boolean refused;
        RecordingInventory(Player p){super(p);}
        @Override public synchronized InventoryAddResult addItems(Collection<GameItem> items,ActionReason reason,InventoryAddPolicy policy,BooleanSupplier authorize,Runnable confirmed){
            calls++;assertEquals(ActionReason.TakeCoopReward,reason);assertEquals(InventoryAddPolicy.ALL_OR_NOTHING,policy);
            quantity=items.stream().mapToInt(GameItem::getCount).sum();
            if(refused)return InventoryAddResult.rejected(items,InventoryAddResult.Status.CAPACITY_FULL);
            assertTrue(authorize.getAsBoolean());confirmed.run();
            if(throwAfter)throw new IllegalStateException("synthetic post-confirm failure");
            if(partial)return InventoryAddResult.rejected(items,InventoryAddResult.Status.EFFECT_FAILED);
            return new InventoryAddResult(items.stream().map(i->new InventoryAddResult.Entry(i.getItemId(),i.getCount(),i.getCount(),InventoryAddResult.Status.ADDED)).toList());
        }
    }
    @BeforeEach void setup(){
        oldCoop=GameData.getCoopRewardDataMap().get(REWARD_CONFIG);oldReward=GameData.getRewardDataMap().get(REWARD);
        for(int id:new int[]{MAT,WEAPON,PRIMO,MISSING})oldItems.put(id,GameData.getItemDataMap().remove(id));
        item(MAT,"ITEM_MATERIAL",10);item(WEAPON,"ITEM_WEAPON",1);item(PRIMO,"ITEM_VIRTUAL",999999);
        coop("[]");reward("{\"id\":"+PRIMO+",\"count\":3}");
        player=new RecordingPlayer();manager=new HangoutManager(player);
    }
    @AfterEach void restore(){
        player.getQuestManager().flushPendingEvents();
        put(GameData.getCoopRewardDataMap(),REWARD_CONFIG,oldCoop);put(GameData.getRewardDataMap(),REWARD,oldReward);
        oldItems.forEach((id,v)->put(GameData.getItemDataMap(),id,v));
    }
    static <V>void put(Map<Integer,V> m,int id,V v){if(v==null)m.remove(id);else m.put(id,v);}
    void item(int id,String type,int stack){GameData.getItemDataMap().put(id,JSON.fromJson("{\"id\":"+id+",\"itemType\":\""+type+"\",\"materialType\":\"MATERIAL_NONE\",\"stackLimit\":"+stack+"}",ItemData.class));}
    void coop(String cond){GameData.getCoopRewardDataMap().put(REWARD_CONFIG,JSON.fromJson("{\"id\":"+REWARD_CONFIG+",\"chapterId\":"+CHAPTER+",\"rewardId\":"+REWARD+",\"rewardCond\":"+cond+"}",CoopRewardData.class));}
    void reward(String items){GameData.getRewardDataMap().put(REWARD,JSON.fromJson("{\"rewardId\":"+REWARD+",\"rewardItemList\":["+items+"]}",RewardData.class));}
    int lastRetcode()throws Exception{
        var p=player.packets.stream().filter(x->x.getOpcode()==PacketOpcodes.TakeCoopRewardRsp).reduce((a,b)->b).orElseThrow();
        return TakeCoopRewardRsp.parseFrom(p.getData()).getRetcode();
    }
    void take(){manager.takeReward(REWARD_CONFIG);player.getQuestManager().flushPendingEvents();}
    boolean taken(){return manager.rewardProtos(CHAPTER).stream().filter(x->x.getId()==REWARD_CONFIG).findFirst().orElseThrow().getState()==CoopReward.State.State_TAKEN;}
    boolean anySavedClaim(){return player.saves.stream().anyMatch(m->m.containsKey(CHAPTER)&&m.get(CHAPTER).takenRewards.contains(REWARD_CONFIG));}
    long responseCount(){return player.packets.stream().filter(x->x.getOpcode()==PacketOpcodes.TakeCoopRewardRsp).count();}
    @Test void actualStackOverflowDoesNotConsumeClaim()throws Exception{
        reward("{\"id\":"+MAT+",\"count\":11}");take();
        assertFalse(taken());assertFalse(anySavedClaim());assertEquals(Retcode.RET_FAIL_VALUE,lastRetcode());assertEquals(0,player.getInventory().getItemCountById(MAT));
    }
    @Test void actualVirtualOverflowThenReloadedCopyCanClaimOnce()throws Exception{
        assertTrue(player.setPrimogems(Integer.MAX_VALUE-1));take();assertFalse(taken());assertEquals(Retcode.RET_FAIL_VALUE,lastRetcode());assertEquals(Integer.MAX_VALUE-1,player.getPrimogems());
        var saved=new HashMap<Integer,HangoutRecord>();player.getHangouts().forEach((k,v)->saved.put(k,v.copy()));
        player=new RecordingPlayer();player.setHangouts(saved);manager=new HangoutManager(player);
        assertTrue(player.setPrimogems(7));take();assertTrue(taken());assertEquals(0,lastRetcode());assertEquals(10,player.getPrimogems());
        take();assertEquals(Retcode.RET_FAIL_VALUE,lastRetcode());assertEquals(10,player.getPrimogems());
    }
    @Test void missingItemMetadataLeavesClaimAndRespondsFailure()throws Exception{
        reward("{\"id\":"+MISSING+",\"count\":1}");take();assertFalse(taken());assertFalse(anySavedClaim());assertEquals(1,responseCount());assertEquals(Retcode.RET_FAIL_VALUE,lastRetcode());
    }
    @Test void emptyMalformedGiftDoesNotConsumeClaim()throws Exception{
        reward("");take();assertFalse(taken());assertEquals(Retcode.RET_FAIL_VALUE,lastRetcode());
    }
    @Test void actualSuccessfulVirtualGrantOnlyOnce()throws Exception{
        assertTrue(player.setPrimogems(7));take();assertTrue(taken());assertTrue(anySavedClaim());assertEquals(0,lastRetcode());assertEquals(10,player.getPrimogems());
        take();assertEquals(Retcode.RET_FAIL_VALUE,lastRetcode());assertEquals(10,player.getPrimogems());
    }
    @Test void lockedRewardRemainsLocked()throws Exception{
        coop("[{\"condType\":\"COOP_COND_PLAYER_LEVEL\",\"args\":[99]}]");take();assertFalse(taken());assertEquals(Retcode.RET_FAIL_VALUE,lastRetcode());assertEquals(0,player.getPrimogems());
    }
    @Test void missingRewardDefinitionLeavesClaim()throws Exception{
        GameData.getRewardDataMap().remove(REWARD);take();assertFalse(taken());assertEquals(Retcode.RET_FAIL_VALUE,lastRetcode());
    }
    @Test void equipmentQuantityPreservedInGrantBoundary()throws Exception{
        var inv=new RecordingInventory(player);player.alternate=inv;reward("{\"id\":"+WEAPON+",\"count\":2}");take();
        assertTrue(taken());assertEquals(2,inv.quantity);assertEquals(1,inv.calls);assertEquals(0,lastRetcode());
    }
    @Test void postConfirmFailureNotAutomaticallyRepaidAndNotReportedSuccess()throws Exception{
        var inv=new RecordingInventory(player);player.alternate=inv;inv.partial=true;take();
        assertTrue(taken());assertEquals(Retcode.RET_FAIL_VALUE,lastRetcode());inv.partial=false;take();assertEquals(1,inv.calls);
    }
    @Test void postConfirmExceptionPreservesReceiptAndRespondsFailure()throws Exception{
        var inv=new RecordingInventory(player);player.alternate=inv;inv.throwAfter=true;take();
        assertTrue(taken());assertEquals(1,responseCount());assertEquals(Retcode.RET_FAIL_VALUE,lastRetcode());
    }
}
