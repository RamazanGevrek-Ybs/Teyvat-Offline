package emu.grasscutter.game.quest;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestState;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerResourceFixture.class)
class NaturalQuestSkipGuardTest {
    private static final Method SKIP;
    static {
        try {
            SKIP=UnplayableQuests.class.getDeclaredMethod("skip",GameQuest.class,String.class);
            SKIP.setAccessible(true);
        } catch(ReflectiveOperationException ex) { throw new ExceptionInInitializerError(ex); }
    }
    private static void profile(String alias, Runnable operation) {
        var d = Grasscutter.getConfig().databaseInfo;
        var oldGame=d.game.collection;
        var oldServer=d.server.collection;
        try { d.game.collection=alias; d.server.collection=alias; operation.run(); }
        finally { d.game.collection=oldGame; d.server.collection=oldServer; }
    }
    static class FakeQuest extends GameQuest {
        int finishes;
        int notices;
        boolean touched;
        final Player owner=new Player() {
            @Override public void dropMessage(Object message) { notices++; }
        };
        FakeQuest() { super(); state=QuestState.QUEST_STATE_UNFINISHED; }
        @Override public int getSubQuestId() { touched=true; return 100100; }
        @Override public int getMainQuestId() { return 1001; }
        @Override public Player getOwner() { return owner; }
        @Override public void finish() { finishes++; state=QuestState.QUEST_STATE_FINISHED; }
    }
    static void execute(FakeQuest q) {
        try { SKIP.invoke(null,q,"synthetic missing script fixture"); }
        catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
    @Test void permanentEnqueueReturnsBeforeReadingQuest() {
        profile(NaturalProfilePolicy.DB,()-> {
            var q=new FakeQuest();
            UnplayableQuests.onQuestStarted(q);
            assertFalse(q.touched);
            assertEquals(QuestState.QUEST_STATE_UNFINISHED,q.state);
        });
    }
    @Test void permanentDeferredPathNeverFinishesOrNotifies() {
        profile(NaturalProfilePolicy.DB,()->{
            var q=new FakeQuest(); execute(q);
            assertEquals(0,q.finishes); assertEquals(0,q.notices);
            assertEquals(QuestState.QUEST_STATE_UNFINISHED,q.state);
            q.finish(); // the actual legitimate quest-finish path is not changed by the guard
            assertEquals(1,q.finishes);
        });
    }
    @Test void naturalQaDeferredPathNeverFinishes() {
        profile("teyvat_qa_natural_skip_fixture",()->{
            var q=new FakeQuest(); execute(q);
            assertEquals(0,q.finishes); assertEquals(0,q.notices);
            assertEquals(QuestState.QUEST_STATE_UNFINISHED,q.state);
        });
    }
    @Test void ordinaryDefaultDeferredCompatibilityUnchanged() {
        profile("ordinary_fixture",()->{
            var q=new FakeQuest(); execute(q);
            assertEquals(1,q.finishes); assertEquals(1,q.notices);
            execute(q); assertEquals(1,q.finishes); assertEquals(1,q.notices);
        });
    }
}
