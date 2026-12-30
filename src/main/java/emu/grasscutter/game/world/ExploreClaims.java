package emu.grasscutter.game.world;

import com.google.gson.*;
import emu.grasscutter.Grasscutter;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * The map points each player has used up in their own world. Older versions kept one list for the
 * whole server; what is in it stays used up for everybody.
 */
final class ExploreClaims {
    private final Path file;
    private final Path[] sharedFiles;
    private final Map<Integer, Set<Integer>> byPlayer = new TreeMap<>();
    private final Set<Integer> shared = new HashSet<>();
    private boolean loaded;
    private boolean blocked;

    ExploreClaims(Path file, Path... sharedFiles) {
        this.file = file;
        this.sharedFiles = sharedFiles;
    }

    synchronized boolean contains(int uid, int point) {
        load();
        return blocked || shared.contains(point) || byPlayer.getOrDefault(uid, Set.of()).contains(point);
    }

    /** False if the point was used up before. */
    synchronized boolean add(int uid, int point) {
        if (contains(uid, point)) return false;
        byPlayer.computeIfAbsent(uid, key -> new TreeSet<>()).add(point);
        save();
        return true;
    }

    private void load() {
        if (loaded) return;
        loaded = true;
        try {
            // Read into temporary state. A bad row must not leave only a partially loaded ledger.
            var loadedShared = new HashSet<Integer>();
            var loadedPlayers = new TreeMap<Integer, Set<Integer>>();
            for (var old : sharedFiles) {
                for (var key : read(old).keySet()) loadedShared.add(Integer.parseInt(key));
            }
            for (var entry : read(file).entrySet()) {
                var points = new TreeSet<Integer>();
                for (var point : entry.getValue().getAsJsonArray()) {
                    if (!point.isJsonPrimitive() || !point.getAsJsonPrimitive().isNumber()) {
                        throw new IllegalArgumentException("Non-integer point in claim history");
                    }
                    points.add(Integer.parseInt(point.getAsString()));
                }
                loadedPlayers.put(Integer.parseInt(entry.getKey()), points);
            }
            shared.addAll(loadedShared);
            byPlayer.putAll(loadedPlayers);
        } catch (IOException | RuntimeException exception) {
            // An unknown history is not proof that a fallback point is unclaimed.
            blocked = true;
            Grasscutter.getLogger().error(
                    "Exploration claim history unavailable; fallback claims blocked", exception);
        }
    }

    private static JsonObject read(Path path) throws IOException {
        if (Files.notExists(path)) return new JsonObject();
        if (!Files.isRegularFile(path)) throw new IOException("Claim history is not a regular file");
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    private void save() {
        Path temp = null;
        try {
            var target = file.toAbsolutePath();
            Files.createDirectories(target.getParent());
            temp = Files.createTempFile(target.getParent(), ".explore-claims-", ".tmp");
            var bytes = new Gson().toJson(byPlayer).getBytes(StandardCharsets.UTF_8);
            try (var channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                var buffer = ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            // Never truncate the last complete history if a write fails.
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException exception) {
            // Caller has already granted the current reward: keep its in-memory marker and
            // suspend more fallback claims for this process. Disk failure is not a persisted receipt.
            blocked = true;
            Grasscutter.getLogger().error(
                    "Could not persist exploration claim history; fallback claims blocked", exception);
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException exception) {
                    Grasscutter.getLogger().warn("Could not remove exploration claim temporary file", exception);
                }
            }
        }
    }
}
