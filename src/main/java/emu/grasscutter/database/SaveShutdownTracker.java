package emu.grasscutter.database;
import emu.grasscutter.Grasscutter;
import java.util.concurrent.atomic.AtomicBoolean;
/** Tracks observable shutdown actions without preventing later cleanup after a failure. */
public final class SaveShutdownTracker {
    private final AtomicBoolean successful = new AtomicBoolean(true);
    public void fail() { successful.set(false); }
    public boolean completed() { return successful.get(); }
    public void run(String description, Runnable... tasks) {
        for (var task : tasks) {
            try { task.run(); }
            catch (Throwable failure) {
                fail();
                Grasscutter.getLogger().error("{} failed.", description, failure);
            }
        }
    }
}
