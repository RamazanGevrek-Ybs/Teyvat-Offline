package emu.grasscutter.game.combine;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.CombineData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.CombineReqOuterClass.CombineReq;
import emu.grasscutter.net.proto.CombineRspOuterClass.CombineRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerCombineReq;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class CombineOutputAuthorityTest {
    static final int RECIPE=998971,INPUT=998972,OUTPUT=998973;
    ItemData priorInput,priorOutput;CombineData priorRecipe;
    TestPlayer player;GameSession session;GameItem input;
    static ItemData material(int id){return JsonUtils.decode("{id:"+id+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:1000}",ItemData.class);}
    static ItemData equipment(int id){return JsonUtils.decode("{id:"+id+",itemType:'ITEM_WEAPON',rankLevel:4,stackLimit:1}",ItemData.class);}
    @BeforeEach void setup()throws Exception{
        var server=TestPlayers.server();
        var field=GameServer.class.getDeclaredField("combineSystem");field.setAccessible(true);field.set(server,new CombineManger(server));
        player=new TestPlayer();player.setSession(new GameSession(server));
        session=new GameSession(server){
            @Override public Player getPlayer(){return player;}
            @Override public void send(BasePacket p){player.sendPacket(p);}
        };
        var recipe=JsonUtils.decode("{combineId:"+RECIPE+",resultItemId:"+OUTPUT+",resultItemCount:1,materialItems:[{id:"+INPUT+",count:2}]}",CombineData.class);
        recipe.onLoad();priorRecipe=GameData.getCombineDataMap().put(RECIPE,recipe);
        priorInput=GameData.getItemDataMap().put(INPUT,material(INPUT));
        priorOutput=GameData.getItemDataMap().put(OUTPUT,equipment(OUTPUT));
        input=stock(INPUT,10);
    }
    @AfterEach void cleanup(){
        if(priorRecipe==null)GameData.getCombineDataMap().remove(RECIPE);else GameData.getCombineDataMap().put(RECIPE,priorRecipe);
        if(priorInput==null)GameData.getItemDataMap().remove(INPUT);else GameData.getItemDataMap().put(INPUT,priorInput);
        if(priorOutput==null)GameData.getItemDataMap().remove(OUTPUT);else GameData.getItemDataMap().put(OUTPUT,priorOutput);
    }
    GameItem stock(int id,int count)throws Exception{
        var item=new GameItem(GameData.getItemDataMap().get(id),count){@Override public void save(){}};
        var guid=GameItem.class.getDeclaredField("guid");guid.setAccessible(true);guid.set(item,(long)id);
        player.getInventory().getItems().put(item.getGuid(),item);
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(item);
        return item;
    }
    CombineRsp combine(int count)throws Exception{
        player.packets.clear();new HandlerCombineReq().handle(session,new byte[0],CombineReq.newBuilder().setCombineId(RECIPE).setCombineCount(count).build().toByteArray());
        return CombineRsp.parseFrom(player.packets.stream().filter(p->p.getOpcode()==PacketOpcodes.CombineRsp).findFirst().orElseThrow().getData());
    }
    List<GameItem> weapons(){return player.getInventory().getItems().values().stream().filter(x->x.getItemId()==OUTPUT).toList();}
    @Test void twoCraftsRequireTwoExactEquipmentOutputs()throws Exception{
        var rsp=combine(2);assertEquals(0,rsp.getRetcode());assertEquals(6,input.getCount());
        assertEquals(2,weapons().size());assertNotEquals(weapons().get(0).getGuid(),weapons().get(1).getGuid());
    }
    @Test void oneAvailableSlotCannotChargeForTwoOutputs()throws Exception{
        player.getInventory().createInventoryTab(ItemType.ITEM_WEAPON,new EquipInventoryTab(1));
        var rsp=combine(2);
        assertEquals(10,input.getCount());assertTrue(weapons().isEmpty());
        assertEquals(Retcode.RET_PACK_EXCEED_MAX_WEIGHT_VALUE,rsp.getRetcode());
        player.getInventory().createInventoryTab(ItemType.ITEM_WEAPON,new EquipInventoryTab(2));
        assertEquals(0,combine(2).getRetcode());assertEquals(6,input.getCount());assertEquals(2,weapons().size());
    }
    @Test void invalidOutputTypeCannotConsumeMaterial()throws Exception{
        GameData.getItemDataMap().put(OUTPUT,JsonUtils.decode("{id:"+OUTPUT+"}",ItemData.class));
        var rsp=combine(2);assertEquals(10,input.getCount());assertNotEquals(0,rsp.getRetcode());
    }
    @Test void normalStackableMaterialCraftKeepsQuantityAndOrdinaryDebit()throws Exception{
        GameData.getItemDataMap().put(OUTPUT,material(OUTPUT));
        var output=stock(OUTPUT,5);assertEquals(0,combine(2).getRetcode());
        assertEquals(7,output.getCount());assertEquals(6,input.getCount());
    }
    static final class TestPlayer extends Player{
        final List<BasePacket> packets=new ArrayList<>();
        @Override public void sendPacket(BasePacket packet){packets.add(packet);}
        @Override public void save(){}
    }
}
