package emu.grasscutter.scripts;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.monster.MonsterData;
import emu.grasscutter.game.entity.EntityMonster;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.SceneEntityAppearNotifyOuterClass.SceneEntityAppearNotify;
import emu.grasscutter.scripts.data.*;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual refresh, createMonster, Scene.addEntities, registry and decoded appear packet.
 * Only group lookup and broadcast boundaries are controlled; all metadata is procedural. */
@ExtendWith(ServerResourceFixture.class)
final class MonsterRefreshPublicationTest {
    static final int GROUP=992701,DATA_A=992702,DATA_B=992703,C_A=1001,C_B=1002;
    boolean oldScripts;MonsterData oldA,oldB;S scene;
    static final class S extends Scene {
        final SceneGroup group=SceneGroup.of(GROUP);
        final SceneGroupInstance instance;
        final SceneScriptManager manager;
        final List<BasePacket> packets=new ArrayList<>();
        boolean loaded=true;
        S(Player p){
            super(TestWorld.create(p),TestWorld.sceneData(992704,SceneType.SCENE_DUNGEON));
            group.monsters=new LinkedHashMap<>();
            instance=new SceneGroupInstance(group,p);
            manager=new SceneScriptManager(this){
                @Override public SceneGroupInstance getGroupInstanceById(int id){return loaded&&id==GROUP?instance:null;}
            };
        }
        @Override public SceneScriptManager getScriptManager(){return manager;}
        @Override public void broadcastPacket(BasePacket p){packets.add(p);}
        void row(int config,int data){
            SceneMonster m=new SceneMonster();m.config_id=config;m.monster_id=data;
            m.pos=new Position(1,2,3);m.rot=new Position();m.level=1;group.monsters.put(config,m);
        }
        List<Integer> appeared() throws Exception {
            List<Integer> configs=new ArrayList<>();
            for(var p:packets) if(p.getOpcode()==PacketOpcodes.SceneEntityAppearNotify){
                var n=SceneEntityAppearNotify.parseFrom(p.getData());
                n.getEntityListList().forEach(e->{assertEquals(GROUP,e.getMonster().getGroupId());configs.add(e.getMonster().getConfigId());});
            }
            return configs;
        }
    }
    static MonsterData data(int id){return JsonUtils.decode("{id:"+id+",hpBase:100,affix:[],propGrowCurves:[]}",MonsterData.class);}
    @BeforeEach void setup(){
        oldScripts=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        oldA=GameData.getMonsterDataMap().put(DATA_A,data(DATA_A));oldB=GameData.getMonsterDataMap().remove(DATA_B);
        var p=new Player();p.setUid(992711);scene=new S(p);p.setScene(scene);
    }
    @AfterEach void restore(){
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScripts;
        restore(DATA_A,oldA);restore(DATA_B,oldB);
    }
    void restore(int id,MonsterData d){if(d==null)GameData.getMonsterDataMap().remove(id);else GameData.getMonsterDataMap().put(id,d);}
    boolean refresh(){return scene.manager.refreshGroupMonster(GROUP);}
    void present(int config){assertInstanceOf(EntityMonster.class,scene.getEntityByConfigId(config,GROUP));}
    @Test void allValidSpawnsArePublishedExactlyOnce() throws Exception {
        scene.row(C_A,DATA_A);scene.row(C_B,DATA_A);
        assertTrue(refresh());present(C_A);present(C_B);
        assertEquals(List.of(C_A,C_B),scene.appeared());
        assertTrue(refresh());assertEquals(List.of(C_A,C_B),scene.appeared());
    }
    @Test void validMemberIsNotLeftInvisibleByLaterMissingMetadataAndRetryAddsOnlyRecoveredMember() throws Exception {
        scene.row(C_A,DATA_A);scene.row(C_B,DATA_B);
        try {
            assertFalse(refresh());
        } catch (RuntimeException failure) {
            System.err.println("Failed refresh: existing config=" +
                    (scene.getEntityByConfigId(C_A,GROUP)!=null) + ", appeared=" + scene.appeared());
            throw failure;
        }
        present(C_A);assertNull(scene.getEntityByConfigId(C_B,GROUP));
        assertEquals(List.of(C_A),scene.appeared());
        GameData.getMonsterDataMap().put(DATA_B,data(DATA_B));
        assertTrue(refresh());present(C_B);assertEquals(List.of(C_A,C_B),scene.appeared());
        assertTrue(refresh());assertEquals(List.of(C_A,C_B),scene.appeared());
    }
    @Test void validMemberAfterUnavailableRowIsStillPublished() throws Exception {
        scene.row(C_B,DATA_B);scene.row(C_A,DATA_A);
        assertFalse(refresh());present(C_A);assertNull(scene.getEntityByConfigId(C_B,GROUP));
        assertEquals(List.of(C_A),scene.appeared());
    }
    @Test void allUnavailableIsFalseAndPublishesNothing() throws Exception {
        scene.row(C_B,DATA_B);assertFalse(refresh());assertTrue(scene.getEntities().isEmpty());assertTrue(scene.appeared().isEmpty());
    }
    @Test void unloadedGroupAndMissingMonsterTableAreRejectedButAuthoredEmptyIsNoop() throws Exception {
        assertTrue(refresh());assertTrue(scene.appeared().isEmpty());
        scene.group.monsters=null;assertFalse(refresh());scene.loaded=false;assertFalse(refresh());
        assertTrue(scene.getEntities().isEmpty());assertTrue(scene.appeared().isEmpty());
    }
}
