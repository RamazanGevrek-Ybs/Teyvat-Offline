package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.enums.QuestCond;
import emu.grasscutter.game.quest.enums.QuestContent;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.scripts.constants.EventType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SumeruWorktopProgressCompatibilityTest {
    @Test
    void onlyExactNativeSelectionContextMatches() {
        assertTrue(event("2201620021", 20162, 220162002, 220162002,
                EventType.EVENT_SELECT_OPTION, 2017, 64));
        assertTrue(event("2201620021", 20162, 220162002, 220162002,
                EventType.EVENT_SELECT_OPTION, 2018, 64));
        assertFalse(event(null, 20162, 220162002, 220162002,
                EventType.EVENT_SELECT_OPTION, 2017, 64));
        assertFalse(event("2201620022", 20162, 220162002, 220162002,
                EventType.EVENT_SELECT_OPTION, 2017, 64));
        assertFalse(event("2201620021", 3, 220162002, 220162002,
                EventType.EVENT_SELECT_OPTION, 2017, 64));
        assertFalse(event("2201620021", 20162, 220162003, 220162002,
                EventType.EVENT_SELECT_OPTION, 2017, 64));
        assertFalse(event("2201620021", 20162, 220162002, 220162003,
                EventType.EVENT_SELECT_OPTION, 2017, 64));
        assertFalse(event("2201620021", 20162, 220162002, 220162002,
                EventType.EVENT_GROUP_LOAD, 2017, 64));
        assertFalse(event("2201620021", 20162, 220162002, 220162002,
                EventType.EVENT_SELECT_OPTION, 2016, 64));
        assertFalse(event("2201620021", 20162, 220162002, 220162002,
                EventType.EVENT_SELECT_OPTION, 2017, 65));
    }

    private static boolean event(
            String key, int scene, int group, int eventGroup, int type, int config, int option) {
        return SumeruWorktopProgressCompatibility.matchesEvent(
                key, scene, group, eventGroup, type, config, option);
    }

    @Test
    void requiresBothIndependentEffectsAndNoPriorCompletion() {
        assertTrue(effects(1, 1, true, true, true, true, true, true, 2, -1));
        assertTrue(effects(1, 1, true, true, true, true, true, true, 2, 0));
        assertFalse(effects(1, 0, true, true, true, true, true, true, 2, -1));
        assertFalse(effects(0, 1, true, true, true, true, true, true, 2, -1));
        assertFalse(effects(1, 1, false, true, true, true, true, true, 2, -1));
        assertFalse(effects(1, 1, true, false, true, true, true, true, 2, -1));
        assertFalse(effects(1, 1, true, true, false, true, true, true, 2, -1));
        assertFalse(effects(1, 1, true, true, true, false, true, true, 2, -1));
        assertFalse(effects(1, 1, true, true, true, true, false, true, 2, -1));
        assertFalse(effects(1, 1, true, true, true, true, true, false, 2, -1));
        assertFalse(effects(1, 1, true, true, true, true, true, true, 1, -1));
        assertFalse(effects(1, 1, true, true, true, true, true, true, 2, 1));
    }

    private static boolean effects(
            int v3, int v4, boolean o3, boolean o4, boolean g3, boolean g4,
            boolean x3, boolean x4, int old, int next) {
        return SumeruWorktopProgressCompatibility.effectsComplete(
                v3, v4, o3, o4, g3, g4, x3, x4, old, next);
    }

    @Test
    void exactQuestSchemaAndPredecessorRequired() throws Exception {
        var correct = data(3022, 302249, "2201620022", 1, 302232);
        assertTrue(SumeruWorktopProgressCompatibility.matchesSecondSchema(correct));
        assertFalse(SumeruWorktopProgressCompatibility.matchesSecondSchema(
                data(3023, 302249, "2201620022", 1, 302232)));
        assertFalse(SumeruWorktopProgressCompatibility.matchesSecondSchema(
                data(3022, 302248, "2201620022", 1, 302232)));
        assertFalse(SumeruWorktopProgressCompatibility.matchesSecondSchema(
                data(3022, 302249, "2201620021", 1, 302232)));
        assertFalse(SumeruWorktopProgressCompatibility.matchesSecondSchema(
                data(3022, 302249, "2201620022", 2, 302232)));
        assertFalse(SumeruWorktopProgressCompatibility.matchesSecondSchema(
                data(3022, 302249, "2201620022", 1, 302231)));
        var first = data(3022, 302232, "2201620021", 1, 302231);
        assertTrue(SumeruWorktopProgressCompatibility.matchesFinish(first, 302232, "2201620021"));
        assertFalse(SumeruWorktopProgressCompatibility.matchesFinish(first, 302232, "2201620022"));
    }

    private static QuestData data(int main, int sub, String key, int count, int prior)
            throws Exception {
        var value = new QuestData();
        set(value, "mainId", main);
        set(value, "subId", sub);
        var finish = new QuestData.QuestContentCondition();
        finish.setType(QuestContent.QUEST_CONTENT_LUA_NOTIFY);
        finish.setParamStr(key);
        finish.setCount(count);
        set(value, "finishCond", List.of(finish));
        var accept = new QuestData.QuestAcceptCondition();
        accept.setType(QuestCond.QUEST_COND_STATE_EQUAL);
        accept.setParam(new int[] {prior, QuestState.QUEST_STATE_FINISHED.getValue(), 0});
        set(value, "acceptCond", List.of(accept));
        return value;
    }

    private static void set(QuestData target, String name, Object value) throws Exception {
        var field = QuestData.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    @Test
    void missingAndUnrelatedSourceFailClosed(@TempDir Path dir) throws Exception {
        assertFalse(SumeruWorktopProgressCompatibility.matchesDigest(dir.resolve("missing.lua")));
        var wrong = dir.resolve("unrelated.lua");
        Files.writeString(wrong, "return 0");
        assertFalse(SumeruWorktopProgressCompatibility.matchesDigest(wrong));
        assertFalse(SumeruWorktopProgressCompatibility.matchesDigest(dir));
    }
}
