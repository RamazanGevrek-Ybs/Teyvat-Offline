package emu.grasscutter.game.gacha;

import emu.grasscutter.utils.JsonUtils;
import java.io.IOException;
import java.io.StringReader;
import java.nio.channels.Channels;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.function.IntPredicate;

/** Optional immutable user-data calendar. No database, player mutation or secret logging. */
public final class PrivateBannerCalendar {
    static final String ENV = "TEYVAT_PRIVATE_BANNER_SHA256";
    static final long PERIOD = 21L * 86400;
    static final int COUNT = 18;
    static final int MAX_BYTES = 256 * 1024;
    private PrivateBannerCalendar() {}

    static List<GachaBanner> load(Path path, String expected, boolean rotationEnabled) throws IOException {
        if (rotationEnabled) throw new IOException("absolute calendar requires rotation disabled");
        if (expected == null || !expected.matches("[a-f0-9]{64}")) throw new IOException("invalid calendar pin");
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) throw new IOException("calendar file missing/not regular");
        byte[] data;
        try (var ch = Files.newByteChannel(path, Set.of(StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS));
                var stream = Channels.newInputStream(ch)) {
            data = stream.readNBytes(MAX_BYTES + 1);
        }
        if (data.length == 0 || data.length > MAX_BYTES) throw new IOException("calendar size");
        if (!sha(data).equals(expected)) throw new IOException("calendar checksum mismatch");
        try {
            var rows = JsonUtils.loadToList(new StringReader(new String(data, StandardCharsets.UTF_8)), GachaBanner.class);
            validate(rows);
            return rows;
        } catch (RuntimeException invalid) {
            // Do not propagate serialized row values, IDs, or banner names.
            throw new IOException("calendar structure rejected");
        }
    }
    /** Startup gate: never expose a lineup or serialized row in errors. */
    public static void requireReady(Path path, String expected, boolean rotationEnabled,
            String anchorText, long now) {
        try {
            if (anchorText == null || !anchorText.matches("[0-9]{1,10}"))
                throw new IOException("invalid season anchor");
            long anchor = Long.parseLong(anchorText);
            var rows = load(path, expected, rotationEnabled);
            long first = rows.stream().filter(PrivateBannerCalendar::isEvent)
                    .mapToLong(GachaBanner::getBeginTime).min().orElse(-1);
            if (anchor <= 0 || first != anchor || now < anchor || now >= anchor + COUNT * PERIOD)
                throw new IOException("inactive calendar or mismatched season anchor");
        } catch (IOException | RuntimeException invalid) {
            throw new IllegalStateException("Natural calendar rejected: verify private file, pin, anchor and active period");
        }
    }

    static boolean isEvent(GachaBanner banner) {
        return switch (banner.getBannerType()) {
            case CHARACTER, CHARACTER2, EVENT, WEAPON -> true;
            default -> false;
        };
    }
    static String sha(byte[] b) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b)); }
        catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
    /** Validate all drawable pools against loaded item metadata before an offline paid pull. */
    static boolean validRewardPools(IntPredicate exists, int cost, int wish, int[] base3,
            int[] featured4, int[] featured5, int[] fallback41, int[] fallback42,
            int[] fallback51, int[] fallback52) {
        if (cost <= 0 || !exists.test(cost) || (wish > 0 && !exists.test(wish))
                || base3 == null || base3.length == 0) return false;
        for (int[] pool : new int[][] {base3, featured4, featured5, fallback41, fallback42, fallback51, fallback52}) {
            if (pool == null) return false;
            for (int id : pool) if (id <= 0 || !exists.test(id)) return false;
        }
        // Original doFallbackRarePull uses defaults when both supplied pools are empty.
        if (fallback41.length == 0 && fallback42.length == 0)
            for (int id : GachaBanner.DEFAULT_FALLBACK_ITEMS_4_POOL_2)
                if (!exists.test(id)) return false;
        if (fallback51.length == 0 && fallback52.length == 0)
            for (int id : GachaBanner.DEFAULT_FALLBACK_ITEMS_5_POOL_2)
                if (!exists.test(id)) return false;
        return true;
    }
    static void validate(List<GachaBanner> rows) throws IOException {
        if (rows == null || rows.size() < 38 || rows.size() > 74) throw new IOException("calendar row count");
        Set<Integer> ids = new HashSet<>();
        var phases = new TreeMap<Integer,List<GachaBanner>>();
        int standard=0, beginner=0;
        for (var b : rows) {
            if (b == null || b.getScheduleId() <= 0 || !ids.add(b.getScheduleId())) throw new IOException("duplicate/invalid schedule");
            if (b.isDisabled() || b.getBannerType()==null) throw new IOException("disabled/invalid type");
            switch (b.getBannerType()) {
                case STANDARD -> standard++;
                case BEGINNER -> beginner++;
                case CHARACTER, CHARACTER2, EVENT, WEAPON -> {
                    if (b.getBeginTime() <= 0 || (long)b.getEndTime()-b.getBeginTime()+1 != PERIOD
                            || b.getRateUpItems4()==null || b.getRateUpItems4().length==0
                            || b.getRateUpItems5()==null || b.getRateUpItems5().length==0
                            || b.getPrefabPath()==null || b.getPrefabPath().isBlank()) throw new IOException("invalid event row");
                    phases.computeIfAbsent(b.getBeginTime(),k->new ArrayList<>()).add(b);
                }
                default -> throw new IOException("unexpected calendar type");
            }
            // Source uses onLoad defaults. In private mode validate once before clearing live banners.
            b.onLoad();
            if (b.isDeprecated() || b.isDisabled() || b.getCost(1).getCount() <= 0 || b.getCost(10).getCount() <= 0)
                throw new IOException("invalid payable banner");
        }
        if (standard!=1 || beginner!=1 || phases.size()!=COUNT) throw new IOException("calendar coverage");
        long prev=-1;
        for (var entry:phases.entrySet()) {
            int start=entry.getKey();var phase=entry.getValue();
            if (prev!=-1 && start-prev!=PERIOD) throw new IOException("non-contiguous calendar");
            long weapons=phase.stream().filter(b->b.getBannerType()==GachaBanner.BannerType.WEAPON).count();
            if (weapons!=1 || phase.size()<2 || phase.size()>3) throw new IOException("missing/duplicate category");
            prev=start;
        }
    }
}
