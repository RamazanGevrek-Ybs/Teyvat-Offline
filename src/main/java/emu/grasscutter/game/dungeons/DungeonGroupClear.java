package emu.grasscutter.game.dungeons;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.dungeons.enums.DungeonPassConditionType;
import emu.grasscutter.game.entity.EntityMonster;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.world.Scene;
import java.util.Collection;

/**
 * Reports a monster group as defeated once none of its monsters is left. The dungeon rule names a
 * group, not a monster, so a single kill must not settle the dungeon.
 */
public final class DungeonGroupClear {
    /** Scripts answer the last death of a wave with the next wave, which needs a moment. */
    private static final int CONFIRM_TICKS = 2;

    private DungeonGroupClear() {}

    public static void onMonsterDeath(Scene scene, int groupId) {
        var dungeon = scene.getDungeonManager();
        if (dungeon == null || groupId <= 0) return;
        String runId;
        synchronized (dungeon) {
            if (scene.getDungeonManager() != dungeon || !dungeon.waitsForGroup(groupId)
                    || !isCleared(scene.getEntities().values(), groupId)) return;
            runId = dungeon.getClaimOperationId();
        }
        Grasscutter.getGameServer()
                .getScheduler()
                .scheduleDelayedTask(() -> confirm(scene, dungeon, groupId, runId), CONFIRM_TICKS);
    }

    static void confirm(Scene scene, DungeonManager dungeon, int groupId) {
        confirm(scene, dungeon, groupId, dungeon.getClaimOperationId());
    }

    private static void confirm(Scene scene, DungeonManager dungeon, int groupId, String runId) {
        synchronized (dungeon) {
            // In-place restart resets conditions before the new group's spawn. A delayed
            // confirmation from the previous run may not mistake that empty window for a kill.
            if (scene.getDungeonManager() != dungeon
                    || !runId.equals(dungeon.getClaimOperationId())
                    || !dungeon.waitsForGroup(groupId)
                    || !isCleared(scene.getEntities().values(), groupId)) return;
            dungeon.triggerEvent(DungeonPassConditionType.DUNGEON_COND_KILL_GROUP_MONSTER, groupId);
        }
    }

    static boolean isCleared(Collection<GameEntity> entities, int groupId) {
        return entities.stream()
                .noneMatch(
                        entity ->
                                entity instanceof EntityMonster
                                        && entity.getGroupId() == groupId
                                        && !entity.isDead());
    }
}
