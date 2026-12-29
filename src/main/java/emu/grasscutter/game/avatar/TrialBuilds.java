package emu.grasscutter.game.avatar;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.GameDepot;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.inventory.EquipType;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.props.FightProperty;
import emu.grasscutter.utils.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Equipment of lent characters from level 70 on; the client data only holds a common one. */
public final class TrialBuilds {
    public static final String FILE = "Server/trial_avatar_builds.json";
    static final int MIN_LEVEL = 70;

    private static final int ARTIFACT_LEVEL = 21;

    /** Rolls of the four substats together at that level. */
    private static final int ROLLS = 9;

    /** The third best of the four values a roll can have, as on the characters in the data. */
    private static final int ROLL_QUALITY = 2;

    /** Substats that fill the gap when the main stat is already one of the chosen ones. */
    private static final List<Integer> OTHERS = List.of(23, 6, 28, 3);

    private static final List<EquipType> SLOTS =
            List.of(
                    EquipType.EQUIP_BRACER,
                    EquipType.EQUIP_NECKLACE,
                    EquipType.EQUIP_SHOES,
                    EquipType.EQUIP_RING,
                    EquipType.EQUIP_DRESS);

    /** Stats are named by the number of the fight property. */
    static final class Build {
        int avatarId;
        int weaponId;
        List<Integer> setIds;
        int sands;
        int goblet;
        int circlet;
        List<Integer> substats;
    }

    private static Map<Integer, Build> builds;

    static synchronized Build get(int avatarId, int level) {
        if (builds == null) {
            builds = new HashMap<>();
            try {
                JsonUtils.loadToList(FileUtils.getResourcePath(FILE), Build.class)
                        .forEach(b -> builds.put(b.avatarId, b));
            } catch (Exception e) {
                Grasscutter.getLogger().warn("No equipment for lent characters: {}", e.toString());
            }
        }
        return level < MIN_LEVEL ? null : builds.get(avatarId);
    }

    static List<GameItem> artifacts(Build build) {
        var artifacts = new ArrayList<GameItem>();
        for (int i = 0; i < SLOTS.size(); i++) {
            var slot = SLOTS.get(i);
            int set = build.setIds.get(i % build.setIds.size());
            var item =
                    GameData.getItemDataMap().values().stream()
                            .filter(d -> d.getSetId() == set && d.getEquipType() == slot)
                            .filter(d -> d.getRankLevel() == 5 && d.getAppendPropNum() == 4)
                            .filter(d -> mainProp(d, build) != 0)
                            .findFirst();
            if (item.isEmpty()) continue;
            var artifact = new GameItem(item.get());
            artifact.setLevel(ARTIFACT_LEVEL);
            artifact.setMainPropId(mainProp(item.get(), build));
            artifact.getAppendPropIdList().clear();
            artifact.getAppendPropIdList()
                    .addAll(substats(item.get(), build, mainStat(slot, build)));
            artifacts.add(artifact);
        }
        return artifacts;
    }

    private static int mainStat(EquipType slot, Build build) {
        return switch (slot) {
            case EQUIP_SHOES -> build.sands;
            case EQUIP_RING -> build.goblet;
            case EQUIP_DRESS -> build.circlet;
            default -> 0;
        };
    }

    private static int mainProp(ItemData item, Build build) {
        int stat = mainStat(item.getEquipType(), build);
        var props = GameDepot.getRelicMainPropList(item.getMainPropDepotId());
        if (props == null) return 0;
        return props.stream()
                .filter(p -> stat == 0 || p.getFightProp() == FightProperty.getPropById(stat))
                .mapToInt(p -> p.getId())
                .findFirst()
                .orElse(0);
    }

    static List<Integer> chooseSubstats(List<Integer> wanted, int mainStat) {
        var stats = new ArrayList<Integer>();
        wanted.stream().filter(s -> s != mainStat).forEach(stats::add);
        for (int s : OTHERS)
            if (stats.size() < 4 && s != mainStat && !stats.contains(s)) stats.add(s);
        return stats;
    }

    private static List<Integer> substats(ItemData item, Build build, int mainStat) {
        var affixes = GameDepot.getRelicAffixList(item.getAppendPropDepotId());
        if (affixes == null) return List.of();
        var rolls = new ArrayList<Integer>();
        for (int stat : chooseSubstats(build.substats, mainStat)) {
            var values =
                    affixes.stream()
                            .filter(a -> a.getFightProp() == FightProperty.getPropById(stat))
                            .sorted(
                                    (a, b) ->
                                            Float.compare(a.getPropValue(), b.getPropValue()))
                            .toList();
            if (!values.isEmpty())
                rolls.add(values.get(Math.min(ROLL_QUALITY, values.size() - 1)).getId());
        }
        if (rolls.isEmpty()) return rolls;
        for (int i = 0, first = rolls.size(); i + first < ROLLS; i++) rolls.add(rolls.get(i % first));
        return rolls;
    }

    private TrialBuilds() {}
}
