package emu.grasscutter.command.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;

import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.net.proto.SceneEntityInfoOuterClass.SceneEntityInfo;
import it.unimi.dsi.fastutil.ints.Int2FloatMap;
import java.util.Collections;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class SpawnLimitTest {
    private static GameEntity entity(boolean spawned) {
        var entity =
                new GameEntity(null) {
                    @Override
                    public void initAbilities() {}

                    @Override
                    public int getEntityTypeId() {
                        return 0;
                    }

                    @Override
                    public Int2FloatMap getFightProperties() {
                        return null;
                    }

                    @Override
                    public Position getPosition() {
                        return null;
                    }

                    @Override
                    public Position getRotation() {
                        return null;
                    }

                    @Override
                    public SceneEntityInfo toProto() {
                        return null;
                    }
                };
        entity.setSpawnedByCommand(spawned);
        return entity;
    }

    @Test
    void theWorldItselfDoesNotUseUpTheLimit() {
        var world = Collections.nCopies(1500, entity(false));
        assertEquals(1, SpawnCommand.allowedAmount(world, 1, 1000));
        assertEquals(1000, SpawnCommand.allowedAmount(world, 5000, 1000));
    }

    @Test
    void spawnedEntitiesDo() {
        var spawned = Collections.nCopies(998, entity(true));
        var scene = Stream.concat(spawned.stream(), Stream.of(entity(false))).toList();
        assertEquals(2, SpawnCommand.allowedAmount(scene, 5, 1000));
    }
}
