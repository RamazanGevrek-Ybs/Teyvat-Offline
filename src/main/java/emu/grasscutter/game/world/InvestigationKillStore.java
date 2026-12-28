package emu.grasscutter.game.world;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.TreeMap;

/** Persists the existing investigation cooldown JSON without truncating its last valid copy. */
final class InvestigationKillStore {
    private InvestigationKillStore() {}

    // Serialize writes, including the snapshot, so simultaneous deaths cannot interleave files.
    static synchronized void write(Path path, Map<Integer, Long> killedAt) throws IOException {
        Path target = path.toAbsolutePath();
        Path parent = target.getParent();
        Files.createDirectories(parent);
        var json = new JsonObject();
        new TreeMap<>(killedAt).forEach((group, time) -> json.addProperty(group.toString(), time));

        Path temporary = Files.createTempFile(parent, ".investigation-kills-", ".tmp");
        try {
            byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
            try (var channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                var buffer = ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            // Same parent filesystem: replace only after the complete payload is written.
            // If atomic move is unsupported, fail rather than risk truncating a valid store.
            Files.move(
                    temporary, target,
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
