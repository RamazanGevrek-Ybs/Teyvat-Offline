package emu.grasscutter.game.home;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.FurnitureMakeConfigData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.TakeFurnitureMakeReqOuterClass.TakeFurnitureMakeReq;
import emu.grasscutter.net.proto.TakeFurnitureMakeRspOuterClass.TakeFurnitureMakeRsp;
import emu.grasscutter.net.proto.TakeFurnitureMakeAllReqOuterClass.TakeFurnitureMakeAllReq;
import emu.grasscutter.net.proto.TakeFurnitureMakeAllRspOuterClass.TakeFurnitureMakeAllRsp;
import emu.grasscutter.net.proto.TakeFurnitureMakeInfoOuterClass.TakeFurnitureMakeInfo;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerTakeFurnitureMakeReq;
import emu.grasscutter.server.packet.recv.HandlerTakeFurnitureMakeAllReq;
import emu.grasscutter.utils.JsonUtils;
import emu.grasscutter.utils.Utils;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerResourceFixture.class)
class NaturalFurnitureVialTimerTest {
    private static final int MAKE = 992664, FURNITURE = 992665, VIAL = 107013, INDEX = 1;
    private static final class SavedHome extends GameHome {
        int saves;
        SavedHome() {
            super(null,0,null,1,0,0,0,0,0,new ArrayList<>(),null,null,null,0,null,null,null);
        }
        @Override public void save(){saves++;}
    }
    private static final class Fixture extends Player {
        final SavedHome fixtureHome = new SavedHome();
        final List<BasePacket> packets = new ArrayList<>();
        final GameSession session;
        Fixture(boolean elapsed, int vials) {
            setUid(992663);
            var server=TestPlayers.server();
            session=new GameSession(server){@Override public void send(BasePacket p){packets.add(p);}};
            session.setPlayer(this);
            var slot=FurnitureMakeSlotItem.of().index(INDEX).makeId(MAKE).durTime(120)
                .beginTime(Utils.getCurrentSeconds()-(elapsed?180:0)).build();
            fixtureHome.getFurnitureMakeSlotItemList().add(slot);
            assertEquals(elapsed,slot.isFinished());
            if(vials>0)assertTrue(getInventory().addItem(VIAL,vials));
        }
        @Override public GameHome getHome(){return fixtureHome;}
        @Override public void save(){}
        @Override public void sendPacket(BasePacket packet){packets.add(packet);}
        int count(int id){
            var item=getInventory().getFirstItem(id);
            return item==null?0:item.getCount();
        }
        int take(boolean fast)throws Exception{
            packets.clear();
            new HandlerTakeFurnitureMakeReq().handle(session,new byte[0],TakeFurnitureMakeReq.newBuilder()
                .setIndex(INDEX).setMakeId(MAKE).setIsFastFinish(fast).build().toByteArray());
            return TakeFurnitureMakeRsp.parseFrom(packets.stream()
                .filter(p->p.getOpcode()==PacketOpcodes.TakeFurnitureMakeRsp).findFirst().orElseThrow().getData()).getRetcode();
        }
        int takeAll(boolean fast)throws Exception{
            packets.clear();
            new HandlerTakeFurnitureMakeAllReq().handle(session,new byte[0],TakeFurnitureMakeAllReq.newBuilder()
                .addTakeInfoList(TakeFurnitureMakeInfo.newBuilder().setIndex(INDEX).setMakeId(MAKE).setIsFastFinish(fast))
                .build().toByteArray());
            return TakeFurnitureMakeAllRsp.parseFrom(packets.stream()
                .filter(p->p.getOpcode()==PacketOpcodes._TakeFurnitureMakeAllRsp).findFirst().orElseThrow().getData()).getRetcode();
        }
        void assertClaimed(int vials){
            assertEquals(vials,count(VIAL));
            assertEquals(2,count(FURNITURE));
            assertTrue(fixtureHome.getFurnitureMakeSlotItemList().isEmpty());
            assertEquals(1,fixtureHome.saves);
        }
        void assertPending(int vials){
            assertEquals(vials,count(VIAL));
            assertEquals(0,count(FURNITURE));
            assertEquals(1,fixtureHome.getFurnitureMakeSlotItemList().size());
            assertEquals(0,fixtureHome.saves);
        }
    }
    private static ItemData item(int id,String kind){
        var d=JsonUtils.decode("{\"id\":"+id+",\"itemType\":\""+kind+"\",\"materialType\":\"MATERIAL_NONE\",\"stackLimit\":99}",ItemData.class);
        d.onLoad();return d;
    }
    @FunctionalInterface interface Checked {void run()throws Exception;}
    private static void profile(String db,Checked run)throws Exception{
        var d=Grasscutter.getConfig().databaseInfo;
        var oldGame=d.game.collection;var oldServer=d.server.collection;
        var items=GameData.getItemDataMap();
        var oldFurniture=items.put(FURNITURE,item(FURNITURE,"ITEM_FURNITURE"));
        var oldVial=items.put(VIAL,item(VIAL,"ITEM_MATERIAL"));
        var rows=GameData.getFurnitureMakeConfigDataMap();
        var oldMake=rows.put(MAKE,JsonUtils.decode("{\"configID\":"+MAKE+",\"furnitureItemID\":"+FURNITURE+",\"count\":2,\"exp\":0}",FurnitureMakeConfigData.class));
        try{d.game.collection=db;d.server.collection=db;run.run();}
        finally{
            d.game.collection=oldGame;d.server.collection=oldServer;
            if(oldFurniture==null)items.remove(FURNITURE);else items.put(FURNITURE,oldFurniture);
            if(oldVial==null)items.remove(VIAL);else items.put(VIAL,oldVial);
            if(oldMake==null)rows.remove(MAKE);else rows.put(MAKE,oldMake);
        }
    }
    @Test void naturalElapsedStaleFastFinishNeverSpendsVial()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var f=new Fixture(true,1);
            assertEquals(0,f.take(true));f.assertClaimed(1);
            assertNotEquals(0,f.take(true));f.assertClaimed(1);
        });
    }
    @Test void naturalElapsedStaleFastFinishWithNoVialStillClaims()throws Exception{
        profile("teyvat_qa_natural_furniture_timer",()->{
            var f=new Fixture(true,0);assertEquals(0,f.takeAll(true));f.assertClaimed(0);
        });
    }
    @Test void naturalActuallyUnfinishedStillChargesOneVial()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var f=new Fixture(false,2);assertEquals(0,f.take(true));f.assertClaimed(1);
        });
    }
    @Test void naturalActuallyUnfinishedCannotClaimWithoutVial()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var f=new Fixture(false,0);
            assertEquals(Retcode.RET_FURNITURE_MAKE_UNFINISH_VALUE,f.take(true));f.assertPending(0);
            assertEquals(Retcode.RET_FURNITURE_MAKE_UNFINISH_VALUE,f.take(false));f.assertPending(0);
        });
    }
    @Test void naturalNormalElapsedClaimStillFree()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var f=new Fixture(true,1);assertEquals(0,f.take(false));f.assertClaimed(1);
        });
    }
    @Test void ordinaryProfileUnchanged()throws Exception{
        profile("ordinary_furniture_timer",()->{
            var f=new Fixture(true,1);assertEquals(0,f.take(true));f.assertClaimed(0);
        });
    }
}
