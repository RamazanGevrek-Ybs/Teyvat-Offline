package emu.grasscutter.game.dungeons;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.data.excels.RewardPreviewData;
import emu.grasscutter.data.excels.dungeon.DungeonData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class DungeonFirstPassAdmissionTest {
    private static final int DUNGEON = 991851;
    private static final int PREVIEW = 991852;
    private static final Gson GSON = new Gson();
    private ItemData oldMora, oldPrimogem;
    private DungeonData oldDungeon;
    private RewardPreviewData oldPreview;
    private final TestPlayer player = new TestPlayer();

    @BeforeEach
    void setup() {
        oldDungeon = GameData.getDungeonDataMap().put(DUNGEON,
                GSON.fromJson("{\"id\":"+DUNGEON+",\"GBIIDJANMJM\":"+PREVIEW+"}", DungeonData.class));
        var preview = GSON.fromJson("{\"id\":"+PREVIEW+",\"previewItems\":[{\"id\":202,\"count\":\"10\"},{\"id\":201,\"count\":\"3\"}]}", RewardPreviewData.class);
        preview.onLoad();
        oldPreview = GameData.getRewardPreviewDataMap().put(PREVIEW, preview);
        oldMora = GameData.getItemDataMap().put(202, virtual(202));
        oldPrimogem = GameData.getItemDataMap().put(201, virtual(201));
        player.getPlayerProgress().getCompletedDungeons().add(DUNGEON);
    }

    @AfterEach
    void cleanup() {
        restore(GameData.getDungeonDataMap(), DUNGEON, oldDungeon);
        restore(GameData.getRewardPreviewDataMap(), PREVIEW, oldPreview);
        restore(GameData.getItemDataMap(), 202, oldMora);
        restore(GameData.getItemDataMap(), 201, oldPrimogem);
    }

    @Test
    void overflowDoesNotConsumeEntitlementAndCanRetry() {
        player.mora = Integer.MAX_VALUE - 5;
        DungeonFirstPass.grant(player, DUNGEON);
        assertFalse(claimed());
        assertEquals(Integer.MAX_VALUE-5, player.mora);
        assertEquals(0, player.primogems);
        player.mora = 100;
        DungeonFirstPass.grantMissed(player);
        assertTrue(claimed());
        assertEquals(110, player.mora);
        assertEquals(3, player.primogems);
    }

    @Test
    void missingMetadataCannotConsumeOrDeliverPartialPreview() {
        GameData.getItemDataMap().remove(201);
        DungeonFirstPass.grant(player, DUNGEON);
        assertFalse(claimed());
        assertEquals(0, player.mora);
        GameData.getItemDataMap().put(201, virtual(201));
        DungeonFirstPass.grantMissed(player);
        assertTrue(claimed());
        assertEquals(10, player.mora);
        assertEquals(3, player.primogems);
    }

    @Test
    void ordinaryDeliveryAndRepeatedLoginAreExactlyOnce() {
        DungeonFirstPass.grant(player, DUNGEON);
        assertTrue(claimed());
        DungeonFirstPass.grantMissed(player);
        DungeonFirstPass.grant(player, DUNGEON);
        assertEquals(10, player.mora);
        assertEquals(3, player.primogems);
    }

    @Test
    void alreadyClaimedHistoryIsNotReopened() {
        assertTrue(player.getPlayerProgress().claimDungeonFirstPass(DUNGEON));
        DungeonFirstPass.grantMissed(player);
        assertEquals(0, player.mora);
        assertEquals(0, player.primogems);
    }

    @Test
    void loginCannotGrantAnUncompletedDomain() {
        player.getPlayerProgress().getCompletedDungeons().clear();
        DungeonFirstPass.grantMissed(player);
        assertFalse(claimed());
        assertEquals(0, player.mora);
        assertEquals(0, player.primogems);
    }

    @Test
    void ambiguousFailureAfterFirstWriteDoesNotReopenEntitlement() {
        player.failAfterMoraWrite = true;
        assertThrows(IllegalStateException.class, () -> DungeonFirstPass.grant(player, DUNGEON));
        assertTrue(claimed());
        assertEquals(10, player.mora);
        player.failAfterMoraWrite = false;
        DungeonFirstPass.grantMissed(player);
        assertEquals(10, player.mora);
        assertEquals(0, player.primogems);
    }

    private boolean claimed() {
        var set = player.getPlayerProgress().getRewardedDungeons();
        return set != null && set.contains(DUNGEON);
    }

    private static ItemData virtual(int id) {
        return GSON.fromJson("{\"id\":"+id+",\"itemType\":\"ITEM_VIRTUAL\"}", ItemData.class);
    }

    private static <T> void restore(java.util.Map<Integer,T> map, int key, T old) {
        if (old == null) map.remove(key); else map.put(key, old);
    }

    private static final class TestPlayer extends Player {
        int mora, primogems;
        boolean failAfterMoraWrite;
        @Override public int getMora() { return mora; }
        @Override public boolean setMora(int value) {
            mora = value;
            if (failAfterMoraWrite) throw new IllegalStateException("fixture ambiguous write");
            return true;
        }
        @Override public int getPrimogems() { return primogems; }
        @Override public boolean setPrimogems(int value) { primogems=value; return true; }
        @Override public void save() {}
        @Override public void sendPacket(BasePacket packet) {}
    }
}
