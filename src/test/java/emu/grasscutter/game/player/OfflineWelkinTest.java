package emu.grasscutter.game.player;

import static org.junit.jupiter.api.Assertions.*;
import java.time.*;
import java.util.*;
import java.lang.reflect.InvocationTargetException;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.CardProductRewardNotifyOuterClass.CardProductRewardNotify;
import org.junit.jupiter.api.Test;

@org.junit.jupiter.api.extension.ExtendWith(emu.grasscutter.ServerResourceFixture.class)
class OfflineWelkinTest {
    static final LocalDate START = LocalDate.of(2026, 12, 30);
    static Date date(LocalDate d) { return Date.from(d.atStartOfDay(ZoneId.systemDefault()).toInstant()); }
    static void grant(Fake p, LocalDate d) {
        try {
            var method=Player.class.getDeclaredMethod("grantOfflineWelkin", Date.class);
            method.invoke(p,date(d));
        } catch(NoSuchMethodException missing) {
            p.getTodayMoonCard(date(d));
        } catch(InvocationTargetException wrapped) {
            if(wrapped.getCause() instanceof RuntimeException e) throw e;
            throw new AssertionError(wrapped.getCause());
        } catch(ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    static class Fake extends Player {
        final List<BasePacket> packets=new ArrayList<>();
        int writes;
        boolean fail;
        Fake() {
            getProperties().put(PlayerProperty.PROP_PLAYER_HCOIN.getId(), 12);
            getProperties().put(PlayerProperty.PROP_PLAYER_MCOIN.getId(), 7);
        }
        // Candidate override; baseline class has no such method.
        void persistOfflineWelkin() {
            writes++;
            if(fail) throw new IllegalStateException("simulated lost ACK");
        }
        @Override public void save() {}
        @Override public void sendPacket(BasePacket p) { packets.add(p); }
    }
    @Test void dayOneAndRepeat() throws Exception {
        var p=new Fake();
        grant(p, START);
        assertEquals(102,p.getPrimogems()); assertEquals(307,p.getCrystals());
        assertEquals(1,p.writes); assertEquals(1,p.getMoonCardGetTimes().size());
        assertEquals(30,CardProductRewardNotify.parseFrom(p.packets.getLast().getData()).getRemainDays());
        grant(p, START);
        assertEquals(102,p.getPrimogems()); assertEquals(307,p.getCrystals());
        assertEquals(1,p.writes);
    }
    @Test void missedDaysNoBackfillAndFixedRenewal() {
        var p=new Fake();
        grant(p,START);
        grant(p,START.plusDays(5));
        assertEquals(192,p.getPrimogems()); assertEquals(307,p.getCrystals());
        grant(p,START.plusDays(30));
        assertEquals(282,p.getPrimogems()); assertEquals(607,p.getCrystals());
        grant(p,START.plusDays(99));
        assertEquals(372,p.getPrimogems()); assertEquals(907,p.getCrystals());
        assertEquals(date(START.plusDays(90)),p.getMoonCardStartTime());
    }
    @Test void reloadReceiptAndBalance() {
        var p=new Fake(); grant(p,START);
        var reloaded=new Fake();
        reloaded.setMoonCard(p.inMoonCard());
        reloaded.setMoonCardStartTime(p.getMoonCardStartTime());
        reloaded.setMoonCardDuration(p.getMoonCardDuration());
        reloaded.setMoonCardGetTimes(new HashSet<>(p.getMoonCardGetTimes()));
        reloaded.getProperties().putAll(p.getProperties());
        grant(reloaded,START); assertEquals(102,reloaded.getPrimogems()); assertEquals(307,reloaded.getCrystals());
        assertEquals(0,reloaded.writes);
        grant(reloaded,START.plusDays(1)); assertEquals(192,reloaded.getPrimogems());
    }
    @Test void failedAckNoDuplicateAndNoSuccessPacket() {
        var p=new Fake(); p.fail=true;
        assertThrows(IllegalStateException.class,()->grant(p,START));
        assertEquals(0,p.packets.size());
        assertEquals(102,p.getPrimogems()); assertEquals(307,p.getCrystals());
        p.fail=false; grant(p,START);
        assertEquals(102,p.getPrimogems()); assertEquals(307,p.getCrystals()); assertEquals(2,p.writes);
        grant(p,START); assertEquals(2,p.writes);
    }
    @Test void legacyPaidCardPreserved() {
        var p=new Fake(); p.setMoonCard(true); p.setMoonCardStartTime(date(START.minusDays(5))); p.setMoonCardDuration(60);
        grant(p,START);
        assertEquals(102,p.getPrimogems()); assertEquals(7,p.getCrystals());
        assertEquals(60,p.getMoonCardDuration()); assertEquals(date(START.minusDays(5)),p.getMoonCardStartTime());
    }
    @Test void backwardsClockAndCorruptRecordFailClosed() {
        var p=new Fake(); grant(p,START);
        grant(p,START.minusDays(1)); assertEquals(102,p.getPrimogems()); assertEquals(307,p.getCrystals());
        var broken=new Fake(); broken.setMoonCardDuration(30); grant(broken,START);
        assertEquals(12,broken.getPrimogems()); assertEquals(7,broken.getCrystals());
    }
    @Test void overflowNoPartialGrant() {
        var p=new Fake(); p.getProperties().put(PlayerProperty.PROP_PLAYER_MCOIN.getId(),Integer.MAX_VALUE);
        assertThrows(IllegalStateException.class,()->grant(p,START));
        assertEquals(12,p.getPrimogems()); assertEquals(0,p.writes); assertEquals(0,p.packets.size());
        assertNull(p.getMoonCardStartTime());
    }
}
