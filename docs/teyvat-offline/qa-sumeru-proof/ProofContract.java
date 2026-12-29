/**
 * Executable design contract only. Not integrated into the game or proof of server behavior.
 * The scope/effects booleans stand for native checks to be verified by the actual fixture.
 */
public class ProofContract {
    record Proof(long attempt, int mask) {
        boolean valid() { return attempt >= 0 && mask >= 0 && mask <= 3; }
    }
    record Phase(boolean scope, boolean firstActive, boolean firstFinished,
                 boolean secondUnstarted, boolean secondActive, boolean laterStarted) {
        boolean recording() {
            return scope && !laterStarted
                    && ((firstActive && !firstFinished && secondUnstarted && !secondActive)
                        || (firstFinished && !firstActive
                            && (secondUnstarted != secondActive)));
        }
        boolean awaitingAcceptance() {
            return recording() && firstFinished && secondUnstarted;
        }
        boolean ready() {
            return recording() && firstFinished && secondActive;
        }
    }
    record Admission(long attempt, int owner, int config) {}
    record Evidence(boolean nativeCallback, boolean exactScope, boolean ownVariable,
                    boolean ownOptionConsumed, boolean ownGadgetRemoved,
                    boolean ownExtraRemoved) {
        boolean complete() {
            return nativeCallback && exactScope && ownVariable && ownOptionConsumed
                    && ownGadgetRemoved && ownExtraRemoved;
        }
    }
    enum Replay { NONE, WAIT_ACCEPTANCE, PUBLISH_NEW_KEY, REQUEUE_EXISTING }
    static int bit(int config) {
        return config == 2017 ? 1 : config == 2018 ? 2 : 0;
    }
    static Admission admit(Proof proof, Phase phase, int owner, int config) {
        return proof.valid() && phase.recording() && owner > 0 && bit(config) != 0
                ? new Admission(proof.attempt(), owner, config) : null;
    }
    static Proof record(Proof proof, Phase phase, Admission admission,
                        int owner, int observedConfig, Evidence evidence) {
        if (!proof.valid() || !phase.recording() || admission == null || evidence == null
                || !evidence.complete() || admission.attempt() != proof.attempt()
                || admission.owner() != owner || admission.config() != observedConfig
                || bit(observedConfig) == 0) return proof;
        return new Proof(proof.attempt(), proof.mask() | bit(observedConfig));
    }
    static Replay replay(Proof proof, Phase phase, int existingNewProgress) {
        if (!proof.valid() || proof.mask() != 3) return Replay.NONE;
        if (phase.awaitingAcceptance()) return Replay.WAIT_ACCEPTANCE;
        if (!phase.ready()) return Replay.NONE;
        return existingNewProgress >= 1 ? Replay.REQUEUE_EXISTING : Replay.PUBLISH_NEW_KEY;
    }
    static Proof explicitRollback(Proof proof) {
        if (!proof.valid() || proof.attempt() == Long.MAX_VALUE) return new Proof(-1, 0);
        return new Proof(proof.attempt() + 1, 0);
    }

    static int passed;
    static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
        passed++;
    }
    public static void main(String[] args) {
        Phase first = new Phase(true,true,false,true,false,false);
        Phase waiting = new Phase(true,false,true,true,false,false);
        Phase second = new Phase(true,false,true,false,true,false);
        Phase later = new Phase(true,false,true,false,false,true);
        Phase wrong = new Phase(false,false,true,false,true,false);
        Evidence actual = new Evidence(true,true,true,true,true,true);
        Evidence noCallback = new Evidence(false,true,true,true,true,true);
        Evidence incomplete = new Evidence(true,true,true,true,true,false);
        Proof base = new Proof(9,0);
        Admission a = admit(base,first,1,2017), b = admit(base,first,1,2018);
        check(a != null && b != null, "two real admissions can occur before acceptance");
        check(admit(base,wrong,1,2017)==null, "wrong source/owner/quest phase");
        check(admit(base,first,1,2020)==null, "unverified config");
        check(admit(base,first,0,2017)==null, "missing owner");
        check(record(base,first,a,1,2017,noCallback).mask()==0,"no callback proof");
        check(record(base,first,a,1,2017,incomplete).mask()==0,"missing native effect");
        check(record(base,first,a,2,2017,actual).mask()==0,"wrong owner");
        check(record(base,first,a,1,2018,actual).mask()==0,"wrong action");
        Proof one = record(base,first,a,1,2017,actual);
        check(one.mask()==1,"first independent action");
        check(record(one,first,a,1,2017,actual).mask()==1,"duplicate cannot become second");
        check(replay(one,second,0)==Replay.NONE,"one action no replay");
        check(replay(base,second,100)==Replay.NONE,"old/new count alone no proof");
        Proof both = record(one,first,b,1,2018,actual);
        check(both.mask()==3,"both independent native callbacks");
        check(record(record(base,first,b,1,2018,actual),first,a,1,2017,actual).mask()==3,
                "reverse action order");
        check(replay(both,first,0)==Replay.NONE,"predecessor still active");
        check(replay(both,waiting,0)==Replay.WAIT_ACCEPTANCE,"do not force acceptance");
        check(replay(both,second,0)==Replay.PUBLISH_NEW_KEY,"active successor only");
        check(replay(both,second,1)==Replay.REQUEUE_EXISTING,"no duplicate increment");
        check(replay(both,later,0)==Replay.NONE,"retired/later stage no replay");
        check(replay(both,wrong,0)==Replay.NONE,"source mismatch on replay");
        Proof restored = new Proof(both.attempt(),both.mask()); // only modeled persisted values
        check(replay(restored,second,0)==Replay.PUBLISH_NEW_KEY,"verified stored proof replay");
        check(replay(new Proof(9,0),second,0)==Replay.NONE,"legacy absent proof");
        check(replay(new Proof(9,7),second,0)==Replay.NONE,"malformed proof mask");
        Proof reset = explicitRollback(both);
        check(reset.mask()==0 && reset.attempt()==10,"rollback clears and invalidates attempt");
        check(record(reset,first,a,1,2017,actual).mask()==0,"stale queued action rejected after rewind");
        check(record(reset,first,admit(reset,first,1,2017),1,2017,actual).mask()==1,
                "new genuine action after rewind");
        check(replay(explicitRollback(new Proof(Long.MAX_VALUE,3)),second,0)==Replay.NONE,
                "generation overflow fails closed");
        System.out.printf("PASS %d/%d design controls%n",passed,passed);
    }
}
