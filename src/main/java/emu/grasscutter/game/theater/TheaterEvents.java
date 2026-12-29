package emu.grasscutter.game.theater;

import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.theater.RoleCombatBuffData;
import emu.grasscutter.data.excels.theater.RoleCombatBuildTagData;
import emu.grasscutter.data.excels.theater.RoleCombatChanceData;
import emu.grasscutter.data.excels.theater.RoleCombatChanceEffectData;
import emu.grasscutter.game.theater.TheaterRun.Event;
import emu.grasscutter.game.theater.TheaterRun.Member;
import java.util.*;
import java.util.function.IntUnaryOperator;
import java.util.stream.Stream;

/**
 * The events between two acts: companions, blessings and mysteries. Since the third season the
 * blessings are the brilliant ones, which are taken step by step.
 *
 * <p>Which events are drawn, how likely, and what a companion of an element costs are decided by the
 * original server and not known; the other prices, the number of cards and all effects are original.
 */
final class TheaterEvents {
    static final int FIGHT = 1;
    static final int COMPANION = 2;
    static final int BLESSING = 3;
    static final int MYSTERY = 4;
    static final int BUILD = 5;

    /** Companion events: anybody, somebody of an element, or a larger choice for more flowers. */
    static final int RANDOM = 1;

    static final int ELEMENT = 2;
    static final int INVITATION = 3;

    /** A mystery that costs flowers. */
    private static final int RARE = 2;

    private static final int COMPANION_COST = 80;
    private static final int INVITATION_COST = 100;
    private static final int BLESSING_COST = 60;
    private static final int MYSTERY_COST = 40;

    private static final int INVITATION_CARDS = 6;
    private static final int BLESSING_CARDS = 3;
    private static final int MYSTERY_CARDS = 2;

    /** From September 2024 on the seasons have brilliant blessings and another set of mysteries. */
    private static final int SECOND_SET = 5;

    /** The other blessings fit the elements of a season; August 2024 has other ones. */
    private static final int SECOND_SEASON = 4;

    private static final Set<Integer> FIRST_BLESSINGS = Set.of(1, 102, 104, 105, 1001);
    private static final Set<Integer> SECOND_BLESSINGS = Set.of(2, 203, 204, 205, 2001);

    /** Not in use: nothing refers to it. */
    private static final int UNUSED = 999;

    /** Mysteries with other effects are not drawn, they would do nothing. */
    private static final Set<String> KNOWN_EFFECTS =
            Set.of(
                    "AFTER_SELECT_CARD_ADD_AVATAR",
                    "AFTER_SELECT_CARD_ADD_AVATAR_AVAILABLE_COUNT",
                    "AFTER_SELECT_CARD_ADD_BUILD_ALL_SGV_VALUE",
                    "AFTER_SELECT_CARD_ADD_COIN",
                    "AFTER_SELECT_CARD_ADD_CUR_POOL_BUFF",
                    "AFTER_SELECT_CARD_ADD_REFRESH_COUNT",
                    "AFTER_SELECT_CARD_MARK_AVAILABLE_AVATAR",
                    "AFTER_SELECT_CARD_MAY_LOSE_COIN",
                    "AFTER_SELECT_CARD_RECALL_AFFILIATED_CHANCE_CARD",
                    "AFTER_SELECT_CARD_RECALL_UNAVAILABLE_AVATAR",
                    "LEVEL_BEGIN_ADD_PLAYER_ABILITY_GROUP",
                    "LEVEL_END_ADD_COIN",
                    "LEVEL_END_DOUBLE_EXTRA_COIN",
                    "LEVEL_END_SUB_REWARD_COIN",
                    "OPEN_ADD_CARD_CANDIDIATE_NUM",
                    "OPEN_ADD_REFRESH_CANDIDIATE_COUNT",
                    "REFRESH_ADD_AVATAR_CARD_EVENT_CASE",
                    "REFRESH_ADD_CHANCE_CARD_EVENT_CASE",
                    "REFRESH_ADD_COIN",
                    "REFRESH_ADD_QUEUE_SIZE",
                    "REFRESH_CHANGE_CARD_EVENT_CASE_COST",
                    "SELECT_AVATAR_ADD_AVATAR_CANDIDATE_NUM",
                    "SELECT_AVATAR_FORBIDDEN");

    private final TheaterRun run;

    /** The tag of a character's element, as companion events use it. */
    private final IntUnaryOperator elementTag;

    private final int candidates;

    /** The brilliant blessings of the season. */
    private final List<Integer> buildGroups;

    private final Random random;

    TheaterEvents(
            TheaterRun run,
            int candidates,
            List<Integer> buildGroups,
            IntUnaryOperator elementTag,
            Random random) {
        this.run = run;
        this.candidates = candidates;
        this.buildGroups = buildGroups;
        this.elementTag = elementTag;
        this.random = random;
    }

    /** Puts new events on the table: the fight, and one of every other kind. */
    void draw() {
        var events = new ArrayList<Event>();
        events.add(new Event(FIGHT, 0, 0, 0, 0));

        // More places come from a mystery.
        int places = 3 + this.sum("REFRESH_ADD_QUEUE_SIZE", 0, 0);
        // A kind that has nothing left gives its place to the next one.
        for (int i = 0; events.size() <= places && i < places * 3; i++) {
            int kind = COMPANION + i % 3;
            if (kind == COMPANION && !this.run.waiting().isEmpty())
                events.add(this.companion());
            else if (kind == BLESSING && this.isSecondSet())
                this.build(events).ifPresent(events::add);
            else if (kind == BLESSING && !this.freeBlessings().isEmpty())
                events.add(new Event(BLESSING, 0, 0, BLESSING_COST, this.count(BLESSING, BLESSING_CARDS)));
            else if (kind == MYSTERY && !this.freeMysteries().isEmpty())
                events.add(this.mystery());
        }
        this.run.setEvents(events);

        this.run.getLastingEffects().stream()
                .map(GameData.getRoleCombatChanceEffectDataMap()::get)
                .filter(e -> e.getEffectType().equals("REFRESH_ADD_COIN"))
                .filter(e -> this.run.getCoin() == 0)
                .findFirst()
                .ifPresent(e -> {
                    this.run.changeCoin(e.param(0));
                    this.run.getLastingEffects().remove(Integer.valueOf(e.getEffectId()));
                });
    }

    private Event companion() {
        // A mystery makes sure that anybody can come.
        boolean random = this.has("REFRESH_ADD_AVATAR_CARD_EVENT_CASE");
        return switch (random ? RANDOM : 1 + this.random.nextInt(3)) {
            case ELEMENT -> {
                var tags =
                        this.run.waiting().stream()
                                .map(m -> this.elementTag.applyAsInt(m.getAvatarId()))
                                .distinct()
                                .sorted()
                                .toList();
                yield new Event(
                        COMPANION,
                        ELEMENT,
                        this.pick(tags),
                        this.cost(COMPANION, ELEMENT, COMPANION_COST),
                        this.count(COMPANION, this.candidates));
            }
            case INVITATION -> new Event(
                    COMPANION,
                    INVITATION,
                    0,
                    this.cost(COMPANION, INVITATION, INVITATION_COST),
                    this.count(COMPANION, INVITATION_CARDS));
            default -> new Event(
                    COMPANION,
                    RANDOM,
                    0,
                    this.cost(COMPANION, RANDOM, COMPANION_COST),
                    this.count(COMPANION, this.candidates));
        };
    }

    /** The next step of one of the season's blessings that is not on the table yet. */
    private Optional<Event> build(List<Event> events) {
        var steps =
                GameData.getRoleCombatBuildTagDataMap().values().stream()
                        .filter(t -> this.buildGroups.contains(t.getGroup()))
                        .filter(t -> t.getStep() == this.buildStep(t.getGroup()) + 1)
                        .filter(t ->
                                t.getNeededBuildIds().isEmpty()
                                        || t.getNeededBuildIds().stream()
                                                .anyMatch(this.run.getBuilds()::contains))
                        .filter(t -> events.stream().noneMatch(e -> isStep(e, t)))
                        .sorted(Comparator.comparingInt(RoleCombatBuildTagData::getTagId))
                        .toList();
        if (steps.isEmpty()) return Optional.empty();
        var step = this.pick(steps);
        return Optional.of(
                new Event(
                        BUILD,
                        0,
                        step.getTagId(),
                        this.cost(BUILD, 0, step.getCost()),
                        step.getBuildIds().size()));
    }

    private static boolean isStep(Event event, RoleCombatBuildTagData step) {
        return event.getKind() == BUILD && event.getTag() == step.getTagId();
    }

    /** The step a brilliant blessing has reached, 0 when it was not taken yet. */
    int buildStep(int group) {
        return (int)
                this.run.getBuildTags().stream()
                        .map(GameData.getRoleCombatBuildTagDataMap()::get)
                        .filter(t -> t != null && t.getGroup() == group)
                        .count();
    }

    /** Mysteries change the price of a kind of event, or only of one sort of it. */
    private int cost(int kind, int subKind, int cost) {
        return Math.max(
                0,
                cost
                        + this.active("REFRESH_CHANGE_CARD_EVENT_CASE_COST")
                                .filter(e -> e.param(0) == kind)
                                .filter(e -> e.param(2) == 0 || e.param(2) == subKind)
                                .mapToInt(e -> e.param(1))
                                .sum());
    }

    private Event mystery() {
        int count = this.count(MYSTERY, MYSTERY_CARDS);
        var cheap = this.active("REFRESH_ADD_CHANCE_CARD_EVENT_CASE").findFirst();
        if (cheap.isPresent()) {
            var numbers = cheap.get().getParams().get(1).split(",");
            return new Event(MYSTERY, RARE, 0, Integer.parseInt(numbers[2]), count);
        }
        return this.run.isFreeMysteryTaken()
                ? new Event(MYSTERY, RARE, 0, MYSTERY_COST, count)
                : new Event(MYSTERY, 0, 0, 0, count);
    }

    /** Mysteries can add cards to a kind of event. */
    private int count(int kind, int cards) {
        return cards + this.sum("OPEN_ADD_CARD_CANDIDIATE_NUM", kind, 1);
    }

    /** Pays for an event and draws its cards. */
    boolean open(int index) {
        if (!this.run.open(index)) return false;
        var event = this.run.opened();
        event.setRedraws(this.sum("OPEN_ADD_REFRESH_CANDIDIATE_COUNT", event.getKind(), 1));
        this.drawCards(event);
        return true;
    }

    boolean redraw() {
        var event = this.run.opened();
        if (event == null || event.getRedraws() <= 0) return false;
        event.setRedraws(event.getRedraws() - 1);
        this.drawCards(event);
        return true;
    }

    private void drawCards(Event event) {
        var pool = new ArrayList<Integer>();
        switch (event.getKind()) {
            case COMPANION ->
                    this.run.waiting().stream()
                            .map(Member::getAvatarId)
                            .filter(id ->
                                    event.getSubKind() != ELEMENT
                                            || this.elementTag.applyAsInt(id) == event.getTag())
                            .forEach(pool::add);
            case BLESSING -> pool.addAll(this.freeBlessings());
            case MYSTERY -> pool.addAll(this.freeMysteries());
            case BUILD ->
                    pool.addAll(
                            GameData.getRoleCombatBuildTagDataMap()
                                    .get(event.getTag())
                                    .getBuildIds());
            default -> {}
        }
        Collections.shuffle(pool, this.random);
        event.getCards().clear();
        event.getCards().addAll(pool.subList(0, Math.min(event.getCount(), pool.size())));
    }

    /**
     * Takes a card of the open event, then new events come.
     *
     * @return the kind and the id of the card, or null when there is no such card
     */
    int[] take(int index) {
        var event = this.run.opened();
        if (event == null || index < 0 || index >= event.getCards().size()) return null;
        int id = event.getCards().get(index);
        switch (event.getKind()) {
            case COMPANION -> this.run.join(this.run.member(id));
            case BLESSING -> this.run.getBlessings().add(id);
            case BUILD -> this.run.takeBuild(event.getTag(), id);
            case MYSTERY -> {
                this.run.takeFreeMystery();
                this.run.getMysteries().add(id);
                this.apply(GameData.getRoleCombatChanceDataMap().get(id));
            }
            default -> {}
        }
        this.draw();
        return new int[] {event.getKind(), id};
    }

    /** Several effects of one type are the possible outcomes, one of them happens. */
    private void apply(RoleCombatChanceData mystery) {
        var outcomes = new LinkedHashMap<String, List<RoleCombatChanceEffectData>>();
        effects(mystery)
                .filter(e -> !e.needsMarked())
                .forEach(e ->
                        outcomes.computeIfAbsent(e.getEffectType(), k -> new ArrayList<>()).add(e));
        outcomes.values().forEach(list -> this.apply(this.pick(list)));
        effects(mystery)
                .filter(RoleCombatChanceEffectData::needsMarked)
                .forEach(e -> this.run.getActEffects().add(e.getEffectId()));
        // This mystery can come again.
        if (effects(mystery).anyMatch(e -> e.getEffectType().endsWith("_AFFILIATED_CHANCE_CARD")))
            this.run.getMysteries().remove(Integer.valueOf(mystery.getChanceId()));
    }

    private void apply(RoleCombatChanceEffectData e) {
        switch (e.getEffectType()) {
            case "AFTER_SELECT_CARD_ADD_COIN" -> this.run.changeCoin(e.param(0));
            case "AFTER_SELECT_CARD_MAY_LOSE_COIN" -> this.run.changeCoin(-this.run.getCoin());
            case "AFTER_SELECT_CARD_ADD_REFRESH_COUNT" -> this.run.addResets(e.param(0));
            case "AFTER_SELECT_CARD_ADD_AVATAR" ->
                    this.some(this.joining(e), e.param(1)).forEach(this.run::join);
            case "AFTER_SELECT_CARD_ADD_BUILD_ALL_SGV_VALUE" ->
                    this.run.setBlessingLevel(this.run.getBlessingLevel() + e.param(0));
            case "AFTER_SELECT_CARD_MARK_AVAILABLE_AVATAR" ->
                    this.some(this.ready(), 1)
                            .forEach(m -> this.run.setMarked(m.getAvatarId()));
            case "AFTER_SELECT_CARD_RECALL_AFFILIATED_CHANCE_CARD" -> {}
            case "AFTER_SELECT_CARD_ADD_AVATAR_AVAILABLE_COUNT" ->
                    this.some(this.tired(1), e.param(1))
                            .forEach(m -> this.run.restoreVigor(m, e.param(2)));
            case "AFTER_SELECT_CARD_RECALL_UNAVAILABLE_AVATAR" ->
                    this.some(this.tired(TheaterRun.VIGOR), e.param(0)).forEach(this.run::recall);
            case "AFTER_SELECT_CARD_ADD_CUR_POOL_BUFF" ->
                    this.run.getBlessings().addAll(this.some(this.freeBlessings(), e.param(0)));
            default ->
                    (e.isLasting() ? this.run.getLastingEffects() : this.run.getActEffects())
                            .add(e.getEffectId());
        }
    }

    /** What the won act is worth after the mysteries. */
    int actCoins(int act, int targets) {
        if (this.has("LEVEL_END_DOUBLE_EXTRA_COIN")) targets *= 2;
        return Math.max(
                0,
                act
                        + targets
                        + this.sum("LEVEL_END_ADD_COIN", 0, 0)
                        - this.sum("LEVEL_END_SUB_REWARD_COIN", 0, 0));
    }

    /** How many characters are offered after the act. */
    int offered() {
        if (this.has("SELECT_AVATAR_FORBIDDEN")) return 0;
        return this.candidates + this.sum("SELECT_AVATAR_ADD_AVATAR_CANDIDATE_NUM", 0, 0);
    }

    /** Whom a mystery lets join: anybody, or one of the season's special guests. */
    private List<Member> joining(RoleCombatChanceEffectData e) {
        return e.param(0) == 1
                ? this.run.waiting()
                : this.run.waiting().stream()
                        .filter(m -> this.run.getGuests().contains(m.getAvatarId()))
                        .toList();
    }

    private List<Member> ready() {
        return this.run.getMembers().stream()
                .filter(m -> m.isJoined() && m.getUsed() < TheaterRun.VIGOR)
                .toList();
    }

    private List<Member> tired(int used) {
        return this.run.getMembers().stream()
                .filter(m -> m.isJoined() && m.getUsed() >= used)
                .toList();
    }

    private boolean isSecondSet() {
        return this.run.getScheduleId() >= SECOND_SET;
    }

    private List<Integer> freeBlessings() {
        var tags =
                this.run.getScheduleId() == SECOND_SEASON ? SECOND_BLESSINGS : FIRST_BLESSINGS;
        return GameData.getRoleCombatBuffDataMap().values().stream()
                .filter(b -> tags.contains(b.getTag()))
                .map(RoleCombatBuffData::getBuffId)
                .filter(id -> !this.run.getBlessings().contains(id))
                .sorted()
                .toList();
    }

    private List<Integer> freeMysteries() {
        return GameData.getRoleCombatChanceDataMap().values().stream()
                .filter(c -> (c.getChanceId() % 1000 >= 100) == this.isSecondSet())
                .filter(c -> c.getTag() != UNUSED)
                .filter(c -> !this.run.getMysteries().contains(c.getChanceId()))
                .filter(this::isUseful)
                .map(RoleCombatChanceData::getChanceId)
                .sorted()
                .toList();
    }

    private boolean isUseful(RoleCombatChanceData mystery) {
        return effects(mystery).count() == mystery.getEffectList().size()
                && effects(mystery)
                        .allMatch(e -> KNOWN_EFFECTS.contains(e.getEffectType()) && this.can(e));
    }

    private boolean can(RoleCombatChanceEffectData e) {
        return switch (e.getEffectType()) {
            case "AFTER_SELECT_CARD_ADD_AVATAR" -> !this.joining(e).isEmpty();
            case "AFTER_SELECT_CARD_MARK_AVAILABLE_AVATAR" -> !this.ready().isEmpty();
            case "AFTER_SELECT_CARD_ADD_AVATAR_AVAILABLE_COUNT" -> !this.tired(1).isEmpty();
            case "AFTER_SELECT_CARD_RECALL_UNAVAILABLE_AVATAR" ->
                    !this.tired(TheaterRun.VIGOR).isEmpty();
            default -> true;
        };
    }

    private static Stream<RoleCombatChanceEffectData> effects(RoleCombatChanceData mystery) {
        return mystery.getEffectList().stream()
                .map(GameData.getRoleCombatChanceEffectDataMap()::get)
                .filter(Objects::nonNull);
    }

    private Stream<RoleCombatChanceEffectData> active(String type) {
        return Stream.concat(
                        this.run.getLastingEffects().stream(), this.run.getActEffects().stream())
                .map(GameData.getRoleCombatChanceEffectDataMap()::get)
                .filter(e -> e != null && e.getEffectType().equals(type))
                .filter(e ->
                        !e.needsMarked()
                                || this.run.getFighters().contains(this.run.getMarked()));
    }

    private boolean has(String type) {
        return this.active(type).findAny().isPresent();
    }

    /** Adds up a number of the active effects; with a kind only those whose first number is it. */
    private int sum(String type, int kind, int param) {
        return this.active(type)
                .filter(e -> kind == 0 || e.param(0) == kind)
                .mapToInt(e -> e.param(param))
                .sum();
    }

    private <T> T pick(List<T> list) {
        return list.get(this.random.nextInt(list.size()));
    }

    private <T> List<T> some(List<T> list, int count) {
        var copy = new ArrayList<>(list);
        Collections.shuffle(copy, this.random);
        return copy.subList(0, Math.min(count, copy.size()));
    }
}
