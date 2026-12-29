package emu.grasscutter.game.quest;

import java.util.*;
import static emu.grasscutter.game.quest.GroupClearProbePolicy.*;
import static emu.grasscutter.game.quest.GroupClearProbePolicy.Outcome.*;

/** Synthetic evidence fixtures only; these checks never instantiate game entities or kill them. */
public final class GroupClearProbePolicyChecks {
    private static int passed;

    private static Snapshot snap(
            int scene, int group, boolean attempted, boolean initialized, boolean loaded,
            boolean metadata, int suite, boolean suiteMetadata, Set<Integer> authored,
            Map<Integer,Integer> living, Boolean cleared) {
        return new Snapshot(scene, group, attempted, initialized, loaded, metadata, suite,
                suiteMetadata, authored, authored, living, Map.of(), Set.of(), cleared);
    }

    private static Snapshot ready(Map<Integer,Integer> living, boolean cleared) {
        return snap(1, 10, true, true, true, true, 1, true, Set.of(101,102), living, cleared);
    }

    private static void check(Object observed, Object expected, String description) {
        if (!Objects.equals(observed, expected))
            throw new AssertionError(description + ": expected " + expected + " got " + observed);
        passed++;
        System.out.println("PASS: " + description);
    }

    static int run() {
        passed=0;
        // All numbers below are synthetic policy fixtures, not actual story/entity identifiers.
        Snapshot before = ready(Map.of(1,101,2,102), false);
        Snapshot partial = ready(Map.of(2,102), false);
        Snapshot empty = ready(Map.of(), true);
        Snapshot unknown = snap(1,10,true,true,true,true,1,true,Set.of(101,102),Map.of(),null);
        check(classifyBefore(before), READY_REAL_MONSTER_FIXTURE, "loaded authored living group ready for fixture only");
        check(classifyBefore(snap(0,10,true,true,true,true,1,true,Set.of(),Map.of(),true)),
                BLOCKED_NO_SCENE, "absent scene cannot clear");
        check(classifyBefore(snap(1,10,false,false,false,false,0,false,Set.of(),Map.of(),false)),
                BLOCKED_SCRIPT_INIT_PENDING,"pending script init is distinct");
        check(classifyBefore(snap(1,10,true,false,false,false,0,false,Set.of(),Map.of(),false)),
                BLOCKED_SCRIPT_UNAVAILABLE,"missing script init is distinct");
        check(classifyBefore(snap(1,10,true,true,false,false,0,false,Set.of(),Map.of(),true)),
                BLOCKED_GROUP_UNLOADED,"unloaded group cannot pass even raw predicate true");
        check(classifyBefore(snap(1,10,true,true,true,false,1,true,Set.of(),Map.of(),true)),
                BLOCKED_GROUP_METADATA,"missing authored metadata blocks");
        check(classifyBefore(snap(1,10,true,true,true,true,0,false,Set.of(101),Map.of(),true)),
                BLOCKED_SUITE_METADATA,"default/no active suite cannot pass");
        check(classifyBefore(snap(1,10,true,true,true,true,1,true,Set.of(),Map.of(),true)),
                BLOCKED_EMPTY_OR_UNSPAWNED,"empty authored group raw true not death proof");
        check(classifyBefore(empty),BLOCKED_EMPTY_OR_UNSPAWNED,"unspawned group with authored monsters not death proof");
        check(classifyBefore(snap(1,10,true,true,true,true,1,true,Set.of(101),Map.of(1,999),false)),
                BLOCKED_UNAUTHORED_ENTITIES,"unmatched living configs block fixture");
        check(classifyBefore(snap(1,10,true,true,true,true,1,true,Set.of(101),Map.of(1,101),null)),
                BLOCKED_UNKNOWN_CLEAR_PREDICATE,"unknown clear predicate blocks");
        check(classifyBefore(ready(Map.of(1,101),true)),FAIL_LIVING_MONSTER_BUT_CLEAR,"living monster contradicts clear predicate");
        check(checkSelectedTarget(before,11,1),REJECT_WRONG_GROUP_OR_TARGET,"wrong group not admitted");
        check(checkSelectedTarget(before,10,99),REJECT_WRONG_GROUP_OR_TARGET,"wrong entity not admitted");
        check(classifyAfter(before,partial,10,1,false,false,true,false),BLOCKED_QUEST_NOT_ACTIVE,"not active quest cannot pass");
        check(classifyAfter(before,partial,10,1,true,false,false,false),BLOCKED_NO_QUEST_EVENT_BARRIER,"no event barrier cannot pass");
        check(classifyAfter(before,snap(2,10,true,true,true,true,1,true,Set.of(101),Map.of(),true),10,1,true,true,true,true),
                BLOCKED_SCENE_OR_GROUP_CHANGED,"changed scene not same objective context");
        check(classifyAfter(before,snap(1,10,true,true,false,false,0,false,Set.of(),Map.of(),true),10,1,true,true,true,true),
                BLOCKED_SCENE_OR_GROUP_CHANGED,"unloading after kill cannot pass");
        check(classifyAfter(before,before,10,1,true,false,true,true),FAIL_KILLED_ENTITY_STILL_LIVING,"target never died cannot pass");
        check(classifyAfter(before,partial,10,1,true,false,true,false),PARTIAL_WAVE_OBSERVED,"partial kill with objective still active");
        check(classifyAfter(before,partial,10,1,true,true,true,false),FAIL_PREMATURE_QUEST_COMPLETION,"partial wave must not finish objective");
        check(classifyAfter(before,ready(Map.of(2,102),true),10,1,true,false,true,false),FAIL_LIVING_MONSTER_BUT_CLEAR,"raw clear with remaining living target fails");
        check(classifyAfter(partial,empty,10,2,true,true,true,false),BLOCKED_TERMINAL_WAVE_UNCONFIRMED,"empty interim wave not terminal success");
        check(classifyAfter(partial,unknown,10,2,true,true,true,true),BLOCKED_UNKNOWN_CLEAR_PREDICATE,"terminal predicate unknown");
        check(classifyAfter(partial,ready(Map.of(),false),10,2,true,true,true,true),FAIL_TERMINAL_CLEAR_PREDICATE,"terminal clear path predicate false");
        check(classifyAfter(partial,empty,10,2,true,false,true,true),FAIL_LAST_DEATH_NO_QUEST_PROGRESS,"last death without actual quest transition fails");
        check(classifyAfter(partial,empty,10,2,true,true,true,true),PASS_SERVER_DEATH_TRANSITION,"only terminal observed death and quest transition pass server policy");
        check(classifyAfter(partial,empty,10,99,true,true,true,true),REJECT_WRONG_GROUP_OR_TARGET,"invented target never passes");
        System.out.println("PASSED "+passed+" synthetic group evidence assertions (not engine/game tests)");
        return passed;
    }

    public static void main(String[] args) { run(); }
}
