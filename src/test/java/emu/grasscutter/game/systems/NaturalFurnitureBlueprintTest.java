package emu.grasscutter.game.systems;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.CombineData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.combine.CombineManger;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.UseItemReqOuterClass.UseItemReq;
import emu.grasscutter.net.proto.UseItemRspOuterClass.UseItemRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.*;
import emu.grasscutter.server.packet.recv.HandlerUseItemReq;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerResourceFixture.class)
class NaturalFurnitureBlueprintTest {
    static final int DIAGRAM=991431, MISSING=991432;
    static final int SOURCE=991433, BROKEN=991434, MULTI=991435, REWARD=991436;
    static class Fixture extends Player {
        final GameSession session;
        final List<BasePacket> packets=new ArrayList<>();
        Fixture()throws Exception{
            var server=TestPlayers.server();
            var inventoryField=GameServer.class.getDeclaredField("inventorySystem");
            inventoryField.setAccessible(true);inventoryField.set(server,new InventorySystem(server));
            var combineField=GameServer.class.getDeclaredField("combineSystem");
            combineField.setAccessible(true);combineField.set(server,new CombineManger(server));
            setUid(991430);
            session=new GameSession(server){@Override public void send(BasePacket p){packets.add(p);}};
            session.setPlayer(this);
        }
        @Override public void save(){}
        @Override public void sendPacket(BasePacket packet){packets.add(packet);}
        int use(int id,int count)throws Exception{
            var item=getInventory().getFirstItem(id);
            assertNotNull(item);
            new HandlerUseItemReq().handle(session,null,UseItemReq.newBuilder()
                    .setGuid(item.getGuid()).setCount(count).build().toByteArray());
            return UseItemRsp.parseFrom(packets.getLast().getData()).getRetcode();
        }
        int stock(int id){
            var item=getInventory().getFirstItem(id);
            return item==null?0:item.getCount();
        }
    }
    static ItemData material(int id,int target,boolean other){
        String op=id==BROKEN?"ITEM_USE_UNLOCK_FURNITURE_SUITE":"ITEM_USE_UNLOCK_FURNITURE_FORMULA";
        String actions=target==0?"":",\"itemUse\":[{\"useOp\":\""+op+"\",\"useParam\":[\""+target+"\"]}"
                +(other?",{\"useOp\":\"ITEM_USE_ADD_ITEM\",\"useParam\":[\""+REWARD+"\",\"2\"]}":"")+"]";
        var data=JsonUtils.decode("{\"id\":"+id+",\"itemType\":\"ITEM_MATERIAL\",\"materialType\":\"MATERIAL_NONE\",\"stackLimit\":99"+actions+"}",ItemData.class);
        data.onLoad();return data;
    }
    @FunctionalInterface interface Checked {void run()throws Exception;}
    static void profile(String alias,Checked operation)throws Exception{
        var d=Grasscutter.getConfig().databaseInfo;
        var oldGame=d.game.collection;var oldServer=d.server.collection;
        var itemMap=GameData.getItemDataMap();var previousItems=new HashMap<Integer,ItemData>();
        var table=GameData.getCombineDataMap();
        var previousDiagram=table.put(DIAGRAM,JsonUtils.decode("{\"combineId\":"+DIAGRAM+"}",CombineData.class));
        var previousMissing=table.remove(MISSING);
        for(var row:new int[][]{{SOURCE,DIAGRAM,0},{BROKEN,MISSING,0},{MULTI,DIAGRAM,1},{REWARD,0,0}})
            previousItems.put(row[0],itemMap.put(row[0],material(row[0],row[1],row[2]!=0)));
        try{d.game.collection=alias;d.server.collection=alias;operation.run();}
        finally{
            d.game.collection=oldGame;d.server.collection=oldServer;
            if(previousDiagram==null)table.remove(DIAGRAM);else table.put(DIAGRAM,previousDiagram);
            if(previousMissing!=null)table.put(MISSING,previousMissing);
            for(var e:previousItems.entrySet())if(e.getValue()==null)itemMap.remove(e.getKey().intValue());else itemMap.put(e.getKey().intValue(),e.getValue());
        }
    }
    @Test void naturalAlreadyLearnedBlueprintRetained()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture();p.getUnlockedFurniture().add(DIAGRAM);
            assertTrue(p.getInventory().addItem(SOURCE,2));
            assertNotEquals(Retcode.RET_SUCC_VALUE,p.use(SOURCE,1));
            assertEquals(2,p.stock(SOURCE));assertTrue(p.getUnlockedFurniture().contains(DIAGRAM));
        });
    }
    @Test void naturalDuplicateSuiteRetained()throws Exception{
        profile("teyvat_qa_natural_blueprint_fixture",()->{
            var p=new Fixture();p.getUnlockedFurnitureSuite().add(MISSING);assertTrue(p.getInventory().addItem(BROKEN,1));
            assertNotEquals(Retcode.RET_SUCC_VALUE,p.use(BROKEN,1));
            assertEquals(1,p.stock(BROKEN));assertTrue(p.getUnlockedFurnitureSuite().contains(MISSING));
        });
    }
    @Test void naturalMultiUseRetainedAndNoOtherEffectExecuted()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture();p.getUnlockedFurniture().add(DIAGRAM);
            assertTrue(p.getInventory().addItem(MULTI,1));
            assertNotEquals(Retcode.RET_SUCC_VALUE,p.use(MULTI,1));
            assertEquals(1,p.stock(MULTI));assertEquals(0,p.stock(REWARD));
        });
    }
    @Test void naturalValidSingleBlueprintUnlocksAndConsumesOneOnly()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture();assertTrue(p.getInventory().addItem(SOURCE,2));
            assertEquals(Retcode.RET_SUCC_VALUE,p.use(SOURCE,1));
            assertEquals(1,p.stock(SOURCE));assertTrue(p.getUnlockedFurniture().contains(DIAGRAM));
            assertNotEquals(Retcode.RET_SUCC_VALUE,p.use(SOURCE,1));assertEquals(1,p.stock(SOURCE));
        });
    }
    @Test void naturalBulkUseDoesNotDestroyExtraBlueprint()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture();assertTrue(p.getInventory().addItem(SOURCE,2));
            assertNotEquals(Retcode.RET_SUCC_VALUE,p.use(SOURCE,2));
            assertEquals(2,p.stock(SOURCE));assertFalse(p.getUnlockedFurniture().contains(DIAGRAM));
        });
    }
    @Test void validSuiteLearnsOneAndRetainsSecond()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture();assertTrue(p.getInventory().addItem(BROKEN,2));
            assertEquals(Retcode.RET_SUCC_VALUE,p.use(BROKEN,1));
            assertEquals(1,p.stock(BROKEN));assertTrue(p.getUnlockedFurnitureSuite().contains(MISSING));
            assertNotEquals(Retcode.RET_SUCC_VALUE,p.use(BROKEN,1));assertEquals(1,p.stock(BROKEN));
        });
    }
    @Test void bulkSuiteDoesNotConsumeStack()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture();assertTrue(p.getInventory().addItem(BROKEN,2));
            assertNotEquals(Retcode.RET_SUCC_VALUE,p.use(BROKEN,2));assertEquals(2,p.stock(BROKEN));
            assertFalse(p.getUnlockedFurnitureSuite().contains(MISSING));
        });
    }
    @Test void ordinaryQaDuplicateBehaviorUnchanged()throws Exception{
        profile("ordinary_blueprint_fixture",()->{
            var p=new Fixture();p.getUnlockedFurniture().add(DIAGRAM);assertTrue(p.getInventory().addItem(SOURCE,2));
            assertEquals(Retcode.RET_SUCC_VALUE,p.use(SOURCE,1));assertEquals(1,p.stock(SOURCE));
        });
    }
}
