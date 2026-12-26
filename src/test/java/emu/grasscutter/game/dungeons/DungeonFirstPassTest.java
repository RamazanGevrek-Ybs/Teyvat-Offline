package emu.grasscutter.game.dungeons;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.RewardPreviewData;
import emu.grasscutter.data.excels.dungeon.DungeonData;
import emu.grasscutter.game.player.PlayerProgress;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class DungeonFirstPassTest {
    private static final int DUNGEON = 991839;
    private static final int PREVIEW = 991840;

    @AfterEach
    void cleanUp() {
        GameData.getDungeonDataMap().remove(DUNGEON);
        GameData.getRewardPreviewDataMap().remove(PREVIEW);
    }

    @Test
    void theAmountsOfTheGameDataAreGiven() {
        var dungeon =
                new Gson()
                        .fromJson(
                                "{\"id\":" + DUNGEON + ",\"GBIIDJANMJM\":" + PREVIEW + "}",
                                DungeonData.class);
        var preview =
                new Gson()
                        .fromJson(
                                "{\"id\":" + PREVIEW + ",\"previewItems\":["
                                        + "{\"id\":201,\"count\":\"40\"},"
                                        + "{\"id\":202,\"count\":\"25000\"},{}]}",
                                RewardPreviewData.class);
        preview.onLoad();
        GameData.getDungeonDataMap().put(DUNGEON, dungeon);
        GameData.getRewardPreviewDataMap().put(PREVIEW, preview);

        var items = DungeonFirstPass.rewards(DUNGEON);
        assertEquals(2, items.size());
        assertEquals(201, items.get(0).getId());
        assertEquals(40, items.get(0).getCount());
        assertEquals(25000, items.get(1).getCount());
        assertTrue(DungeonFirstPass.rewards(1).isEmpty());
    }

    @Test
    void itIsGivenOnlyOnce() {
        var progress = new PlayerProgress();
        assertTrue(progress.claimDungeonFirstPass(DUNGEON));
        assertFalse(progress.claimDungeonFirstPass(DUNGEON));
    }
}
