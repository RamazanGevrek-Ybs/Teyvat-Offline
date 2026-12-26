package emu.grasscutter.scripts.data;

import java.util.*;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;

/**
 * Reads the suites of a flow group (init_config.io_type 1). Such a group has no {@code suites}; its
 * {@code suite_disk} lists for every suite the entities together with the state they have in it, and
 * the values of the group's variables.
 */
public final class FlowSuites {
    private FlowSuites() {}

    /** The suites in order, or an empty list when the script has no {@code suite_disk}. */
    public static List<SceneSuite> read(Object suiteDisk) {
        if (!(suiteDisk instanceof LuaTable disk)) return List.of();
        var suites = new ArrayList<SceneSuite>();
        for (int i = 1; disk.get(i) instanceof LuaTable entry; i++) suites.add(readSuite(entry));
        return suites;
    }

    private static SceneSuite readSuite(LuaTable entry) {
        var suite = new SceneSuite();
        var states = new HashMap<Integer, Integer>();
        var gadgets = new ArrayList<Integer>();
        for (var gadget : items(entry.get("gadgets"))) {
            int configId = gadget.get("config_id").optint(0);
            gadgets.add(configId);
            if (gadget.get("state").isnumber()) states.put(configId, gadget.get("state").toint());
        }
        suite.gadgets = gadgets;
        suite.gadgetStates = states;
        suite.monsters = configIds(entry.get("monsters"));
        suite.regions = configIds(entry.get("regions"));

        var triggers = new ArrayList<String>();
        if (entry.get("triggers") instanceof LuaTable names)
            for (int i = 1; names.get(i).isstring(); i++) triggers.add(names.get(i).tojstring());
        suite.triggers = triggers;

        var variables = new ArrayList<SceneVar>();
        for (var value : items(entry.get("variables"))) {
            if (!value.get("name").isstring()) continue;
            var variable = new SceneVar();
            variable.name = value.get("name").tojstring();
            variable.value = value.get("value").optint(0);
            variable.no_refresh = value.get("no_refresh").optboolean(false);
            variables.add(variable);
        }
        suite.flowVariables = variables;
        return suite;
    }

    private static List<Integer> configIds(LuaValue list) {
        return items(list).stream().map(item -> item.get("config_id").optint(0)).toList();
    }

    private static List<LuaTable> items(LuaValue list) {
        var items = new ArrayList<LuaTable>();
        if (list instanceof LuaTable table)
            for (int i = 1; table.get(i) instanceof LuaTable item; i++) items.add(item);
        return items;
    }
}
