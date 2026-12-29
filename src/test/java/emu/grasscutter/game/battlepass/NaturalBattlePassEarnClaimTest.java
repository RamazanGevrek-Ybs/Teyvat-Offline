package emu.grasscutter.game.battlepass;
import static org.junit.jupiter.api.Assertions.*;
import static emu.grasscutter.game.props.BattlePassMissionStatus.*;
import static emu.grasscutter.game.props.WatcherTriggerType.*;
import static emu.grasscutter.net.proto.BattlePassUnlockStatusOuterClass.BattlePassUnlockStatus.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.BattlePassRewardTagOuterClass.BattlePassRewardTag;
import emu.grasscutter.net.proto.BattlePassRewardTakeOptionOuterClass.BattlePassRewardTakeOption;
import emu.grasscutter.utils.JsonUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
@ExtendWith(ServerResourceFixture.class)
class NaturalBattlePassEarnClaimTest {
    static final int DAILY=990501, WEEKLY=990502, FREE=990503, PAID=990504,CHEST=990505,W1=990511,W2=990512,M=990513,ADJACENT=990514;
    static final Gson GSON=new Gson();
    static final class PlayerFixture extends Player {
        final ArrayList<BasePacket> packets=new ArrayList<>();
        final GrantInventory inventory=new GrantInventory(this);
        final BattlePassManager pass=new BattlePassManager(this){@Override public void save(){}};
        @Override public BattlePassManager getBattlePassManager(){return pass;}
        @Override public Inventory getInventory(){return inventory;}
        @Override public void sendPacket(BasePacket p){packets.add(p);}
        @Override public void save(){}
    }
    static final class GrantInventory extends Inventory {
        final List<List<Integer>> grants=new ArrayList<>();
        GrantInventory(Player p){super(p);}
        @Override public InventoryAddResult addItems(Collection<GameItem> items,ActionReason reason){
            grants.add(items.stream().map(GameItem::getItemId).toList());
            return new InventoryAddResult(items.stream().map(i->new InventoryAddResult.Entry(i.getItemId(),i.getCount(),i.getCount(),InventoryAddResult.Status.ADDED)).toList());
        }
    }
    @BeforeEach void requireNatural(){Assumptions.assumeTrue("1".equals(System.getenv("TEYVAT_PERMANENT_F2P")));}
    static <T> void put(Int2ObjectMap<T> map,int id,T v,List<Runnable> restores){
        T old=map.put(id,v);restores.add(()->{if(old==null)map.remove(id);else map.put(id,old);});
    }
    static BattlePassMissionData mission(int id,String refresh){
        var m=JsonUtils.decode("""
                {"id":%d,"scheduleId":7200,"addPoint":1000,"progress":1,
                  "refreshType":"%s","triggerConfig":{"triggerType":"TRIGGER_LOGIN","paramList":[""]}}
                """.formatted(id,refresh),BattlePassMissionData.class);
        m.onLoad();return m;
    }
    static BattlePassRewardTakeOption option(int reward,int choice,boolean paid){
        return BattlePassRewardTakeOption.newBuilder().setOptionIdx(choice).setTag(BattlePassRewardTag.newBuilder()
                .setLevel(1).setRewardId(reward).setUnlockStatus(paid?BattlePassUnlockStatus_BATTLE_PASS_UNLOCK_PAID:BattlePassUnlockStatus_BATTLE_PASS_UNLOCK_FREE)).build();
    }
    @Test void earnedDailyWeeklyAndPaidWeaponChoiceClaimExactlyOnce(){
        var undo=new ArrayList<Runnable>();var p=new PlayerFixture();
        try {
            put(GameData.getBattlePassMissionDataMap(),DAILY,mission(DAILY,"BATTLE_PASS_MISSION_REFRESH_DAILY"),undo);
            put(GameData.getBattlePassMissionDataMap(),WEEKLY,mission(WEEKLY,"BATTLE_PASS_MISSION_REFRESH_CYCLE_CROSS_SCHEDULE"),undo);
            var plan=GSON.fromJson("""
                    {"indexId":1,"level":1,"freeRewardIdList":[%d],"paidRewardIdList":[%d]}
                    """.formatted(FREE,PAID),BattlePassRewardData.class);
            put(GameData.getBattlePassRewardDataMap(),plan.getId(),plan,undo);
            for(int[] pair:new int[][]{{FREE,M},{PAID,CHEST}}){
                var r=GSON.fromJson("""
                        {"rewardId":%d,"rewardItemList":[{"id":%d,"count":1}]}
                        """.formatted(pair[0],pair[1]),RewardData.class);
                put(GameData.getRewardDataMap(),pair[0],r,undo);
            }
            put(GameData.getItemDataMap(),CHEST,GSON.fromJson("""
                    {"id":%d,"itemType":"ITEM_MATERIAL","materialType":"MATERIAL_SELECTABLE_CHEST",
                     "itemUse":[{"useOp":"ITEM_USE_ADD_SELECT_ITEM","useParam":["%d,%d"]}]}
                    """.formatted(CHEST,W1,W2),ItemData.class),undo);
            for(int id:new int[]{W1,W2,ADJACENT})put(GameData.getItemDataMap(),id,GSON.fromJson("{\"id\":"+id+",\"itemType\":\"ITEM_WEAPON\"}",ItemData.class),undo);
            put(GameData.getItemDataMap(),M,GSON.fromJson("{\"id\":"+M+",\"itemType\":\"ITEM_MATERIAL\",\"materialType\":\"MATERIAL_NONE\",\"stackLimit\":20}",ItemData.class),undo);
            p.pass.startSeason(Instant.now().getEpochSecond());
            assertTrue(p.pass.isPaid());assertEquals(0,p.pass.getLevel());
            p.pass.takeReward(List.of(option(PAID,2,true)));assertTrue(p.inventory.grants.isEmpty());
            new BattlePassSystem(null).triggerMission(p,TRIGGER_LOGIN,0,1);
            assertEquals(MISSION_STATUS_FINISHED,p.pass.loadMissionById(DAILY).getStatus());assertEquals(MISSION_STATUS_FINISHED,p.pass.loadMissionById(WEEKLY).getStatus());
            p.pass.takeMissionPoint(List.of(DAILY,WEEKLY));
            assertEquals(2,p.pass.getLevel());assertEquals(2000,p.pass.getCyclePoints());
            p.pass.takeMissionPoint(List.of(DAILY,DAILY));assertEquals(2,p.pass.getLevel());
            // The adjacent item exists but is not one of the chest's two authored options.
            p.pass.takeReward(List.of(option(PAID,4,true)));assertTrue(p.inventory.grants.isEmpty());
            p.pass.takeReward(List.of(option(PAID,2,true),option(PAID,2,true),option(FREE,0,false)));
            assertEquals(List.of(List.of(W2),List.of(M)),p.inventory.grants);
            p.pass.takeReward(List.of(option(PAID,1,true),option(FREE,0,false)));assertEquals(2,p.inventory.grants.size());
            assertEquals(2,p.pass.getTakenRewards().size());
        }finally{Collections.reverse(undo);undo.forEach(Runnable::run);}
    }
    @Test void staleSeasonClaimCannotUseOldEarnedLevel(){
        long a=Long.parseLong(System.getenv("TEYVAT_NATURAL_BP_ANCHOR"));long now=Instant.now().getEpochSecond();
        Assumptions.assumeTrue(now>=a+42L*86400);
        var p=new PlayerFixture();
        p.pass.startSeason(a+100);p.pass.addPointsDirectly(1000,false);
        p.pass.getTakenRewards().put(FREE,new BattlePassReward(1,FREE,false));
        p.pass.takeReward(List.of(option(PAID,2,true)));
        assertEquals(0,p.pass.getLevel());assertTrue(p.pass.getTakenRewards().isEmpty());assertTrue(p.inventory.grants.isEmpty());assertTrue(p.pass.isPaid());
    }
}
