package emu.grasscutter.game.player;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.net.packet.BasePacket;
import org.junit.jupiter.api.Test;

/** Nicole's quest shows the floating island (tag 190) and hides it again. */
class TemporarySceneTagTest {
    private static Player player() {
        return new Player() {
            @Override
            public void save() {}

            @Override
            public void sendPacket(BasePacket packet) {}
        };
    }

    @Test
    void aBorrowedTagGoesAwayAgain() {
        var progress = player().getProgressManager();
        progress.addTemporarySceneTag(3, 190);
        progress.addTemporarySceneTag(3, 190);
        assertTrue(progress.checkSceneTag(3, 190));
        progress.delTemporarySceneTag(3, 190);
        assertFalse(progress.checkSceneTag(3, 190));
    }

    @Test
    void aTagThePlayerOwnsStays() {
        var progress = player().getProgressManager();
        progress.addSceneTag(3, 190);
        progress.addTemporarySceneTag(3, 190);
        progress.delTemporarySceneTag(3, 190);
        assertTrue(progress.checkSceneTag(3, 190));
    }

    @Test
    void aTagEarnedWhileBorrowedStays() {
        var progress = player().getProgressManager();
        progress.addTemporarySceneTag(3, 190);
        progress.addSceneTag(3, 190);
        progress.delTemporarySceneTag(3, 190);
        assertTrue(progress.checkSceneTag(3, 190));
    }
}
