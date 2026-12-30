package emu.grasscutter.game.quest.exec;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.utils.JsonUtils;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real exec and PlayerProgressManager state, no native resources or database. */
@ExtendWith(ServerResourceFixture.class)
class QuestUnlockAreasTest {
    private static final class Fixture {
        final Player player = new Player() {
            @Override public void sendPacket(BasePacket packet) {}
            @Override public void save() {}
        };
        boolean invoke(int questId, String... params) {
            var q = new GameQuest(null, JsonUtils.decode(
                "{subId:"+questId+",mainId:"+(questId/100)+",finishCond:[],failCond:[]}",QuestData.class)) {
                @Override public Player getOwner() { return player; }
            };
            return new ExecUnlockArea().execute(q,null,params);
        }
    }
    @Test void authoredMultiAreaUnlockOpensExactlyRequestedAreas() {
        var f=new Fixture();
        assertTrue(f.invoke(7212301,"3","2,3,4"));
        assertEquals(Set.of(2,3,4),f.player.getUnlockedSceneAreas(3));
        assertTrue(f.player.getUnlockedSceneAreas(6).isEmpty());
    }
    @Test void originalScalarAreaUnlockStillWorks() {
        var f=new Fixture();
        assertTrue(f.invoke(7103701,"6","300"));
        assertEquals(Set.of(300),f.player.getUnlockedSceneAreas(6));
    }
    @Test void repeatAndDuplicatesRemainIdempotent() {
        var f=new Fixture();
        assertTrue(f.invoke(7212301,"3","2, 3, 2,4"));
        assertTrue(f.invoke(7212301,"3","2,3,4"));
        assertEquals(Set.of(2,3,4),f.player.getUnlockedSceneAreas(3));
    }
    @Test void invalidListRejectedBeforeAnyAreaMutation() {
        var f=new Fixture();
        for (String bad : new String[]{"2,no,4","2,0,4","2,-3,4","2,","2,,4",""}) {
            assertFalse(f.invoke(7212301,"3",bad),bad);
            assertTrue(f.player.getUnlockedSceneAreas(3).isEmpty());
        }
    }
    @Test void malformedSceneAndMissingArgsRejected() {
        var f=new Fixture();
        assertFalse(f.invoke(7212301,"0","2"));
        assertFalse(f.invoke(7212301,"bad","2"));
        assertFalse(f.invoke(7212301,"3"));
        assertFalse(f.invoke(7212301,(String[])null));
        assertTrue(f.player.getUnlockedSceneAreas(3).isEmpty());
    }
}
