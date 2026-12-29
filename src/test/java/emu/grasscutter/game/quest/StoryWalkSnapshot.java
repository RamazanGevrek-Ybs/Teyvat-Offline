package emu.grasscutter.game.quest;

import com.mongodb.WriteConcern;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import emu.grasscutter.config.Configuration;
import emu.grasscutter.database.*;
import emu.grasscutter.game.player.Player;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import org.bson.Document;

/**
 * Saves the state of a story walk's player and loads it again, so a later walk can go on where an
 * earlier one stopped instead of playing the story again from the prologue.
 *
 * <p>A snapshot is a copy of the walk's throwaway database (player, quests, items, characters) kept
 * in its own database, {@code grasscutter_storywalk_snapshot_<name>}. A walk that resumes copies it
 * into its own throwaway database and loads the player the way a login does.
 */
final class StoryWalkSnapshot {
    static final String PREFIX = "grasscutter_storywalk_snapshot_";
    private static final String META = "storywalk_snapshot";
    private static final String JOURNAL = "storywalk_journal";
    private static final String RESERVATION = "storywalk_reservation";
    private static final String WALK_PREFIX = "grasscutter_storywalk_";

    /** What a snapshot says about the walks it comes from. */
    record Meta(String name, String savedAt, String startedFrom, int steps, int rank) {}

    record Restored(Meta meta, String reservation) {}

    private StoryWalkSnapshot() {}

    static String database(String name) {
        if (name == null || !name.matches("[A-Za-z0-9_-]{1,40}")) {
            throw new IllegalArgumentException(
                    "snapshot name must be 1-40 of [A-Za-z0-9_-]: " + name);
        }
        return PREFIX + name;
    }

    /** The snapshot's description, or {@code null} if there is no such snapshot. */
    static Meta meta(String name) {
        try (var client = MongoClients.create(Configuration.DATABASE.game.connectionUri)) {
            var doc = client.getDatabase(database(name)).getCollection(META).find().first();
            if (doc == null) return null;
            return new Meta(
                    name,
                    doc.getString("savedAt"),
                    doc.getString("startedFrom"),
                    doc.getInteger("steps", 0),
                    doc.getInteger("rank", 0));
        }
    }

    /** Copies the immutable snapshot into a fresh walk database. */
    static Restored restore(String name, String walkDatabase) {
        String sourceName = database(name);
        validateCopy(sourceName, walkDatabase);
        var meta = meta(name);
        if (meta == null) {
            throw new IllegalStateException("no complete story walk snapshot named " + name);
        }
        try (var client = MongoClients.create(Configuration.DATABASE.game.connectionUri)) {
            var source = client.getDatabase(sourceName);
            var target =
                    client.getDatabase(walkDatabase).withWriteConcern(WriteConcern.ACKNOWLEDGED);
            String reservation = reserveEmpty(target);
            copyCollections(source, target);
            return new Restored(meta, reservation);
        }
    }

    static String reserveWalkDatabase(String walkDatabase) {
        requireWalkName(walkDatabase);
        try (var client = MongoClients.create(Configuration.DATABASE.game.connectionUri)) {
            return reserveEmpty(
                    client.getDatabase(walkDatabase).withWriteConcern(WriteConcern.ACKNOWLEDGED));
        }
    }

    /** Only an owned, throwaway walk database can be cleaned up. Never a snapshot. */
    static void dropOwnedWalkDatabase(String walkDatabase, String reservation) {
        requireWalkName(walkDatabase);
        if (reservation == null) return;
        try (var client = MongoClients.create(Configuration.DATABASE.game.connectionUri)) {
            var db = client.getDatabase(walkDatabase).withWriteConcern(WriteConcern.ACKNOWLEDGED);
            var marker =
                    db.getCollection(RESERVATION).find(new Document("_id", "reserved")).first();
            if (marker != null && reservation.equals(marker.getString("owner"))) db.drop();
        }
    }

    /** Early read-only preflight; save still reserves atomically immediately before writing. */
    static void requireNewSnapshotName(String name) {
        try (var client = MongoClients.create(Configuration.DATABASE.game.connectionUri)) {
            requireEmpty(client.getDatabase(database(name)));
        }
    }

    /**
     * Loads the saved player into {@code player}, a fresh player with the same uid, the way a login
     * does: the player's own fields, then characters, items and quests.
     */
    static void load(Player player) throws ReflectiveOperationException {
        var saved = DatabaseHelper.getPlayerByUid(player.getUid());
        if (saved == null) {
            throw new IllegalStateException("the snapshot has no player " + player.getUid());
        }
        copyPersistedFields(saved, player);
        var onLoad = Player.class.getDeclaredMethod("onLoad");
        onLoad.setAccessible(true);
        onLoad.invoke(player);
        player.getAvatars().loadFromDatabase();
        player.getInventory().loadFromDatabase();
        player.getQuestManager().loadFromDatabase();
        player.getPlayerProgress().setPlayer(player);
    }

    /**
     * Writes the player's current state to the walk's database, then creates a new immutable
     * snapshot. Publish its metadata only after the data and journal have been copied.
     */
    static void save(Player player, String walkDatabase, Meta meta, Map<Integer, String> journal)
            throws Exception {
        String targetName = database(meta.name());
        validateCopy(walkDatabase, targetName);
        var store = DatabaseManager.getGameDatastore();
        if (store == null || !walkDatabase.equals(store.getDatabase().getName())) {
            throw new IllegalStateException("story walk datastore does not match the source database");
        }
        try (var client = MongoClients.create(Configuration.DATABASE.game.connectionUri)) {
            var source = client.getDatabase(walkDatabase);
            var target =
                    client.getDatabase(targetName).withWriteConcern(WriteConcern.ACKNOWLEDGED);
            reserveEmpty(target);

            awaitDatabaseWrites();
            // The walk's player is a subclass the database does not map; save a plain copy of it.
            var plain = newPlainPlayer();
            copyPersistedFields(player, plain);
            store.save(plain);
            for (var main : player.getQuestManager().getMainQuests().values()) store.save(main);
            for (var avatar : player.getAvatars()) {
                if (!avatar.isTrialAvatar()) store.save(avatar);
            }
            for (var item : player.getInventory()) store.save(item);
            awaitDatabaseWrites();

            copyCollections(source, target);
            var steps = new ArrayList<Document>();
            int index = 0;
            for (var entry : journal.entrySet()) {
                steps.add(
                        new Document("i", index++)
                                .append("sub", entry.getKey())
                                .append("how", entry.getValue()));
            }
            if (!steps.isEmpty()) target.getCollection(JOURNAL).insertMany(steps);

            // The completion marker is last. An interrupted reserved snapshot is not resumable
            // and cannot be overwritten by a later run; choose a new name instead.
            target.getCollection(META)
                    .insertOne(
                            new Document("savedAt", meta.savedAt())
                                    .append("startedFrom", meta.startedFrom())
                                    .append("steps", meta.steps())
                                    .append("rank", meta.rank()));
        }
    }

    /** The finished steps of all walks of the snapshot, in the order they finished. */
    static LinkedHashMap<Integer, String> journal(String name) {
        var journal = new LinkedHashMap<Integer, String>();
        try (var client = MongoClients.create(Configuration.DATABASE.game.connectionUri)) {
            for (var doc :
                    client.getDatabase(database(name))
                            .getCollection(JOURNAL)
                            .find()
                            .sort(new Document("i", 1))) {
                journal.put(doc.getInteger("sub"), doc.getString("how"));
            }
        }
        return journal;
    }

    @SuppressWarnings("deprecation")
    private static Player newPlainPlayer() {
        return new Player();
    }

    /** The fields the database keeps; the rest belongs to the running session. */
    static void copyPersistedFields(Player from, Player to) throws IllegalAccessException {
        for (Field field : Player.class.getDeclaredFields()) {
            int modifiers = field.getModifiers();
            if (Modifier.isStatic(modifiers) || Modifier.isTransient(modifiers)) continue;
            if (field.isAnnotationPresent(dev.morphia.annotations.Transient.class)) continue;
            field.setAccessible(true);
            field.set(to, field.get(from));
        }
    }

    /** Waits until the server's queued database writes are done. */
    private static void awaitDatabaseWrites() throws Exception {
        for (var executor :
                List.of(
                        DatabaseHelper.getEventExecutor(),
                        DatabaseHelper.getEventExecutorItem(),
                        DatabaseHelper.getEventExecutorGroup())) {
            var pool = (ThreadPoolExecutor) executor;
            for (int i = 0;
                    i < 600 && (pool.getActiveCount() > 0 || !pool.getQueue().isEmpty());
                    i++) {
                Thread.sleep(100);
            }
        }
    }

    private static boolean walkName(String name) {
        return name != null && name.matches(WALK_PREFIX + "[0-9a-f]{32}");
    }

    private static boolean snapshotName(String name) {
        return name != null && name.matches(PREFIX + "[A-Za-z0-9_-]{1,40}");
    }

    private static void requireWalkName(String name) {
        if (!walkName(name)) throw new IllegalArgumentException("not a throwaway story walk database");
    }

    static void validateCopy(String from, String to) {
        // Copy only between a named snapshot and a randomized walk DB, in either direction.
        if (Objects.equals(from, to)
                || !(walkName(from) && snapshotName(to) || snapshotName(from) && walkName(to))) {
            throw new IllegalArgumentException(
                    "story walk copy requires distinct snapshot and walk databases");
        }
    }

    private static void requireEmpty(MongoDatabase target) {
        try (var names = target.listCollectionNames().iterator()) {
            if (names.hasNext()) {
                throw new IllegalStateException(
                        "story walk destination already exists: " + target.getName());
            }
        }
    }

    /**
     * Reserve a fresh namespace for cooperating walks. Mongo's createCollection alone is
     * idempotent: use a fixed unique _id insert with acknowledged writes so exactly one
     * concurrent reservation succeeds. Never drop or silently reuse an interrupted destination.
     */
    private static String reserveEmpty(MongoDatabase target) {
        requireEmpty(target);
        String owner = UUID.randomUUID().toString();
        target.getCollection(RESERVATION)
                .insertOne(new Document("_id", "reserved").append("owner", owner));
        // A noncooperating writer must not have populated another collection in the meantime.
        // This is not a substitute for an isolated test-only Mongo process.
        try (var names = target.listCollectionNames().iterator()) {
            while (names.hasNext()) {
                if (!RESERVATION.equals(names.next())) {
                    throw new IllegalStateException(
                            "story walk destination is no longer empty: " + target.getName());
                }
            }
        }
        return owner;
    }

    /** Copy into our already reserved destination, never delete target data. */
    private static void copyCollections(MongoDatabase source, MongoDatabase target) {
        for (var name : source.listCollectionNames()) {
            if (name.equals(META) || name.equals(JOURNAL) || name.equals(RESERVATION)) continue;
            var batch = new ArrayList<Document>();
            var out = target.getCollection(name);
            for (var doc : source.getCollection(name).find()) {
                batch.add(doc);
                if (batch.size() == 1000) {
                    out.insertMany(batch);
                    batch.clear();
                }
            }
            if (!batch.isEmpty()) out.insertMany(batch);
        }
    }
}
