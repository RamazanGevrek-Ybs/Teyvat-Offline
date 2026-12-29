package emu.grasscutter.game.theater;

import emu.grasscutter.game.theater.TheaterFights.Mode;
import java.util.ArrayList;
import java.util.List;

/** In which order the enemies of a fight come. */
final class TheaterWaves {
    /** Fights with fewer marked enemies than this mark some of the escorts, too. */
    private static final int MIN_BOUNTIES = 3;

    /** From this many enemies on they have to come faster. */
    private static final int CROWD = 24;

    /** The marked enemies of a wave come first; without marked ones all of them count. */
    record Wave(List<Integer> bounties, List<Integer> others) {
        int size() {
            return this.bounties.size() + this.others.size();
        }
    }

    private final Mode mode;
    private final List<Wave> waves;
    private final int threshold;
    private int next;

    /**
     * @param starKills enemies to defeat for the star, 0 when it is something else
     */
    TheaterWaves(Mode mode, List<List<Integer>> waves, int starKills) {
        this.mode = mode;
        this.waves =
                mode == Mode.BOUNTY
                        ? bounties(waves)
                        : waves.stream().map(w -> new Wave(List.of(), w)).toList();
        this.threshold = starKills >= CROWD ? 4 : this.isEndless() ? 1 : 0;
    }

    /** Strong enemies stand alone or in pairs in the tables: those are the marked ones. */
    private static List<Wave> bounties(List<List<Integer>> waves) {
        var strong = waves.stream().filter(w -> w.size() <= 2).toList();
        var crowds = waves.stream().filter(w -> w.size() > 2).toList();
        if (crowds.isEmpty()) return strong.stream().map(w -> new Wave(w, List.of())).toList();

        var marked = new ArrayList<Integer>();
        strong.forEach(marked::addAll);
        var result = new ArrayList<Wave>();
        for (int i = 0; result.size() + marked.size() < MIN_BOUNTIES; i++) {
            var crowd = crowds.get(i % crowds.size());
            result.add(new Wave(crowd.subList(0, 1), crowd.subList(1, crowd.size())));
        }
        for (int id : marked)
            result.add(new Wave(List.of(id), crowds.get(result.size() % crowds.size())));
        return result;
    }

    private boolean isEndless() {
        return this.mode == Mode.HOLD || this.mode == Mode.MANY;
    }

    int total() {
        return this.waves.stream().mapToInt(Wave::size).sum();
    }

    int bounties() {
        return this.waves.stream().mapToInt(w -> w.bounties().size()).sum();
    }

    /** Whether the next wave comes with so many enemies left. */
    boolean isDue(int alive, int bountiesAlive) {
        if (!this.isEndless() && this.next >= this.waves.size()) return false;
        if (this.mode == Mode.BOUNTY) return bountiesAlive == 0;
        int last = this.next == 0 ? 0 : this.waves.get((this.next - 1) % this.waves.size()).size();
        // A strong enemy does not get company while it is still standing.
        return alive <= (last > 2 || this.threshold > 1 ? this.threshold : 0);
    }

    Wave next() {
        return this.waves.get(this.next++ % this.waves.size());
    }
}
