package emu.grasscutter.game.systems;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.inventory.ItemType;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.GetReliquaryOfferingReqOuterClass.GetReliquaryOfferingReq;
import emu.grasscutter.net.proto.GetReliquaryOfferingRspOuterClass.GetReliquaryOfferingRsp;
import emu.grasscutter.net.proto.ItemParamOuterClass.ItemParam;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerReliquaryOfferExtractReq;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import java.lang.reflect.Field;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class TransmuterCycleAuthorityTest {
    static final int MATERIAL=105002, ELIXIR=105005;
    static final long NOW=System.currentTimeMillis()/1000, PERIOD=42L*24*3600;
    TestPlayer player;GameSession session;ArtifactTransmuterSystem.PlayerState state;
    ItemData priorMaterial,priorElixir;GameItem material,elixir;
    Field configField;Object previousConfig;
    @BeforeEach void setup()throws Exception{
        var config=new ReliquaryConfig();
        config.constants.put("CONST_VALUE_COMPOUND_SPE_RELIQUARY_PARAMS_1",List.of("220109","2","2","105005","1;1;2;4;3","14"));
        config.constants.put("CONST_VALUE_COMPOUND_SPE_RELIQUARY_PARAMS_2",List.of("5","5","25","100","1","0;0;0;0;4;5;6;7;10;11;12;13;18;19;20;21;30;31;32;33;50"));
        config.constants.put("CONST_VALUE_COMPOUND_SPE_RELIQUARY_PARAMS_3",List.of("13","105002,0.5;105003,2"));
        configField=ReliquaryConfig.class.getDeclaredField("instance");configField.setAccessible(true);previousConfig=configField.get(null);configField.set(null,config);
        priorMaterial=GameData.getItemDataMap().put(MATERIAL,item(MATERIAL));
        priorElixir=GameData.getItemDataMap().put(ELIXIR,item(ELIXIR));
        player=new TestPlayer();state=new ArtifactTransmuterSystem.PlayerState();state.ensureCycle(NOW);player.setTransmuterState(state);
        material=add(MATERIAL,240);elixir=add(ELIXIR,2);
        session=new GameSession(null){@Override public Player getPlayer(){return player;}};
    }
    static ItemData item(int id){return JsonUtils.decode("{id:"+id+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:9999}",ItemData.class);}
    GameItem add(int id,int count){
        var value=new GameItem(GameData.getItemDataMap().get(id),count){@Override public void save(){}};
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(value);return value;
    }
    @AfterEach void cleanup()throws Exception{
        configField.set(null,previousConfig);
        if(priorMaterial==null)GameData.getItemDataMap().remove(MATERIAL);else GameData.getItemDataMap().put(MATERIAL,priorMaterial);
        if(priorElixir==null)GameData.getItemDataMap().remove(ELIXIR);else GameData.getItemDataMap().put(ELIXIR,priorElixir);
    }
    GetReliquaryOfferingRsp claim(int schedule)throws Exception{
        player.sent.clear();
        var request=GetReliquaryOfferingReq.newBuilder().setScheduleId(schedule)
            .addItemList(ItemParam.newBuilder().setItemId(MATERIAL).setCount(200)).build();
        new HandlerReliquaryOfferExtractReq().handle(session,new byte[0],request.toByteArray());
        var rsp=player.sent.stream().filter(p->p.getOpcode()==PacketOpcodes.ReliquaryOfferExtractRsp).findFirst().orElseThrow();
        return GetReliquaryOfferingRsp.parseFrom(rsp.getData());
    }
    @Test void rollbackCannotErasePaidQuotaOrSpendMaterials()throws Exception{
        int earlier=state.scheduleId;
        state.ensureCycle(NOW+PERIOD);int saved=state.scheduleId;int end=state.cycleEndUnix;
        state.extractedThisCycle=1;state.definedSuites.put(12345,2);state.progress=15.5;
        var result=claim(earlier);
        System.out.printf("rollback schedule=%d old=%d ret=%d material=%d elixir=%d quota=%d\n",state.scheduleId,earlier,result.getRetcode(),material.getCount(),elixir.getCount(),state.extractedThisCycle);
        assertNotEquals(0,result.getRetcode());
        assertEquals(saved,state.scheduleId);assertEquals(end,state.cycleEndUnix);
        assertEquals(1,state.extractedThisCycle);assertEquals(2,state.definedSuites.get(12345));assertEquals(15.5,state.progress);
        assertEquals(240,material.getCount());assertEquals(2,elixir.getCount());assertEquals(0,player.saves);
    }
    @Test void ordinaryClaimAndQuotaControlStayValid()throws Exception{
        assertEquals(0,claim(state.scheduleId).getRetcode());assertEquals(40,material.getCount());assertEquals(3,elixir.getCount());assertEquals(1,state.extractedThisCycle);
        int saves=player.saves;assertTrue(saves>0);
        assertNotEquals(0,claim(state.scheduleId).getRetcode());assertEquals(3,elixir.getCount());assertEquals(40,material.getCount());assertEquals(saves,player.saves);
    }
    @Test void monotonicBoundaryAndSameCyclePreserveProgress(){
        state.progress=60.5;state.extractedThisCycle=1;state.definedSuites.put(12345,2);
        int begin=state.scheduleId,end=state.cycleEndUnix;
        state.ensureCycle(begin+1);assertEquals(1,state.extractedThisCycle);
        state.ensureCycle(begin-1);assertEquals(begin,state.scheduleId);assertEquals(1,state.extractedThisCycle);assertEquals(2,state.definedSuites.get(12345));
        state.ensureCycle(end);assertEquals(end,state.scheduleId);assertEquals(0,state.extractedThisCycle);assertTrue(state.definedSuites.isEmpty());assertEquals(60.5,state.progress);
    }
    static final class TestPlayer extends Player{
        final List<BasePacket> sent=new ArrayList<>();int saves;
        @Override public void sendPacket(BasePacket p){sent.add(p);}
        @Override public void save(){saves++;}
    }
}
