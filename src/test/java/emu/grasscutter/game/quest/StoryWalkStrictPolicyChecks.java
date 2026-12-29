package emu.grasscutter.game.quest;

import java.util.*;

/** Dependency-free executable tests; the JUnit adapter calls the exact same harness. */
final class StoryWalkStrictPolicyChecks {
    private static int passed;

    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        passed++;
        System.out.println("PASS: " + name);
    }

    private static boolean rejects(Runnable r) {
        try {
            r.run();
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    private static StoryWalkStrictPolicy strict() {
        // Synthetic IDs for policy checks only, never presented as real quest data.
        return StoryWalkStrictPolicy.configure("1", "prologue", "1,2", null);
    }

    static int run() {
        passed = 0;
        var p = strict();
        var valid = Map.of(1, "done", 2, "done", 3, "done");
        check(p.evaluate(valid, 0).passed(), "simulated targets reached");
        check(!Boolean.TRUE.equals(p.evaluate(valid, 0).asMap().get("actualClientVerified")),
                "actual client never verified");
        check(p.shouldStop(valid, 0), "stop on explicit targets");
        check(!p.shouldStop(Map.of(1, "done"), 0), "continue toward missing target");
        check(p.evaluate(Map.of(1, "done"), 0).missing().equals(List.of(2)),
                "specific missing target");
        check(!p.evaluate(Map.of(), 0).passed(), "empty journal not accepted");
        for (String how : List.of("forced", "unplayable", "seeded")) {
            var tainted = Map.of(1, "done", 2, how);
            check(p.evaluate(tainted, 0).status() == StoryWalkStrictPolicy.Status.FAIL_TAINTED_JOURNAL,
                    "target " + how + " never counts as simulated done");
            check(p.evaluate(tainted, 0).missing().equals(List.of(2)),
                    "target " + how + " remains missing");
            check(p.shouldStop(tainted, 0), "stop on target " + how);
            var other = Map.of(1, "done", 2, "done", 3, how);
            check(!p.evaluate(other, 0).passed(), "non-target " + how + " still taints run");
        }
        check(p.evaluate(valid, 1).status() == StoryWalkStrictPolicy.Status.FAIL_ACTION_ERRORS,
                "action exception fails even when targets reached");
        check(p.shouldStop(valid, 1), "stop on action exception");
        check(p.evaluate(Map.of(1, "done", 2, "made-up"), 0).status()
                == StoryWalkStrictPolicy.Status.FAIL_INVALID_EVIDENCE, "unknown provenance fails");
        var nullEvidence = new HashMap<>(valid);
        nullEvidence.put(null, "done");
        check(p.evaluate(nullEvidence, 0).counts().get("invalid") == 1, "null ID invalid, no fabricated ID");
        check(!p.evaluate(nullEvidence, 0).passed(), "null ID fails");
        var noProvenance = new HashMap<>(valid);
        noProvenance.put(3, null);
        check(!p.evaluate(noProvenance, 0).passed(), "null origin fails");
        check(!p.evaluate(Map.of(1, "done", 2, "done", 0, "done"), 0).passed(), "zero ID fails");
        var counts = p.evaluate(Map.of(1, "done", 2, "forced", 3, "seeded", 4, "unplayable"), 0).counts();
        check(counts.get("done")==1 && counts.get("forced")==1
                && counts.get("seeded")==1 && counts.get("unplayable")==1, "all categories counted separately");
        var discovery = StoryWalkStrictPolicy.configure(null, "snapshot:old", null, "advance");
        check(discovery.evaluate(valid, 0).status() == StoryWalkStrictPolicy.Status.DISCOVERY_ONLY,
                "default remains discovery, never strict pass");
        check(!discovery.shouldStop(Map.of(1, "forced"), 2), "default discovery still walks");
        check(rejects(()->StoryWalkStrictPolicy.configure("1","snapshot:old","1",null)),
                "strict refuses snapshot starts");
        check(rejects(()->StoryWalkStrictPolicy.configure("1","1001","1",null)),
                "strict refuses seeded chapters");
        check(rejects(()->StoryWalkStrictPolicy.configure("1","prologue","1","overwrite")),
                "strict refuses snapshot writes");
        check(rejects(()->StoryWalkStrictPolicy.configure("1","prologue",null,null)),
                "strict requires explicit targets");
        check(rejects(()->StoryWalkStrictPolicy.configure("1","prologue","1,1",null)),
                "strict rejects duplicate targets");
        check(rejects(()->StoryWalkStrictPolicy.configure("1","prologue","1,",null)),
                "strict rejects blank target");
        check(rejects(()->StoryWalkStrictPolicy.configure("1","prologue","-3",null)),
                "strict rejects negative target");
        check(rejects(()->StoryWalkStrictPolicy.configure("1","prologue","2147483648",null)),
                "strict rejects integer overflow target");
        check(rejects(()->StoryWalkStrictPolicy.configure(null,"prologue","1",null)),
                "targets without strict mode cannot be silently ignored");
        check(rejects(()->StoryWalkStrictPolicy.configure("true","prologue","1",null)),
                "invalid mode refused");
        check(rejects(()->p.evaluate(valid,-1)), "negative action-error count invalid");
        p.requireDedicatedDatabase("28000", "mongodb://127.0.0.1:28000", "mongodb://127.0.0.1:28000");
        check(true, "explicit matching test-only Mongo port accepted");
        check(rejects(()->p.requireDedicatedDatabase(null,"mongodb://127.0.0.1:28000","mongodb://127.0.0.1:28000")),
                "missing dedicated port refused");
        check(rejects(()->p.requireDedicatedDatabase("27017","mongodb://127.0.0.1:27017","mongodb://127.0.0.1:27017")),
                "default Mongo port refused");
        check(rejects(()->p.requireDedicatedDatabase("28000","mongodb://remote.invalid:28000","mongodb://127.0.0.1:28000")),
                "remote game datastore refused");
        check(rejects(()->p.requireDedicatedDatabase("28000","mongodb://127.0.0.1:28000","mongodb://127.0.0.1:28001")),
                "mismatched server datastore refused");
        check(rejects(()->p.requireDedicatedDatabase("28000","mongodb://127.0.0.1:28000/?replicaSet=x","mongodb://127.0.0.1:28000")),
                "extra URI routing refused");
        System.out.println("PASSED " + passed + " policy assertions (not live-game tests)");
        return passed;
    }

    public static void main(String[] args) {
        run();
    }
}
