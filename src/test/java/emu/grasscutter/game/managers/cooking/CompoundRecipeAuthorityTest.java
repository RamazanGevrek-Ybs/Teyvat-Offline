package emu.grasscutter.game.managers.cooking;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.CompoundData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.inventory.ItemType;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.PlayerCompoundMaterialReqOuterClass.PlayerCompoundMaterialReq;
import emu.grasscutter.net.proto.PlayerCompoundMaterialRspOuterClass.PlayerCompoundMaterialRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.TakeCompoundOutputReqOuterClass.TakeCompoundOutputReq;
import emu.grasscutter.net.proto.TakeCompoundOutputRspOuterClass.TakeCompoundOutputRsp;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerPlayerCompoundMaterialReq;
import emu.grasscutter.server.packet.recv.HandlerTakeCompoundOutputReq;
import emu.grasscutter.utils.JsonUtils;
import emu.grasscutter.utils.Utils;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real packet handlers and paid inventory stock. No Mongo writes or game resources. */
@ExtendWith(ServerResourceFixture.class)
final class CompoundRecipeAuthorityTest {
    static final int RECIPE=998951, INGREDIENT=998952, PRODUCT=998953;
    ItemData priorIngredient,priorProduct;
    CompoundData priorRecipe;
    TestPlayer player;
    GameSession session;
    GameItem ingredient,product;
    static ItemData item(int id) {
        return JsonUtils.decode("{id:"+id+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:1000}",ItemData.class);
    }
    static CompoundData recipe(String output) {
        return JsonUtils.decode("{id:"+RECIPE+",groupID:1,isDefaultUnlocked:true,costTime:60,queueSize:99,inputVec:[{id:"+INGREDIENT+",count:1},{}],outputVec:"+output+"}",CompoundData.class);
    }
    static String validOutputs(){return "[{id:"+PRODUCT+",count:2},{}]";}
    @BeforeEach void setup(){
        priorIngredient=GameData.getItemDataMap().put(INGREDIENT,item(INGREDIENT));
        priorProduct=GameData.getItemDataMap().put(PRODUCT,item(PRODUCT));
        priorRecipe=GameData.getCompoundDataMap().put(RECIPE,recipe(validOutputs()));
        CookingCompoundManager.initialize();
        player=new TestPlayer();session=new GameSession(null){@Override public Player getPlayer(){return player;}};
        ingredient=stock(INGREDIENT,20);product=stock(PRODUCT,10);
    }
    @AfterEach void cleanup(){
        if(priorIngredient==null)GameData.getItemDataMap().remove(INGREDIENT);else GameData.getItemDataMap().put(INGREDIENT,priorIngredient);
        if(priorProduct==null)GameData.getItemDataMap().remove(PRODUCT);else GameData.getItemDataMap().put(PRODUCT,priorProduct);
        if(priorRecipe==null)GameData.getCompoundDataMap().remove(RECIPE);else GameData.getCompoundDataMap().put(RECIPE,priorRecipe);
        CookingCompoundManager.initialize();
    }
    GameItem stock(int id,int count){
        var row=new GameItem(GameData.getItemDataMap().get(id),count){@Override public void save(){}};
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(row);return row;
    }
    PlayerCompoundMaterialRsp start(int count)throws Exception{
        player.sent.clear();
        new HandlerPlayerCompoundMaterialReq().handle(session,new byte[0],PlayerCompoundMaterialReq.newBuilder()
                .setCompoundId(RECIPE).setCount(count).build().toByteArray());
        return PlayerCompoundMaterialRsp.parseFrom(player.packet(PacketOpcodes.PlayerCompoundMaterialRsp));
    }
    TakeCompoundOutputRsp claim()throws Exception{
        player.sent.clear();
        new HandlerTakeCompoundOutputReq().handle(session,new byte[0],TakeCompoundOutputReq.newBuilder().setCompoundId(RECIPE).build().toByteArray());
        return TakeCompoundOutputRsp.parseFrom(player.packet(PacketOpcodes.TakeCompoundOutputRsp));
    }
    @Test void undefinedOutputCannotConsumeIngredientsBeforeOrdering()throws Exception{
        GameData.getItemDataMap().remove(PRODUCT);
        var rejected=start(2);
        assertEquals(20,ingredient.getCount());assertTrue(player.getActiveCookCompounds().isEmpty());assertEquals(0,player.saves);
        assertEquals(Retcode.RET_FAIL_VALUE,rejected.getRetcode());
    }
    @Test void invalidAppendCannotChargeOrMutateExistingPaidQueue()throws Exception{
        assertEquals(Retcode.RET_SUCC_VALUE,start(2).getRetcode());
        var queue=player.getActiveCookCompounds().get(RECIPE);
        GameData.getCompoundDataMap().put(RECIPE,recipe("[{id:"+PRODUCT+",count:0}]"));
        var rejected=start(3);
        assertEquals(18,ingredient.getCount());assertEquals(1,player.saves);
        assertSame(queue,player.getActiveCookCompounds().get(RECIPE));assertEquals(2,queue.getTotalCount());
        assertEquals(Retcode.RET_FAIL_VALUE,rejected.getRetcode());
    }
    @Test void nullOutputCannotCrashClaimAndCorrectedRecipeIsRetriable()throws Exception{
        var queue=new ActiveCookCompoundData(RECIPE,60,2,Utils.getCurrentSeconds()-130);
        player.getActiveCookCompounds().put(RECIPE,queue);
        GameData.getCompoundDataMap().put(RECIPE,recipe("[{id:"+PRODUCT+",count:2},null]"));
        assertEquals(Retcode.RET_FAIL_VALUE,claim().getRetcode());
        assertSame(queue,player.getActiveCookCompounds().get(RECIPE));assertEquals(2,queue.getTotalCount());assertEquals(10,product.getCount());
        GameData.getCompoundDataMap().put(RECIPE,recipe(validOutputs()));
        var rsp=claim();
        assertEquals(Retcode.RET_SUCC_VALUE,rsp.getRetcode());assertEquals(4,rsp.getItemList(0).getCount());
        assertEquals(14,product.getCount());assertTrue(player.getActiveCookCompounds().isEmpty());
    }
    @Test void aggregateOutputOverflowCannotConsumeIngredients()throws Exception{
        GameData.getCompoundDataMap().put(RECIPE,recipe("[{id:"+PRODUCT+",count:1100000000},{id:"+PRODUCT+",count:1100000000}]"));
        var rejected=start(1);
        assertEquals(20,ingredient.getCount());assertTrue(player.getActiveCookCompounds().isEmpty());assertEquals(0,player.saves);
        assertEquals(Retcode.RET_FAIL_VALUE,rejected.getRetcode());
    }
    @Test void paddingRowAndOrdinaryPaidProcessingStillWork()throws Exception{
        assertEquals(Retcode.RET_SUCC_VALUE,start(2).getRetcode());
        assertEquals(18,ingredient.getCount());assertEquals(2,player.getActiveCookCompounds().get(RECIPE).getTotalCount());
        // Model elapsed processing without changing system time.
        player.getActiveCookCompounds().put(RECIPE,new ActiveCookCompoundData(RECIPE,60,2,Utils.getCurrentSeconds()-130));
        assertEquals(Retcode.RET_SUCC_VALUE,claim().getRetcode());
        assertEquals(14,product.getCount());assertTrue(player.getActiveCookCompounds().isEmpty());
    }
    static final class TestPlayer extends Player{
        final List<BasePacket> sent=new ArrayList<>();int saves;
        @Override public void sendPacket(BasePacket p){sent.add(p);}
        @Override public void save(){saves++;}
        byte[] packet(int opcode){return sent.stream().filter(p->p.getOpcode()==opcode).findFirst().orElseThrow().getData();}
    }
}
