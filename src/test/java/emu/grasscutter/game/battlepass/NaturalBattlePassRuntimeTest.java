package emu.grasscutter.game.battlepass;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.Configuration;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
@ExtendWith(ServerResourceFixture.class)
class NaturalBattlePassRuntimeTest {
    @BeforeEach void requireNatural() {Assumptions.assumeTrue("1".equals(System.getenv("TEYVAT_PERMANENT_F2P")));Configuration.GAME_OPTIONS.battlePassPaidForAll=false;}
    @Test void naturalPaidTrackWithoutGlobalGrant() {
        var p=new BattlePassManager();
        assertFalse(Configuration.GAME_OPTIONS.battlePassPaidForAll);
        assertTrue(p.isPaid());
        assertEquals(0,p.getLevel());assertEquals(0,p.getPoint());
    }
    @Test void naturalSeasonWireUsesFullAnchoredWindow() {
        long a=Long.parseLong(System.getenv("TEYVAT_NATURAL_BP_ANCHOR"));
        var p=new BattlePassManager();var s=SafeBattlePassSchedule.build(p,a+50);
        assertEquals(a,s.getBeginTime());assertEquals(a+42L*86400-1,s.getEndTime());
        assertEquals(a,s.getCurCycle().getBeginTime());assertEquals(a+7L*86400-1,s.getCurCycle().getEndTime());
        assertTrue(p.isPaid());assertEquals(0,p.getLevel());
    }
    private static final class RecordingPlayer extends Player {
        int debitCalls=0;
        @Override public int getPrimogems(){return 10000;}
        @Override public boolean setPrimogems(int value){debitCalls++;return false;}
        @Override public void sendPacket(BasePacket p){}
        @Override public void save(){}
    }
    @Test void naturalManualLevelAndPurchaseCannotAdvance() {
        var p=new RecordingPlayer();var pass=new BattlePassManager(p);
        assertFalse(pass.setLevel(30));assertEquals(0,pass.getLevel());
        assertEquals(0,pass.buyLevels(5));assertEquals(0,p.debitCalls);
        pass.addPoints(10000);assertEquals(0,pass.getLevel());assertEquals(0,pass.getPoint());
    }
}
