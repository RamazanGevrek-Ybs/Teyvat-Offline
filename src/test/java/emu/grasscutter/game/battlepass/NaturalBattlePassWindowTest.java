package emu.grasscutter.game.battlepass;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.GameConstants;
import emu.grasscutter.data.excels.BattlePassMissionData;
import emu.grasscutter.game.props.*;
import java.lang.reflect.Field;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
@ExtendWith(ServerResourceFixture.class)
class NaturalBattlePassWindowTest {
    static final int A=1798603200;
    static final long WEEK=7L*86400,SEASON=6*WEEK;
    static void set(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
    private BattlePassMission mission(int id,BattlePassMissionRefreshType type)throws Exception {
        var m=new BattlePassMission(id);var data=new BattlePassMissionData();set(data,"refreshType",type);set(m,"data",data);
        m.setStatus(BattlePassMissionStatus.MISSION_STATUS_POINT_TAKEN);m.setProgress(2);return m;
    }
    @Test void exactSixCyclesAndNoGap() {
        for(int i=0;i<6;i++){var w=NaturalBattlePassSeason.window(A+i*WEEK,A);assertEquals(A,w.begin());assertEquals(A+SEASON-1,w.end());assertEquals(A+i*WEEK,w.cycleBegin());assertEquals(A+(i+1)*WEEK-1,w.cycleEnd());}
        assertEquals(A+SEASON,NaturalBattlePassSeason.window(A+SEASON,A).begin());
        assertThrows(IllegalStateException.class,()->NaturalBattlePassSeason.window(A-1,A));
        assertThrows(IllegalStateException.class,()->NaturalBattlePassSeason.parseAnchor("bad"));
    }
    @Test void sameWindowRoundtripPreservesProgressAndClaims() {
        var pass=new BattlePassManager();assertFalse(pass.syncNaturalSeason(A,A));
        pass.addPointsDirectly(GameConstants.BATTLE_PASS_POINT_PER_LEVEL*3,true);
        pass.getTakenRewards().put(999,new BattlePassReward(3,999,true));
        var restored=new Gson().fromJson(new Gson().toJson(pass),BattlePassManager.class);
        assertFalse(restored.syncNaturalSeason(A+100,A));assertEquals(3,restored.getLevel());
        assertEquals(3000,restored.getCyclePoints());assertTrue(restored.getTakenRewards().containsKey(999));
        assertEquals(A,restored.getNaturalSeasonAnchor());
        assertThrows(IllegalStateException.class,()->restored.syncNaturalSeason(A+100,A+1));
        assertEquals(3,restored.getLevel());assertTrue(restored.getTakenRewards().containsKey(999));
    }
    @Test void weeklyAndDailyResetOnlyOnForwardWindowOnce()throws Exception {
        var pass=new BattlePassManager();pass.syncNaturalSeason(A,A);
        var daily=mission(1,BattlePassMissionRefreshType.BATTLE_PASS_MISSION_REFRESH_DAILY);
        var weekly=mission(2,BattlePassMissionRefreshType.BATTLE_PASS_MISSION_REFRESH_CYCLE_CROSS_SCHEDULE);
        var season=mission(3,BattlePassMissionRefreshType.BATTLE_PASS_MISSION_REFRESH_SCHEDULE);
        pass.getMissions().put(1,daily);pass.getMissions().put(2,weekly);pass.getMissions().put(3,season);
        pass.addPointsDirectly(1000,true);pass.syncNaturalSeason(A+86400,A);
        assertEquals(BattlePassMissionStatus.MISSION_STATUS_UNFINISHED,daily.getStatus());
        assertEquals(BattlePassMissionStatus.MISSION_STATUS_POINT_TAKEN,weekly.getStatus());
        assertEquals(1000,pass.getCyclePoints());
        daily.setStatus(BattlePassMissionStatus.MISSION_STATUS_POINT_TAKEN);pass.syncNaturalSeason(A+86400+1,A);
        assertEquals(BattlePassMissionStatus.MISSION_STATUS_POINT_TAKEN,daily.getStatus());
        pass.syncNaturalSeason(A+WEEK,A);assertEquals(0,pass.getCyclePoints());
        assertEquals(BattlePassMissionStatus.MISSION_STATUS_UNFINISHED,weekly.getStatus());assertEquals(BattlePassMissionStatus.MISSION_STATUS_POINT_TAKEN,season.getStatus());
        assertEquals(1,pass.getLevel());
    }
    @Test void seasonRollOnceClearsOldReceiptsAndNeverRewinds() {
        var pass=new BattlePassManager();pass.syncNaturalSeason(A,A);
        pass.addPointsDirectly(10000,true);pass.getTakenRewards().put(999,new BattlePassReward(10,999,true));
        assertTrue(pass.syncNaturalSeason(A+SEASON,A));assertEquals(0,pass.getLevel());assertTrue(pass.getTakenRewards().isEmpty());
        pass.addPointsDirectly(1000,true);assertFalse(pass.syncNaturalSeason(A+SEASON+1,A));assertEquals(1,pass.getLevel());
        assertThrows(IllegalStateException.class,()->pass.syncNaturalSeason(A+SEASON-1,A));
        assertEquals(1,pass.getLevel());assertEquals(A+SEASON,pass.getSeasonBegin());
    }
    @Test void unanchoredLegacyProgressFailsClosed() {
        var pass=new BattlePassManager();pass.addPointsDirectly(1000,false);
        assertThrows(IllegalStateException.class,()->pass.syncNaturalSeason(A,A));assertEquals(1,pass.getLevel());
    }
    @Test void sixWeeklyCapsCanEarnButNeverExceedFiftyLevels() {
        var pass=new BattlePassManager();
        for(int week=0;week<6;week++){
            pass.syncNaturalSeason(A+week*WEEK,A);
            pass.addPointsDirectly(12000,true);
            assertEquals(10000,pass.getCyclePoints());
            assertEquals(Math.min(50,(week+1)*10),pass.getLevel());
        }
        assertEquals(50,pass.getLevel());assertEquals(0,pass.getPoint());
    }
}
