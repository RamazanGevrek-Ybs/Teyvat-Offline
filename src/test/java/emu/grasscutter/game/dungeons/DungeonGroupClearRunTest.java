package emu.grasscutter.game.dungeons;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.Grasscutter;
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
import emu.grasscutter.server.scheduler.ServerTaskScheduler;
import emu.grasscutter.utils.JsonUtils;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class DungeonGroupClearRunTest {
    private static final int RULE=991923, GROUP=991924;
    private final GameServer server=TestPlayers.server();
    private final ServerTaskScheduler scheduler=new ServerTaskScheduler();
    private final QuietScene scene=new QuietScene(new World(new TestPlayers.TestPlayer(server,991925)));
    private DungeonManager dungeon;
    private GameServer oldServer;
    private DungeonPassConfigData oldRule;

    @BeforeEach
    void setup() throws Exception {
        var serverField=Grasscutter.class.getDeclaredField("gameServer");
        serverField.setAccessible(true);
        oldServer=(GameServer)serverField.get(null);
        serverField.set(null,server);
        var schedulerField=GameServer.class.getDeclaredField("scheduler");
        schedulerField.setAccessible(true);
        schedulerField.set(server,scheduler);
        var systemField=GameServer.class.getDeclaredField("dungeonSystem");
        systemField.setAccessible(true);
        systemField.set(server,new DungeonSystem(server));
        oldRule=GameData.getDungeonPassConfigDataMap().put(RULE,JsonUtils.decode(
            "{id:"+RULE+",conds:[{condType:'DUNGEON_COND_KILL_GROUP_MONSTER',param:["+GROUP+",0,0]}]}",
            DungeonPassConfigData.class));
        dungeon=manager();
        scene.setDungeonManager(dungeon);
    }

    @AfterEach
    void restore() throws Exception {
        var field=Grasscutter.class.getDeclaredField("gameServer");
        field.setAccessible(true);
        field.set(null,oldServer);
        if(oldRule==null)GameData.getDungeonPassConfigDataMap().remove(RULE);
        else GameData.getDungeonPassConfigDataMap().put(RULE,oldRule);
    }

    @Test
    void priorRunConfirmationCannotSettleRestartedEmptyRun() {
        var mob=monster();
        scene.getEntities().remove(mob.getId());
        DungeonGroupClear.onMonsterDeath(scene,GROUP);
        assertNotNull(scheduler.getTask(0));
        String old=dungeon.getClaimOperationId();
        scheduler.runTasks(); // first of two confirmation ticks
        dungeon.restartDungeon();
        assertNotEquals(old,dungeon.getClaimOperationId());
        scheduler.runTasks(); // old callback in empty new run
        assertFalse(dungeon.isFinishedSuccessfully());
        assertTrue(dungeon.waitsForGroup(GROUP));

        var next=monster();
        scene.getEntities().remove(next.getId());
        DungeonGroupClear.onMonsterDeath(scene,GROUP);
        scheduler.runTasks();
        scheduler.runTasks();
        assertTrue(dungeon.isFinishedSuccessfully());
    }

    @Test
    void newWaveBeforeConfirmationStillPreventsPrematureFinish() {
        var old=monster();
        scene.getEntities().remove(old.getId());
        DungeonGroupClear.onMonsterDeath(scene,GROUP);
        scheduler.runTasks();
        var next=monster();
        scheduler.runTasks();
        assertFalse(dungeon.isFinishedSuccessfully());
        scene.getEntities().remove(next.getId());
        DungeonGroupClear.onMonsterDeath(scene,GROUP);
        scheduler.runTasks();
        scheduler.runTasks();
        assertTrue(dungeon.isFinishedSuccessfully());
    }

    @Test
    void oldManagerCannotSettleReplacementManager() {
        var last=monster();
        scene.getEntities().remove(last.getId());
        DungeonGroupClear.onMonsterDeath(scene,GROUP);
        var replacement=manager();
        scene.setDungeonManager(replacement);
        scheduler.runTasks();
        scheduler.runTasks();
        assertFalse(dungeon.isFinishedSuccessfully());
        assertFalse(replacement.isFinishedSuccessfully());
    }

    private DungeonManager manager() {
        return new DungeonManager(scene,JsonUtils.decode("{id:991926,passCond:"+RULE+",type:'DUNGEON_FIGHT'}",DungeonData.class));
    }
    private EntityMonster monster() {
        var mob=new EntityMonster(scene,JsonUtils.decode("{id:991927,hpBase:10}",MonsterData.class),new Position(),new Position(),1){
            @Override public void initAbilities(){}
        };
        mob.setGroupId(GROUP);
        scene.getEntities().put(mob.getId(),mob);
        return mob;
    }
    private static final class QuietScene extends TestWorld.TestScene {
        QuietScene(World world){super(world,991928,SceneType.SCENE_DUNGEON);}
        @Override public void broadcastPacket(BasePacket packet){}
    }
}
