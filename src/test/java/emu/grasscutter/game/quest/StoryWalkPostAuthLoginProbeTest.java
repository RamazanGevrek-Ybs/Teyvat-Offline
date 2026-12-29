package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.server.packet.send.PacketStoreWeightLimitNotify;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Focused tests; no Mongo, real account, server bootstrap or readiness mutation. */
final class StoryWalkPostAuthLoginProbeTest {
    private static final List<String> ORDER = List.of("A", "B");

    private static StoryWalkPostAuthLoginProbe.Write write(String name, int count) {
        return new StoryWalkPostAuthLoginProbe.Write(name, 1, count, 42);
    }

    @Test void orderedActualWriteMetadataPasses() {
        assertDoesNotThrow(() -> StoryWalkPostAuthLoginProbe.requireOrderedWrites(
                List.of(write("A", 1), write("other", 0), write("B", 1)), ORDER));
    }

    @Test void attemptedRequiredSendWithoutWriteFails() {
        assertThrows(IllegalStateException.class, () ->
                StoryWalkPostAuthLoginProbe.requireOrderedWrites(
                        List.of(write("A", 0), write("B", 1)), ORDER));
    }

    @Test void missingOrReversedRequiredFramesFail() {
        assertThrows(IllegalStateException.class, () ->
                StoryWalkPostAuthLoginProbe.requireOrderedWrites(List.of(write("A", 1)), ORDER));
        assertThrows(IllegalStateException.class, () ->
                StoryWalkPostAuthLoginProbe.requireOrderedWrites(
                        List.of(write("B", 1), write("A", 1)), ORDER));
    }

    @Test void ambiguousMultipleFrameWriteFails() {
        assertThrows(IllegalStateException.class, () ->
                StoryWalkPostAuthLoginProbe.requireOrderedWrites(
                        List.of(write("A", 2), write("B", 1)), ORDER));
    }

    @Test void realGameSessionSerializerRecordsNonEmptyFrameWithoutLogin() {
        var session = new StoryWalkPostAuthLoginProbe.RecordingSession(null);
        session.attachRecordingSink();
        var packet = new PacketStoreWeightLimitNotify();
        packet.shouldEncrypt = false; // This transport unit test does not bootstrap keys.
        assertTrue(packet.getOpcode() > 0, "must be an actual mapped packet");
        session.send(packet);
        var output = session.writes();
        assertEquals(1, output.size());
        assertEquals("PacketStoreWeightLimitNotify", output.getFirst().packetClass());
        assertTrue(output.getFirst().delivered());
        assertTrue(output.getFirst().bytes() > 12);
        assertEquals(0, session.unattributedWrites());
        assertNull(session.getPlayer(), "transport proof is NOT player login");
    }

    @Test void realGameSessionMissingTransportCannotPass() {
        var session = new StoryWalkPostAuthLoginProbe.RecordingSession(null);
        var packet = new PacketStoreWeightLimitNotify();
        packet.shouldEncrypt = false;
        session.send(packet); // Actual production send catches the null-tunnel exception.
        assertEquals(1, session.writes().size());
        assertFalse(session.writes().getFirst().delivered());
        assertEquals(0, session.writes().getFirst().writes());
    }

    @Test void realGameSessionUnknownOpcodeCannotPass() {
        var session = new StoryWalkPostAuthLoginProbe.RecordingSession(null);
        session.attachRecordingSink();
        var packet = new BasePacket(-1);
        packet.shouldEncrypt = false;
        session.send(packet);
        assertEquals(1, session.writes().size());
        assertFalse(session.writes().getFirst().delivered());
        assertEquals(0, session.writes().getFirst().writes());
    }
}
