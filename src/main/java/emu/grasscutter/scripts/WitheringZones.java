package emu.grasscutter.scripts;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.utils.FileUtils;
import emu.grasscutter.utils.JsonUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Which groups belong to which Withering Zone. The scripts ask for "the zone here" (zone 0); the
 * zone areas themselves are not part of the scene scripts, so a file of the resource pack lists the
 * groups around every zone's core. A zone is named by the group its core stands in.
 */
public final class WitheringZones {
    static final String FILE = "Server/withering_zones.json";

    /** Variable of the core's group, 1 once the player has cleared the zone. */
    static final String CLEARED = "SERVER_WITHERING_ZONE_CLEARED";

    static final class Zone {
        int core;
        List<Integer> groups = List.of();
    }

    /** The core of every group in a zone, and the groups of every core. */
    record Table(Map<Integer, Integer> cores, Map<Integer, List<Integer>> groups) {}

    private static Table table;

    private WitheringZones() {}

    private static synchronized Table table() {
        if (table == null) table = load(FileUtils.getResourcePath(FILE));
        return table;
    }

    static Table load(Path file) {
        var result = new Table(new HashMap<>(), new HashMap<>());
        if (!Files.exists(file)) {
            Grasscutter.getLogger()
                    .warn("{} is missing: update the resource pack for Withering Zones", FILE);
            return result;
        }
        try {
            for (var zone : JsonUtils.loadToList(file, Zone.class)) {
                var groups = new ArrayList<Integer>(zone.groups);
                groups.add(zone.core);
                groups.forEach(group -> result.cores().put(group, zone.core));
                result.groups().put(zone.core, List.copyOf(groups));
            }
        } catch (Exception exception) {
            Grasscutter.getLogger().error("Could not read {}", file, exception);
        }
        return result;
    }

    /** The core group of the zone a group lies in, or 0 when it lies in none. */
    static int coreOf(int groupId) {
        return table().cores().getOrDefault(groupId, 0);
    }

    static List<Integer> groupsOf(int core) {
        return table().groups().getOrDefault(core, List.of());
    }
}
