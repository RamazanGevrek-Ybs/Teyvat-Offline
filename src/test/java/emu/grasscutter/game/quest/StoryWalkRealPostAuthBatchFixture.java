package emu.grasscutter.game.quest;

import static com.mongodb.client.model.Projections.include;
import static emu.grasscutter.config.Configuration.DATABASE;
import static emu.grasscutter.config.Configuration.GAME_INFO;
import static emu.grasscutter.config.Configuration.GAME_OPTIONS;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.database.DatabaseHelper;
import emu.grasscutter.database.DatabaseManager;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerEnterSceneDoneReq;
import emu.grasscutter.server.packet.recv.HandlerEnterSceneReadyReq;
import emu.grasscutter.server.packet.recv.HandlerPlayerLoginReq;
import emu.grasscutter.server.packet.recv.HandlerPostEnterSceneReq;
import emu.grasscutter.server.packet.recv.HandlerSceneInitFinishReq;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadPoolExecutor;
import org.bson.Document;

/**
 * Test-only batch with exact account ownership and sequential logout barriers.
 * The original StoryWalkPostAuthLoginProbe.run and its zero-account gate remain unchanged.
 */
public final class StoryWalkRealPostAuthBatchFixture {
    private static final String SCOPE = "POST_AUTH_SERVER_BATCH_SIMULATED_SCENE";
    private static final java.util.concurrent.atomic.AtomicBoolean BOOT_ATTEMPTED =
            new java.util.concurrent.atomic.AtomicBoolean();
    private static final List<String> LOGIN_ORDER = List.of(
            "PacketPlayerDataNotify", "PacketStoreWeightLimitNotify", "PacketPlayerStoreNotify",
            "PacketAvatarDataNotify", "PacketQuestListNotify", "PacketPlayerEnterSceneNotify",
            "PacketPlayerLevelRewardUpdateNotify", "PacketPlayerLoginRsp");
    private static final List<String> SCENE_ORDER = List.of(
            "PacketEnterScenePeerNotify", "PacketEnterSceneReadyRsp", "PacketSceneInitFinishRsp",
            "PacketEnterSceneDoneRsp", "PacketPostEnterSceneRsp");

    enum ScenarioScope { FRESH_LOGIN_SCENE, SEEDED_MECHANIC }

    @FunctionalInterface
    interface Scenario {
        void run(Player player, StoryWalkPostAuthLoginProbe.RecordingSession session) throws Exception;
    }

    static final class Batch {
        private final GameServer server;
        private final String database;
        private final String reservation;
        private final StoryWalkBatchOwnershipPolicy ledger = new StoryWalkBatchOwnershipPolicy();

        private Batch(GameServer server, String database, String reservation) {
            this.server = server;
            this.database = database;
            this.reservation = reservation;
            requireDatabase();
        }

        private void requireDatabase() {
            if (!"1".equals(System.getenv("GRASSCUTTER_REAL_POST_AUTH_BATCH"))
                    || !"1".equals(System.getenv("GRASSCUTTER_STORY_POST_AUTH_PROBE"))) {
                throw new IllegalStateException("explicit batch and post-auth opt-ins required");
            }
            StoryWalkStrictPolicy.configure("1", "prologue", "35104", null)
                    .requireDedicatedDatabase(System.getenv("GRASSCUTTER_STORY_STRICT_DB_PORT"),
                            DATABASE.game.connectionUri, DATABASE.server.connectionUri);
            if (database == null || !database.matches("grasscutter_storywalk_[a-f0-9]{32}")
                    || reservation == null || reservation.isBlank()
                    || !database.equals(DATABASE.game.collection)
                    || !database.equals(DATABASE.server.collection)
                    || DatabaseManager.getGameDatastore() == null
                    || DatabaseManager.getAccountDatastore() == null
                    || !database.equals(DatabaseManager.getGameDatastore().getDatabase().getName())
                    || !database.equals(DatabaseManager.getAccountDatastore().getDatabase().getName())
                    || server == null || server != Grasscutter.getGameServer()) {
                throw new IllegalStateException("batch datastore or server mismatch");
            }
            var owner = DatabaseManager.getGameDatabase().getCollection("storywalk_reservation")
                    .find(new Document("_id", "reserved")).first();
            if (owner == null || !reservation.equals(owner.getString("owner"))) {
                throw new IllegalStateException("batch reservation not proved");
            }
            if (GAME_INFO.isShowPacketPayload || GAME_OPTIONS.newAccountIntro.enabled
                    || !GAME_OPTIONS.questing.enabled) {
                throw new IllegalStateException("isolated auto-born quest profile with no payload logging required");
            }
        }

        private StoryWalkBatchOwnershipPolicy.Inventory inventory() {
            requireDatabase();
            var db = DatabaseManager.getGameDatabase();
            var accounts = new HashMap<String, String>();
            for (var doc : db.getCollection("accounts").find().projection(include("_id", "username"))) {
                var id = doc.getString("_id");
                var username = doc.getString("username");
                if (id == null || username == null || accounts.put(id, username) != null) {
                    throw new IllegalStateException("unexpected account identity");
                }
            }
            var players = new HashMap<Integer, String>();
            for (var doc : db.getCollection("players").find().projection(include("_id", "accountId"))) {
                var uid = doc.getInteger("_id");
                var id = doc.getString("accountId");
                if (uid == null || id == null || players.put(uid, id) != null) {
                    throw new IllegalStateException("unexpected player identity");
                }
            }
            return new StoryWalkBatchOwnershipPolicy.Inventory(
                    accounts, players, server.getPlayers().size());
        }

        /** On any failure the batch is poisoned, so no later account can be started. */
        synchronized void runScenario(String scenarioName, ScenarioScope scenarioScope,
                                      Scenario scenario) throws Exception {
            var scope = java.util.Objects.requireNonNull(scenarioScope);
            java.util.Objects.requireNonNull(scenario);
            StoryWalkPostAuthLoginProbe.RecordingSession session = null;
            Player player = null;
            String accountId = null;
            String username = "qabat" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
            Throwable failed = null;
            try {
                awaitWrites();
                ledger.begin(scenarioName, inventory());
                if (worldSnapshot().stream().anyMatch(world -> world.getPlayerCount() != 0)) {
                    throw new IllegalStateException("batch found a non-empty world");
                }
                session = new StoryWalkPostAuthLoginProbe.RecordingSession(server);
                session.attachRecordingSink();
                var account = DatabaseHelper.createAccount(username);
                if (account == null || account.isBanned()) {
                    throw new IllegalStateException("could not create a unique synthetic account");
                }
                accountId = account.getId();
                session.setAccount(account);
                player = new Player(session);
                DatabaseHelper.generatePlayerUid(player,
                        DatabaseHelper.getNextPlayerId(account.getReservedPlayerUid()));
                session.setPlayer(player);
                player.loadFromDatabase();
                if (player.hasSentLoginPackets() || player.getAvatars().getAvatarCount() != 0
                        || session.getPlayer() != player || session.getAccount() != account) {
                    throw new IllegalStateException("unexpected non-fresh account state");
                }
                // Explicit post-auth boundary only; actual token authentication not exercised.
                session.setState(GameSession.SessionState.WAITING_FOR_LOGIN);
                new HandlerPlayerLoginReq().handle(session, new byte[0], new byte[0]);
                StoryWalkPostAuthLoginProbe.requireOrderedWrites(session.writes(), LOGIN_ORDER);
                if (!player.hasSentLoginPackets() || session.getState() != GameSession.SessionState.ACTIVE
                        || session.sinkClosed() || session.unattributedWrites() != 0
                        || player.getWorld() == null || player.getAvatars().getAvatarCount() == 0
                        || server.getPlayers().size() != 1
                        || server.getPlayers().get(player.getUid()) != player) {
                    throw new IllegalStateException("actual world-login state incomplete");
                }
                int loginWrites = session.writes().size();
                int sceneWrites = enterScene(player, session);
                player.getQuestManager().flushPendingEvents();
                System.out.println(SCOPE + " scenario=" + scenarioName + " scope=" + scope
                        + " loginWrites=" + loginWrites + " sceneWrites=" + sceneWrites
                        + " actualAuthVerified=false actualClientVerified=false");
                // Explicit separately labelled callback; the prototype supplies no quest actions.
                scenario.run(player, session);
                player.getQuestManager().flushPendingEvents();
            } catch (Throwable e) {
                failed = e;
                ledger.poison();
            } finally {
                if (session != null) {
                    // Exactly the normal close callback, including actual Player.onLogout.
                    // The recording sink is not a socket and cannot itself fire the callback.
                    try {
                        session.handleClose();
                        if (session.isConnected() || session.getState() != GameSession.SessionState.INACTIVE
                                || !server.getPlayers().isEmpty()
                                || (player != null && player.getWorld() != null)) {
                            throw new IllegalStateException("actual logout did not detach session/player");
                        }
                        if (player != null) {
                            player.getQuestManager().flushPendingEvents();
                            awaitWorldRelease(player);
                        }
                        awaitWrites();
                    } catch (Throwable cleanup) {
                        ledger.poison();
                        if (failed == null) failed = cleanup;
                        else failed.addSuppressed(cleanup);
                    }
                }
            }
            if (failed != null) {
                System.err.println(SCOPE + " scenario=" + scenarioName + " FAILED"
                        + " attemptedWrites=" + (session == null ? 0 : session.writes().size()));
                if (failed instanceof Exception exception) throw exception;
                throw new IllegalStateException("batch scenario failed", failed);
            }
            try {
                ledger.complete(accountId, username, player.getUid(), inventory());
            } catch (RuntimeException e) {
                ledger.poison();
                throw e;
            }
            System.out.println(SCOPE + " scenario=" + scenarioName
                    + " LOGOUT_AND_OWNERSHIP_VERIFIED expectedAccounts=" + ledger.completedCount()
                    + " expectedPlayers=" + ledger.completedCount() + " activePlayers=0");
        }

        private List<emu.grasscutter.game.world.World> worldSnapshot() {
            var worlds = server.getWorlds();
            synchronized (worlds) { return List.copyOf(worlds); }
        }

        private void awaitWorldRelease(Player player) throws InterruptedException {
            long deadline = System.nanoTime() + 10_000_000_000L;
            do {
                if (worldSnapshot().stream().noneMatch(
                        world -> world.getHost() == player || world.getPlayers().contains(player))) return;
                Thread.sleep(100);
            } while (System.nanoTime() < deadline);
            throw new IllegalStateException("old participant/world not yet released; refusing next scenario");
        }
    }

    private static int enterScene(Player player, StoryWalkPostAuthLoginProbe.RecordingSession session)
            throws Exception {
        var scene = player.getScene();
        int token = player.getEnterSceneToken();
        if (scene == null || token == 0) throw new IllegalStateException("no actual entry token");
        int before = session.writes().size();
        new HandlerEnterSceneReadyReq().handle(session, new byte[0], new byte[0]);
        new HandlerSceneInitFinishReq().handle(session, new byte[0],
                SceneInitFinishReq.newBuilder().setEnterSceneToken(token).build().toByteArray());
        new HandlerEnterSceneDoneReq().handle(session, new byte[0],
                EnterSceneDoneReq.newBuilder().setEnterSceneToken(token).build().toByteArray());
        new HandlerPostEnterSceneReq().handle(session, new byte[0],
                PostEnterSceneReq.newBuilder().setEnterSceneToken(token).build().toByteArray());
        var all = session.writes();
        var frames = all.subList(before, all.size());
        StoryWalkPostAuthLoginProbe.requireOrderedWrites(frames, SCENE_ORDER);
        if (player.getScene() != scene || player.getSceneLoadState() != SceneLoadState.LOADED
                || !player.hasAcknowledgedPostEntry(scene, token)) {
            throw new IllegalStateException("actual scene acknowledgement incomplete");
        }
        return frames.size();
    }

    /** Bounded idle observations, not a crash-durability certificate. Fail closed on timeout. */
    private static void awaitWrites() throws InterruptedException {
        var pools = List.of(DatabaseHelper.getEventExecutor(), DatabaseHelper.getEventExecutorAccount(),
                DatabaseHelper.getEventExecutorItem(),
                DatabaseHelper.getEventExecutorGroup());
        long deadline = System.nanoTime() + 15_000_000_000L;
        int idleSamples = 0;
        do {
            boolean idle = true;
            for (var executor : pools) {
                if (!(executor instanceof ThreadPoolExecutor pool)) {
                    throw new IllegalStateException("cannot inspect actual database write queue");
                }
                if (pool.getActiveCount() != 0 || !pool.getQueue().isEmpty()) idle = false;
            }
            if (idle) {
                if (++idleSamples >= 3) return;
            } else idleSamples = 0;
            Thread.sleep(100);
        } while (System.nanoTime() < deadline);
        throw new IllegalStateException("database write queues did not become idle");
    }

    private static int port(String name) {
        String value = System.getenv(name);
        if (value == null || !value.matches("[1-9][0-9]{0,4}"))
            throw new IllegalStateException("explicit dedicated port required: " + name);
        int number = Integer.parseInt(value);
        if (number < 1024 || number > 65535 || number == 27017)
            throw new IllegalStateException("invalid dedicated port: " + name);
        return number;
    }

    /** Must run before reservation or real bootstrap. */
    private static String preflight() {
        if (!"1".equals(System.getenv("GRASSCUTTER_REAL_POST_AUTH_BATCH"))
                || !"1".equals(System.getenv("GRASSCUTTER_STORY_POST_AUTH_PROBE")))
            throw new IllegalStateException("explicit batch and post-auth opt-ins required");
        var config = Grasscutter.config;
        StoryWalkStrictPolicy.configure("1", "prologue", "35104", null).requireDedicatedDatabase(
                System.getenv("GRASSCUTTER_STORY_STRICT_DB_PORT"),
                config.databaseInfo.game.connectionUri, config.databaseInfo.server.connectionUri);
        int mongo = port("GRASSCUTTER_STORY_STRICT_DB_PORT");
        int http = port("GRASSCUTTER_BATCH_HTTP_PORT");
        int game = port("GRASSCUTTER_BATCH_GAME_PORT");
        if (http == mongo || game == mongo || http == game || http == 8088 || game == 22101
                || !"127.0.0.1".equals(config.server.http.bindAddress)
                || !"127.0.0.1".equals(config.server.game.bindAddress)
                || config.server.http.bindPort != http || config.server.game.bindPort != game
                || !"HYBRID".equals(config.server.runMode.name())
                || config.server.http.webConsole.enabled || config.server.game.enableConsole
                || config.server.game.gameOptions.newAccountIntro.enabled
                || !config.server.game.gameOptions.questing.enabled) {
            throw new IllegalStateException("isolated loopback HYBRID auto-born quest profile required");
        }
        String name = config.databaseInfo.game.collection;
        if (name == null || !name.matches("grasscutter_storywalk_[a-f0-9]{32}")
                || !name.equals(config.databaseInfo.server.collection))
            throw new IllegalStateException("fresh owned walk namespace required");
        return name;
    }

    /** Only creation path: fresh physical namespace reservation before a single real startup. */
    static Batch bootFresh() throws Exception {
        String database = preflight();
        if (Grasscutter.getGameServer() != null || !BOOT_ATTEMPTED.compareAndSet(false, true)) {
            throw new IllegalStateException("batch refuses an already bootstrapped JVM or repeated boot");
        }
        String reservation = StoryWalkSnapshot.reserveWalkDatabase(database);
        Grasscutter.main(new String[0]);
        return new Batch(Grasscutter.getGameServer(), database, reservation);
    }

    public static void main(String[] args) {
        int exit = 1;
        try {
            var batch = bootFresh();
            batch.runScenario("fresh_a", ScenarioScope.FRESH_LOGIN_SCENE, (player, session) -> {});
            batch.runScenario("fresh_b", ScenarioScope.FRESH_LOGIN_SCENE, (player, session) -> {});
            System.out.println(SCOPE + " TWO_SEQUENTIAL_SCENARIOS_PASS auth=false nativeClient=false");
            exit = 0;
        } catch (Throwable e) {
            e.printStackTrace();
        } finally {
            // No DB/snapshot dropping. Isolated JVM normal shutdown hook.
            System.exit(exit);
        }
    }
}
