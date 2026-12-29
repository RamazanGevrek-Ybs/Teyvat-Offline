package emu.grasscutter.game.quest;

import static emu.grasscutter.config.Configuration.DATABASE;
import static emu.grasscutter.config.Configuration.GAME_OPTIONS;
import static emu.grasscutter.config.Configuration.GAME_INFO;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.database.DatabaseHelper;
import emu.grasscutter.database.DatabaseManager;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.game.GameSessionManager;
import emu.grasscutter.server.packet.recv.HandlerPlayerLoginReq;
import java.net.InetSocketAddress;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bson.Document;

/**
 * TEST ONLY: actual post-auth world-login serialization to an in-process recording sink.
 * Not native client, authentication, KCP wire delivery, or synthetic StoryPlayer readiness.
 * Call only in a dedicated, fully bootstrapped test JVM with a fresh owned walk database.
 */
final class StoryWalkPostAuthLoginProbe {
    static final String SCOPE = "POST_AUTH_LOGIN_SERIALIZATION";
    private static final List<String> REQUIRED_ORDER = List.of(
            "PacketPlayerDataNotify",
            "PacketStoreWeightLimitNotify",
            "PacketPlayerStoreNotify",
            "PacketAvatarDataNotify",
            "PacketQuestListNotify",
            "PacketPlayerEnterSceneNotify",
            "PacketPlayerLevelRewardUpdateNotify",
            "PacketPlayerLoginRsp");

    record Write(String packetClass, int requestedOpcode, int writes, long bytes) {
        boolean delivered() { return requestedOpcode > 0 && writes == 1 && bytes > 0; }
    }

    record Result(Player player, RecordingSession session, List<Write> writes) {}

    /** Packet metadata only, never retaining payloads, credentials, session keys or text. */
    static final class RecordingSession extends GameSession {
        private static final class Attempt {
            final String packetClass;
            final int opcode;
            int frames;
            long bytes;
            Attempt(BasePacket packet) {
                packetClass = packet.getClass().getSimpleName();
                opcode = packet.getOpcode();
            }
        }

        private final ArrayList<Write> writes = new ArrayList<>();
        private final ArrayDeque<Attempt> active = new ArrayDeque<>();
        private boolean closed;
        private int unattributedWrites;

        RecordingSession(GameServer server) {
            super(server);
        }

        void attachRecordingSink() {
            onConnected(new GameSessionManager.KcpTunnel() {
                @Override public InetSocketAddress getAddress() {
                    return new InetSocketAddress("127.0.0.1", 1);
                }
                @Override public void writeData(byte[] bytes) {
                    synchronized (RecordingSession.this) {
                        if (closed) throw new IllegalStateException("recording sink closed");
                        var attempt = active.peek();
                        if (attempt == null) {
                            unattributedWrites++;
                            throw new IllegalStateException("unattributed transport write");
                        }
                        if (bytes == null || bytes.length == 0) {
                            throw new IllegalStateException("empty serialized frame");
                        }
                        attempt.frames++;
                        attempt.bytes += bytes.length;
                    }
                }
                @Override public void close() {
                    synchronized (RecordingSession.this) { closed = true; }
                }
                @Override public int getSrtt() { return 0; }
            });
        }

        @Override public synchronized void send(BasePacket packet) {
            var attempt = new Attempt(packet);
            active.push(attempt);
            try {
                // The exact production serializer, rewrite, event and encryption path.
                // An attempt or caught exception with no write does NOT count.
                super.send(packet);
            } finally {
                active.pop();
                writes.add(new Write(attempt.packetClass, attempt.opcode,
                        attempt.frames, attempt.bytes));
            }
        }

        synchronized List<Write> writes() { return List.copyOf(writes); }
        synchronized boolean sinkClosed() { return closed; }
        synchronized int unattributedWrites() { return unattributedWrites; }
    }

    /** No writes before the actual datastore and its namespace reservation are verified. */
    private static void requireDedicatedOwnedDatabase(String database, String reservation) {
        if (!"1".equals(System.getenv("GRASSCUTTER_STORY_POST_AUTH_PROBE"))) {
            throw new IllegalStateException("explicit post-auth probe opt-in required");
        }
        var strict = StoryWalkStrictPolicy.configure("1", "prologue", "30602", null);
        strict.requireDedicatedDatabase(System.getenv("GRASSCUTTER_STORY_STRICT_DB_PORT"),
                DATABASE.game.connectionUri, DATABASE.server.connectionUri);
        if (database == null || !database.matches("grasscutter_storywalk_[a-f0-9]{32}")
                || reservation == null || reservation.isBlank()
                || !database.equals(DATABASE.game.collection)
                || !database.equals(DATABASE.server.collection)) {
            throw new IllegalStateException("not an owned fresh walk database");
        }
        if (DatabaseManager.getGameDatastore() == null
                || DatabaseManager.getAccountDatastore() == null
                || !database.equals(DatabaseManager.getGameDatastore().getDatabase().getName())
                || !database.equals(DatabaseManager.getAccountDatastore().getDatabase().getName())) {
            throw new IllegalStateException("actual datastore mismatch");
        }
        var db = DatabaseManager.getGameDatabase();
        var marker = db.getCollection("storywalk_reservation")
                .find(new Document("_id", "reserved")).first();
        if (marker == null || !reservation.equals(marker.getString("owner"))) {
            throw new IllegalStateException("reservation ownership not proved");
        }
        if (db.getCollection("accounts").countDocuments() != 0
                || db.getCollection("players").countDocuments() != 0) {
            throw new IllegalStateException("probe refuses any pre-existing player/account");
        }
    }

    /**
     * Auth is an explicit excluded boundary: a legitimate disposable account is inserted using
     * the game's own DB service, but token/dispatch/cryptographic handshake is NOT exercised.
     * This marks WAITING_FOR_LOGIN to enter the handler, never marks ACTIVE or login readiness.
     * Native character selection is excluded: use existing auto-born config in isolated JVM.
     * Caller owns teardown (stop JVM, await writes, preserve evidence; only owned DB cleanup).
     */
    static Result run(GameServer server, String database, String reservation) throws Exception {
        requireDedicatedOwnedDatabase(database, reservation);
        if (server == null || server != Grasscutter.getGameServer()
                || !server.getPlayers().isEmpty()) {
            throw new IllegalStateException("real isolated bootstrap singleton required");
        }
        if (GAME_INFO.isShowPacketPayload) {
            throw new IllegalStateException("probe refuses payload logging");
        }
        if (GAME_OPTIONS.newAccountIntro.enabled) {
            throw new IllegalStateException("auto-born profile required; native intro excluded");
        }
        var session = new RecordingSession(server);
        session.attachRecordingSink();
        var accountName = "qalogin" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        var account = DatabaseHelper.createAccount(accountName);
        if (account == null || account.isBanned()) {
            throw new IllegalStateException("synthetic account creation failed");
        }
        session.setAccount(account);
        var player = new Player(session);
        DatabaseHelper.generatePlayerUid(player,
                DatabaseHelper.getNextPlayerId(account.getReservedPlayerUid()));
        session.setPlayer(player);
        player.loadFromDatabase();
        if (player.hasSentLoginPackets() || player.getAvatars().getAvatarCount() != 0
                || session.getPlayer() != player || session.getAccount() != account) {
            throw new IllegalStateException("unexpected non-fresh post-auth fixture");
        }
        // Explicit setup of the POST_AUTH boundary, not pretending GetPlayerTokenReq ran.
        session.setState(GameSession.SessionState.WAITING_FOR_LOGIN);
        // An empty protobuf default payload contains no fabricated native character/handoff data.
        try {
            new HandlerPlayerLoginReq().handle(session, new byte[0], new byte[0]);
        } finally {
            // Include partial writes if the handler throws; still no packet payloads.
            System.out.println(SCOPE + " writes=" + session.writes());
        }
        var evidence = session.writes();
        if (!player.hasSentLoginPackets()
                || session.getState() != GameSession.SessionState.ACTIVE
                || session.sinkClosed() || session.unattributedWrites() != 0
                || player.getWorld() == null || player.getAvatars().getAvatarCount() == 0
                || server.getPlayers().get(player.getUid()) != player) {
            throw new IllegalStateException("genuine world-login state incomplete");
        }
        requireOrderedWrites(evidence, REQUIRED_ORDER);
        return new Result(player, session, evidence);
    }

    /** Required sends must have produced frames in sequence, not merely attempted. */
    static void requireOrderedWrites(List<Write> evidence, List<String> required) {
        int next = 0;
        for (var write : evidence) {
            if (!required.contains(write.packetClass())) continue;
            if (!write.delivered()) {
                throw new IllegalStateException("required send did not produce one frame: " + write);
            }
            if (next < required.size() && required.get(next).equals(write.packetClass())) next++;
        }
        if (next != required.size()) {
            throw new IllegalStateException("missing/out-of-order required frame " + required.get(next));
        }
    }
}
