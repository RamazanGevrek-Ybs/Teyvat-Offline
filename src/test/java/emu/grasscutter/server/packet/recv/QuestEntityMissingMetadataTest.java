package emu.grasscutter.server.packet.recv;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.config.ConfigGlobalCombat;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.entity.EntityItem;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.CreateEntityInfoOuterClass.CreateEntityInfo;
import emu.grasscutter.net.proto.QuestCreateEntityReqOuterClass.QuestCreateEntityReq;
import emu.grasscutter.net.proto.QuestCreateEntityRspOuterClass.QuestCreateEntityRsp;
import emu.grasscutter.net.proto.QuestDestroyEntityReqOuterClass.QuestDestroyEntityReq;
import emu.grasscutter.net.proto.QuestDestroyEntityRspOuterClass.QuestDestroyEntityRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.utils.JsonUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class QuestEntityMissingMetadataTest {
    private static final int ACTIVE=990401, ABSENT=990402, ENTITY=990403, QUEST=990404;
    private final List<BasePacket> sent=new ArrayList<>();
    private Scene scene;
    private GameSession session;
    private boolean oldEnable;
    private ConfigGlobalCombat oldCombat;
    private ItemData previousItem;
    @BeforeEach void setup() throws Exception {
        oldEnable=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        oldCombat=GameData.getConfigGlobalCombat();
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        assertFalse(GameData.getSceneDataMap().containsKey(ABSENT));
        assertFalse(GameData.getMonsterDataMap().containsKey(ENTITY));
        assertFalse(GameData.getGadgetDataMap().containsKey(ENTITY));
        previousItem=GameData.getItemDataMap().remove(ENTITY);
        var player=new Player();player.setUid(990405);
        var world=TestWorld.create(player);
        var field=World.class.getDeclaredField("scenes");field.setAccessible(true);
        var scenes=new Int2ObjectOpenHashMap<Scene>();field.set(world,scenes);
        scene=new TestWorld.TestScene(world,ACTIVE,SceneType.SCENE_WORLD);
        scenes.put(ACTIVE,scene);
        session=new GameSession(null){@Override public void send(BasePacket packet){sent.add(packet);}};
        session.setPlayer(player);player.setSession(session);
    }
    @AfterEach void clean() {
        if(previousItem==null)GameData.getItemDataMap().remove(ENTITY);
        else GameData.getItemDataMap().put(ENTITY,previousItem);
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldEnable;
        GameData.setConfigGlobalCombat(oldCombat);
    }
    private QuestCreateEntityRsp create(CreateEntityInfo.Builder entity)throws Exception {
        sent.clear();
        var req=QuestCreateEntityReq.newBuilder().setQuestId(QUEST).setParentQuestId(9).setIsRewind(true).setEntity(entity).build();
        new HandlerQuestCreateEntityReq().handle(session,new byte[0],req.toByteArray());
        assertEquals(1,sent.size());assertEquals(PacketOpcodes.QuestCreateEntityRsp,sent.getFirst().getOpcode());
        var rsp=QuestCreateEntityRsp.parseFrom(sent.getFirst().getData());
        assertEquals(req.getQuestId(),rsp.getQuestId());assertEquals(req.getParentQuestId(),rsp.getParentQuestId());assertEquals(req.getEntity(),rsp.getEntity());assertEquals(req.getIsRewind(),rsp.getIsRewind());return rsp;
    }
    private void rejects(CreateEntityInfo.Builder entity)throws Exception{
        var rsp=create(entity);assertEquals(Retcode.RET_FAIL_VALUE,rsp.getRetcode());assertEquals(-1,rsp.getEntityId());assertTrue(scene.getEntities().isEmpty());
    }
    private QuestDestroyEntityRsp destroy(int sceneId,int entityId)throws Exception {
        sent.clear();
        var req=QuestDestroyEntityReq.newBuilder().setQuestId(QUEST).setSceneId(sceneId).setEntityId(entityId).build();
        new HandlerQuestDestroyEntityReq().handle(session,new byte[0],req.toByteArray());
        assertEquals(1,sent.size());assertEquals(PacketOpcodes.QuestDestroyEntityRsp,sent.getFirst().getOpcode());
        var rsp=QuestDestroyEntityRsp.parseFrom(sent.getFirst().getData());
        assertEquals(req.getQuestId(),rsp.getQuestId());assertEquals(req.getSceneId(),rsp.getSceneId());assertEquals(req.getEntityId(),rsp.getEntityId());return rsp;
    }
    @Test void missingSceneWithValidItemReturnsProtocolFailure()throws Exception{
        GameData.getItemDataMap().put(ENTITY,JsonUtils.decode("{id:"+ENTITY+",itemType:'ITEM_MATERIAL',stackLimit:100}",ItemData.class));
        rejects(CreateEntityInfo.newBuilder().setSceneId(ABSENT).setItemId(ENTITY));
    }
    @Test void missingGadgetReturnsProtocolFailure()throws Exception{rejects(CreateEntityInfo.newBuilder().setSceneId(ACTIVE).setGadgetId(ENTITY));}
    @Test void missingMonsterReturnsProtocolFailure()throws Exception{rejects(CreateEntityInfo.newBuilder().setSceneId(ACTIVE).setMonsterId(ENTITY).setLevel(1));}
    @Test void missingItemReturnsProtocolFailure()throws Exception{rejects(CreateEntityInfo.newBuilder().setSceneId(ACTIVE).setItemId(ENTITY));}
    @Test void unsupportedNpcStillFails()throws Exception{rejects(CreateEntityInfo.newBuilder().setSceneId(ACTIVE).setNpcId(ENTITY));}
    @Test void destroyMissingSceneFails()throws Exception{
        assertEquals(Retcode.RET_FAIL_VALUE,destroy(ABSENT,ENTITY).getRetcode());
        assertTrue(scene.getEntities().isEmpty());
    }
    @Test void destroyUnknownEntityStillFails()throws Exception{
        assertEquals(Retcode.RET_FAIL_VALUE,destroy(ACTIVE,ENTITY).getRetcode());
        assertTrue(scene.getEntities().isEmpty());
    }
    @Test void validItemCreatesAndDestroysActualSceneEntity()throws Exception {
        GameData.getItemDataMap().put(ENTITY,JsonUtils.decode("{id:"+ENTITY+",itemType:'ITEM_MATERIAL',stackLimit:100}",ItemData.class));
        var rsp=create(CreateEntityInfo.newBuilder().setSceneId(ACTIVE).setItemId(ENTITY));
        assertEquals(Retcode.RET_SUCC_VALUE,rsp.getRetcode());
        var item=assertInstanceOf(EntityItem.class,scene.getEntityById(rsp.getEntityId()));
        assertEquals(ENTITY,item.getItemData().getId());assertEquals(1,item.getCount());
        assertEquals(Retcode.RET_SUCC_VALUE,destroy(ACTIVE,item.getId()).getRetcode());
        assertNull(scene.getEntityById(item.getId()));
        assertEquals(Retcode.RET_FAIL_VALUE,destroy(ACTIVE,item.getId()).getRetcode());
    }
}
