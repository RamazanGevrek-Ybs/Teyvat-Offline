package emu.grasscutter.data;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.game.quest.content.ContentCurrentState;
import org.junit.jupiter.api.Test;

class RestoredTalkExecsTest {
    @Test
    void everyRestoredTeleportNamesAPlace() {
        var talks = RestoredTalkExecs.read();
        assertFalse(talks.isEmpty());
        for (var talk : talks)
            for (var exec : talk.getFinishExec()) {
                assertNotNull(exec.getType());
                int scene = Integer.parseInt(exec.getParam()[0]);
                assertNotNull(ContentCurrentState.parsePoint(exec.getParam()[1], scene));
            }
    }

    @Test
    void aPointCanBeWrittenOutWithAndWithoutTheRotation() {
        var full =
                ContentCurrentState.parsePoint(
                        "[3_300300784:2030.187,257.466,-326.227,0.000,271.325,0.000]", 3);
        assertEquals(2030.187f, full.getX(), 0.001f);
        var bare = ContentCurrentState.parsePoint("[3_13649:2191.674,211.988,-875.241]", 3);
        assertEquals(-875.241f, bare.getZ(), 0.001f);
    }
}
