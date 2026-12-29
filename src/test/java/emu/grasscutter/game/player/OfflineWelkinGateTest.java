package emu.grasscutter.game.player;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.config.NaturalProfilePolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import emu.grasscutter.ServerResourceFixture;

@ExtendWith(ServerResourceFixture.class)
class OfflineWelkinGateTest {
    @Test void naturalFlagAndExperimentalOptInBothRequired() {
        var database = Grasscutter.getConfig().databaseInfo;
        var previousGame = database.game.collection;
        var previousServer = database.server.collection;
        try {
            database.game.collection = "qa_fixture";
            database.server.collection = "qa_fixture";
            assertFalse(Player.offlineWelkinEnabled());
            database.game.collection = NaturalProfilePolicy.DB;
            database.server.collection = NaturalProfilePolicy.DB;
            boolean experimental = "1".equals(System.getenv("TEYVAT_OFFLINE_WELKIN_EXPERIMENT"));
            assertEquals(experimental, Player.offlineWelkinEnabled());
            if (experimental) {
                var p = new OfflineWelkinTest.Fake();
                assertFalse(p.rechargeMoonCard());
                p.getTodayMoonCard(OfflineWelkinTest.date(OfflineWelkinTest.START));
                assertEquals(102,p.getPrimogems());
                assertEquals(307,p.getCrystals());
                assertEquals(1,p.writes);
            }
        } finally {
            database.game.collection = previousGame;
            database.server.collection = previousServer;
        }
    }
}
