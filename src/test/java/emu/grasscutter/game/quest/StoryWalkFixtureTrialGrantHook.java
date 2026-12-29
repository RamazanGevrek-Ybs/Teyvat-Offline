package emu.grasscutter.game.quest;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.exec.ExecGrantTrialAvatar;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.Objects;

/**
 * Story Walk-only observation hook. Installs on the test's own QuestSystem (socket-free fixture),
 * never on production or live sessions. Must be installed before onPlayerBorn/onLogin.
 */
final class StoryWalkFixtureTrialGrantHook {
    private StoryWalkFixtureTrialGrantHook() {}

    @SuppressWarnings("unchecked")
    static StoryWalkFixtureActions install(QuestSystem system, Player fixture)
            throws ReflectiveOperationException {
        Objects.requireNonNull(system);
        Objects.requireNonNull(fixture);
        var field = QuestSystem.class.getDeclaredField("execHandlers");
        field.setAccessible(true);
        var handlers = (Int2ObjectMap<QuestExecHandler>) field.get(system);
        int key = QuestExec.QUEST_EXEC_GRANT_TRIAL_AVATAR.getValue();
        QuestExecHandler original = handlers.get(key);
        if (!(original instanceof ExecGrantTrialAvatar)) {
            throw new IllegalStateException("Story Walk trial action handler absent or changed");
        }
        var recorder = new StoryWalkFixtureActions();
        handlers.put(
                key,
                new QuestExecHandler() {
                    @Override
                    public boolean execute(
                            GameQuest quest, QuestData.QuestExecParam condition, String... paramStr) {
                        var owner = quest.getOwner();
                        return recorder.attemptTrialGrant(
                                owner == fixture,
                                owner != null && owner.hasSentLoginPackets(),
                                quest.getMainQuestId(),
                                quest.getSubQuestId(),
                                () -> original.execute(quest, condition, paramStr));
                    }
                });
        return recorder;
    }
}
