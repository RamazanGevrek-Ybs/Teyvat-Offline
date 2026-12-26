package emu.grasscutter.game.ability.actions;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.data.binout.AbilityModifier.AbilityModifierAction;
import emu.grasscutter.scripts.constants.EventType;
import org.junit.jupiter.api.Test;

final class GroupScriptNoticeTest {
    private static AbilityModifierAction read(String json) {
        return new Gson().fromJson(json, AbilityModifierAction.class);
    }

    @Test
    void theOwnGroupHearsTheName() {
        var args =
                GroupScriptNotice.arguments(
                        null,
                        read("{\"luaCallType\":\"FromGroup\",\"sourceName\":\"DF_CoreDie\"}"),
                        133303275);
        assertEquals(133303275, args.getGroupId());
        assertEquals(EventType.EVENT_LUA_NOTIFY, args.type);
        assertEquals("DF_CoreDie", args.getEventSource());
    }

    @Test
    void aNamedGroupIsUsedInstead() {
        var args =
                GroupScriptNotice.arguments(
                        null,
                        read(
                                "{\"luaCallType\":\"SpecificGroup\",\"CallParamList\":[133001080],"
                                        + "\"sourceName\":\"x\"}"),
                        1);
        assertEquals(133001080, args.getGroupId());
    }

    @Test
    void anUnknownGroupHearsNothing() {
        assertNull(
                GroupScriptNotice.arguments(
                        null,
                        read("{\"luaCallType\":\"CurGalleryControlGroup\",\"sourceName\":\"x\"}"),
                        133303275));
        assertNull(
                GroupScriptNotice.arguments(
                        null, read("{\"luaCallType\":\"FromGroup\",\"sourceName\":\"x\"}"), 0));
        assertNull(
                GroupScriptNotice.arguments(null, read("{\"luaCallType\":\"FromGroup\"}"), 1));
    }
}
