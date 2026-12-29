package emu.grasscutter.game.theater;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.utils.*;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/** The enemies, the rules and the stage effects of the fights, from the resource pack. */
public final class TheaterFights {
    public static final String FILE = "Server/theater_fights.json";

    enum Mode {
        /** Won with the last enemy. */
        ALL,
        /** Won when the time is over; enemies keep coming and every defeated one shortens it. */
        HOLD,
        /** As many enemies as possible within the time. */
        MANY,
        /** Only the marked enemies count. */
        BOUNTY
    }

    /** How a kind of fight is played. */
    static final class Rule {
        static final Rule DEFAULT = new Rule();

        Mode mode = Mode.ALL;

        /** The display of the client. */
        int challenge = 1;

        /** Time limit, 0 for none. */
        int seconds;

        /** Limit for fights whose star is a time: that many seconds more. */
        int afterTarget;

        int perKill;

        /** With a star for at most so many enemies, each of them takes off more seconds. */
        int fewKills;

        int perKillFew;

        int perKill(int starKills) {
            return starKills > 0 && starKills <= this.fewKills ? this.perKillFew : this.perKill;
        }

        /** The Ley Line Monolith stands in the middle and must not fall. */
        boolean guard;

        int seconds(int starSeconds) {
            return this.afterTarget > 0 && starSeconds > 0
                    ? starSeconds + this.afterTarget
                    : this.seconds;
        }
    }

    /** What a stage effect puts on the enemies, the stage or the team. */
    static final class Effect {
        int affix;

        /** For one enemy of each wave, instead of {@link #affix}. */
        int firstAffix;

        int gadget;
        String teamAbility;

        /** The value that switches the object or the team ability on. */
        String value;

        int after;
        int every;
        int steps = 1;

        /** The share of their health all characters lose each second, for every step. */
        List<Float> drain = List.of();

        /** Every so many seconds all enemies have the health share of the strongest one. */
        int balance;

        int affixFor(boolean first) {
            return first && this.firstAffix > 0 ? this.firstAffix : this.affix;
        }
    }

    private static final class Table {
        private Map<Integer, List<List<Integer>>> fights = Map.of();
        private Map<Integer, Rule> rules = Map.of();
        private Map<Integer, Effect> effects = Map.of();
        private Map<Integer, Integer> guardLife = Map.of();
    }

    private static final class Holder {
        private static final Table TABLE = load();
    }

    private TheaterFights() {}

    private static Table load() {
        try {
            return JsonUtils.loadToClass(FileUtils.getResourcePath(FILE), Table.class);
        } catch (Exception e) {
            Grasscutter.getLogger().warn("Theater: {} is missing: {}", FILE, e.toString());
            return new Table();
        }
    }

    /** The waves of a fight; empty when it is not known. */
    public static List<List<Integer>> waves(int levelId) {
        return Holder.TABLE.fights.getOrDefault(levelId, List.of());
    }

    static Rule rule(int kind) {
        return Holder.TABLE.rules.getOrDefault(kind, Rule.DEFAULT);
    }

    static Stream<Effect> effects(List<Integer> ids) {
        return ids.stream().map(Holder.TABLE.effects::get).filter(Objects::nonNull);
    }

    static int guardLife(int level) {
        return Holder.TABLE.guardLife.getOrDefault(level, 100000);
    }
}
