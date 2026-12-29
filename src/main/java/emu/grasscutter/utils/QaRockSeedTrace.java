package emu.grasscutter.utils;

import emu.grasscutter.game.ability.Ability;
import emu.grasscutter.game.entity.EntityBaseGadget;
import emu.grasscutter.game.entity.EntityClientGadget;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.player.Player;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.lang.ref.WeakReference;
import java.util.LinkedHashSet;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/** Passive, opt-in, single-account diagnostics; no packet payloads, player identity or positions. */
public final class QaRockSeedTrace {
    private static final boolean ENABLED = "1".equals(System.getenv("TEYVAT_QA_ROCK"));
    private static final int LIMIT = 2 * 1024 * 1024;
    private static final ArrayBlockingQueue<String> QUEUE = new ArrayBlockingQueue<>(512);
    private static final AtomicLong SEQ = new AtomicLong(), DROPS = new AtomicLong();
    private static volatile boolean failed;
    private static final KnownIds HISTORY = new KnownIds();
    static {
        if (ENABLED) {
            Thread writer = new Thread(QaRockSeedTrace::write, "qa-rock-seed-trace");
            writer.setDaemon(true);
            writer.start();
        }
    }
    private QaRockSeedTrace() {}
    public static boolean known(int id) {
        return id == 70330017 || id == 70330018 || id == 70330019
                || id == 70330020 || id == 70330021 || id == 70330022;
    }
    static boolean eligible(int scene, int sourceType, int targetType) {
        return scene == 20121 && (known(sourceType) || known(targetType));
    }
    /** Passive provenance only: scoped to one actual scene identity, bounded and never used to route. */
    static final class KnownIds {
        static final int CAP = 256;
        private WeakReference<Object> scene = new WeakReference<>(null);
        private final LinkedHashSet<Integer> ids = new LinkedHashSet<>();
        private void scope(Object current) {
            if (scene.get() != current) { ids.clear(); scene = new WeakReference<>(current); }
        }
        synchronized void remember(Object current, int id, int type) {
            scope(current);
            if (current == null || id == 0 || !known(type)) return;
            ids.remove(id); ids.add(id);
            while (ids.size() > CAP) ids.remove(ids.iterator().next());
        }
        synchronized boolean contains(Object current, int id) {
            scope(current);
            return id != 0 && ids.contains(id);
        }
        synchronized int size() { return ids.size(); }
    }
    static boolean related(int scene, int sourceType, int targetType, int ability,
            boolean remembered, boolean exactDirect, int createType) {
        return scene == 20121 && (known(sourceType) || known(targetType)
                || (ability >= 1 && ability <= 6) || remembered || exactDirect || known(createType));
    }
    static boolean exactMissingDirect(GameEntity entity, int a, int b, int c) {
        return entity == null && a == 201 && b == 0 && c == 0;
    }
    private static int type(GameEntity e) {
        return e instanceof EntityBaseGadget gadget ? gadget.getGadgetId() : 0;
    }
    private static int id(GameEntity e) { return e == null ? 0 : e.getId(); }
    private static int state(GameEntity e) {
        return e instanceof EntityGadget gadget ? gadget.getState()
                : e instanceof EntityClientGadget gadget ? gadget.getGadgetState() : -1;
    }
    private static int owner(GameEntity e) {
        return e instanceof EntityClientGadget gadget ? gadget.getOwnerEntityId() : 0;
    }
    private static int target(GameEntity e) {
        return e instanceof EntityClientGadget gadget ? gadget.getTargetEntityId() : 0;
    }
    private static int group(GameEntity e) { return e == null ? 0 : e.getGroupId(); }
    private static int config(GameEntity e) { return e == null ? 0 : e.getConfigId(); }
    private static int live(Player p, GameEntity e) {
        return e != null && p.getScene().getEntities().get(e.getId()) == e ? 1 : 0;
    }
    public static int abilityCode(Ability a) {
        if (a == null || a.getData() == null) return 0;
        String name = a.getData().abilityName;
        if ("SceneObj_Gear_ElemForce_Rock".equals(name)) return 1;
        if ("SceneObj_Gear_RockForce_Bullet".equals(name)) return 2;
        if ("SceneObj_Gear_ElemForce_Base_Rock".equals(name)) return 3;
        if ("SceneObj_Gear_ElemForce_Rock_AbsorbBullet".equals(name)) return 4;
        if ("Element_RockSeed_Controller".equals(name)) return 5;
        if ("SceneObj_Gear_ElemForce_RockSeed".equals(name)) return 6;
        return 0;
    }
    public static void action(Ability ability, GameEntity target, int kind, int a, int b, int c) {
        if (!ENABLED || failed) return;
        try {
            var source = ability == null ? null : ability.getOwner();
            var p = ability == null ? null : ability.getPlayerOwner();
            if (p == null && source instanceof EntityClientGadget gadget) p = gadget.getOwner();
            if (p == null && source != null && source.getScene() != null) p = source.getScene().getHost();
            observeScoped(p, kind, source, target, abilityCode(ability), a, b, c, 0, abilityCode(ability), 0, 0, false, 0);
        } catch (RuntimeException ignored) {}
    }
    public static void invoke(Player p, int kind, GameEntity source, GameEntity resolvedTarget,
            int rawSource, int rawTarget, int localId, int abilityId, int modifierId, int actionType, int abilityCode) {
        if (!ENABLED || failed) return;
        try {
            GameEntity target = resolvedTarget;
            if (target == null && p != null && p.getScene() != null)
                target = p.getScene().getEntities().get(rawTarget);
            // Missing-source and fallback conditions stay visible via the raw IDs.
            observeScoped(p, kind, source, target, rawSource, rawTarget, localId, abilityId, modifierId, abilityCode, rawSource, rawTarget, false, 0);
            if (kind == 12) observeScoped(p, 13, source, target, localId, actionType, rawTarget, abilityCode, 0, abilityCode, rawSource, rawTarget, false, 0);
        } catch (RuntimeException ignored) {}
    }
    public static void createAttempt(Player p, GameEntity existing, int rawId, int rawType,
            int rawOwner, int rawTarget) {
        observeScoped(p, 39, existing, null, rawId, rawType, rawOwner, rawTarget, 0,
                0, rawId, rawTarget, false, rawType);
    }
    public static void direct(Player p, int kind, GameEntity entity, int rawId,
            int a, int b, int c, int response) {
        boolean missingSignature = exactMissingDirect(entity, a, b, c);
        if (kind == 30)
            observeScoped(p, kind, entity, null, a,b,c,rawId,0,0,rawId,0,missingSignature,0);
        else
            observeScoped(p, kind, entity, null, response,a,b,c,rawId,0,rawId,0,missingSignature,0);
    }
    public static void lifecycle(Player p, int kind, GameEntity s, int rawId) {
        observeScoped(p, kind, s, null, rawId,0,0,0,0,0,rawId,0,false,0);
    }
    public static void observe(Player p, int kind, GameEntity s, GameEntity t,
            int a, int b, int c, int d, int e) {
        observeScoped(p, kind, s, t, a,b,c,d,e,0,0,0,false,0);
    }
    private static void observeScoped(Player p, int kind, GameEntity s, GameEntity t,
            int a, int b, int c, int d, int e, int ability, int rawSource, int rawTarget,
            boolean exactDirect, int createType) {
        if (!ENABLED || failed) return;
        try {
            if (!QaEventTrace.enabledFor(p) || p.getScene() == null || p.getSceneId() != 20121) return;
            var scene = p.getScene();
            // Remember only actual observed known gadgets or an explicitly reported known create
            // config. The latter is unverified client input and is logged as such (kind 39).
            HISTORY.remember(scene,id(s),type(s)); HISTORY.remember(scene,id(t),type(t));
            HISTORY.remember(scene,rawSource,createType);
            boolean remembered = HISTORY.contains(scene,rawSource) || HISTORY.contains(scene,rawTarget);
            if (!related(p.getSceneId(),type(s),type(t),ability,remembered,exactDirect,createType)) return;
            int seed = Integer.MIN_VALUE;
            var team = p.getTeamManager();
            if (team != null && team.getEntity() != null) {
                var v = team.getEntity().getGlobalAbilityValues().get("_HAS_ELEMFORCE_ROCK");
                if (v != null && Float.isFinite(v)) seed = Float.floatToIntBits(v);
            }
            String row = line(SEQ.incrementAndGet(), kind, p.getSceneId(),
                    id(s), type(s), group(s), config(s), owner(s), target(s), state(s), live(p,s),
                    type(p.getScene().getEntities().get(owner(s))),
                    id(t), type(t), group(t), config(t), state(t), live(p,t),
                    seed, a,b,c,d,e, ability, remembered ? 1 : 0, exactDirect ? 1 : 0, createType);
            if (!QUEUE.offer(row)) DROPS.incrementAndGet();
        } catch (RuntimeException ignored) {}
    }
    /** Fixed numeric fields; never serializes objects, packet bytes or arbitrary strings. */
    static String line(long seq, int kind, int scene, int... values) {
        StringBuilder out = new StringBuilder(192).append(Instant.now()).append(" seq=")
                .append(seq).append(" kind=").append(kind).append(" scene=").append(scene);
        for (int i=0;i<values.length;i++) out.append(" v").append(i).append('=').append(values[i]);
        return out.append('\n').toString();
    }
    private static void write() {
        Path target = Path.of("logs","qa-rock-seed-trace.log");
        int bytes=0;
        try {
            Files.createDirectories(target.getParent());
            Files.createFile(target, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
            try (var out=Files.newBufferedWriter(target, StandardCharsets.US_ASCII,
                    StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
                while(bytes < LIMIT) {
                    String s=QUEUE.poll(250, TimeUnit.MILLISECONDS);
                    if(s!=null) { if(bytes+s.length()>LIMIT) break; out.write(s);bytes+=s.length(); }
                    long lost=DROPS.getAndSet(0);
                    if(lost>0) {
                        String row=line(SEQ.incrementAndGet(),99,20121,(int)Math.min(lost,Integer.MAX_VALUE));
                        if(bytes+row.length()>LIMIT)break;out.write(row);bytes+=row.length();
                    }
                    if(QUEUE.isEmpty())out.flush();
                }
            }
        } catch(Exception ignored) {
            // Existing file, permission or I/O failure disables observation only.
        } finally { failed=true;QUEUE.clear(); }
    }
}