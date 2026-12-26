package emu.grasscutter.scripts.data;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.scripts.constants.EventType;
import org.junit.jupiter.api.Test;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;

/** The event as a script sees it. */
final class ScriptArgsTest {
    private static LuaValue seen(ScriptArgs args, String field) {
        return CoerceJavaToLua.coerce(args).get(field);
    }

    @Test
    void theNameIsThereUnderBothFields() {
        var args = new ScriptArgs(1, EventType.EVENT_VARIABLE_CHANGE).setEventSource("wentUp");
        assertEquals("wentUp", seen(args, "source").tojstring());
        assertEquals("wentUp", seen(args, "source_name").tojstring());
        args.setEventSource(5);
        assertEquals("5", seen(args, "source_name").tojstring());
    }

    @Test
    void withoutANameItIsEmptyAndThePlayerIsNil() {
        var args = new ScriptArgs(1, EventType.EVENT_GROUP_LOAD);
        assertEquals("", seen(args, "source_name").tojstring());
        assertTrue(seen(args, "uid").isnil());
        args.uid = 4;
        assertEquals(4, seen(args, "uid").toint());
    }
}
