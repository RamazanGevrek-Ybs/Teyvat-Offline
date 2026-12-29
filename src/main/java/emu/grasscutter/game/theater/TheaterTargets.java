package emu.grasscutter.game.theater;

import emu.grasscutter.data.excels.theater.RoleCombatExtraLevelTargetData;
import java.util.*;

/** Counts what the extra targets of an act ask for. */
final class TheaterTargets {
    /** What the client's abilities call for everything they count. */
    static final String CALL = "SLC_RoleCombatET_PROCESS_";

    private static final String ABILITY = "LevelEntity_RoleCombat_Bonus_";
    private static final String VALUE = "SGV_RoleCombatET_";

    private static final String REACTION = "Trigger_Element";
    private static final String ATTACK = "Kill_Monster_WithAttackCond";
    private static final String STATE = "Kill_Monster_WithMonsterCond";
    private static final String SKILL = "Use_Skill";
    private static final String LIFE = "Avatar_HP_Keep";
    private static final String FROZEN = "Avatar_Frozen_Time";
    private static final String HURT = "Never_Be_Hurt";

    private static final List<String> REACTIONS =
            List.of(
                    "Swirl", "Crystallize", "Explode", "Stream", "Melt", "Burning", "Shock",
                    "Superconductor", "Overdose", "Freeze", "Overgrow");
    private static final List<String> ATTACKS =
            List.of(
                    "Elemental_Burst", "NormalAttack", "Elemental_Art", "ExtraAttack",
                    "FallingAttack");
    private static final List<String> STATES = List.of("Freeze", "Shock", "Overdose");

    /** The targets number the first state with 6, the ability with 1. */
    private static final int FIRST_STATE = 6;

    private static final List<String> SKILLS = List.of("Elemental_Art", "Elemental_Burst");

    private final List<RoleCombatExtraLevelTargetData> targets;
    private final Map<String, Integer> counts = new HashMap<>();
    private final Set<String> abilities = new LinkedHashSet<>();
    private final Map<String, Float> values = new LinkedHashMap<>();

    TheaterTargets(List<RoleCombatExtraLevelTargetData> targets) {
        this.targets = targets;
        for (var target : targets) {
            switch (String.valueOf(target.getType())) {
                case "TRIGGER_ELEMENT_REACTION" -> {
                    for (int kind : kinds(target)) {
                        var name = REACTIONS.get(kind - 1);
                        this.watch("TriggerElementReaction_" + name, REACTION + "_" + name);
                    }
                }
                case "KILL_MONSTER_BY_SPECIFIC_ATTACK" -> {
                    for (int kind : kinds(target))
                        this.watch("KillingByAttackTags_" + ATTACKS.get(kind - 1), ATTACK);
                }
                case "KILL_MONSTER_IN_SPECIFIC_STATE" -> {
                    for (int kind : kinds(target))
                        this.watch(
                                "KillingOnAbilityState_" + STATES.get(kind - FIRST_STATE), STATE);
                }
                case "USE_SKILL" ->
                        this.watch("UseSkill_" + SKILLS.get(number(target, 0) - 1), SKILL);
                case "KEEP_TEAM_HP" -> {
                    this.watch("SustainHP", LIFE);
                    this.values.put(
                            "SGV_RoleCombat_Bonus_SustainHP", number(target, 0) / 100f);
                }
                case "FROZEN_TIMES" -> this.watch("GetIntoAbilityState_Freeze", FROZEN);
                case "NO_DAMAGE" -> this.watch("AvoidHurtedByMonsters", HURT);
                default -> {}
            }
        }
    }

    private void watch(String ability, String value) {
        this.abilities.add(ABILITY + ability);
        this.values.put(VALUE + value, 1f);
    }

    /** "{1,3}": one of these counts. */
    private static List<Integer> kinds(RoleCombatExtraLevelTargetData target) {
        var list = target.getDescParamList().get(0).replaceAll("[{} ]", "");
        if (list.isEmpty()) return List.of();
        return Arrays.stream(list.split(",")).map(Integer::parseInt).toList();
    }

    private static int number(RoleCombatExtraLevelTargetData target, int index) {
        return Integer.parseInt(target.getDescParamList().get(index));
    }

    /** Team abilities that count for the targets. */
    Collection<String> abilities() {
        return this.abilities;
    }

    /** The values that switch them on. */
    Map<String, Float> values() {
        return this.values;
    }

    /** One of the abilities has seen something. */
    synchronized void count(String call, int kind) {
        if (call.startsWith(CALL))
            this.counts.merge(call.substring(CALL.length()) + kind, 1, Integer::sum);
    }

    private int counted(String call, List<Integer> kinds) {
        return kinds.stream().mapToInt(k -> this.counts.getOrDefault(call + k, 0)).sum();
    }

    /** The most enemies any target asks for, 0 without such a target. */
    int kills() {
        return this.targets.stream()
                .filter(t -> "KILL_MONSTER".equals(t.getType()) && kinds(t).isEmpty())
                .mapToInt(t -> number(t, 1))
                .max()
                .orElse(0);
    }

    /** The time of the star, 0 when it is something else. */
    int seconds() {
        return this.targets.stream()
                .filter(t -> t.getType() != null && t.getType().matches("TIME(V2)?"))
                .mapToInt(t -> number(t, 0))
                .max()
                .orElse(0);
    }

    /** Targets that ask for a special behaviour of a boss are not counted yet. */
    synchronized boolean isReached(
            RoleCombatExtraLevelTargetData target, int seconds, int kills, int guardLife) {
        if (target.getType() == null) return false;
        return switch (target.getType()) {
            case "TIME", "TIMEV2" -> seconds <= number(target, 0);
            case "KILL_MONSTER" -> kinds(target).isEmpty() && kills >= number(target, 1);
            case "PROTECT_TARGET_HP_REMAIN" -> guardLife >= number(target, 0);
            case "TRIGGER_ELEMENT_REACTION" ->
                    this.counted(REACTION, kinds(target)) >= number(target, 1);
            case "KILL_MONSTER_BY_SPECIFIC_ATTACK" ->
                    this.counted(ATTACK, kinds(target)) >= number(target, 1);
            case "KILL_MONSTER_IN_SPECIFIC_STATE" ->
                    this.counted(
                                    STATE,
                                    kinds(target).stream().map(k -> k - FIRST_STATE + 1).toList())
                            >= number(target, 1);
            case "USE_SKILL" ->
                    this.counted(SKILL, List.of(number(target, 0))) >= number(target, 1);
            case "KEEP_TEAM_HP" -> this.counted(LIFE, List.of(0)) == 0;
            case "FROZEN_TIMES" -> this.counted(FROZEN, List.of(0)) < number(target, 0);
            case "NO_DAMAGE" -> this.counted(HURT, List.of(0)) == 0;
            default -> false;
        };
    }
}
