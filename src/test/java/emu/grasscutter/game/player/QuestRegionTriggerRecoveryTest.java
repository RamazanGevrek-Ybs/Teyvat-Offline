package emu.grasscutter.game.player;

import static emu.grasscutter.game.quest.enums.QuestContent.QUEST_CONTENT_TRIGGER_FIRE;
import static emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED;
import static emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNSTARTED;
import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.TriggerExcelConfigData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.GameMainQuest;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.game.quest.QuestManager;
import emu.grasscutter.game.quest.enums.ParentQuestState;
import emu.grasscutter.game.quest.enums.QuestContent;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.scripts.data.SceneGroup;
import emu.grasscutter.scripts.data.SceneRegion;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.utils.JsonUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Synthetic saved region flags must not prevent a later valid callback from being delivered. */
@ExtendWith(ServerResourceFixture.class)
final class QuestRegionTriggerRecoveryTest {
    private static final int GROUP = 991741;
    private static final int REGION = 101;
    private static final int TRIGGER = 991742;

    @Test
    void leavingRegionSurvivesSavedFlagsBeforeTransientMetadataIsRestored() throws Exception {
        var player = new RecordingPlayer();
        var stale = quest("LEAVE_REGION_", false);
        var field = GameQuest.class.getDeclaredField("triggerData");
        field.setAccessible(true);
        field.set(stale, null); // The metadata field is transient; the flags are persisted.
        var valid = quest("LEAVE_REGION_", true);
        player.quests.add(stale);
        player.quests.add(valid);

        assertDoesNotThrow(() -> player.onLeaveRegion(region(GROUP)));
        assertFalse(stale.getTriggers().get("LEAVE_REGION_" + REGION));
        assertTrue(valid.getTriggers().get("LEAVE_REGION_" + REGION));
        assertEquals(List.of(TRIGGER), player.triggerEvents());
        assertEquals(1, player.notifications);
    }

    @Test
    void enteringRegionSurvivesPartialMetadataFromAnotherScene() {
        var player = new RecordingPlayer();
        var stale = quest("ENTER_REGION_", false);
        var valid = quest("ENTER_REGION_", true);
        player.quests.add(stale);
        player.quests.add(valid);

        assertDoesNotThrow(() -> player.onEnterRegion(region(GROUP)));
        assertFalse(stale.getTriggers().get("ENTER_REGION_" + REGION));
        assertTrue(valid.getTriggers().get("ENTER_REGION_" + REGION));
        assertEquals(List.of(TRIGGER), player.triggerEvents());
        assertEquals(1, player.notifications);
    }

    @Test
    void inactiveQuestAndWrongGroupCannotRecordARegionTrigger() {
        var player = new RecordingPlayer();
        var inactive = quest("ENTER_REGION_", true);
        inactive.setState(QUEST_STATE_UNSTARTED);
        var active = quest("ENTER_REGION_", true);
        player.quests.add(inactive);
        player.quests.add(active);

        player.onEnterRegion(region(GROUP + 1));
        assertTrue(player.triggerEvents().isEmpty());
        player.onEnterRegion(region(GROUP));
        player.onEnterRegion(region(GROUP));
        assertFalse(inactive.getTriggers().get("ENTER_REGION_" + REGION));
        assertTrue(active.getTriggers().get("ENTER_REGION_" + REGION));
        assertEquals(List.of(TRIGGER), player.triggerEvents());
        assertEquals(1, player.notifications);
    }

    private static GameQuest quest(String prefix, boolean loaded) {
        var name = prefix + REGION;
        var data = JsonUtils.decode(
                "{subId:99174301,mainId:991743,finishCond:[],failCond:[]}", QuestData.class);
        var quest = new GameQuest(null, data);
        quest.setState(QUEST_STATE_UNFINISHED);
        quest.getTriggers().put(name, false);
        if (loaded) {
            quest.getTriggerData().put(name, JsonUtils.decode(
                    "{id:%d,sceneId:3,groupId:%d,triggerName:'%s'}".formatted(TRIGGER, GROUP, name),
                    TriggerExcelConfigData.class));
        }
        return quest;
    }

    private static SceneRegion region(int groupId) {
        var region = new SceneRegion();
        region.config_id = REGION;
        region.group = SceneGroup.of(groupId);
        return region;
    }

    private static final class RecordingPlayer extends Player {
        final List<GameQuest> quests = new ArrayList<>();
        final List<Integer> triggerEvents = new CopyOnWriteArrayList<>();
        int notifications;
        final QuestManager manager = new QuestManager(this);

        List<Integer> triggerEvents() {
            manager.flushPendingEvents();
            return List.copyOf(triggerEvents);
        }

        RecordingPlayer() {
            manager.getMainQuests().put(991743, new GameMainQuest() {
                @Override
                public ParentQuestState getState() {
                    return ParentQuestState.PARENT_QUEST_STATE_NONE;
                }

                @Override
                public Map<Integer, GameQuest> getChildQuests() {
                    var ordered = new LinkedHashMap<Integer, GameQuest>();
                    for (int i = 0; i < quests.size(); i++) ordered.put(i + 1, quests.get(i));
                    return ordered;
                }

                @Override
                public void tryFailSubQuests(QuestContent type, String spec, int... params) {
                    if (type == QUEST_CONTENT_TRIGGER_FIRE) triggerEvents.add(params[0]);
                }

                @Override
                public void tryFinishSubQuests(QuestContent type, String spec, int... params) {}
            });
            setSession(new GameSession(null) {
                @Override
                public void send(BasePacket packet) {
                    notifications++;
                }
            });
        }

        @Override
        public QuestManager getQuestManager() {
            return manager;
        }
    }
}
