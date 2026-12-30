package emu.grasscutter.game.player;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.game.quest.exec.ExecAddSceneTempRes;
import emu.grasscutter.game.quest.exec.ExecDelSceneTempRes;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class TemporarySceneTagReceiptTest {
    // Restored beginExec 7615901: scene 3, kind 5, tag 190.
    private static final int SCENE = 3, TAG = 190;
    record Marker(boolean visible, boolean borrowed) {}
    static final class RecordingPlayer extends Player {
        final List<Marker> snapshots = new ArrayList<>();
        final List<Marker> updates = new ArrayList<>();
        Marker marker() {
            return new Marker(getSceneTags().getOrDefault(SCENE,Set.of()).contains(TAG),
                              getTemporarySceneTags().getOrDefault(SCENE,Set.of()).contains(TAG));
        }
        @Override public void save() { if (snapshots != null) snapshots.add(marker()); }
        @Override public void sendPacket(BasePacket packet) {
            if (updates != null && packet.getOpcode() == PacketOpcodes.PlayerWorldSceneInfoListNotify)
                updates.add(marker());
        }
    }
    private static GameQuest quest(RecordingPlayer player) {
        var data = JsonUtils.decode("{subId:7615901,mainId:76159,finishCond:[],failCond:[]}", QuestData.class);
        return new GameQuest(null,data) {
            @Override public Player getOwner() { return player; }
        };
    }
    private static void add(RecordingPlayer p) {
        var condition = new QuestData.QuestExecParam();
        condition.setType(QuestExec.QUEST_EXEC_ADD_SCENE_TEMP_RES);
        assertTrue(new ExecAddSceneTempRes().execute(quest(p),condition,"3","5","190"));
    }
    private static void del(RecordingPlayer p) {
        var condition = new QuestData.QuestExecParam();
        condition.setType(QuestExec.QUEST_EXEC_DEL_SCENE_TEMP_RES);
        assertTrue(new ExecDelSceneTempRes().execute(quest(p),condition,"3","5","190"));
    }
    @Test void authoredAddSavesAndPublishesOnlyCoherentBorrowedState() {
        var p = new RecordingPlayer();
        add(p);
        assertEquals(new Marker(true,true),p.marker());
        assertEquals(List.of(new Marker(true,true)),p.snapshots);
        assertEquals(List.of(new Marker(true,true)),p.updates);
        add(p);
        assertEquals(1,p.snapshots.size());
        assertEquals(1,p.updates.size());
    }
    @Test void staleBorrowMarkerWithoutVisibleTagIsPersistentlyRemoved() {
        var p = new RecordingPlayer();
        p.getTemporarySceneTags().put(SCENE,new HashSet<>(Set.of(TAG)));
        del(p);
        assertEquals(new Marker(false,false),p.marker());
        assertEquals(List.of(new Marker(false,false)),p.snapshots);
        del(p);
        assertEquals(1,p.snapshots.size());
    }
    @Test void ordinaryBorrowedTagRemovalSavesAndPublishesBothAbsent() {
        var p = new RecordingPlayer();
        add(p); p.snapshots.clear(); p.updates.clear();
        del(p);
        assertEquals(List.of(new Marker(false,false)),p.snapshots);
        assertEquals(List.of(new Marker(false,false)),p.updates);
        assertFalse(p.getProgressManager().checkSceneTag(SCENE,TAG));
    }
    @Test void alreadyOwnedTagDoesNotBecomeBorrowed() {
        var p = new RecordingPlayer();
        p.getProgressManager().addSceneTag(SCENE,TAG);
        p.snapshots.clear(); p.updates.clear();
        add(p); del(p);
        assertEquals(new Marker(true,false),p.marker());
        assertTrue(p.snapshots.isEmpty());
        assertTrue(p.updates.isEmpty());
    }
    @Test void earnedWhileBorrowedRetainsPermanentTag() {
        var p = new RecordingPlayer();
        add(p); p.getProgressManager().addSceneTag(SCENE,TAG);
        assertEquals(new Marker(true,false),p.marker());
        del(p);
        assertEquals(new Marker(true,false),p.marker());
    }
}
