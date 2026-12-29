package emu.grasscutter.utils;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.PacketOpcodes;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/** Opt-in, single-account, local QA diagnostics. No payloads, strings, addresses or exported UID. */
public final class QaEventTrace {
    public enum Kind {
        PACKET_IN, PACKET_OUT, SCENE_BEGIN, SCENE_ACK, QUEST_QUEUED, GLOBAL_VAR,
        LOCAL_VAR, DUNGEON_RESULT, NPC_TALK, CUTSCENE_FINISH, QUEST_EVENT_ERROR, SCENE_TOKEN_REJECT, SCENE_NATIVE_WIRE, SCENE_NATIVE_POST, TRACE_DROPPED
    }
    private static final int MAX_BYTES = 16 * 1024 * 1024;
    private static final String SESSION = System.getenv("TEYVAT_QA_SESSION");
    private static final int UID = readUid();
    private static final boolean ENABLED = UID > 0 && SESSION != null && SESSION.matches("[a-f0-9]{32}");
    private static final ArrayBlockingQueue<String> QUEUE = new ArrayBlockingQueue<>(1024);
    private static final AtomicLong SEQUENCE = new AtomicLong();
    private static final AtomicLong DROPS = new AtomicLong();
    private static volatile boolean failed;
    static {
        if (ENABLED) {
            Thread writer = new Thread(QaEventTrace::writeLoop, "teyvat-qa-trace");
            writer.setDaemon(true);
            writer.start();
        }
    }
    private QaEventTrace() {}
    private static int readUid() {
        try { return Integer.parseInt(System.getenv("TEYVAT_QA_UID")); }
        catch (RuntimeException e) { return 0; }
    }
    public static boolean enabledFor(Player p) {
        return ENABLED && !failed && p != null && p.getUid() == UID;
    }
    public static void note(Player p, Kind kind, int a, int b, int c) {
        if (!enabledFor(p)) return;
        try {
            int scene = p.getScene() == null ? 0 : p.getSceneId();
            int load = p.getSceneLoadState() == null ? -1 : p.getSceneLoadState().getValue();
            if (!QUEUE.offer(line(kind, scene, load, a, b, c))) DROPS.incrementAndGet();
        } catch (RuntimeException ignored) {
            // Diagnostics must not alter gameplay.
        }
    }
    /** Observation only, no token admission or state mutation. */
    public static void phase(Player p, int phase, int wire) {
        if (!enabledFor(p)) return;
        try { note(p, Kind.SCENE_NATIVE_WIRE, phase, p.getEnterSceneToken(), wire); }
        catch (RuntimeException ignored) {}
    }
    private static String line(Kind k, int scene, int load, int a, int b, int c) {
        return Instant.now() + " session=" + SESSION + " seq=" + SEQUENCE.incrementAndGet()
                + " kind=" + k.name().toLowerCase(Locale.ROOT) + " scene=" + scene
                + " load=" + load + " a=" + a + " b=" + b + " c=" + c + "\n";
    }
    public static void packet(Player p, boolean inbound, int opcode) {
        if (!enabledFor(p) || opcode <= 0) return;
        if (opcode == PacketOpcodes.PlayerEnterSceneNotify && !inbound) {
            note(p, Kind.SCENE_BEGIN, opcode, 0, 0);
            return;
        }
        if (opcode == PacketOpcodes.EnterSceneReadyReq || opcode == PacketOpcodes.EnterSceneReadyRsp
                || opcode == PacketOpcodes.SceneInitFinishReq || opcode == PacketOpcodes.SceneInitFinishRsp
                || opcode == PacketOpcodes.EnterSceneDoneReq || opcode == PacketOpcodes.EnterSceneDoneRsp
                || opcode == PacketOpcodes.PostEnterSceneReq || opcode == PacketOpcodes.PostEnterSceneRsp
                || opcode == PacketOpcodes.NpcTalkReq || opcode == PacketOpcodes.NpcTalkRsp
                || opcode == PacketOpcodes.CutSceneBeginNotify || opcode == PacketOpcodes.CutSceneFinishNotify
                || opcode == PacketOpcodes.CutSceneEndNotify || opcode == PacketOpcodes.SelectWorktopOptionReq
                || opcode == PacketOpcodes.PlayerEnterDungeonReq || opcode == PacketOpcodes.PlayerEnterDungeonRsp
                || opcode == PacketOpcodes.AddQuestContentProgressReq || opcode == PacketOpcodes.AddQuestContentProgressRsp
                || opcode == PacketOpcodes._AddQuestContentProgressBatchReq) {
            note(p, inbound ? Kind.PACKET_IN : Kind.PACKET_OUT, opcode, 0, 0);
        }
    }
    private static void writeLoop() {
        Path target = Path.of("logs", "qa-event-trace.log");
        int bytes = 0;
        try {
            Files.createDirectories(target.getParent());
            Files.createFile(target, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
            try (BufferedWriter out = Files.newBufferedWriter(target, StandardCharsets.US_ASCII,
                    StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
                while (bytes < MAX_BYTES) {
                    String s = QUEUE.poll(250, TimeUnit.MILLISECONDS);
                    if (s != null) {
                        if (bytes + s.length() > MAX_BYTES) break;
                        out.write(s); bytes += s.length();
                    }
                    long dropped = DROPS.getAndSet(0);
                    if (dropped > 0) {
                        String d = line(Kind.TRACE_DROPPED, 0, -1, (int)Math.min(dropped,Integer.MAX_VALUE),0,0);
                        if (bytes + d.length() > MAX_BYTES) break;
                        out.write(d); bytes += d.length();
                    }
                    if (QUEUE.isEmpty()) out.flush();
                }
            }
        } catch (Exception ignored) {
            // Missing permission, existing trace, or I/O failure disables tracing, never gameplay.
        } finally { failed = true; QUEUE.clear(); }
    }
}

