package emu.grasscutter.game.home;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual login accrual/hourly tick; bounded synthetic comfort/cap and save/packet sinks. */
@ExtendWith(ServerResourceFixture.class)
final class HomeInitialResourceClockTest {
    static final class Home extends GameHome {
        int saves;
        Home(){super(null,0,null,1,0,0,0,0,0,new ArrayList<>(),null,null,null,0,null,null,null);}
        @Override public List<Integer> getComfortResources(Player p){return List.of(30,5);}
        @Override public int getMaxCoin(int level){return 300;}
        @Override public int getMaxFetter(int level){return 50;}
        @Override public void save(){saves++;}
    }
    static final class Fixture {
        final Home home=new Home();
        final List<BasePacket> packets=new ArrayList<>();
        final Player player=new Player(){
            @Override public GameHome getHome(){return home;}
            @Override public void save(){}
        };
        final GameSession session=new GameSession(null){
            @Override public void send(BasePacket p){packets.add(p);}
        };
        Fixture(){session.setPlayer(player);}
        void loginAccrual() throws Exception{
            var m=GameHome.class.getDeclaredMethod("checkAccumulatedResources",Player.class);m.setAccessible(true);
            m.invoke(home,player);
        }
        void assertInitialized(int coins,int fetter){
            assertEquals(coins,home.getStoredCoin());
            assertEquals(fetter,home.getStoredFetterExp());
            int now=(int)Instant.now().getEpochSecond();
            assertTrue(home.getLastUpdatedTime()>0&&home.getLastUpdatedTime()<=now);
            assertTrue(home.getNextUpdateTime()>now&&home.getNextUpdateTime()<=now+3600);
            assertEquals(1,home.saves);
        }
    }
    @Test void firstLoginDoesNotAccrueHoursSinceEpoch() throws Exception {
        var f=new Fixture();
        f.loginAccrual();
        f.assertInitialized(0,0);
        f.loginAccrual();f.assertInitialized(0,0);
    }
    @Test void oldMissingClockPreservesExistingStoredBalances() throws Exception {
        var f=new Fixture();f.home.setStoredCoin(71);f.home.setStoredFetterExp(12);f.home.setNextUpdateTime(-1);
        f.loginAccrual();f.assertInitialized(71,12);
    }
    @Test void firstHourlyUpdateSchedulesButDoesNotAwardUnearnedHour(){
        var f=new Fixture();
        f.home.updateHourlyResources(f.player);
        f.assertInitialized(0,0);
        assertTrue(f.packets.stream().anyMatch(p->p.getOpcode()==PacketOpcodes.HomeResourceNotify));
        f.home.updateHourlyResources(f.player);f.assertInitialized(0,0);
    }
    @Test void validSavedClockStillAccruesDueHoursAndDoesNotRepeat() throws Exception {
        var f=new Fixture();int now=(int)Instant.now().getEpochSecond();
        f.home.setLastUpdatedTime(now-10800);f.home.setNextUpdateTime(now-7200);
        f.home.setStoredCoin(10);f.home.setStoredFetterExp(3);
        f.loginAccrual();
        assertEquals(100,f.home.getStoredCoin());assertEquals(18,f.home.getStoredFetterExp());
        assertEquals(1,f.home.saves);f.loginAccrual();assertEquals(100,f.home.getStoredCoin());assertEquals(1,f.home.saves);
    }
    @Test void validDueHourlyUpdateStillAwardsOneHourAndCaps(){
        var f=new Fixture();int now=(int)Instant.now().getEpochSecond();
        f.home.setLastUpdatedTime(now-3601);f.home.setNextUpdateTime(now-1);
        f.home.setStoredCoin(290);f.home.setStoredFetterExp(48);
        f.home.updateHourlyResources(f.player);
        assertEquals(300,f.home.getStoredCoin());assertEquals(50,f.home.getStoredFetterExp());
        assertEquals(2,f.home.saves);f.home.updateHourlyResources(f.player);assertEquals(2,f.home.saves);
    }
}
