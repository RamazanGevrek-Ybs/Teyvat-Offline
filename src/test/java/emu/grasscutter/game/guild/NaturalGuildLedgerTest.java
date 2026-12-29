package emu.grasscutter.game.guild;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.game.guild.NaturalGuildLedger.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

class NaturalGuildLedgerTest {
    static final Instant NOW=Instant.parse("2026-12-30T08:00:00Z");
    static class Memory implements Store {
        final Map<String,Set<String>> events=new HashMap<>();
        final Map<String,Stage> stages=new HashMap<>();
        boolean failComplete=false;
        @Override public synchronized State read(String key,Period p) {
            return new State(events.getOrDefault(key,Set.of()).size(),stages.getOrDefault(key,Stage.OPEN));
        }
        @Override public synchronized State credit(String key,Period p,String event) {
            if(read(key,p).count()<p.target && read(key,p).stage()==Stage.OPEN)
                events.computeIfAbsent(key,k->new HashSet<>()).add(event);
            return read(key,p);
        }
        @Override public synchronized boolean reserve(String key,Period p) {
            if(read(key,p).count()!=p.target || read(key,p).stage()!=Stage.OPEN) return false;
            stages.put(key,Stage.RESERVED); return true;
        }
        @Override public synchronized boolean complete(String key,Period p) {
            if(failComplete || read(key,p).stage()!=Stage.RESERVED) return false;
            stages.put(key,Stage.DELIVERED);return true;
        }
    }
    static class Fixture {
        final Memory store=new Memory();
        final AtomicInteger paid=new AtomicInteger();
        final List<String> notices=new ArrayList<>();
        final NaturalGuildLedger ledger=new NaturalGuildLedger(store);
        Grant grant=(p,reserve)->{
            if(!reserve.getAsBoolean()) return false;
            paid.incrementAndGet();return true;
        };
        void credit(int uid,int ar,Instant t,Activity a,int i) {
            ledger.credit(uid,ar,t,new Event(a,"spawn:"+i),grant,notices::add);
        }
        State state(int uid,Period p,Instant t){return store.read(p.key(uid,t),p);}
    }
    @Test void resetAtFourTurkishTime(){
        assertEquals(LocalDate.of(2026,12,29),Period.DAILY.date(Instant.parse("2026-12-30T00:59:59Z")));
        assertEquals(LocalDate.of(2026,12,30),Period.DAILY.date(Instant.parse("2026-12-30T01:00:00Z")));
    }
    @Test void weeklyResetAtMonday() {
        assertEquals(LocalDate.of(2026,12,21),Period.WEEKLY.date(Instant.parse("2026-12-28T00:59:59Z")));
        assertEquals(LocalDate.of(2026,12,28),Period.WEEKLY.date(Instant.parse("2026-12-28T01:00:00Z")));
    }
    @Test void arEligibility(){
        Fixture f=new Fixture();
        f.credit(1,4,NOW,Activity.GATHER,1);
        assertEquals(0,f.state(1,Period.DAILY,NOW).count());
        f.credit(1,5,NOW,Activity.GATHER,1);
        f.credit(1,5,NOW,Activity.CRAFT,2);
        assertEquals(1,f.state(1,Period.DAILY,NOW).count());
        assertEquals(0,f.state(1,Period.WEEKLY,NOW).count());
        f.credit(1,16,NOW,Activity.CRAFT,2);
        assertEquals(2,f.state(1,Period.DAILY,NOW).count());
        assertEquals(1,f.state(1,Period.WEEKLY,NOW).count());
    }
    @Test void optionalHighArActivitiesNotRequired(){
        Fixture f=new Fixture();
        for(int i=0;i<8;i++) f.credit(1,5,NOW,Activity.ENEMY,i);
        assertEquals(1,f.paid.get());
        assertEquals(Stage.DELIVERED,f.state(1,Period.DAILY,NOW).stage());
    }
    @Test void sameWorldSpawnRepeatedOnlyOnce(){
        Fixture f=new Fixture();
        for(int i=0;i<100;i++) f.credit(1,20,NOW,Activity.GATHER,1);
        assertEquals(1,f.state(1,Period.DAILY,NOW).count());
        assertEquals(1,f.state(1,Period.WEEKLY,NOW).count());
        assertEquals(0,f.paid.get());
    }
    @Test void categoriesDoNotCollide(){
        Fixture f=new Fixture();
        for(var a:Activity.values()) f.credit(1,20,NOW,a,1);
        assertEquals(Activity.values().length,f.state(1,Period.DAILY,NOW).count());
    }
    @Test void receiptIdDotsAreAccepted(){
        assertEquals("DOMAIN:123.abc-def",new Event(Activity.DOMAIN,"123.abc-def").key());
        assertThrows(IllegalArgumentException.class,()->new Event(Activity.DOMAIN,"bad id"));
        assertThrows(IllegalArgumentException.class,()->new Event(Activity.DOMAIN,"x".repeat(121)));
    }
    @Test void cappedDailyAndWeekly() {
        Fixture f=new Fixture();
        for(int i=0;i<80;i++) f.credit(1,20,NOW,Activity.GATHER,i);
        assertEquals(2,f.paid.get());
        assertEquals(8,f.state(1,Period.DAILY,NOW).count());
        assertEquals(30,f.state(1,Period.WEEKLY,NOW).count());
        assertEquals(Stage.DELIVERED,f.state(1,Period.WEEKLY,NOW).stage());
    }
    @Test void twoPlayersIndependent() {
        Fixture f=new Fixture();
        for(int i=0;i<8;i++) f.credit(1,20,NOW,Activity.GATHER,i);
        assertEquals(0,f.state(2,Period.DAILY,NOW).count());
        assertNotEquals(Period.DAILY.key(1,NOW),Period.DAILY.key(2,NOW));
    }
    @Test void dailyRotationKeepsWeekAndOldClaim(){
        Fixture f=new Fixture();
        for(int i=0;i<8;i++) f.credit(1,20,NOW,Activity.GATHER,i);
        Instant tomorrow=NOW.plusSeconds(86400);
        for(int i=0;i<8;i++) f.credit(1,20,tomorrow,Activity.GATHER,i);
        assertEquals(2,f.paid.get());
        assertEquals(8,f.state(1,Period.WEEKLY,tomorrow).count());
        for(int i=0;i<8;i++) f.credit(1,20,NOW,Activity.GATHER,i);
        assertEquals(2,f.paid.get());
    }
    @Test void failedAdmissionRetryOnNextLogin(){
        Fixture f=new Fixture();
        f.grant=(p,r)->false;
        for(int i=0;i<8;i++) f.credit(1,5,NOW,Activity.GATHER,i);
        assertEquals(Stage.OPEN,f.state(1,Period.DAILY,NOW).stage());
        f.ledger.onLogin(1,5,NOW,(p,r)->{if(!r.getAsBoolean())return false;f.paid.incrementAndGet();return true;},f.notices::add);
        assertEquals(1,f.paid.get());
    }
    @Test void ambiguousCrashReservationNeverReplayed(){
        Fixture f=new Fixture();
        f.grant=(p,r)->{ assertTrue(r.getAsBoolean());throw new IllegalStateException("simulated crash"); };
        for(int i=0;i<7;i++) f.credit(1,5,NOW,Activity.GATHER,i);
        assertThrows(IllegalStateException.class,()->f.credit(1,5,NOW,Activity.GATHER,7));
        assertEquals(Stage.RESERVED,f.state(1,Period.DAILY,NOW).stage());
        var restarted=new NaturalGuildLedger(f.store);
        restarted.onLogin(1,5,NOW,(p,r)->{fail("must not replay");return false;},f.notices::add);
        assertEquals(0,f.paid.get());
    }
    @Test void completionWriteFailureDoesNotDuplicate(){
        Fixture f=new Fixture(); f.store.failComplete=true;
        for(int i=0;i<7;i++)f.credit(1,5,NOW,Activity.ENEMY,i);
        assertThrows(IllegalStateException.class,()->f.credit(1,5,NOW,Activity.ENEMY,7));
        assertEquals(1,f.paid.get());assertEquals(Stage.RESERVED,f.state(1,Period.DAILY,NOW).stage());
        f.ledger.onLogin(1,5,NOW,f.grant,f.notices::add);
        assertEquals(1,f.paid.get());
    }
    @Test void concurrentCompletersOnlyOneReserve() throws Exception {
        Memory m=new Memory(); var ledger=new NaturalGuildLedger(m); AtomicInteger paid=new AtomicInteger();
        try(var pool=Executors.newFixedThreadPool(4)) {
            var calls=new ArrayList<Future<?>>();
            for(int i=0;i<100;i++) {
                int event=i;
                calls.add(pool.submit(()->ledger.credit(1,5,NOW,new Event(Activity.GATHER,"g:"+event),
                        (p,r)->{if(!r.getAsBoolean())return false;paid.incrementAndGet();return true;},s->{})));
            }
            for(var result:calls) result.get();
        }
        assertEquals(1,paid.get());
        assertEquals(Stage.DELIVERED,m.read(Period.DAILY.key(1,NOW),Period.DAILY).stage());
    }
    @Test void maximumWeeklyEconomyIsFixed(){
        assertEquals(100,Period.DAILY.primogems*7+Period.WEEKLY.primogems);
        assertEquals(810,Period.DAILY.adventureExp*7+Period.WEEKLY.adventureExp);
        assertEquals(11000,Period.DAILY.mora*7+Period.WEEKLY.mora);
        assertEquals(10,Period.DAILY.advice *7+Period.WEEKLY.advice);
    }
    @Test void explicitOptInRequiredByDefault(){
        assertNull(System.getenv("TEYVAT_NATURAL_GUILD_ENABLED"));
        assertFalse(NaturalGuildMissions.enabled());
    }
}
