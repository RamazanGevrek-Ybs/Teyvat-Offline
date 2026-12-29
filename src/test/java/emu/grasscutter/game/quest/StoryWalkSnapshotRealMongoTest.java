package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;
import com.mongodb.client.MongoClients;
import emu.grasscutter.config.Configuration;
import java.util.UUID;
import java.util.concurrent.*;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Run only with an explicit dedicated copied fixture Mongo endpoint, not a real save. */
@EnabledIfEnvironmentVariable(named = "TEYVAT_SNAPSHOT_TEST_MONGO", matches = "mongodb://127\\.0\\.0\\.1:27032")
final class StoryWalkSnapshotRealMongoTest {
    private static final String BASE = "baseline_20261229_1505";
    private static String fresh() {
        return "grasscutter_storywalk_" + UUID.randomUUID().toString().replace("-", "");
    }
    @Test void immutableRestoreAndReservation() throws Exception {
        String uri = System.getenv("TEYVAT_SNAPSHOT_TEST_MONGO");
        assertEquals("mongodb://127.0.0.1:27032", uri, "explicit isolated fixture only");
        Configuration.DATABASE.game.connectionUri = uri;
        String source = StoryWalkSnapshot.database(BASE);
        try (var c = MongoClients.create(uri)) {
            var old = c.getDatabase(source);
            var journal = StoryWalkSnapshot.journal(BASE);
            assertEquals(5967, journal.size());
            assertThrows(IllegalStateException.class, () -> StoryWalkSnapshot.requireNewSnapshotName(BASE));
            String dest = fresh();
            var restored = StoryWalkSnapshot.restore(BASE, dest);
            assertEquals(5967, restored.meta().steps());
            var copy = c.getDatabase(dest);
            int collections = 0; long documents = 0;
            for (String name : old.listCollectionNames()) {
                if (name.equals("storywalk_snapshot") || name.equals("storywalk_journal") || name.equals("storywalk_reservation")) continue;
                var left = old.getCollection(name).find().into(new java.util.ArrayList<Document>());
                var right = copy.getCollection(name).find().into(new java.util.ArrayList<Document>());
                assertEquals(new java.util.HashSet<>(left), new java.util.HashSet<>(right), name);
                assertEquals(left.size(),right.size(),name);
                collections++; documents += left.size();
            }
            assertTrue(collections>0 && documents>0);
            assertThrows(IllegalStateException.class, () -> StoryWalkSnapshot.restore(BASE,dest));
            StoryWalkSnapshot.dropOwnedWalkDatabase(dest, "wrong-owner");
            assertTrue(copy.listCollectionNames().iterator().hasNext());
            StoryWalkSnapshot.dropOwnedWalkDatabase(dest, restored.reservation());
            assertFalse(copy.listCollectionNames().iterator().hasNext());
            var race = fresh();
            var gate = new CountDownLatch(1);
            try (var pool = Executors.newFixedThreadPool(2)) {
                Callable<String> acquire = () -> { gate.await(); try { return StoryWalkSnapshot.reserveWalkDatabase(race); } catch (RuntimeException ex) { return null; } };
                var a=pool.submit(acquire); var b=pool.submit(acquire); gate.countDown();
                String first=a.get(15,TimeUnit.SECONDS), second=b.get(15,TimeUnit.SECONDS);
                assertTrue((first==null) != (second==null),"exactly one owner");
                StoryWalkSnapshot.dropOwnedWalkDatabase(race,first!=null?first:second);
            }
            assertEquals(journal,StoryWalkSnapshot.journal(BASE));
            assertEquals(5967,StoryWalkSnapshot.meta(BASE).steps());
            System.out.println("REAL_SNAPSHOT_COLLECTIONS="+collections+" DOCUMENTS="+documents+" RACE_SINGLE_OWNER=1 SOURCE_UNCHANGED=1");
        }
    }
}
