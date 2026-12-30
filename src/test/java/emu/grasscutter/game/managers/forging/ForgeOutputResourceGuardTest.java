package emu.grasscutter.game.managers.forging;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ForgeData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.battlepass.BattlePassManager;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.inventory.ItemType;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.WatcherTriggerType;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.ForgeQueueManipulateReqOuterClass.ForgeQueueManipulateReq;
import emu.grasscutter.net.proto.ForgeQueueManipulateRspOuterClass.ForgeQueueManipulateRsp;
import emu.grasscutter.net.proto.ForgeQueueManipulateTypeOuterClass.ForgeQueueManipulateType;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto._TakeAllForgeOutputRspOuterClass._TakeAllForgeOutputRsp;
import emu.grasscutter.utils.Utils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class ForgeOutputResourceGuardTest {
    private static final int FIRST_ITEM = 991962;
    private static final int SECOND_ITEM = 991963;
    private static final int FIRST_FORGE = 991964;
    private static final int SECOND_FORGE = 991965;
    private static final int FORGE_SECONDS = 3600;
    private static final Gson GSON = new Gson();

    private final Map<Integer, ItemData> oldItems = new HashMap<>();
    private final Map<Integer, ForgeData> oldForges = new HashMap<>();
    private RecordingPlayer player;

    @BeforeEach
    void setup() {
        player = new RecordingPlayer();
        configure(FIRST_FORGE, FIRST_ITEM);
        configure(SECOND_FORGE, SECOND_ITEM);
    }

    @AfterEach
    void restoreResources() {
        oldItems.forEach((id, previous) -> {
            if (previous == null) GameData.getItemDataMap().remove(id.intValue());
            else GameData.getItemDataMap().put(id.intValue(), previous);
        });
        oldForges.forEach((id, previous) -> {
            if (previous == null) GameData.getForgeDataMap().remove(id.intValue());
            else GameData.getForgeDataMap().put(id.intValue(), previous);
        });
    }

    @Test
    void missingRecipeLeavesQueueAndProducesFailureResponse() throws Exception {
        var pending = begunForge(FIRST_FORGE, 1);
        GameData.getForgeDataMap().remove(FIRST_FORGE);
        var rejected=claimFirst();
        assertEquals(Retcode.RET_FAIL.getNumber(),rejected.getRetcode());
        assertEquals(List.of(pending),player.getActiveForges());
        assertEquals(0,player.forged);
    }
    @Test
    void missingOutputDefinitionCannotBlockAnotherQueueInTakeAll() throws Exception {
        var pending=begunForge(FIRST_FORGE,1);
        begunForge(SECOND_FORGE,1);
        var accepted=stock(SECOND_ITEM,6);
        GameData.getItemDataMap().remove(FIRST_ITEM);
        var result=claimAll();
        assertEquals(Retcode.RET_SUCC.getNumber(),result.getRetcode());
        assertEquals(1,result.getOutputItemListCount());
        assertEquals(SECOND_ITEM,result.getOutputItemList(0).getItemId());
        assertEquals(8,accepted.getCount());
        assertEquals(List.of(pending),player.getActiveForges());
        assertEquals(1,player.forged);
        // Correcting the missing resource permits the same queue to be retried.
        var item=GSON.fromJson("{id:"+FIRST_ITEM+",itemType:ITEM_MATERIAL,materialType:MATERIAL_NONE,stackLimit:10}",ItemData.class);
        GameData.getItemDataMap().put(FIRST_ITEM,item);
        var recovered=stock(FIRST_ITEM,5);
        assertEquals(Retcode.RET_SUCC.getNumber(),claimAll().getRetcode());
        assertEquals(7,recovered.getCount());assertTrue(player.getActiveForges().isEmpty());assertEquals(2,player.forged);
    }
    @Test
    void missingRecipeCannotBlockAnotherQueueInTakeAll() throws Exception {
        var pending=begunForge(FIRST_FORGE,1);
        begunForge(SECOND_FORGE,1);
        var accepted=stock(SECOND_ITEM,6);
        GameData.getForgeDataMap().remove(FIRST_FORGE);
        var result=claimAll();
        assertEquals(Retcode.RET_SUCC.getNumber(),result.getRetcode());
        assertEquals(1,result.getOutputItemListCount());assertEquals(8,accepted.getCount());
        assertEquals(List.of(pending),player.getActiveForges());
        assertEquals(1,player.forged);
    }
    @Test
    void overflowedOutputIsRejectedWithoutLosingQueue()throws Exception {
        var pending=begunForge(FIRST_FORGE,3);
        pending.setStartTime(Utils.getCurrentSeconds()-3*FORGE_SECONDS-30);
        // 1431655766*3 wraps into positive 2 under int arithmetic.
        var corrupt=GSON.fromJson("{id:"+FIRST_FORGE+",resultItemId:"+FIRST_ITEM+",resultItemCount:1431655766,forgeTime:"+FORGE_SECONDS+"}",ForgeData.class);
        GameData.getForgeDataMap().put(FIRST_FORGE,corrupt);
        var existing=stock(FIRST_ITEM,5);
        var result=claimFirst();
        assertEquals(Retcode.RET_FAIL.getNumber(),result.getRetcode());
        assertEquals(List.of(pending),player.getActiveForges());
        assertEquals(5,existing.getCount());assertEquals(0,player.forged);
    }

    @Test
    void twoEquipmentOutputsProduceTwoDistinctItemsOrKeepQueue()throws Exception {
        var weapon=GSON.fromJson("{id:"+FIRST_ITEM+",itemType:ITEM_WEAPON,rankLevel:4,stackLimit:1}",ItemData.class);
        GameData.getItemDataMap().put(FIRST_ITEM,weapon);
        var queue=begunForge(FIRST_FORGE,1);
        var output=claimFirst();
        assertEquals(Retcode.RET_SUCC.getNumber(),output.getRetcode());
        assertEquals(2,output.getOutputItemListCount());
        assertEquals(2,output.getOutputItemListList().stream().mapToInt(x->x.getCount()).sum());
        var actual=player.getInventory().getItems().values().stream().filter(i->i.getItemId()==FIRST_ITEM).toList();
        assertEquals(2,actual.size());
        assertNotEquals(actual.get(0).getGuid(),actual.get(1).getGuid());
        assertTrue(player.getActiveForges().isEmpty());assertEquals(1,player.forged);
        assertNotNull(queue);
    }
    @Test
    void takeAllEquipmentOutputIsAtomicPerQueueWhenOnlyOneSlotFree()throws Exception {
        var weapon=GSON.fromJson("{id:"+FIRST_ITEM+",itemType:ITEM_WEAPON,rankLevel:4,stackLimit:1}",ItemData.class);
        GameData.getItemDataMap().put(FIRST_ITEM,weapon);
        var queue=begunForge(FIRST_FORGE,1);
        player.getInventory().createInventoryTab(ItemType.ITEM_WEAPON,new emu.grasscutter.game.inventory.EquipInventoryTab(1));
        var blocked=claimAll();
        assertEquals(Retcode.RET_PACK_EXCEED_MAX_WEIGHT.getNumber(),blocked.getRetcode());
        assertEquals(0,blocked.getOutputItemListCount());assertEquals(List.of(queue),player.getActiveForges());
        assertTrue(player.getInventory().getItems().isEmpty());assertEquals(0,player.forged);
        player.getInventory().createInventoryTab(ItemType.ITEM_WEAPON,new emu.grasscutter.game.inventory.EquipInventoryTab(2));
        var accepted=claimAll();
        assertEquals(Retcode.RET_SUCC.getNumber(),accepted.getRetcode());
        assertEquals(2,accepted.getOutputItemListCount());
        assertEquals(2,player.getInventory().getItems().size());
        assertTrue(player.getActiveForges().isEmpty());assertEquals(1,player.forged);
    }
    private void configure(int forgeId, int itemId) {
        var item =
                GSON.fromJson(
                        "{id:%d,itemType:ITEM_MATERIAL,materialType:MATERIAL_NONE,stackLimit:10}"
                                .formatted(itemId),
                        ItemData.class);
        oldItems.put(itemId, GameData.getItemDataMap().put(itemId, item));
        var forge =
                GSON.fromJson(
                        "{id:%d,resultItemId:%d,resultItemCount:2,forgeTime:%d}"
                                .formatted(forgeId, itemId, FORGE_SECONDS),
                        ForgeData.class);
        oldForges.put(forgeId, GameData.getForgeDataMap().put(forgeId, forge));
    }

    private GameItem stock(int itemId, int count) {
        var item =
                new GameItem(GameData.getItemDataMap().get(itemId), count) {
                    @Override
                    public void save() {}
                };
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(item);
        return item;
    }

    private ActiveForgeData begunForge(int forgeId, int count) {
        var forge = new ActiveForgeData();
        forge.setForgeId(forgeId);
        forge.setCount(count);
        forge.setForgeTime(FORGE_SECONDS);
        forge.setStartTime(Utils.getCurrentSeconds() - FORGE_SECONDS - 30);
        player.getActiveForges().add(forge);
        return forge;
    }

    private emu.grasscutter.server.game.GameSession session(){
        return new emu.grasscutter.server.game.GameSession(null){
            @Override public Player getPlayer(){return player;}
        };
    }
    private ForgeQueueManipulateRsp claimFirst() throws Exception {
        player.packets.clear();
        new emu.grasscutter.server.packet.recv.HandlerForgeQueueManipulateReq()
                .handle(session(),new byte[0],ForgeQueueManipulateReq.newBuilder()
                                .setForgeQueueId(1)
                                .setManipulateType(
                                        ForgeQueueManipulateType
                                                .ForgeQueueManipulateType_RECEIVE_OUTPUT)
                                .build().toByteArray());
        return ForgeQueueManipulateRsp.parseFrom(
                player.response(PacketOpcodes.ForgeQueueManipulateRsp).getData());
    }

    private _TakeAllForgeOutputRsp claimAll() throws Exception {
        player.packets.clear();
        new emu.grasscutter.server.packet.recv.HandlerTakeAllForgeOutputReq().handle(session(),new byte[0],new byte[0]);
        return _TakeAllForgeOutputRsp.parseFrom(
                player.response(PacketOpcodes._TakeAllForgeOutputRsp).getData());
    }

    private static final class RecordingPlayer extends Player {
        private final List<BasePacket> packets = new ArrayList<>();
        private int forged;
        private final BattlePassManager battlePass =
                new BattlePassManager(this) {
                    @Override
                    public void triggerMission(WatcherTriggerType type, int param, int progress) {
                        if (type == WatcherTriggerType.TRIGGER_DO_FORGE) forged += progress;
                    }
                };

        @Override
        public BattlePassManager getBattlePassManager() {
            return battlePass;
        }

        @Override
        public void sendPacket(BasePacket packet) {
            packets.add(packet);
        }

        @Override
        public void save() {}

        private BasePacket response(int opcode) {
            return packets.stream()
                    .filter(packet -> packet.getOpcode() == opcode)
                    .findFirst()
                    .orElseThrow();
        }
    }
}
