package emu.grasscutter.game.quest.exec;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class QuestAreaSaveReceiptTest {
    record State(Set<Integer> three, Set<Integer> six) {}
    static class Recorder extends Player {
        final List<State> states = new ArrayList<>();
        @Override public void sendPacket(BasePacket packet) {}
        @Override public void save() {
            if (states != null) states.add(new State(Set.copyOf(getUnlockedSceneAreas(3)),
                                                    Set.copyOf(getUnlockedSceneAreas(6))));
        }
    }
    static GameQuest quest(Recorder p,int id){
        return new GameQuest(null,JsonUtils.decode("{subId:"+id+",mainId:"+(id/100)+",finishCond:[],failCond:[]}",QuestData.class)){
            @Override public Player getOwner(){return p;}
        };
    }
    @Test void restoredMultiAreaActionSavesNewAreasRatherThanOnlyQuestRecord() {
        var p=new Recorder();
        assertTrue(new ExecUnlockArea().execute(quest(p,7212301),null,"3","2,3,4"));
        assertEquals(Set.of(2,3,4),p.getUnlockedSceneAreas(3));
        assertFalse(p.states.isEmpty());
        assertEquals(Set.of(2,3,4),p.states.getLast().three());
        assertEquals(Set.of(),p.states.getLast().six());
    }
    @Test void scalarActionSavesOnlyItsSceneAndDuplicateDoesNotResave() {
        var p=new Recorder();
        assertTrue(new ExecUnlockArea().execute(quest(p,7103701),null,"6","300"));
        assertEquals(1,p.states.size());
        assertEquals(Set.of(300),p.states.getFirst().six());
        assertEquals(Set.of(),p.states.getFirst().three());
        assertTrue(new ExecUnlockArea().execute(quest(p,7103701),null,"6","300"));
        assertEquals(1,p.states.size());
    }
    @Test void invalidListNeverSavesPartialProgress() {
        var p=new Recorder();
        assertFalse(new ExecUnlockArea().execute(quest(p,7212301),null,"3","2,invalid,4"));
        assertTrue(p.states.isEmpty());
        assertTrue(p.getUnlockedSceneAreas(3).isEmpty());
    }
}
