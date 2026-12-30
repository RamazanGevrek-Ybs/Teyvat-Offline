package emu.grasscutter.game.dungeons;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.dungeon.DungeonData;
import emu.grasscutter.data.excels.dungeon.DungeonPassConfigData;
import emu.grasscutter.game.dungeons.challenge.DungeonChallenge;
import emu.grasscutter.game.dungeons.challenge.WorldChallenge;
import emu.grasscutter.game.dungeons.enums.DungeonPassConditionType;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.game.world.World;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.scripts.data.SceneGroup;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.utils.JsonUtils;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class DungeonChallengeTerminalTest {
    private static final int RULE=991906, CHALLENGE=991907, INDEX=991908;
    private final GameServer server=TestPlayers.server();
    private final RecordingScene scene=new RecordingScene(new World(new TestPlayers.TestPlayer(server,991905)));
    private DungeonManager dungeon;
    private DungeonPassConfigData previous;

    @BeforeEach
    void setup() throws Exception {
        var system=GameServer.class.getDeclaredField("dungeonSystem");
        system.setAccessible(true);
        system.set(server,new DungeonSystem(server));
        previous=GameData.getDungeonPassConfigDataMap().put(RULE,JsonUtils.decode(
                "{id:"+RULE+",conds:[{condType:'DUNGEON_COND_FINISH_CHALLENGE',param:["+CHALLENGE+",0,0]}]}",
                DungeonPassConfigData.class));
        dungeon=new DungeonManager(scene,JsonUtils.decode("{id:991909,passCond:"+RULE+",type:'DUNGEON_FIGHT'}",DungeonData.class));
        scene.setDungeonManager(dungeon);
    }

    @AfterEach
    void restore() {
        if(previous==null)GameData.getDungeonPassConfigDataMap().remove(RULE);
        else GameData.getDungeonPassConfigDataMap().put(RULE,previous);
    }

    @Test
    void unstartedChallengeCannotSettleTheMatchingDungeon() {
        challenge().done();
        assertFalse(dungeon.isFinishedSuccessfully());
        assertEquals(0,scene.finishEvents);
    }

    @Test
    void failedChallengeCannotLaterSettleTheMatchingDungeon() {
        var c=challenge();
        c.start();
        c.fail();
        assertFalse(c.isSuccess());
        c.done();
        assertFalse(dungeon.isFinishedSuccessfully());
        assertEquals(0,scene.finishEvents);
    }

    @Test
    void successfulChallengeEmitsOnlyOneFinishEvenWithRepeatedCallback() {
        var c=challenge();
        c.setStage(true);
        assertTrue(c.isStage());
        c.start();
        c.done();
        assertTrue(c.isSuccess());
        assertTrue(dungeon.isFinishedSuccessfully());
        assertEquals(1,scene.finishEvents);
        c.done();
        assertEquals(1,scene.finishEvents);
    }

    @Test
    void worldChallengeBaseStillSettlesOnce() {
        var c=new WorldChallenge(scene,SceneGroup.of(991910),CHALLENGE,INDEX,List.of(),10,1,List.of());
        c.start();
        c.done();
        c.done();
        assertEquals(1,scene.finishEvents);
        assertTrue(dungeon.isFinishedSuccessfully());
    }

    private DungeonChallenge challenge() {
        return new DungeonChallenge(scene,SceneGroup.of(991910),CHALLENGE,INDEX,List.of(),10,1,List.of());
    }

    private static final class RecordingScene extends TestWorld.TestScene {
        int finishEvents;
        RecordingScene(World world){super(world,991911,SceneType.SCENE_DUNGEON);}
        @Override public void broadcastPacket(BasePacket packet){}
        @Override public void triggerDungeonEvent(DungeonPassConditionType type,int... params){
            if(type==DungeonPassConditionType.DUNGEON_COND_FINISH_CHALLENGE)finishEvents++;
            super.triggerDungeonEvent(type,params);
        }
    }
}
