package emu.grasscutter.game.quest.content;

import static emu.grasscutter.game.quest.enums.QuestContent.QUEST_CONTENT_ENTER_DUNGEON;

import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import java.util.Arrays;

@QuestValueContent(QUEST_CONTENT_ENTER_DUNGEON)
public class ContentEnterDungeon extends BaseContent {
    @Override
    public boolean execute(GameQuest quest, QuestData.QuestContentCondition condition, String paramStr, int... params) {
        int[] expected=condition.getParam();
        if (matches(expected, params)) return true;
        if (quest==null || quest.getOwner()==null || quest.getOwner().getSceneId()!=20023
                || !"3".equals(condition.getParamStr())) return false;
        // Actual native entry (1009/113) is authored in scene 3. Legacy quest 2010101
        // lists point 22, which does not list dungeon 1009. Retain all unrelated checks.
        if (!isKnownEntryMismatch(quest.getSubQuestId(), expected, params)) return false;
        return correctedAuthoredPoint(quest.getSubQuestId(), expected, params,
                pointListsDungeon(3,22,1009), pointListsDungeon(3,113,1009));
    }
    private static boolean pointListsDungeon(int scene,int point,int dungeon) {
        var entry=GameData.getScenePointEntryById(scene,point);
        if (entry==null || entry.getPointData()==null || entry.getPointData().getDungeonIds()==null) return false;
        return Arrays.stream(entry.getPointData().getDungeonIds()).anyMatch(id->id==dungeon);
    }
    static boolean isKnownEntryMismatch(int quest,int[] expected,int[] actual) {
        return quest==2010101 && expected!=null && expected.length>=2 && expected[0]==1009 && expected[1]==22
                && actual!=null && actual.length>=2 && actual[0]==1009 && actual[1]==113;
    }
    static boolean correctedAuthoredPoint(int quest,int[] expected,int[] actual,boolean legacyListsDungeon,boolean currentListsDungeon) {
        return isKnownEntryMismatch(quest, expected, actual) && !legacyListsDungeon && currentListsDungeon;
    }
    /** Missing/zero actual point is legacy/internal unknown evidence, not a verified point. */
    static boolean matches(int[] expected, int[] actual) {
        if (expected == null || expected.length == 0 || actual == null || actual.length == 0
                || expected[0] <= 0 || expected[0] != actual[0]) return false;
        if (expected.length > 1 && expected[1] < 0) return false;
        if (actual.length > 1 && actual[1] < 0) return false;
        return expected.length < 2 || expected[1] == 0
                || actual.length < 2 || actual[1] == 0 || expected[1] == actual[1];
    }
}
