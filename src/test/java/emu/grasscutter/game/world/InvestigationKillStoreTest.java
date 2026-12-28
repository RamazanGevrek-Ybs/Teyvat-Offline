package emu.grasscutter.game.world;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InvestigationKillStoreTest {
    @TempDir Path directory;

    @Test
    void writesCompatibleJsonAndReplacesOldTimers() throws Exception {
        Path path = directory.resolve("nested").resolve("investigation_elite_respawn.json");
        InvestigationKillStore.write(path, Map.of(133001001, 123456789L, 133001002, 987654321L));
        var json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        assertEquals(123456789L, json.get("133001001").getAsLong());
        assertEquals(987654321L, json.get("133001002").getAsLong());

        InvestigationKillStore.write(path, Map.of(133001002, 999L));
        json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        assertFalse(json.has("133001001"));
        assertEquals(999L, json.get("133001002").getAsLong());
        try (var files = Files.list(path.getParent())) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void simultaneousUpdatesFinishWithACompleteStore() throws Exception {
        Path path = directory.resolve("timers.json");
        var timers = new ConcurrentHashMap<Integer, Long>();
        var pool = Executors.newFixedThreadPool(4);
        try {
            var futures = IntStream.range(1, 33).mapToObj(group -> pool.submit(() -> {
                timers.put(group, group * 100L);
                InvestigationKillStore.write(path, timers);
                return null;
            })).toList();
            for (var future : futures) future.get(10, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        var json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        assertEquals(32, json.size());
        timers.forEach((group, time) -> assertEquals(time.longValue(), json.get(group.toString()).getAsLong()));
        try (var files = Files.list(directory)) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void failedReplacementDoesNotRemoveExistingTargetOrLeaveTemporaryFiles() throws Exception {
        Path target = Files.createDirectory(directory.resolve("timers.json"));
        Path marker = Files.writeString(target.resolve("keep"), "existing");
        assertThrows(IOException.class, () -> InvestigationKillStore.write(target, Map.of(1, 1L)));
        assertEquals("existing", Files.readString(marker));
        try (var files = Files.list(directory)) {
            assertEquals(1, files.count());
        }
    }
}
