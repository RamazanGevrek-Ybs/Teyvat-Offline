package emu.grasscutter.database;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import java.util.concurrent.atomic.AtomicInteger;
@ExtendWith(ServerResourceFixture.class)
class SaveShutdownTrackerTest {
    @Test void successfulActionsLeaveAttestationPossible() {
        var t=new SaveShutdownTracker();var n=new AtomicInteger();
        t.run("fixture",n::incrementAndGet,n::incrementAndGet);
        assertEquals(2,n.get());assertTrue(t.completed());
    }
    @Test void failedActionDoesNotSkipSubsequentCleanupOrRevertFailure() throws Exception {
        var t=new SaveShutdownTracker();var n=new AtomicInteger();
        var th=new Thread(()->t.run("fixture",()->{throw new IllegalStateException("synthetic");},n::incrementAndGet));th.start();th.join();
        t.run("fixture",n::incrementAndGet);
        assertEquals(2,n.get());assertFalse(t.completed());
    }
    @Test void explicitTimeoutFailureIsSticky() {
        var t=new SaveShutdownTracker();t.fail();t.run("fixture",()->{});assertFalse(t.completed());
    }
}
