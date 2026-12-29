package emu.grasscutter.server.packet.recv;

import static org.junit.jupiter.api.Assertions.*;
import static emu.grasscutter.game.quest.enums.QuestContent.QUEST_CONTENT_ENTER_DUNGEON;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.game.player.RespawnPositionHelper;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.quest.content.ContentEnterDungeon;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.server.game.GameSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Describes pristine v16 behavior, not a production fix or native client simulation. */
@ExtendWith(ServerResourceFixture.class)
final class OriginalV16ReferenceBehaviorTest {
    private QuestData.QuestContentCondition expected() {
        var condition = new QuestData.QuestContentCondition();
        condition.setType(QUEST_CONTENT_ENTER_DUNGEON);
        condition.setParam(new int[] {1009, 22});
        return condition;
    }

    @Test void differentPointInSameDungeonMatchesPristine() {
        assertTrue(new ContentEnterDungeon().execute(null, expected(), "", 1009, 113));
    }
    @Test void authoredPointAndLegacyOneParameterMatch() {
        var matcher = new ContentEnterDungeon();
        assertTrue(matcher.execute(null, expected(), "", 1009, 22));
        assertTrue(matcher.execute(null, expected(), "", 1009));
    }
    @Test void differentDungeonDoesNotMatch() {
        assertFalse(new ContentEnterDungeon().execute(null, expected(), "", 1010, 22));
    }

    private static final class BoundaryReached extends RuntimeException {}
    @Test void syntheticDifferentRawDoneTokenReachesLoadedBeforeFirstSend() {
        final var player = new Player() {
            @Override public int getClientTime() { return 0; }
        };
        player.setUid(991888);
        player.setEnterSceneToken(1770); // deliberately synthetic constants
        player.setSceneLoadState(SceneLoadState.LOADING);
        final var session = new GameSession(null) {
            @Override public Player getPlayer() { return player; }
            @Override public void send(BasePacket packet) { throw new BoundaryReached(); }
        };
        var req = EnterSceneDoneReq.newBuilder().setEnterSceneToken(1881).build();
        assertThrows(BoundaryReached.class,
                () -> new HandlerEnterSceneDoneReq().handle(session, new byte[0], req.toByteArray()));
        assertEquals(SceneLoadState.LOADED, player.getSceneLoadState());
        assertEquals(1770, player.getEnterSceneToken());
        // Intentionally stopped before scene spawn / response; not full handler acceptance.
    }

    @Test void postAcknowledgmentKeepsItsSeparateExactTokenCheck() {
        var previous = GameData.getConfigGlobalCombat();
        try {
            var player = new Player();
            var world = TestWorld.create(player);
            var scene = new TestWorld.TestScene(world, 20023, SceneType.SCENE_DUNGEON);
            player.setScene(scene);
            player.setEnterSceneToken(1770);
            player.setSceneLoadState(SceneLoadState.LOADED);
            assertFalse(player.acknowledgePostEntry(scene, 1881));
            assertFalse(player.hasAcknowledgedPostEntry(scene, 1770));
            assertTrue(player.acknowledgePostEntry(scene, 1770));
            assertTrue(player.hasAcknowledgedPostEntry(scene, 1770));
        } finally { GameData.setConfigGlobalCombat(previous); }
    }
    @Test void roomEntryAdmitsRealOfferedDungeonOnlyWhenNearSyntheticPoint() {
        var previous = GameData.getConfigGlobalCombat();
        int roomId=50101, dungeon=990111, destination=50102, point=5;
        int key=(roomId << 16) + point;
        var gson=new com.google.gson.Gson();
        try {
            var player=new TestWorld.TestPlayer();
            var world=TestWorld.create(player);
            player.setScene(new TestWorld.TestScene(world,roomId,SceneType.SCENE_ROOM));
            player.setSceneId(roomId);
            player.getPosition().set(10,0,10);
            GameData.getDungeonDataMap().put(dungeon,gson.fromJson(
                    "{\"id\":990111,\"sceneId\":50102,\"limitLevel\":1}",
                    emu.grasscutter.data.excels.dungeon.DungeonData.class));
            var p=gson.fromJson("{\"id\":5,\"dungeonIds\":[990111],\"pos\":{\"x\":10,\"y\":0,\"z\":10}}",
                    emu.grasscutter.data.common.PointData.class);
            GameData.getScenePointEntryMap().put(key,new emu.grasscutter.data.binout.ScenePointEntry(roomId,p));
            assertTrue(emu.grasscutter.game.dungeons.DomainDungeonHelper.canEnterDungeonFromOpenWorld(player,point,dungeon));
            player.getPosition().set(1000,0,1000);
            assertFalse(emu.grasscutter.game.dungeons.DomainDungeonHelper.canEnterDungeonFromOpenWorld(player,point,dungeon));
        } finally {
            GameData.getDungeonDataMap().remove(dungeon);
            GameData.getScenePointEntryMap().remove(key);
            GameData.setConfigGlobalCombat(previous);
        }
    }

    @Test void runningQuestCanLeadFromRoomToAbsentExternalPointInPristine() {
        var previous = GameData.getConfigGlobalCombat();
        int dungeon=990112;
        var gson=new com.google.gson.Gson();
        try {
            var player=new TestWorld.TestPlayer();
            var world=TestWorld.create(player);
            player.setScene(new TestWorld.TestScene(world,50103,SceneType.SCENE_ROOM));
            player.setSceneId(50103);
            GameData.getDungeonDataMap().put(dungeon,gson.fromJson(
                    "{\"id\":990112,\"sceneId\":50104,\"limitLevel\":1}",
                    emu.grasscutter.data.excels.dungeon.DungeonData.class));
            var qd=gson.fromJson("{\"subId\":990113,\"mainId\":990114,\"finishCond\":[{\"type\":\"QUEST_CONTENT_ENTER_DUNGEON\",\"param\":[990112,1797]}],\"failCond\":[]}",
                    QuestData.class);
            var child=new emu.grasscutter.game.quest.GameQuest(null,qd);
            child.setState(emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED);
            var main=new emu.grasscutter.game.quest.GameMainQuest() {
                @Override public java.util.Map<Integer,emu.grasscutter.game.quest.GameQuest> getChildQuests() {
                    return java.util.Map.of(990113,child);
                }
                @Override public emu.grasscutter.game.quest.enums.ParentQuestState getState() {
                    return emu.grasscutter.game.quest.enums.ParentQuestState.PARENT_QUEST_STATE_NONE;
                }
            };
            player.getQuestManager().getMainQuests().put(990114,main);
            assertTrue(emu.grasscutter.game.dungeons.DomainDungeonHelper.canEnterDungeonFromOpenWorld(player,1797,dungeon));
            assertFalse(emu.grasscutter.game.dungeons.DomainDungeonHelper.canEnterDungeonFromOpenWorld(player,1798,dungeon));
        } finally {
            GameData.getDungeonDataMap().remove(dungeon);
            GameData.setConfigGlobalCombat(previous);
        }
    }

    @Test void respawnNullPlayerReturnsClonedFallbackWithoutGameData() {
        var a = RespawnPositionHelper.find(null);
        var b = RespawnPositionHelper.find(null);
        assertNotSame(a,b);
        assertEquals(a.getX(),b.getX());
        assertEquals(a.getY(),b.getY());
        assertEquals(a.getZ(),b.getZ());
    }
}
