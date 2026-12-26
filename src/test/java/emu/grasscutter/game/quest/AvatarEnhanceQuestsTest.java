package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.data.excels.avatar.*;
import java.util.*;
import org.junit.jupiter.api.Test;

public final class AvatarEnhanceQuestsTest {
    private static final Gson GSON = new Gson();

    private static final List<AvatarEnhanceOverallData> FEATURES =
            List.of(
                    GSON.fromJson(
                            "{\"guideQuestId\":7469101,\"CMLJMLJBBKI\":\"Aquarium\"}",
                            AvatarEnhanceOverallData.class),
                    GSON.fromJson(
                            "{\"guideQuestId\":7069001,\"CMLJMLJBBKI\":\"Hexenzirkel\"}",
                            AvatarEnhanceOverallData.class));

    private static final List<AvatarEnhanceTopicData> TOPICS =
            List.of(
                    topic(10000039, 7469201, "Aquarium"),
                    topic(10000071, 7469301, "Aquarium"),
                    topic(10000022, 1000701, "Hexenzirkel"));

    private static AvatarEnhanceTopicData topic(int avatar, int quest, String type) {
        return GSON.fromJson(
                "{\"avatarId\":" + avatar + ",\"questId\":" + quest
                        + ",\"HDEHELDCFAB\":70,\"CMLJMLJBBKI\":\"" + type + "\"}",
                AvatarEnhanceTopicData.class);
    }

    private static List<Integer> open(
            Set<Integer> finished, Map<Integer, Integer> levels, Set<Integer> started) {
        return AvatarEnhanceQuests.open(
                TOPICS,
                FEATURES,
                finished::contains,
                id -> levels.getOrDefault(id, 0),
                started::contains);
    }

    @Test
    void theCharacterHasToReachTheLevel() {
        assertEquals(List.of(), open(Set.of(7469101), Map.of(10000039, 69), Set.of()));
        assertEquals(List.of(7469201), open(Set.of(7469101), Map.of(10000039, 70), Set.of()));
    }

    @Test
    void theFeatureHasToBeOpen() {
        var levels = Map.of(10000039, 90, 10000022, 90);
        assertEquals(List.of(), open(Set.of(), levels, Set.of()));
        assertEquals(List.of(1000701), open(Set.of(7069001), levels, Set.of()));
    }

    @Test
    void aQuestThatRanIsLeftAlone() {
        assertEquals(
                List.of(), open(Set.of(7469101), Map.of(10000039, 90), Set.of(7469201)));
    }

    @Test
    void aStepNoScriptReportsKeepsTheQuestFromStarting() {
        // 1000405 (Mona) is reported by group 220300001, 1000905 (Sucrose) by none.
        var reported = Set.of("Q1000405");
        assertTrue(AvatarEnhanceQuests.canFinish(List.of(step("Q1000405")), reported::contains));
        assertFalse(
                AvatarEnhanceQuests.canFinish(
                        List.of(step("Q1000405"), step("Q1000905")), reported::contains));
    }

    private static emu.grasscutter.data.excels.quest.QuestData step(String notify) {
        return GSON.fromJson(
                "{\"finishCond\":[{\"type\":\"QUEST_CONTENT_LUA_NOTIFY\",\"param\":[0,0],"
                        + "\"param_str\":\"" + notify + "\"}]}",
                emu.grasscutter.data.excels.quest.QuestData.class);
    }
}
