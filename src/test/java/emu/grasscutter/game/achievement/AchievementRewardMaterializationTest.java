package emu.grasscutter.game.achievement;

import static emu.grasscutter.net.proto.AchievementOuterClass.Achievement.Status.Status_FINISHED;
import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.data.excels.RewardData;
import emu.grasscutter.data.excels.achievement.AchievementData;
import emu.grasscutter.data.excels.achievement.AchievementGoalData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.TakeAchievementGoalRewardRspOuterClass.TakeAchievementGoalRewardRsp;
import emu.grasscutter.net.proto.TakeAchievementRewardRspOuterClass.TakeAchievementRewardRsp;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class AchievementRewardMaterializationTest {
    private static final Gson GSON = new Gson();
    private static final int A=991865, B=991866, G=991867, H=991868, R=991869, S=991870;
    private final TestPlayer player = new TestPlayer();
    private final Record record = new Record(player);
    private final List<Runnable> restore = new ArrayList<>();

    @BeforeEach
    void setup() {
        achievement(A,G,R);
        achievement(B,H,S);
        goal(G,R);
        goal(H,S);
        replace(GameData.getItemDataMap(), 201, virtual(201));
        replace(GameData.getItemDataMap(), 202, virtual(202));
        replace(GameData.getItemDataMap(), 102, virtual(102));
    }

    @AfterEach void cleanup() { restore.reversed().forEach(Runnable::run); }

    @Test
    void achievementIncludesStandaloneCurrencyAlongsideListedItems() throws Exception {
        reward(R,"\"rewardItemList\":[{\"id\":201,\"count\":5}],\"scoin\":10");
        record.takeReward(List.of(A));
        assertEquals(0, response());
        assertEquals(5,player.primogems);
        assertEquals(10,player.mora);
        assertTrue(record.isRewardTaken(A));
        record.takeReward(List.of(A));
        assertEquals(5,player.primogems);
        assertEquals(10,player.mora);
        assertEquals(1,record.saves);
    }

    @Test
    void goalWithOnlyStandaloneCurrencyIsClaimableOnce() throws Exception {
        reward(R,"\"rewardItemList\":[],\"hcoin\":3,\"scoin\":7,\"playerExp\":11");
        record.takeGoalReward(List.of(G));
        assertEquals(0, goalResponse());
        assertEquals(3,player.primogems);
        assertEquals(7,player.mora);
        assertEquals(11,player.exp);
        assertEquals(List.of(G),record.getTakenGoalRewardIdList());
        record.takeGoalReward(List.of(G));
        assertEquals(3,player.primogems);
        assertEquals(7,player.mora);
        assertEquals(11,player.exp);
    }

    @Test
    void emptyAchievementCannotHitchhikeOnAValidBatch() throws Exception {
        reward(R,"\"rewardItemList\":[{\"id\":201,\"count\":5}]");
        reward(S,"\"rewardItemList\":[]");
        record.takeReward(List.of(A,B));
        assertNotEquals(0,response());
        assertEquals(0,player.primogems);
        assertTrue(record.isRewardLeft(A));
        assertTrue(record.isRewardLeft(B));
        assertEquals(0,record.saves);
    }

    @Test
    void emptyGoalCannotHitchhikeOnAValidBatch() throws Exception {
        reward(R,"\"rewardItemList\":[{\"id\":201,\"count\":5}]");
        reward(S,"\"rewardItemList\":[]");
        record.takeGoalReward(List.of(G,H));
        assertNotEquals(0,goalResponse());
        assertEquals(0,player.primogems);
        assertTrue(record.getTakenGoalRewardIdList().isEmpty());
        assertEquals(0,record.saves);
    }

    @Test
    void missingStandaloneItemMetadataKeepsEntireRewardAvailable() throws Exception {
        reward(R,"\"rewardItemList\":[{\"id\":201,\"count\":5}],\"scoin\":10");
        GameData.getItemDataMap().remove(202);
        record.takeReward(List.of(A));
        assertNotEquals(0,response());
        assertEquals(0,player.primogems);
        assertTrue(record.isRewardLeft(A));
        GameData.getItemDataMap().put(202,virtual(202));
        record.takeReward(List.of(A));
        assertEquals(0,response());
        assertEquals(5,player.primogems);
        assertEquals(10,player.mora);
    }

    @Test
    void ordinaryListedRewardIsUnchanged() throws Exception {
        reward(R,"\"rewardItemList\":[{\"id\":201,\"count\":5}]");
        record.takeReward(List.of(A));
        assertEquals(0,response());
        assertEquals(5,player.primogems);
        assertEquals(0,player.mora);
    }

    private int response() throws Exception {
        return TakeAchievementRewardRsp.parseFrom(player.packets.getLast().getData()).getRetcode();
    }
    private int goalResponse() throws Exception {
        return TakeAchievementGoalRewardRsp.parseFrom(player.packets.getLast().getData()).getRetcode();
    }
    private void achievement(int id,int goal,int reward) {
        replace(GameData.getAchievementDataMap(),id,GSON.fromJson("{\"id\":"+id+",\"goalId\":"+goal+",\"finishRewardId\":"+reward+"}",AchievementData.class));
        record.getAchievementList().put(id,new Achievement(Status_FINISHED,id,1,1,42));
    }
    private void goal(int id,int reward) {
        replace(GameData.getAchievementGoalDataMap(),id,GSON.fromJson("{\"id\":"+id+",\"finishRewardId\":"+reward+"}",AchievementGoalData.class));
    }
    private void reward(int id,String fields) {
        replace(GameData.getRewardDataMap(),id,GSON.fromJson("{\"rewardId\":"+id+","+fields+"}",RewardData.class));
    }
    private static ItemData virtual(int id) {
        return GSON.fromJson("{\"id\":"+id+",\"itemType\":\"ITEM_VIRTUAL\"}",ItemData.class);
    }
    private <T> void replace(Map<Integer,T> map,int id,T value) {
        var old=map.put(id,value);
        restore.add(()->{if(old==null) map.remove(id); else map.put(id,old);});
    }
    private static final class Record extends Achievements {
        int saves;
        Record(Player p) { super(null,1,p,new HashMap<>(),0,new ArrayList<>()); }
        @Override public void save() { saves++; }
    }
    private static final class TestPlayer extends Player {
        int mora,primogems,exp;
        final List<BasePacket> packets = new ArrayList<>();
        @Override public void addExpDirectly(int gain) {exp+=gain;}
        @Override public int getMora() {return mora;}
        @Override public boolean setMora(int value) {mora=value; return true;}
        @Override public int getPrimogems() {return primogems;}
        @Override public boolean setPrimogems(int value) {primogems=value; return true;}
        @Override public void sendPacket(BasePacket packet) {packets.add(packet);}
        @Override public void save() {}
    }
}
