package emu.grasscutter.game.theater;

import dev.morphia.annotations.Entity;
import emu.grasscutter.data.excels.theater.RoleCombatFightRuleData;
import emu.grasscutter.data.excels.theater.RoleCombatLevelData;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import lombok.Getter;
import lombok.Setter;

/** One run through the Imaginarium Theater, saved with the player. */
@Entity
@Getter
public class TheaterRun {
    /** How many acts a character can play. */
    public static final int VIGOR = 2;

    static final int FIGHTERS = 4;

    private int scheduleId;
    private int difficultyId;
    private int actCount;
    private int act = 1;
    @Setter private int levelId;
    private int coin;
    private List<Member> members = new ArrayList<>();
    private List<Integer> wonLevels = new ArrayList<>();
    private List<Integer> fighters = new ArrayList<>();

    /** For every won act: 1 when its star was won, and its seconds. */
    private List<Integer> stars = new ArrayList<>();

    private List<Integer> seconds = new ArrayList<>();

    /** The act is won and the next one is not drawn yet. */
    private boolean settling;

    /** What the act that was just won has changed, to take it back when it is played again. */
    private List<Integer> lastFighters = new ArrayList<>();

    private int lastCoins;

    /** The next act is on the table already, but the last one can still be played again. */
    private boolean movedOn;

    private int lastMarked;
    private List<Integer> lastEffects = new ArrayList<>();

    /** Between two acts: the events are on the table until the next fight is chosen. */
    private boolean choosing;

    private List<Event> events = new ArrayList<>();

    /** The event that is open, or -1. */
    private int openEvent = -1;

    private int resets;
    private boolean freeMysteryTaken;
    private List<Integer> blessings = new ArrayList<>();
    private List<Integer> mysteries = new ArrayList<>();

    /** Brilliant blessings: the steps and the blessings taken in them, and the common level. */
    private List<Integer> buildTags = new ArrayList<>();

    private List<Integer> builds = new ArrayList<>();
    @Setter private int blessingLevel;

    /** Special guests of the season among the troupe. */
    @Setter private List<Integer> guests = new ArrayList<>();

    /** Playing the coming act with this character brings more flowers. */
    @Setter private int marked;

    /** Effects of mysteries for the whole run and for the coming act. */
    private List<Integer> lastingEffects = new ArrayList<>();

    private List<Integer> actEffects = new ArrayList<>();

    /** The Arcana challenges of the hardest difficulty. */
    @Setter(lombok.AccessLevel.PACKAGE)
    private List<Arcana> arcanas = new ArrayList<>();

    /** The level of the Arcana challenge that is played instead of the act, or 0. */
    private int arcanaLevel;

    /** The casts of the won acts, in their order. */
    private List<Cast> casts = new ArrayList<>();

    /** Fantastical Flowers paid for events. */
    private int usedCoin;

    /** All vigor used in this run, also when it was restored later. */
    private int usedVigor;

    /** Who can join the troupe after the act that was just won. */
    private List<Integer> candidates = new ArrayList<>();

    /** A chosen character; it can only fight once it has joined the troupe. */
    @Entity
    @Getter
    public static class Member {
        private int avatarId;
        private boolean joined;
        private int used;

        /** The trial character that stands in for one the player does not own, or 0. */
        @Setter(lombok.AccessLevel.PACKAGE)
        private int trialId;

        /** The friend whose character this is, or 0. */
        @Setter(lombok.AccessLevel.PACKAGE)
        private int friendId;

        Member() {}

        Member(int avatarId, boolean joined) {
            this.avatarId = avatarId;
            this.joined = joined;
        }
    }

    /** Who played a fight, and what they did in it; all lists have the same order. */
    @Entity
    @Getter
    static class Cast {
        private List<Integer> avatars = new ArrayList<>();
        private List<Integer> dealt = new ArrayList<>();
        private List<Integer> kills = new ArrayList<>();
        private List<Integer> taken = new ArrayList<>();
        private int seconds;

        Cast() {}

        Cast(List<Integer> avatars, Map<Integer, TheaterScore> scores, int seconds) {
            this.avatars = new ArrayList<>(avatars);
            this.seconds = seconds;
            for (int id : avatars) {
                var score = scores.getOrDefault(id, new TheaterScore());
                this.dealt.add((int) score.dealt);
                this.kills.add(score.kills);
                this.taken.add((int) score.taken);
            }
        }
    }

    /** An extra fight beside the acts, open from some used vigor on until it is won. */
    @Entity
    @Getter
    static class Arcana {
        private int levelId;
        /** The vigor the troupe must have used before. */
        private int vigor;

        private int monsterLevel;
        private int card;
        private boolean won;
        private boolean star;
        private Cast cast;

        Arcana() {}

        Arcana(int levelId, int vigor, int monsterLevel, int card) {
            this.levelId = levelId;
            this.vigor = vigor;
            this.monsterLevel = monsterLevel;
            this.card = card;
        }
    }

    /** One event; its cards are drawn when it is opened. */
    @Entity
    @Getter
    static class Event {
        private int kind;
        private int subKind;
        private int tag;
        private int cost;

        /** How many cards there are to choose from. */
        private int count;

        @Setter private int redraws;

        /** Ids of characters, blessings or mysteries. */
        private List<Integer> cards = new ArrayList<>();

        Event() {}

        Event(int kind, int subKind, int tag, int cost, int count) {
            this.kind = kind;
            this.subKind = subKind;
            this.count = count;
            this.tag = tag;
            this.cost = cost;
        }
    }

    TheaterRun() {}

    TheaterRun(
            int scheduleId,
            int difficultyId,
            int actCount,
            int coin,
            int resets,
            Collection<Integer> opening,
            Collection<Integer> cast) {
        this.scheduleId = scheduleId;
        this.difficultyId = difficultyId;
        this.actCount = actCount;
        this.coin = coin;
        this.resets = resets;
        opening.forEach(id -> members.add(new Member(id, true)));
        cast.forEach(id -> members.add(new Member(id, false)));
    }

    Member member(int avatarId) {
        return members.stream().filter(m -> m.avatarId == avatarId).findFirst().orElse(null);
    }

    /** Puts up to four characters with vigor left on the stage; false when one cannot play. */
    boolean setFighters(List<Integer> avatarIds) {
        if (this.settling
                || this.choosing
                || avatarIds.isEmpty()
                || avatarIds.size() > FIGHTERS
                || avatarIds.stream().distinct().count() != avatarIds.size()) return false;
        for (int id : avatarIds) {
            var member = this.member(id);
            if (member == null || !member.joined || member.used >= VIGOR) return false;
        }
        this.fighters = new ArrayList<>(avatarIds);
        return true;
    }

    /** The acts whose star was won. */
    List<Integer> starActs() {
        var acts = new ArrayList<Integer>();
        for (int i = 0; i < this.stars.size(); i++) if (this.stars.get(i) > 0) acts.add(i + 1);
        return acts;
    }

    int totalSeconds() {
        return this.seconds.stream().mapToInt(s -> s).sum()
                + this.wonArcanaList().stream()
                        .filter(a -> a.cast != null)
                        .mapToInt(a -> a.cast.seconds)
                        .sum();
    }

    List<Arcana> wonArcanaList() {
        return this.arcanas.stream().filter(Arcana::isWon).toList();
    }

    /** The casts of all fights, the acts first. */
    List<Cast> allCasts() {
        var all = new ArrayList<>(this.casts);
        this.wonArcanaList().stream()
                .map(Arcana::getCast)
                .filter(Objects::nonNull)
                .forEach(all::add);
        return all;
    }

    /** The character with the most of something over all fights, as id and number; null for none. */
    Map.Entry<Integer, Integer> best(Function<Cast, List<Integer>> what) {
        var sums = new LinkedHashMap<Integer, Integer>();
        for (var cast : this.allCasts())
            for (int i = 0; i < cast.avatars.size(); i++)
                sums.merge(cast.avatars.get(i), what.apply(cast).get(i), TheaterRun::add);
        return sums.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .max(Map.Entry.comparingByValue())
                .orElse(null);
    }

    private static int add(int a, int b) {
        return (int) Math.min(Integer.MAX_VALUE, (long) a + b);
    }

    /** The vigor all fighters have left together. */
    int teamVigor() {
        return this.fighters.stream().mapToInt(id -> VIGOR - this.member(id).used).sum();
    }

    /** The act was won: the fighters lose vigor, and somebody of the main cast can join. */
    void winAct(int coins, boolean star, int seconds, Map<Integer, TheaterScore> scores) {
        var cast = new Cast(this.fighters, scores, seconds);
        if (this.isArcana()) {
            var arcana = this.arcana();
            arcana.won = true;
            arcana.star = star;
            arcana.cast = cast;
        } else {
            this.casts.add(cast);
            this.wonLevels.add(this.levelId);
            this.stars.add(star ? 1 : 0);
            this.seconds.add(seconds);
        }
        this.fighters.forEach(id -> this.member(id).used++);
        this.usedVigor += this.fighters.size();
        this.lastFighters = this.fighters;
        this.fighters = new ArrayList<>();
        this.coin += coins;
        this.lastCoins = coins;
        this.settling = true;
    }

    /** Plays the act that was just won again: vigor and coins are as before it. */
    boolean restartAct() {
        if (!this.settling && !this.movedOn) return false;
        if (this.movedOn) {
            this.endChoosing();
            this.act--;
            this.levelId = this.wonLevels.get(this.wonLevels.size() - 1);
            this.marked = this.lastMarked;
            this.actEffects = new ArrayList<>(this.lastEffects);
        }
        if (this.isArcana()) {
            this.arcana().won = false;
            this.arcana().cast = null;
        } else {
            if (!this.casts.isEmpty()) this.casts.remove(this.casts.size() - 1);
            this.wonLevels.remove(this.wonLevels.size() - 1);
            // A run from before stars were counted has fewer entries.
            if (!this.stars.isEmpty()) this.stars.remove(this.stars.size() - 1);
            if (!this.seconds.isEmpty()) this.seconds.remove(this.seconds.size() - 1);
        }
        this.lastFighters.forEach(id -> this.member(id).used--);
        this.usedVigor -= this.lastFighters.size();
        this.lastFighters = new ArrayList<>();
        this.coin -= this.lastCoins;
        this.lastCoins = 0;
        this.candidates = new ArrayList<>();
        this.settling = false;
        return true;
    }

    /** Offers characters of the main cast that have not joined yet. */
    void offer(int count, IntUnaryOperator random) {
        var free = new ArrayList<>(members.stream().filter(m -> !m.joined).toList());
        this.candidates = new ArrayList<>();
        while (!free.isEmpty() && this.candidates.size() < count)
            this.candidates.add(free.remove(random.applyAsInt(free.size())).avatarId);
    }

    /** One of the offered characters joins; false when it was not offered. */
    boolean join(int avatarId) {
        if (!this.settling || !this.candidates.contains(avatarId)) return false;
        this.member(avatarId).joined = true;
        this.candidates = new ArrayList<>();
        return true;
    }

    /** Nobody is left to join: the next act comes at once, until something in it is chosen. */
    void moveOn() {
        int marked = this.marked;
        var effects = this.actEffects;
        this.nextAct();
        this.lastMarked = marked;
        this.lastEffects = effects;
        this.movedOn = true;
    }

    /** On to the next act; its fight still has to be drawn. */
    void nextAct() {
        this.settling = false;
        this.candidates = new ArrayList<>();
        this.actEffects = new ArrayList<>();
        this.marked = 0;
        this.act++;
        this.choosing = true;
        this.freeMysteryTaken = false;
        this.events = new ArrayList<>();
        this.openEvent = -1;
    }

    /** Also right after an Arcana challenge: the client then goes straight back to the events. */
    boolean isShowingEvents() {
        return this.choosing || this.isArcana() && this.settling;
    }

    boolean isArcana() {
        return this.arcanaLevel != 0;
    }

    private Arcana arcana() {
        return this.arcanas.stream()
                .filter(a -> a.levelId == this.arcanaLevel)
                .findFirst()
                .orElseThrow();
    }

    /** The Arcana challenges that can be chosen now, whatever act comes next. */
    List<Arcana> openArcanas() {
        return this.arcanas.stream()
                .filter(a -> !a.won && this.usedVigor >= a.vigor)
                .toList();
    }

    int wonArcanas() {
        return this.wonArcanaList().size();
    }

    /** The fight that is played, or was just won: the act's, or the Arcana challenge's. */
    int playedLevelId() {
        if (this.movedOn) return this.wonLevels.get(this.wonLevels.size() - 1);
        return this.isArcana() ? this.arcanaLevel : this.levelId;
    }

    /** Plays an Arcana challenge; the events of the act stay on the table. */
    boolean startArcana(Arcana arcana) {
        if (!this.choosing || this.openEvent >= 0 || !this.openArcanas().contains(arcana))
            return false;
        this.movedOn = false;
        this.arcanaLevel = arcana.levelId;
        this.choosing = false;
        return true;
    }

    /** Back to the events, whether the Arcana challenge was won or left. */
    void endArcana() {
        this.arcanaLevel = 0;
        this.settling = false;
        this.fighters = new ArrayList<>();
        this.candidates = new ArrayList<>();
        this.choosing = true;
    }

    /** The next fight was chosen; the other events are gone. */
    void endChoosing() {
        this.movedOn = false;
        this.choosing = false;
        this.events = new ArrayList<>();
        this.openEvent = -1;
    }

    void setEvents(List<Event> events) {
        this.events = new ArrayList<>(events);
        this.openEvent = -1;
    }

    /** Pays for an event and opens it; false when it cannot be opened. */
    boolean open(int index) {
        if (!this.choosing || this.openEvent >= 0) return false;
        if (index < 0 || index >= this.events.size()) return false;
        int cost = this.events.get(index).getCost();
        if (cost > this.coin) return false;
        this.movedOn = false;
        this.coin -= cost;
        this.usedCoin += cost;
        this.openEvent = index;
        return true;
    }

    Event opened() {
        return this.openEvent < 0 ? null : this.events.get(this.openEvent);
    }

    void changeCoin(int by) {
        this.coin = Math.max(0, this.coin + by);
    }

    boolean useReset() {
        if (!this.choosing || this.openEvent >= 0 || this.resets <= 0) return false;
        this.movedOn = false;
        this.resets--;
        return true;
    }

    void addResets(int count) {
        this.resets += count;
    }

    void takeBuild(int tag, int build) {
        this.buildTags.add(tag);
        this.builds.add(build);
        this.blessingLevel++;
    }

    void takeFreeMystery() {
        this.freeMysteryTaken = true;
    }

    List<Member> waiting() {
        return this.members.stream().filter(m -> !m.joined).toList();
    }

    void join(Member member) {
        member.joined = true;
    }

    void restoreVigor(Member member, int amount) {
        member.used = Math.max(0, member.used - amount);
    }

    /** An exhausted character goes back to those who can join, with full vigor. */
    void recall(Member member) {
        member.used = 0;
        member.joined = false;
    }

    boolean isFinished() {
        return this.wonLevels.size() >= this.actCount;
    }

    /**
     * Draws the fight of an act.
     *
     * @param random returns a number from 0 up to, but not including, its argument
     */
    static int drawLevel(
            RoleCombatFightRuleData rule,
            Collection<RoleCombatLevelData> levels,
            IntUnaryOperator random) {
        var groups =
                rule.getTagGroups().stream().filter(g -> !g.getTagList().isEmpty()).toList();
        int total =
                groups.stream()
                        .mapToInt(RoleCombatFightRuleData.TagGroup::getWeight)
                        .sum();
        if (total <= 0) return 0;
        int roll = random.applyAsInt(total);
        for (var group : groups) {
            roll -= group.getWeight();
            if (roll >= 0) continue;
            var fights =
                    levels.stream()
                            .filter(l -> group.getTagList().contains(l.getTag()))
                            .mapToInt(RoleCombatLevelData::getLevelId)
                            .sorted()
                            .toArray();
            return fights.length == 0 ? 0 : fights[random.applyAsInt(fights.length)];
        }
        return 0;
    }
}
