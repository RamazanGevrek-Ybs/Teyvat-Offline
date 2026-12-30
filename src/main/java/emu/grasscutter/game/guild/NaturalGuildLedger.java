package emu.grasscutter.game.guild;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Independent guild mission policy. IDs and period rules are save-format contracts. */
public final class NaturalGuildLedger {
    public static final int SCHEMA = 1;
    static final int PRIOR_RETRY_LIMIT = 32;
    public static final ZoneOffset RESET_ZONE = ZoneOffset.ofHours(3);
    public enum Activity { ENEMY, GATHER, CRAFT, DOMAIN, BOSS, EXPLORE }
    public enum Period {
        DAILY(5,8,10,80,1000,1), WEEKLY(12,30,30,250,4000,3);
        public final int minAr, target, primogems, adventureExp, mora, advice;
        Period(int minAr,int target,int primogems,int adventureExp,int mora,int advice) {
            this.minAr=minAr; this.target=target; this.primogems=primogems;
            this.adventureExp=adventureExp; this.mora=mora; this.advice=advice;
        }
        public LocalDate date(Instant now) {
            LocalDate day=now.atOffset(RESET_ZONE).minusHours(4).toLocalDate();
            return this == DAILY ? day : day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        }
        public String key(int uid, Instant now) {
            if (uid<=0) throw new IllegalArgumentException("uid");
            return "guild-v1:"+uid+":"+name()+":"+date(now);
        }
        /** Craft and domains are optional to prevent deadlocks for story-gated accounts. */
        public boolean eligible(int ar,Activity activity) {
            return ar>=minAr && activity!=null
                    && (activity==Activity.ENEMY || activity==Activity.GATHER || activity==Activity.EXPLORE || ar>=16);
        }
    }
    public enum Stage { OPEN, RESERVED, DELIVERED }
    public record State(int count, Stage stage) {}
    public record Event(Activity activity, String identity) {
        public Event {
            Objects.requireNonNull(activity);
            if(identity==null || !identity.matches("[A-Za-z0-9.:_-]{1,120}"))
                throw new IllegalArgumentException("invalid event identity");
        }
        public String key() { return activity.name()+":"+identity; }
    }
    public interface Store {
        State read(String key, Period period);
        /** Only completed OPEN prior periods, ordered and bounded. Older fixture stores may omit. */
        default List<String> completedOpenPriorKeys(int uid, Period period, Instant now) {
            return List.of();
        }
        State credit(String key, Period period, String uniqueEvent);
        boolean reserve(String key, Period period);
        boolean complete(String key, Period period);
    }
    public interface Grant {
        /** Callback is invoked only after admission, immediately before grant. */
        boolean grant(Period period, BooleanSupplier reserve);
    }
    public interface Notice { void send(String message); }
    private final Store store;
    public NaturalGuildLedger(Store store) { this.store=Objects.requireNonNull(store); }
    public void onLogin(int uid, int ar, Instant now, Grant grant, Notice notice) {
        for(Period p:Period.values()) if(ar>=p.minAr) {
            String key=p.key(uid,now);
            for(String prior : store.completedOpenPriorKeys(uid,p,now).stream()
                    .filter(Objects::nonNull).distinct().limit(PRIOR_RETRY_LIMIT).toList()) {
                var date=priorDate(uid,p,now,prior);
                if(date!=null) issue(prior,p,store.read(prior,p),grant,notice,label(p)+" ("+date+")");
            }
            State state=store.read(key,p);
            issue(key,p,state,grant,notice,label(p));
            State latest=store.read(key,p);
            notice.send(label(p)+": "+latest.count()+"/"+p.target+" | "+switch(latest.stage()) {
                case OPEN -> "Doğal dünyada farklı düşmanları yen veya farklı materyal noktalarından topla; doğal sandıkları aç. AR 16+ ücretli üretim ve reçineli boss/zindan ödülleri de sayılır.";
                case RESERVED -> "Ödül doğrulama bekliyor; ikinci kez dağıtılmaz.";
                case DELIVERED -> "Bu dönemin ödülü verildi.";
            });
        }
    }
    public void credit(int uid,int ar,Instant now,Event event,Grant grant,Notice notice) {
        for(Period p:Period.values()) if(p.eligible(ar,event.activity())) {
            String key=p.key(uid,now);
            issue(key,p,store.credit(key,p,event.key()),grant,notice,label(p));
        }
    }
    private static LocalDate priorDate(int uid,Period p,Instant now,String key) {
        String prefix="guild-v1:"+uid+":"+p.name()+":";
        if(!key.startsWith(prefix)) return null;
        try {
            var date=LocalDate.parse(key.substring(prefix.length()));
            if(!key.equals(prefix+date) || !date.isBefore(p.date(now))
                    || (p==Period.WEEKLY && date.getDayOfWeek()!=DayOfWeek.MONDAY)) return null;
            return date;
        } catch(java.time.DateTimeException badKey) { return null; }
    }
    private void issue(String key,Period p,State state,Grant grant,Notice notice,String label) {
        if(state.count()<p.target || state.stage()!=Stage.OPEN) return;
        if(grant.grant(p,()->store.reserve(key,p))) {
            // A failed final write must NOT retry; RESERVED is deliberately non-replayable.
            if(!store.complete(key,p)) throw new IllegalStateException("guild receipt unresolved");
            notice.send(label+" tamamlandı! Ödül otomatik verildi: "+p.primogems+
                    " Primogem, "+p.adventureExp+" AR EXP, "+p.mora+" Mora, "+p.advice+" karakter EXP materyali.");
        }
    }
    private static String label(Period p) { return p==Period.DAILY ? "Lonca günlük görevi" : "Lonca haftalık görevi"; }
}
