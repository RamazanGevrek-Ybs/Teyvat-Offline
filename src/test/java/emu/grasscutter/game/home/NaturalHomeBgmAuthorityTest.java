package emu.grasscutter.game.home;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.HomeWorldBgmData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.HomeChangeBgmReqOuterClass.HomeChangeBgmReq;
import emu.grasscutter.net.proto.HomeChangeBgmRspOuterClass.HomeChangeBgmRsp;
import emu.grasscutter.net.proto.HomeSceneArrangementInfoOuterClass.HomeSceneArrangementInfo;
import emu.grasscutter.net.proto.HomeUpdateArrangementInfoReqOuterClass.HomeUpdateArrangementInfoReq;
import emu.grasscutter.net.proto.HomeUpdateArrangementInfoRspOuterClass.HomeUpdateArrangementInfoRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.*;
import emu.grasscutter.server.packet.recv.*;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerResourceFixture.class)
class NaturalHomeBgmAuthorityTest {
    static final int SCENE=2008, DEFAULT=991001, EARNED=991002, LOCKED=991003, UNKNOWN=991004;
    static final class SavedHome extends GameHome {
        int saves;
        SavedHome() { super(null,991880,null,1,0,0,0,0,0,new ArrayList<>(),
                new ConcurrentHashMap<>(),new ConcurrentHashMap<>(),new HashSet<>(Set.of(DEFAULT,EARNED)),
                0,new HashMap<>(),new HashSet<>(),null); }
        @Override public void save(){saves++;}
    }
    static final class BareHomeWorld extends HomeWorld {
        BareHomeWorld(GameServer server, Player owner){super(server,owner);}
        @Override public void refreshModuleManager(){}
    }
    static final class Fixture extends Player {
        final SavedHome home=new SavedHome();
        final List<BasePacket> packets=new ArrayList<>();
        final GameSession session;
        final HomeSceneItem item;
        Fixture(boolean inHome){
            setUid(991880);
            setSceneId(inHome?SCENE:3);
            var server=TestPlayers.server();
            session=new GameSession(server){
                @Override public void send(BasePacket packet){packets.add(packet);}
            };
            session.setPlayer(this);
            item=HomeSceneItem.of().sceneId(SCENE).blockItems(new HashMap<>())
                    .bornPos(new Position()).bornRot(new Position()).djinnPos(new Position())
                    .homeBgmId(EARNED).build();
            home.getSceneMap().put(SCENE,item);
            if(inHome){
                var world=new BareHomeWorld(server,this);
                setWorld(world);setCurHomeWorld(world);
                var scene=new TestWorld.TestScene(world,SCENE,SceneType.SCENE_HOME_WORLD);
                scene.getPlayers().add(this);
                setScene(scene);
            }
        }
        @Override public GameHome getHome(){return home;}
        @Override public GameSession getSession(){return session;}
        @Override public void sendPacket(BasePacket packet){packets.add(packet);}
        int direct(int id) throws Exception{
            new HandlerHomeChangeBgmReq().handle(session,null,HomeChangeBgmReq.newBuilder().setBgmId(id).build().toByteArray());
            return HomeChangeBgmRsp.parseFrom(packets.getLast().getData()).getRetcode();
        }
        int arrangement(int id) throws Exception{
            new HandlerHomeUpdateArrangementInfoReq().handle(session,null,HomeUpdateArrangementInfoReq.newBuilder()
                    .setSceneArrangementInfo(HomeSceneArrangementInfo.newBuilder().setSceneId(SCENE).setBgmId(id))
                    .build().toByteArray());
            return HomeUpdateArrangementInfoRsp.parseFrom(packets.getLast().getData()).getRetcode();
        }
    }
    @FunctionalInterface interface Checked {void run()throws Exception;}
    static void profile(String alias,Checked operation)throws Exception{
        var d=Grasscutter.getConfig().databaseInfo;
        var oldGame=d.game.collection;var oldServer=d.server.collection;
        var map=GameData.getHomeWorldBgmDataMap();var prev=new HashMap<Integer,HomeWorldBgmData>();
        for(int id:new int[]{DEFAULT,EARNED,LOCKED}){
            prev.put(id,map.put(id,JsonUtils.decode("{\"bgmID\":"+id+",\"isDefaultUnlock\":"+(id==DEFAULT)+"}",HomeWorldBgmData.class)));
        }
        try{d.game.collection=alias;d.server.collection=alias;operation.run();}
        finally{
            d.game.collection=oldGame;d.server.collection=oldServer;
            for(var e:prev.entrySet())if(e.getValue()==null)map.remove(e.getKey().intValue());else map.put(e.getKey().intValue(),e.getValue());
        }
    }
    @Test void naturalDirectRejectsLockedAndUnknownWithoutSaving()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture(true);
            assertEquals(Retcode.RET_HOME_BGM_NOT_UNLOCKED_VALUE,p.direct(LOCKED));
            assertEquals(Retcode.RET_HOME_BGM_ID_NOT_FOUND_VALUE,p.direct(UNKNOWN));
            assertEquals(EARNED,p.item.getHomeBgmId());assertEquals(0,p.home.saves);
        });
    }
    @Test void naturalArrangementRejectsUnownedAndPreservesRawLayout()throws Exception{
        profile("teyvat_qa_natural_bgm_fixture",()->{
            var p=new Fixture(true);
            var old=HomeSceneArrangementInfo.newBuilder().setSceneId(SCENE).setBgmId(EARNED).build().toByteArray();
            p.item.setArrangementData(old);
            assertEquals(Retcode.RET_HOME_BGM_NOT_UNLOCKED_VALUE,p.arrangement(LOCKED));
            assertEquals(EARNED,p.item.getHomeBgmId());assertEquals(0,p.home.saves);
            assertArrayEquals(old,p.item.getArrangementData());
        });
    }
    @Test void naturalKeepsDefaultEarnedAndResetSelections()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture(true);
            // Default ownership must be read from the resource flag, not a pre-seeded award.
            p.home.setUnlockedHomeBgmList(new HashSet<>(Set.of(EARNED)));
            assertEquals(Retcode.RET_SUCC_VALUE,p.direct(DEFAULT));assertEquals(DEFAULT,p.item.getHomeBgmId());
            assertEquals(Retcode.RET_SUCC_VALUE,p.arrangement(EARNED));assertEquals(EARNED,p.item.getHomeBgmId());
            assertEquals(Retcode.RET_SUCC_VALUE,p.direct(0));assertEquals(0,p.item.getHomeBgmId());
        });
    }
    @Test void naturalDirectOutsideHomeCannotCreateOrAlterLayout()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture(false);
            assertEquals(Retcode.RET_HOME_PLAYER_NOT_IN_HOME_WORLD_VALUE,p.direct(EARNED));
            assertEquals(0,p.home.saves);assertEquals(1,p.home.getSceneMap().size());
        });
    }
    @Test void ordinaryQaCompatibilityRemains()throws Exception{
        profile("ordinary_bgm_fixture",()->{
            var p=new Fixture(true);
            assertEquals(Retcode.RET_SUCC_VALUE,p.direct(LOCKED));assertEquals(LOCKED,p.item.getHomeBgmId());
            assertEquals(Retcode.RET_SUCC_VALUE,p.arrangement(EARNED));assertEquals(EARNED,p.item.getHomeBgmId());
        });
    }
}
