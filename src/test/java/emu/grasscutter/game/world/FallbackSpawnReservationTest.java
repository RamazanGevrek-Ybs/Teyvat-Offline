package emu.grasscutter.game.world;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.scene.SceneData;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.utils.JsonUtils;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
class FallbackSpawnReservationTest {
    @Test
    void leavingBlockReleasesReservationForDeadEntityThatIsAlreadyRemoved() throws Exception {
        var player = new TestPlayers.TestPlayer(TestPlayers.server(), 77882);
        var scene = new Scene(new World(player), JsonUtils.decode("{\"id\":3}", SceneData.class));
        var block = new SpawnDataEntry.GridBlockId(scene.getId(), 0, 1, 1);
        var spawn = new SpawnDataEntry() {
            @Override
            public GridBlockId getBlockId() {
                return block;
            }
        };
        var loaded = Scene.class.getDeclaredField("loadedGridBlocks");
        loaded.setAccessible(true);
        loaded.set(scene, new HashSet<>(Set.of(block)));
        // This is the state after killEntity removed the entity, but its grid entry remains.
        assertTrue(scene.getEntities().isEmpty());
        scene.getSpawnedEntities().add(spawn);
        scene.getDeadSpawnedEntities().add(spawn);

        // No players are left in this scene, so every previously loaded block is leaving.
        scene.checkSpawns();

        assertFalse(scene.getDeadSpawnedEntities().contains(spawn));
        assertFalse(scene.getSpawnedEntities().contains(spawn),
                "A departed dead spawn must not reserve a slot forever");
    }
}
