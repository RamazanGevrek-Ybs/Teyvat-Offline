package emu.grasscutter.game.quest;

import java.util.*;

/**
 * Opt-in acceptance for explicitly requested Story Walk targets. A passing result describes
 * simulated quest-chain progress only; the Story Walk does not connect a real game client.
 * This class has no server or resource dependencies.
 */
final class StoryWalkStrictPolicy {
    private static final Set<String> KNOWN = Set.of("done", "forced", "unplayable", "seeded");

    enum Status {
        DISCOVERY_ONLY,
        PASS_SIMULATED_TARGETS,
        FAIL_ACTION_ERRORS,
        BLOCKED_FIXTURE,
        FAIL_INVALID_EVIDENCE,
        FAIL_TAINTED_JOURNAL,
        FAIL_UNREACHED_TARGETS
    }

    record Result(
            boolean strict,
            Status status,
            List<Integer> requested,
            List<Integer> missing,
            Map<Integer, String> tainted,
            List<Integer> invalid,
            Map<String, Integer> counts,
            int actionErrors,
            int blockedFixtureActions) {
        boolean passed() {
            return status == Status.PASS_SIMULATED_TARGETS;
        }

        /** Stable evidence keys for build/story-walk-from.json; not a live-client certificate. */
        Map<String, Object> asMap() {
            var result = new LinkedHashMap<String, Object>();
            result.put("strict", strict);
            result.put("status", status.name());
            result.put("requested", requested);
            result.put("missing", missing);
            result.put("tainted", tainted);
            result.put("invalid", invalid);
            result.put("counts", counts);
            result.put("actionErrors", actionErrors);
            result.put("blockedFixtureActions", blockedFixtureActions);
            result.put("actualClientVerified", false);
            return result;
        }
    }

    private final boolean enabled;
    private final SortedSet<Integer> targets;

    private StoryWalkStrictPolicy(boolean enabled, SortedSet<Integer> targets) {
        this.enabled = enabled;
        this.targets = Collections.unmodifiableSortedSet(new TreeSet<>(targets));
    }

    static StoryWalkStrictPolicy configure(
            String strict, String from, String csv, String save) {
        boolean enabled;
        if (strict == null || strict.isBlank() || strict.equals("0")) {
            enabled = false;
        } else if (strict.equals("1")) {
            enabled = true;
        } else {
            throw new IllegalArgumentException("GRASSCUTTER_STORY_STRICT must be 0 or 1");
        }
        var ids = new TreeSet<Integer>();
        if (!enabled) {
            if (csv != null && !csv.isBlank()) {
                throw new IllegalArgumentException("strict targets supplied but strict mode not enabled");
            }
            return new StoryWalkStrictPolicy(false, ids);
        }
        if (from == null || !from.trim().equalsIgnoreCase("prologue")) {
            throw new IllegalArgumentException("strict walk must start from a fresh prologue, no seed/snapshot");
        }
        if (save != null && !save.isBlank()) {
            throw new IllegalArgumentException("strict walk does not save or replace snapshots");
        }
        if (csv == null || csv.isBlank()) {
            throw new IllegalArgumentException("strict walk requires explicit comma-separated positive subquest target IDs");
        }
        for (String token : csv.split(",", -1)) {
            if (!token.trim().matches("[1-9][0-9]*")) {
                throw new IllegalArgumentException("invalid strict subquest target ID");
            }
            int id = Integer.parseInt(token.trim());
            if (!ids.add(id)) throw new IllegalArgumentException("duplicate strict subquest target ID");
        }
        return new StoryWalkStrictPolicy(true, ids);
    }

    /**
     * A strict walk must explicitly name a dedicated non-default loopback MongoDB port, and
     * both configured datastores must match it exactly. This is a configuration guard (not an
     * external proof that another process is absent). The caller must start an isolated instance.
     */
    void requireDedicatedDatabase(String port, String gameUri, String serverUri) {
        if (!enabled) return;
        if (port == null || !port.matches("[1-9][0-9]{0,4}")) {
            throw new IllegalArgumentException("strict walk requires dedicated loopback MongoDB port");
        }
        int number = Integer.parseInt(port);
        if (number < 1024 || number > 65535 || number == 27017) {
            throw new IllegalArgumentException("strict walk refuses default/invalid MongoDB port");
        }
        String expected = "mongodb://127.0.0.1:" + number;
        if (!expected.equals(gameUri) || !expected.equals(serverUri)) {
            throw new IllegalArgumentException("strict walk requires matching explicit unauthenticated loopback test-only MongoDB URIs");
        }
    }

    boolean enabled() {
        return enabled;
    }

    Result evaluate(Map<Integer, String> journal, int actionErrors) {
        return evaluate(journal, actionErrors, 0);
    }

    Result evaluate(Map<Integer, String> journal, int actionErrors, int blockedFixtureActions) {
        Objects.requireNonNull(journal);
        if (actionErrors < 0 || blockedFixtureActions < 0)
            throw new IllegalArgumentException("negative error or blocker count");
        var counts = new TreeMap<String, Integer>();
        KNOWN.forEach(kind -> counts.put(kind, 0));
        counts.put("invalid", 0);
        var tainted = new TreeMap<Integer, String>();
        var invalid = new TreeSet<Integer>();
        for (var entry : journal.entrySet()) {
            Integer id = entry.getKey();
            String how = entry.getValue();
            if (id == null || id <= 0 || how == null || !KNOWN.contains(how)) {
                counts.merge("invalid", 1, Integer::sum);
                // Null is not a valid story step; use no fabricated ID in the list.
                if (id != null) invalid.add(id);
                continue;
            }
            counts.merge(how, 1, Integer::sum);
            if (!how.equals("done")) tainted.put(id, how);
        }
        var missing = new ArrayList<Integer>();
        for (int id : targets) {
            if (!"done".equals(journal.get(id))) missing.add(id);
        }
        Status status;
        if (!enabled) status = Status.DISCOVERY_ONLY;
        else if (actionErrors > 0) status = Status.FAIL_ACTION_ERRORS;
        else if (blockedFixtureActions > 0) status = Status.BLOCKED_FIXTURE;
        else if (counts.get("invalid") > 0) status = Status.FAIL_INVALID_EVIDENCE;
        else if (!tainted.isEmpty()) status = Status.FAIL_TAINTED_JOURNAL;
        else if (!missing.isEmpty()) status = Status.FAIL_UNREACHED_TARGETS;
        else status = Status.PASS_SIMULATED_TARGETS;
        return new Result(
                enabled,
                status,
                List.copyOf(targets),
                List.copyOf(missing),
                Collections.unmodifiableMap(tainted),
                List.copyOf(invalid),
                Collections.unmodifiableMap(counts),
                actionErrors,
                blockedFixtureActions);
    }

    /** Stop on success or an already observed blocker, never advance to obtain a false PASS. */
    boolean shouldStop(Map<Integer, String> journal, int actionErrors) {
        return shouldStop(journal, actionErrors, 0);
    }

    boolean shouldStop(Map<Integer, String> journal, int actionErrors, int blockedFixtureActions) {
        if (!enabled) return false;
        return evaluate(journal, actionErrors, blockedFixtureActions).status() != Status.FAIL_UNREACHED_TARGETS;
    }
}
