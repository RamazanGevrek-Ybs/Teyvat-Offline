package emu.grasscutter.game.quest;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.server.packet.recv.HandlerEnterSceneReadyReq;
import emu.grasscutter.server.packet.recv.HandlerSceneInitFinishReq;
import emu.grasscutter.server.packet.recv.HandlerEnterSceneDoneReq;
import emu.grasscutter.server.packet.recv.HandlerPostEnterSceneReq;
import java.util.Arrays;
import java.util.List;

/**
 * TEST ONLY. Isolated main fixture, not part of normal Gradle tests or the legacy strict walker.
 * Fresh automatic birth and real server scene handshake, then bounded observation of AQ35104.
 * Never reports plot complete or sends a synthetic completion, even through a real handler.
 */
public final class StoryWalkRealPrologueBoundaryFixture {
    static final String SCOPE = "FRESH_POST_AUTH_SERVER_PROLOGUE_BOUNDARY";
    static final int BLOCKED_EXIT = 2;

    private static int port(String name) {
        String value = System.getenv(name);
        if (value == null || !value.matches("[1-9][0-9]{0,4}")) {
            throw new IllegalStateException("explicit dedicated port required: " + name);
        }
        int number = Integer.parseInt(value);
        if (number < 1024 || number > 65535 || number == 27017) {
            throw new IllegalStateException("invalid dedicated port: " + name);
        }
        return number;
    }

    /** Config-only guards must run before reservation, bootstrap or socket/DB writes. */
    private static String preflight() {
        if (!"1".equals(System.getenv("GRASSCUTTER_REAL_PROLOGUE_BOUNDARY"))
                || !"1".equals(System.getenv("GRASSCUTTER_STORY_POST_AUTH_PROBE"))) {
            throw new IllegalStateException("explicit isolated prologue and post-auth opt-ins required");
        }
        // Initialize Grasscutter.config first, as in the proven dungeon fixture.
        var config = Grasscutter.config;
        var strict = StoryWalkStrictPolicy.configure("1", "prologue", "35104", null);
        strict.requireDedicatedDatabase(System.getenv("GRASSCUTTER_STORY_STRICT_DB_PORT"),
                config.databaseInfo.game.connectionUri, config.databaseInfo.server.connectionUri);
        int mongoPort = port("GRASSCUTTER_STORY_STRICT_DB_PORT");
        int httpPort = port("GRASSCUTTER_REAL_PROLOGUE_HTTP_PORT");
        int gamePort = port("GRASSCUTTER_REAL_PROLOGUE_GAME_PORT");
        if (httpPort == gamePort || httpPort == mongoPort || gamePort == mongoPort
                || httpPort == 8088 || gamePort == 22101
                || !"127.0.0.1".equals(config.server.http.bindAddress)
                || !"127.0.0.1".equals(config.server.game.bindAddress)
                || config.server.http.bindPort != httpPort
                || config.server.game.bindPort != gamePort
                || !"HYBRID".equals(config.server.runMode.name())
                || config.server.http.webConsole.enabled
                || config.server.game.enableConsole
                || config.server.game.gameOptions.newAccountIntro.enabled
                || !config.server.game.gameOptions.questing.enabled) {
            throw new IllegalStateException("isolated loopback HYBRID auto-born quest profile required");
        }
        String name = config.databaseInfo.game.collection;
        if (name == null || !name.matches("grasscutter_storywalk_[a-f0-9]{32}")
                || !name.equals(config.databaseInfo.server.collection)) {
            throw new IllegalStateException("fresh owned walk namespace required");
        }
        return name;
    }

    private static void enterInitialScene(StoryWalkPostAuthLoginProbe.Result result) throws Exception {
        var player = result.player();
        var session = result.session();
        var scene = player.getScene();
        int token = player.getEnterSceneToken();
        if (scene == null || token == 0) throw new IllegalStateException("no actual initial entry token");
        int baseline = session.writes().size();
        new HandlerEnterSceneReadyReq().handle(session, new byte[0], new byte[0]);
        new HandlerSceneInitFinishReq().handle(session, new byte[0],
                SceneInitFinishReq.newBuilder().setEnterSceneToken(token).build().toByteArray());
        new HandlerEnterSceneDoneReq().handle(session, new byte[0],
                EnterSceneDoneReq.newBuilder().setEnterSceneToken(token).build().toByteArray());
        new HandlerPostEnterSceneReq().handle(session, new byte[0],
                PostEnterSceneReq.newBuilder().setEnterSceneToken(token).build().toByteArray());
        var all = session.writes();
        var writes = all.subList(baseline, all.size());
        StoryWalkPostAuthLoginProbe.requireOrderedWrites(writes, List.of(
                "PacketEnterScenePeerNotify", "PacketEnterSceneReadyRsp",
                "PacketSceneInitFinishRsp", "PacketEnterSceneDoneRsp", "PacketPostEnterSceneRsp"));
        if (player.getSceneLoadState() != SceneLoadState.LOADED
                || player.getScene() != scene
                || !player.hasAcknowledgedPostEntry(scene, token)) {
            throw new IllegalStateException("initial real scene handshake incomplete");
        }
        System.out.println(SCOPE + " INITIAL_SCENE_HANDSHAKE_PASS writes=" + writes.size()
                + " scene=" + scene.getId());
    }

    private static StoryWalkRealPrologueBoundaryPolicy.Step observe(GameQuest step) {
        if (step == null) return null;
        var data = step.getQuestData();
        var conditions = data == null || data.getFinishCond() == null
                ? List.<StoryWalkRealPrologueBoundaryPolicy.Condition>of()
                : data.getFinishCond().stream().map(cond ->
                        new StoryWalkRealPrologueBoundaryPolicy.Condition(
                                String.valueOf(cond.getType()),
                                cond.getParam() == null ? List.of()
                                        : Arrays.stream(cond.getParam()).boxed().toList()))
                        .toList();
        return new StoryWalkRealPrologueBoundaryPolicy.Step(
                step.getMainQuestId(), step.getSubQuestId(), String.valueOf(step.getState()), conditions);
    }

    public static void main(String[] args) {
        int exit = 1;
        try {
            String database = preflight();
            // This atomically fails if database already exists; this fixture never drops anything.
            String reservation = StoryWalkSnapshot.reserveWalkDatabase(database);
            Grasscutter.main(new String[0]);
            var result = StoryWalkPostAuthLoginProbe.run(
                    Grasscutter.getGameServer(), database, reservation);
            enterInitialScene(result);
            var quests = result.player().getQuestManager();
            // Bound polling only. No direct addQuest/triggerEvent/finish/forced flags/level edits.
            long end = System.nanoTime() + 10_000_000_000L;
            StoryWalkRealPrologueBoundaryPolicy.Step step;
            StoryWalkRealPrologueBoundaryPolicy.Status status;
            do {
                quests.flushPendingEvents();
                step = observe(quests.getQuestById(35104));
                status = StoryWalkRealPrologueBoundaryPolicy.evaluate(step);
                if (status != StoryWalkRealPrologueBoundaryPolicy.Status.WAIT_FOR_BOOTSTRAP) break;
                Thread.sleep(100);
            } while (System.nanoTime() < end);
            System.out.println(SCOPE + " status=" + status + " step=" + step
                    + " explicitQuestActions=0 forcedCompletions=0 seededSteps=0"
                    + " actualClientVerified=false actualAuthVerified=false"
                    + " fullStoryVerified=false");
            // Even if a server step is observed finished, first bounded probe is not traversal
            // acceptance. Always report a boundary/non-pass distinct from errors (exit 1).
            exit = BLOCKED_EXIT;
        } catch (Throwable e) {
            e.printStackTrace();
        } finally {
            // Existing application shutdown hook handles the isolated JVM. No DB drop here.
            System.exit(exit);
        }
    }
}
