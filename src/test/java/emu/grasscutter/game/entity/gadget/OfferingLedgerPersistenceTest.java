package emu.grasscutter.game.entity.gadget;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.data.excels.RewardData;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.TakeOfferingLevelRewardRspOuterClass.TakeOfferingLevelRewardRsp;
import emu.grasscutter.net.proto.PlayerOfferingRspOuterClass.PlayerOfferingRsp;
import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real offering handlers and file ledger, synthetic config and recording inventory only. */
@ExtendWith(ServerResourceFixture.class)
final class OfferingLedgerPersistenceTest {
    static final int UID=991917, SIGIL=304, PRIZE=991918, REWARD=991919;
    static final Path STATE=Path.of("data/offering_levels.json");
    Map<Object,Object> previousRows;
    boolean previousLoaded, previousBlocked;
    byte[] previousFile;
    Map<Integer,ItemData> previousItems=new HashMap<>();
    RewardData previousReward;
    RecordingPlayer player;
    @SuppressWarnings("unchecked") static Map<Object,Object> cache(String n) throws Exception {
        Field f=OfferingHelper.class.getDeclaredField(n);f.setAccessible(true);return (Map<Object,Object>)f.get(null);
    }
    static Field field(String n) throws Exception {
        Field f=OfferingHelper.class.getDeclaredField(n);f.setAccessible(true);return f;
    }
    static Field blockedField(){
        try{return field("progressBlocked");}catch(Exception absent){return null;}
    }
    void clearCaches() throws Exception{cache("LEVELS").remove(UID);cache("TAKEN").remove(UID);}
    @BeforeEach void setup() throws Exception {
        previousFile=Files.exists(STATE)?Files.readAllBytes(STATE):null;
        Files.createDirectories(STATE.getParent());Files.deleteIfExists(STATE);
        previousRows=new HashMap<>(cache("LEVEL_ROWS"));previousLoaded=field("levelsLoaded").getBoolean(null);
        var blocked=blockedField();if(blocked!=null){previousBlocked=blocked.getBoolean(null);blocked.setBoolean(null,false);}
        clearCaches();
        for(int id:List.of(SIGIL,PRIZE)){
            previousItems.put(id,GameData.getItemDataMap().put(id,new Gson().fromJson(
                "{id:"+id+",itemType:'ITEM_MATERIAL',stackLimit:999999}",ItemData.class)));
        }
        previousReward=GameData.getRewardDataMap().put(REWARD,new Gson().fromJson(
            "{rewardId:"+REWARD+",rewardItemList:[{id:"+PRIZE+",count:3}]}",RewardData.class));
        var parser=OfferingHelper.class.getDeclaredMethod("parseLevelConfigs",JsonArray.class);parser.setAccessible(true);
        var rows=(Map<?,?>)parser.invoke(null,JsonParser.parseString(
            "[{offeringId:2,level:1,rewardId:"+REWARD+",consumeItemConfigVec:[{id:304,count:25}]},"
            +"{offeringId:2,level:2,rewardId:"+REWARD+",consumeItemConfigVec:[{id:304,count:25}]}]").getAsJsonArray());
        cache("LEVEL_ROWS").clear();cache("LEVEL_ROWS").putAll(rows);field("levelsLoaded").setBoolean(null,true);
        player=new RecordingPlayer();player.setUid(UID);player.getOpenStates().put(OfferingHelper.OPEN_STATE_ORAIONOKAMI,1);
        player.inventory.stock(SIGIL,60);
    }
    @AfterEach void restore() throws Exception {
        clearCaches();cache("LEVEL_ROWS").clear();cache("LEVEL_ROWS").putAll(previousRows);
        field("levelsLoaded").setBoolean(null,previousLoaded);
        var blocked=blockedField();if(blocked!=null)blocked.setBoolean(null,previousBlocked);
        previousItems.forEach((id,v)->{if(v==null)GameData.getItemDataMap().remove((int)id);else GameData.getItemDataMap().put((int)id,v);});
        if(previousReward==null)GameData.getRewardDataMap().remove(REWARD);else GameData.getRewardDataMap().put(REWARD,previousReward);
        if(previousFile==null)Files.deleteIfExists(STATE);else Files.write(STATE,previousFile);
    }
    TakeOfferingLevelRewardRsp claim() throws Exception {
        return claim(1);
    }
    TakeOfferingLevelRewardRsp claim(int level) throws Exception {
        assertTrue(OfferingHelper.tryTakeLevelReward(player,2,level,null));
        return TakeOfferingLevelRewardRsp.parseFrom(player.sent.stream()
            .filter(p->p.getOpcode()==PacketOpcodes.TakeOfferingLevelRewardRsp).reduce((a,b)->b).orElseThrow().getData());
    }
    PlayerOfferingRsp upgrade() throws Exception {
        assertTrue(OfferingHelper.tryLevelUp(player,2,null));
        return PlayerOfferingRsp.parseFrom(player.sent.stream()
            .filter(p->p.getOpcode()==PacketOpcodes.PlayerOfferingRsp).reduce((a,b)->b).orElseThrow().getData());
    }
    @Test void corruptRewardHistoryCannotGrantAnAlreadyPossibleReward() throws Exception {
        player.getQuestGlobalVariables().put(910002,1);
        var bad="{\""+UID+"\":{\"2\":1,\"taken\":";
        Files.writeString(STATE,bad);
        assertNotEquals(0,claim().getRetcode());
        assertTrue(player.inventory.grants.isEmpty());
        assertEquals(bad,Files.readString(STATE));
    }
    @Test void malformedClaimRowBlocksUpgradeBeforeCost() throws Exception {
        var bad="{\""+UID+"\":{\"taken\":{\"2\":\"not an array\"}}}";
        Files.writeString(STATE,bad);
        assertNotEquals(0,upgrade().getRetcode());
        assertEquals(60,player.inventory.getItemCountById(SIGIL));
        assertEquals(0,player.inventory.payments);
        assertEquals(bad,Files.readString(STATE));
    }
    @Test void validTakenHistoryStillRejectsAndLeavesBytes() throws Exception {
        player.getQuestGlobalVariables().put(910002,1);
        var valid="{\""+UID+"\":{\"2\":1,\"taken\":{\"2\":[1]}}}";
        Files.writeString(STATE,valid);
        assertNotEquals(0,claim().getRetcode());
        assertTrue(player.inventory.grants.isEmpty());
        assertEquals(valid,Files.readString(STATE));
    }
    @Test void validFreshClaimPersistsAcrossCacheReloadAndPreservesOtherPlayer() throws Exception {
        player.getQuestGlobalVariables().put(910002,1);
        Files.writeString(STATE,"{\"12345\":{\"2\":4,\"taken\":{\"2\":[1,2]}}}");
        assertEquals(0,claim().getRetcode());
        assertEquals(1,player.inventory.grants.size());
        clearCaches();
        assertNotEquals(0,claim().getRetcode());
        assertEquals(1,player.inventory.grants.size());
        assertEquals(4,JsonParser.parseString(Files.readString(STATE)).getAsJsonObject().getAsJsonObject("12345").get("2").getAsInt());
        try(var paths=Files.list(STATE.getParent())){assertFalse(paths.anyMatch(p->p.getFileName().toString().startsWith(".offering-levels-")));}
    }
    @Test void validNewUpgradeKeepsCostsAndCreatesCompleteHistory() throws Exception {
        assertEquals(0,upgrade().getRetcode());
        assertEquals(10,player.inventory.getItemCountById(SIGIL));
        assertEquals(1,player.inventory.payments);
        assertEquals(2,OfferingHelper.getLevel(player,2));
        assertEquals(2,JsonParser.parseString(Files.readString(STATE)).getAsJsonObject()
                .getAsJsonObject(Integer.toString(UID)).get("2").getAsInt());
    }
    @Test void newlyCorruptFileCannotBeHiddenByCachedTakenState() throws Exception {
        player.getQuestGlobalVariables().put(910002,2);
        assertEquals(0,claim(1).getRetcode());
        assertEquals(1,player.inventory.grants.size());
        String bad="{\""+UID+"\":";
        Files.writeString(STATE,bad);
        assertNotEquals(0,claim(2).getRetcode());
        assertEquals(1,player.inventory.grants.size());
        assertEquals(bad,Files.readString(STATE));
    }
    @Test void postGrantWriteFailureBlocksFurtherOperationsWithoutDoubleGrant() throws Exception {
        player.getQuestGlobalVariables().put(910002,2);
        Files.writeString(STATE,"{}");
        player.inventory.beforeGrant=()->{
            try{Files.delete(STATE);Files.createDirectory(STATE);}
            catch(java.io.IOException e){throw new AssertionError(e);}
        };
        assertEquals(0,claim(1).getRetcode()); // already paid reward, cannot pretend it did not happen
        player.inventory.beforeGrant=null;
        assertEquals(1,player.inventory.grants.size());
        assertNotEquals(0,claim(2).getRetcode());
        assertEquals(1,player.inventory.grants.size());
        assertTrue(Files.isDirectory(STATE));
    }
    static final class RecordingPlayer extends Player {
        final RecordingInventory inventory=new RecordingInventory(this);
        final List<BasePacket> sent=new ArrayList<>();
        @Override public Inventory getInventory(){return inventory;}
        @Override public void sendPacket(BasePacket p){sent.add(p);}
        @Override public void save(){}
    }
    static final class RecordingInventory extends Inventory {
        final List<GameItem> grants=new ArrayList<>();
        int payments;
        Runnable beforeGrant;
        RecordingInventory(Player p){super(p);}
        void stock(int id,int count){getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(new GameItem(id,count));}
        @Override public synchronized boolean removeItem(GameItem item,int count){
            if(item==null||count<=0||item.getCount()<count)return false;
            item.setCount(item.getCount()-count);return true;
        }
        @Override public synchronized boolean payItems(Iterable<emu.grasscutter.data.common.ItemParamData> items,int n,ActionReason reason){
            payments++;return super.payItems(items,n,reason);
        }
        @Override public synchronized InventoryAddResult addItems(Collection<GameItem> items,ActionReason reason,InventoryAddPolicy policy){
            if(beforeGrant!=null)beforeGrant.run();
            grants.addAll(items);return new InventoryAddResult(items.stream().map(i->new InventoryAddResult.Entry(i.getItemId(),i.getCount(),i.getCount(),InventoryAddResult.Status.ADDED)).toList());
        }
    }
}
