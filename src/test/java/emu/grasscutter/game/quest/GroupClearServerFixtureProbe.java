package emu.grasscutter.game.quest;

import emu.grasscutter.game.entity.EntityMonster;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestContent;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.game.world.Scene;
import java.util.*;
import java.util.function.BooleanSupplier;

import static emu.grasscutter.game.quest.GroupClearProbePolicy.*;

/**
 * Focused server test adapter. Reads actual scene state without loading or refreshing any group.
 * Optional one-death fixture requires an explicitly enabled, socket-free, one-player test scene.
 * No quest event is fabricated; the real EntityMonster.onDeath/QuestManager path must execute.
 */
public final class GroupClearServerFixtureProbe {
    private GroupClearServerFixtureProbe() {}

    public record DeathResult(
            Snapshot before, Snapshot after, int selectedEntity, boolean questActiveBefore,
            boolean questFinishedAfter, boolean questBarrierConfirmed, boolean terminalWaveConfirmed,
            Outcome outcome) {}

    /** Call on the isolated scene's test-owning thread when no concurrent refresh is underway. */
    public static Snapshot observe(Scene scene, int groupId) {
        if (scene == null || groupId <= 0) {
            return new Snapshot(0, groupId, false, false, false, false, 0, false,
                    Set.of(), Set.of(), Map.of(), Map.of(), Set.of(), null);
        }
        var scripts = scene.getScriptManager();
        if (scripts == null) {
            return new Snapshot(scene.getId(), groupId, false, false, false, false, 0, false,
                    Set.of(), Set.of(), Map.of(), Map.of(), Set.of(), null);
        }
        // Pure lookup of already loaded instance: getGroupById would mutate/load the scene.
        var instance = scripts.getGroupInstanceById(groupId);
        var group = instance == null ? null : instance.getLuaGroup();
        int suiteId = instance == null ? 0 : instance.getActiveSuiteId();
        var suite = group != null && group.suites != null && suiteId > 0
                ? group.getSuiteByIndex(suiteId) : null;
        var authored = new TreeSet<Integer>();
        if (group != null && group.monsters != null) authored.addAll(group.monsters.keySet());
        var suiteAuthored = new TreeSet<Integer>();
        if (suite != null && suite.monsters != null) suiteAuthored.addAll(suite.monsters);
        var living = new TreeMap<Integer,Integer>();
        var dead = new TreeMap<Integer,Integer>();
        for (var entity : scene.getEntities().values()) {
            if (!(entity instanceof EntityMonster) || entity.getGroupId() != groupId) continue;
            (entity.isDead() ? dead : living).put(entity.getId(), entity.getConfigId());
        }
        var recordedDead = instance == null || instance.getDeadEntities() == null
                ? Set.<Integer>of() : Set.copyOf(instance.getDeadEntities());
        Boolean predicate = scripts.isClearedGroupMonsters(groupId);
        return new Snapshot(scene.getId(), groupId, scripts.isInitAttempted(), scripts.isInit(),
                instance != null, group != null && group.monsters != null, suiteId,
                suite != null && suite.monsters != null,
                authored, suiteAuthored, living, dead, recordedDead, predicate);
    }

    /**
     * Exactly one known living monster is killed through Scene.killEntity in a disposable test
     * fixture (not combat simulation). Caller supplies a terminal-wave oracle derived separately
     * from authorized fixture script/conditions; the oracle may NOT just say the entity list is
     * empty. It is evaluated after real entity death and queued quest-event barrier.
     */
    public static DeathResult killOneInIsolatedFixture(
            Scene scene, Player fixture, GameQuest quest, int expectedGroup, int entityId,
            BooleanSupplier independentlyConfirmedTerminalWave) {
        Objects.requireNonNull(scene);
        Objects.requireNonNull(fixture);
        Objects.requireNonNull(quest);
        Objects.requireNonNull(independentlyConfirmedTerminalWave);
        // Never admit a real online session or multi-player scene; this is intentionally opt-in.
        if (!"1".equals(System.getenv("GRASSCUTTER_GROUP_DEATH_PROBE"))
                || fixture.getSession() == null || fixture.getSession().isConnected()
                || scene.getHost() != fixture || scene.getPlayers().size() != 1
                || scene.getPlayers().get(0) != fixture || fixture.getScene() != scene
                || quest.getOwner() != fixture) {
            throw new IllegalStateException("death probe requires explicit socket-free one-player isolated fixture");
        }
        // Restrict positive assertions to unambiguous single clear-group objectives.
        var data = quest.getQuestData();
        var conds = data == null ? null : data.getFinishCond();
        if (conds == null || conds.size() != 1
                || conds.get(0).getType() != QuestContent.QUEST_CONTENT_CLEAR_GROUP_MONSTER
                || conds.get(0).getParam() == null || conds.get(0).getParam().length == 0
                || conds.get(0).getParam()[0] != expectedGroup) {
            throw new IllegalArgumentException("death probe only accepts matching single clear-group condition");
        }
        Snapshot before = observe(scene, expectedGroup);
        boolean active = quest.getState() == QuestState.QUEST_STATE_UNFINISHED;
        Outcome readiness = active
                ? checkSelectedTarget(before, expectedGroup, entityId) : Outcome.BLOCKED_QUEST_NOT_ACTIVE;
        if (readiness != Outcome.READY_REAL_MONSTER_FIXTURE)
            return new DeathResult(before, before, entityId, active, false, false, false, readiness);
        var target = scene.getEntities().get(entityId);
        if (!(target instanceof EntityMonster) || target.getGroupId() != expectedGroup || target.isDead()) {
            return new DeathResult(before, observe(scene, expectedGroup), entityId, active,
                    false, false, false, Outcome.REJECT_WRONG_GROUP_OR_TARGET);
        }
        // Use actual engine death path (including scene removal and Lua event), never trigger
        // QUEST_CONTENT_CLEAR_GROUP_MONSTER or alter quest state ourselves.
        // TestWorld.TestScene overrides this method and MUST NOT be passed.
        if (scene.getClass() != Scene.class)
            throw new IllegalArgumentException("death probe requires actual Scene, not an overridden kill fixture");
        scene.killEntity(target, 0);
        boolean barrier = true;
        try {
            fixture.getQuestManager().flushPendingEvents();
        } catch (QuestManager.QuestEventsPendingException e) {
            barrier = false;
        }
        Snapshot after = observe(scene, expectedGroup);
        boolean finished = quest.getState() == QuestState.QUEST_STATE_FINISHED;
        boolean terminal = barrier && after.livingMonsterEntities().isEmpty()
                && independentlyConfirmedTerminalWave.getAsBoolean();
        // Do not certify a stale empty wave if a script changed the scene while its terminal
        // condition was checked. A changing observation is a blocker until stable.
        Snapshot checked = observe(scene, expectedGroup);
        if (!checked.equals(after)) {
            terminal = false;
            after = checked;
            finished = quest.getState() == QuestState.QUEST_STATE_FINISHED;
        }
        Outcome result = classifyAfter(before, after, expectedGroup, entityId,
                active, finished, barrier, terminal);
        return new DeathResult(before, after, entityId, active, finished, barrier, terminal, result);
    }
}
