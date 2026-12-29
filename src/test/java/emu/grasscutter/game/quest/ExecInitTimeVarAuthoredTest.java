package emu.grasscutter.game.quest;

import emu.grasscutter.game.quest.exec.ExecInitTimeVar;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.GameMainQuest;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.game.quest.QuestManager;
import emu.grasscutter.game.quest.QuestSystem;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.utils.JsonUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real native exec dispatch, GameMainQuest timer mutation/index, in-memory save recorder. */
@ExtendWith(ServerResourceFixture.class)
class ExecInitTimeVarAuthoredTest {
    private static final class Fixture {
        final Player player = new Player();
        final TestWorld world = TestWorld.create(player);
        final List<long[]> saves = new ArrayList<>();
        final GameMainQuest parent;
        final GameQuest quest;
        Fixture(int sub) {
            parent = new GameMainQuest(player,sub/100) {
                @Override public void save() { saves.add(getTimeVar().clone()); }
            };
            quest = new GameQuest(parent,JsonUtils.decode(
                "{subId:"+sub+",mainId:"+(sub/100)+",finishCond:[],failCond:[]}",QuestData.class));
            player.getQuestManager().getMainQuests().put(sub/100,parent);
        }
        boolean invoke(String... p) {return new ExecInitTimeVar().execute(quest,null,p);}
        void authored(String slot) throws Exception {
            var action = JsonUtils.decode("{type:'QUEST_EXEC_INIT_TIME_VAR',param:['"+slot+"','0']}",QuestData.QuestExecParam.class);
            new QuestSystem(null).triggerExec(quest,action,action.getParam());
            QuestManager.eventExecutor.submit(()->{}).get(5,TimeUnit.SECONDS);
        }
        void verify(int slot) {
            assertTrue(parent.getTimeVar()[slot]>=0);
            assertTrue(player.getActiveQuestTimers().contains(quest.getMainQuestId()));
            assertEquals(1,saves.size());
            assertArrayEquals(parent.getTimeVar(),saves.getFirst());
            for(int i=0;i<parent.getTimeVar().length;i++) if(i!=slot) assertEquals(-1,parent.getTimeVar()[i]);
            // Rebuild from saved quest timer state, not a fake elapsed condition.
            player.getActiveQuestTimers().clear();
            player.getQuestManager().rebuildActiveQuestTimers();
            assertTrue(player.getActiveQuestTimers().contains(quest.getMainQuestId()));
        }
    }
    @Test void authoredSlotZeroStartsAndPersists() throws Exception {
        var f=new Fixture(7320908);
        f.authored("0");
        f.verify(0);
    }
    @Test void authoredSlotOneStartsOnlySlotOne() throws Exception {
        var f=new Fixture(7107802);
        f.authored("1");
        f.verify(1);
    }
    @Test void legacySingleArgumentStillWorks() {
        var f=new Fixture(7320908);
        assertTrue(f.invoke("2"));
        f.verify(2);
    }
    @Test void rejectsUnsupportedFlagsAndSlotsWithoutChanges() {
        var f=new Fixture(7320908);
        for(String flag:List.of("1","-1","00"," 0","","abc")) assertFalse(f.invoke("0",flag),flag);
        assertFalse(f.invoke("0",(String)null));
        assertFalse(f.invoke("0","0","0"));
        assertFalse(f.invoke("-1","0"));
        assertFalse(f.invoke("10","0"));
        assertFalse(f.invoke("bad","0"));
        assertFalse(f.invoke());
        assertFalse(f.invoke((String[])null));
        assertFalse(f.invoke((String)null));
        assertTrue(f.saves.isEmpty());
        assertTrue(f.player.getActiveQuestTimers().isEmpty());
        for(long v:f.parent.getTimeVar()) assertEquals(-1,v);
    }
}
