package emu.grasscutter.game.dungeons;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.dungeon.DungeonData;
import emu.grasscutter.data.excels.dungeon.DungeonPassConfigData;
import emu.grasscutter.data.excels.monster.MonsterData;
import emu.grasscutter.game.entity.EntityMonster;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.game.world.World;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.utils.JsonUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class DungeonGroupClearTest {
    private static final int GROUP = 240007003;
    private static final int RULE = 992096;

    private final GameServer server = TestPlayers.server();
    private final QuietScene scene =
            new QuietScene(new World(new TestPlayers.TestPlayer(server, 992095)));

    @Test
    void theDungeonIsPassedWhenTheWholeGroupIsGone() throws Exception {
        var system = GameServer.class.getDeclaredField("dungeonSystem");
        system.setAccessible(true);
        system.set(server, new DungeonSystem(server));
        var rules = GameData.getDungeonPassConfigDataMap();
        rules.put(
                RULE,
                JsonUtils.decode(
                        "{id:992096,conds:[{condType:'DUNGEON_COND_KILL_GROUP_MONSTER',param:[240007003,0,0]}]}",
                        DungeonPassConfigData.class));
        try {
            var dungeon =
                    new DungeonManager(
                            scene,
                            JsonUtils.decode(
                                    "{id:3004,passCond:992096,type:'DUNGEON_FIGHT'}",
                                    DungeonData.class));
            scene.setDungeonManager(dungeon);
            assertTrue(dungeon.waitsForGroup(GROUP));
            assertFalse(dungeon.waitsForGroup(GROUP + 1));

            var first = monster(GROUP);
            var second = monster(GROUP);
            var other = monster(GROUP + 1);
            for (var entity : new EntityMonster[] {first, second, other})
                scene.getEntities().put(entity.getId(), entity);

            scene.getEntities().remove(first.getId());
            DungeonGroupClear.confirm(scene, dungeon, GROUP);
            assertFalse(dungeon.isFinishedSuccessfully(), "one enemy of the group is still alive");

            scene.getEntities().remove(second.getId());
            DungeonGroupClear.confirm(scene, dungeon, GROUP);
            assertTrue(dungeon.isFinishedSuccessfully());
            assertFalse(dungeon.waitsForGroup(GROUP));
        } finally {
            rules.remove(RULE);
        }
    }

    private EntityMonster monster(int groupId) {
        var data = JsonUtils.decode("{id:992097,hpBase:10}", MonsterData.class);
        var monster =
                new EntityMonster(scene, data, new Position(), new Position(), 1) {
                    @Override
                    public void initAbilities() {}
                };
        monster.setGroupId(groupId);
        return monster;
    }

    private static final class QuietScene extends TestWorld.TestScene {
        QuietScene(World world) {
            super(world, 992098, SceneType.SCENE_DUNGEON);
        }

        @Override
        public void broadcastPacket(BasePacket packet) {}
    }
}
