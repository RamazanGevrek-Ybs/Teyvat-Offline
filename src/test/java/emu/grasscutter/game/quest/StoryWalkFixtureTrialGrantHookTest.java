package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;
import emu.grasscutter.game.systems.TestPlayers;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual registered handler boundary, with a socket-free, unready test player. */
@ExtendWith(ServerResourceFixture.class)
final class StoryWalkFixtureTrialGrantHookTest {
    @Test
    @SuppressWarnings({"unchecked", "deprecation"})
    void unreadyFixtureDoesNotEnterTrialTeamAndRecordsExactActionBoundary() throws Exception {
        var server = TestPlayers.server();
        var player = new TestPlayers.TestPlayer(server, 990_000_002);
        var team = player.getTeamManager();
        assertFalse(player.hasSentLoginPackets());
        assertFalse(team.isUsingTrialTeam());

        var system = new QuestSystem(server);
        var recorder = StoryWalkFixtureTrialGrantHook.install(system, player);
        var field = QuestSystem.class.getDeclaredField("execHandlers");
        field.setAccessible(true);
        var handlers = (Int2ObjectMap<QuestExecHandler>) field.get(system);
        var handler = handlers.get(QuestExec.QUEST_EXEC_GRANT_TRIAL_AVATAR.getValue());

        // Synthetic identifiers; the blocked handler never consults quest data or trial resources.
        var quest = new GameQuest() {
            @Override public Player getOwner() { return player; }
            @Override public int getMainQuestId() { return 123; }
            @Override public int getSubQuestId() { return 456; }
        };

        assertFalse(handler.execute(quest, null, "2147483647"));
        assertFalse(team.isUsingTrialTeam(), "pre-rejected fixture grant must not mutate the roster");
        assertFalse(player.hasSentLoginPackets(), "the hook must not falsify readiness");
        assertEquals(0, team.getTrialAvatars().size());
        assertEquals(1, recorder.count());
        var blocked = recorder.snapshot().get(0);
        assertEquals(123, blocked.mainQuestId());
        assertEquals(456, blocked.subQuestId());
        assertEquals("BLOCKED_FIXTURE", blocked.status());
    }
}
