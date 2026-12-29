package emu.grasscutter.game.quest;

import java.util.*;

/** Evidence classification for one actual server death fixture. No event or game mutations. */
public final class GroupClearProbePolicy {
    private GroupClearProbePolicy() {}

    public enum Outcome {
        READY_REAL_MONSTER_FIXTURE,
        BLOCKED_NO_SCENE,
        BLOCKED_SCRIPT_INIT_PENDING,
        BLOCKED_SCRIPT_UNAVAILABLE,
        BLOCKED_GROUP_UNLOADED,
        BLOCKED_GROUP_METADATA,
        BLOCKED_SUITE_METADATA,
        BLOCKED_EMPTY_OR_UNSPAWNED,
        BLOCKED_UNAUTHORED_ENTITIES,
        BLOCKED_UNKNOWN_CLEAR_PREDICATE,
        BLOCKED_NO_QUEST_EVENT_BARRIER,
        BLOCKED_TERMINAL_WAVE_UNCONFIRMED,
        BLOCKED_SCENE_OR_GROUP_CHANGED,
        BLOCKED_QUEST_NOT_ACTIVE,
        REJECT_WRONG_GROUP_OR_TARGET,
        FAIL_LIVING_MONSTER_BUT_CLEAR,
        FAIL_KILLED_ENTITY_STILL_LIVING,
        FAIL_PREMATURE_QUEST_COMPLETION,
        FAIL_TERMINAL_CLEAR_PREDICATE,
        FAIL_LAST_DEATH_NO_QUEST_PROGRESS,
        PARTIAL_WAVE_OBSERVED,
        PASS_SERVER_DEATH_TRANSITION
    }

    /**
     * Entity maps are entityId -> configId. Authored IDs are metadata, not spawn evidence.
     * activeSuiteId zero or suiteMetadata=false means cannot infer a playable wave.
     * clearPredicate is the pinned server read-only predicate; null means unavailable.
     */
    public record Snapshot(
            int sceneId, int groupId, boolean initAttempted, boolean scriptInitialized,
            boolean groupLoaded, boolean groupMetadata, int activeSuiteId, boolean suiteMetadata,
            Set<Integer> authoredMonsterConfigs, Set<Integer> activeSuiteMonsterConfigs,
            Map<Integer,Integer> livingMonsterEntities, Map<Integer,Integer> deadMonsterEntities,
            Set<Integer> recordedDeadConfigs, Boolean clearPredicate) {
        public Snapshot {
            authoredMonsterConfigs = Collections.unmodifiableSet(new TreeSet<>(authoredMonsterConfigs));
            activeSuiteMonsterConfigs = Collections.unmodifiableSet(new TreeSet<>(activeSuiteMonsterConfigs));
            livingMonsterEntities = Collections.unmodifiableMap(new TreeMap<>(livingMonsterEntities));
            deadMonsterEntities = Collections.unmodifiableMap(new TreeMap<>(deadMonsterEntities));
            recordedDeadConfigs = Collections.unmodifiableSet(new TreeSet<>(recordedDeadConfigs));
        }
    }

    public static Outcome classifyBefore(Snapshot s) {
        Objects.requireNonNull(s);
        if (s.sceneId() <= 0 || s.groupId() <= 0) return Outcome.BLOCKED_NO_SCENE;
        if (!s.initAttempted()) return Outcome.BLOCKED_SCRIPT_INIT_PENDING;
        if (!s.scriptInitialized()) return Outcome.BLOCKED_SCRIPT_UNAVAILABLE;
        if (!s.groupLoaded()) return Outcome.BLOCKED_GROUP_UNLOADED;
        if (!s.groupMetadata()) return Outcome.BLOCKED_GROUP_METADATA;
        if (s.activeSuiteId() <= 0 || !s.suiteMetadata()) return Outcome.BLOCKED_SUITE_METADATA;
        if (s.livingMonsterEntities().isEmpty()) return Outcome.BLOCKED_EMPTY_OR_UNSPAWNED;
        if (!s.authoredMonsterConfigs().containsAll(s.livingMonsterEntities().values()))
            return Outcome.BLOCKED_UNAUTHORED_ENTITIES;
        if (s.clearPredicate() == null) return Outcome.BLOCKED_UNKNOWN_CLEAR_PREDICATE;
        if (s.clearPredicate()) return Outcome.FAIL_LIVING_MONSTER_BUT_CLEAR;
        return Outcome.READY_REAL_MONSTER_FIXTURE;
    }

    /** Check target selection before any mutation. An unrelated group's death is not a clear event. */
    public static Outcome checkSelectedTarget(Snapshot before, int expectedGroup, int entityId) {
        if (before.groupId() != expectedGroup || !before.livingMonsterEntities().containsKey(entityId))
            return Outcome.REJECT_WRONG_GROUP_OR_TARGET;
        return classifyBefore(before);
    }

    /**
     * The only PASS requires a genuinely selected living entity removed/dead, observed quest event
     * barrier, independently confirmed terminal wave and an active-to-finished quest transition.
     * Empty/unloaded group's raw clear predicate cannot prove a death. Later scripted waves that
     * are not settled must be blocked, not treated as successes or as last-death bugs.
     */
    public static Outcome classifyAfter(
            Snapshot before, Snapshot after, int expectedGroup, int killedEntity,
            boolean questWasActive, boolean questFinishedAfter, boolean questBarrierConfirmed,
            boolean terminalWaveConfirmed) {
        if (!questWasActive) return Outcome.BLOCKED_QUEST_NOT_ACTIVE;
        Outcome readiness = checkSelectedTarget(before, expectedGroup, killedEntity);
        if (readiness != Outcome.READY_REAL_MONSTER_FIXTURE) return readiness;
        if (!questBarrierConfirmed) return Outcome.BLOCKED_NO_QUEST_EVENT_BARRIER;
        if (after.sceneId() != before.sceneId() || after.groupId() != before.groupId()
                || !after.scriptInitialized() || !after.groupLoaded() || !after.groupMetadata()
                || after.activeSuiteId() <= 0 || !after.suiteMetadata())
            return Outcome.BLOCKED_SCENE_OR_GROUP_CHANGED;
        if (after.livingMonsterEntities().containsKey(killedEntity))
            return Outcome.FAIL_KILLED_ENTITY_STILL_LIVING;
        if (!after.livingMonsterEntities().isEmpty()) {
            if (Boolean.TRUE.equals(after.clearPredicate()))
                return Outcome.FAIL_LIVING_MONSTER_BUT_CLEAR;
            return questFinishedAfter ? Outcome.FAIL_PREMATURE_QUEST_COMPLETION
                    : Outcome.PARTIAL_WAVE_OBSERVED;
        }
        if (!terminalWaveConfirmed) return Outcome.BLOCKED_TERMINAL_WAVE_UNCONFIRMED;
        if (after.clearPredicate() == null) return Outcome.BLOCKED_UNKNOWN_CLEAR_PREDICATE;
        if (!after.clearPredicate()) return Outcome.FAIL_TERMINAL_CLEAR_PREDICATE;
        return questFinishedAfter ? Outcome.PASS_SERVER_DEATH_TRANSITION
                : Outcome.FAIL_LAST_DEATH_NO_QUEST_PROGRESS;
    }
}
