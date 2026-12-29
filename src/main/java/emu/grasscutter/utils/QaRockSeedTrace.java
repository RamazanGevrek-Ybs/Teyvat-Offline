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
            observe(p, kind, source, target, abilityCode(ability), a, b, c, 0);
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
            observe(p, kind, source, target, rawSource, rawTarget, localId, abilityId, modifierId);
            if (kind == 12) observe(p, 13, source, target, localId, actionType, rawTarget, abilityCode, 0);
        } catch (RuntimeException ignored) {}
    }
    public static void observe(Player p, int kind, GameEntity s, GameEntity t,
            int a, int b, int c, int d, int e) {
        if (!ENABLED || failed) return;
        try {
            if (!QaEventTrace.enabledFor(p) || p.getScene() == null
                    || !eligible(p.getSceneId(), type(s), type(t))) return;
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
                    seed, a,b,c,d,e);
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