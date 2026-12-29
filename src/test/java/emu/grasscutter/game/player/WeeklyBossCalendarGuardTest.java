package emu.grasscutter.game.player;
import static org.junit.jupiter.api.Assertions.*;
import java.time.Instant;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

final class WeeklyBossCalendarGuardTest {
    static final Instant WEEK = Instant.parse("2026-12-28T10:00:00Z");
    static final Instant PREVIOUS = WEEK.minusSeconds(7*86400L);
    static final Instant NEXT = WEEK.plusSeconds(7*86400L);
    static void paid(WeeklyBossClaimState state, Instant time, int id) {
        state.recordPaidClaim(time,id,state.quote(time,id,60));
    }
    @Test void rollbackDoesNotEraseBossOrDiscountsAndReturningToSameWeekCannotReclaim(){
        var state=new WeeklyBossClaimState();
        paid(state,WEEK,113003); paid(state,WEEK,113017); paid(state,WEEK,113087);
        assertFalse(state.quote(PREVIOUS,113003,60).allowed());
        assertEquals(3,state.getTotalClaims(PREVIOUS));
        assertFalse(state.quote(WEEK,113003,60).allowed());
        assertEquals(60,state.quote(WEEK,113099,60).cost());
    }
    @Test void genuinelyNewWeekStillResetsAfterClockRecovers(){
        var state=new WeeklyBossClaimState();
        paid(state,WEEK,113003);
        state.quote(PREVIOUS,113017,60);
        assertEquals(1,state.getTotalClaims(WEEK));
        assertEquals(0,state.getTotalClaims(NEXT));
        assertEquals(30,state.quote(NEXT,113003,60).cost());
    }
    @Test void missingPersistedSetCannotEraseCurrentWeek() throws Exception {
        var state=new WeeklyBossClaimState();
        paid(state,WEEK,113003);
        var field=WeeklyBossClaimState.class.getDeclaredField("claimedBosses");
        field.setAccessible(true);field.set(state,null);
        assertFalse(state.quote(WEEK,113003,60).allowed());
        assertEquals(1,state.getTotalClaims(WEEK));
        assertNull(field.get(state));
    }
    @Test void inconsistentPersistedCountCannotPermitDuplicate(){
        var state=new WeeklyBossClaimState();
        paid(state,WEEK,113003);
        assertDoesNotThrow(()->{
            var field=WeeklyBossClaimState.class.getDeclaredField("claimedBosses");
            field.setAccessible(true);field.set(state,new HashSet<Integer>());
        });
        assertFalse(state.quote(WEEK,113003,60).allowed());
        assertEquals(1,state.getTotalClaims(WEEK));
    }
    @Test void unpaidQuoteCannotBeRecordedDuringClockRollback(){
        var state=new WeeklyBossClaimState();
        var quote=state.quote(WEEK,113003,60);
        assertThrows(IllegalStateException.class,()->state.recordPaidClaim(PREVIOUS,113003,quote));
        assertEquals(0,state.getTotalClaims(WEEK));
    }
}
