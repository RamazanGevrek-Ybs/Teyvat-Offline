package emu.grasscutter.game.tower;

import dev.morphia.annotations.Entity;
import java.util.*;

@Entity
public class TowerLevelRecord {
    /** floorId in config */
    private int floorId;

    /** LevelId - Stars */
    private Map<Integer, Integer> passedLevelMap;

    private int floorStarRewardProgress;

    public TowerLevelRecord() {}

    public TowerLevelRecord(int floorId) {
        this.floorId = floorId;
        this.passedLevelMap = new HashMap<>();
        this.floorStarRewardProgress = 0;
    }

    public TowerLevelRecord setLevelStars(int levelId, int stars) {
        var map = getPassedLevelMap();
        if (map == null) {
            map = new HashMap<>();
            passedLevelMap = map;
        }
        if (levelId > 0 && stars >= 0 && stars <= 3) {
            map.put(levelId, stars);
        }
        return this;
    }

    public int getLevelStars(int levelId) {
        var map = getPassedLevelMap();
        return map == null ? 0 : map.getOrDefault(levelId, 0);
    }

    public int getStarCount() {
        var map = getPassedLevelMap();
        return map == null ? 0 : map.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * A BSON integer-keyed map can contain a string key alongside its integer equivalent.
     * Canonicalize at the common read boundary so reward eligibility and both packet serializers
     * see the same map. Distinct representations of one chamber never add their stars together.
     */
    private Map<Integer, Integer> canonicalStarMap() {
        if (passedLevelMap == null) return null;
        Map<Integer, Integer> clean = new HashMap<>();
        boolean changed = false;
        for (var entry : ((Map<?, ?>) passedLevelMap).entrySet()) {
            Object key = entry.getKey();
            int id = canonicalLevelId(key);
            Object value = entry.getValue();
            if (id <= 0 || !(value instanceof Integer stars) || stars < 0 || stars > 3) {
                changed = true;
                continue;
            }
            if (!(key instanceof Integer)) changed = true;
            clean.merge(id, stars, Math::max);
        }
        if (changed || clean.size() != passedLevelMap.size()) passedLevelMap = clean;
        return passedLevelMap;
    }

    private static int canonicalLevelId(Object key) {
        if (key instanceof Integer id) return id;
        if (key instanceof String text) {
            try {
                int id = Integer.parseInt(text);
                if (Integer.toString(id).equals(text)) return id;
            } catch (NumberFormatException invalid) {
                return 0;
            }
        }
        return 0;
    }

    public int getFloorId() {
        return floorId;
    }

    public void setFloorId(int floorId) {
        this.floorId = floorId;
    }

    public Map<Integer, Integer> getPassedLevelMap() {
        return canonicalStarMap();
    }

    public void setPassedLevelMap(Map<Integer, Integer> passedLevelMap) {
        this.passedLevelMap = passedLevelMap;
    }

    public int getFloorStarRewardProgress() {
        return floorStarRewardProgress;
    }

    public void setFloorStarRewardProgress(int floorStarRewardProgress) {
        this.floorStarRewardProgress = floorStarRewardProgress;
    }
}
