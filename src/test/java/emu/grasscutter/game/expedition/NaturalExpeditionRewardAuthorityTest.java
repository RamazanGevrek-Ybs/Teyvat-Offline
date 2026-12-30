package emu.grasscutter.game.expedition;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.config.Configuration;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.AvatarExpeditionGetRewardReqOuterClass.AvatarExpeditionGetRewardReq;
import emu.grasscutter.net.proto.AvatarExpeditionGetRewardRspOuterClass.AvatarExpeditionGetRewardRsp;
import emu.grasscutter.server.game.*;
import emu.grasscutter.server.packet.recv.HandlerAvatarExpeditionGetRewardReq;
import emu.grasscutter.utils.JsonUtils;
import emu.grasscutter.utils.Utils;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class NaturalExpeditionRewardAuthorityTest {
    // Same deterministic configured count (2) as historical TimedRewardClaims fixture.
    static final int ITEM=981051,SPOT=101;
    static final long GUID=11;
    TestPlayer player;GameSession session;GameItem stock;ItemData oldItem;
    String oldGame,oldServer;float oldRate;
    @BeforeEach void setup()throws Exception{
        var cfg=Grasscutter.getConfig().databaseInfo;oldGame=cfg.game.collection;oldServer=cfg.server.collection;
        oldRate=Configuration.GAME_OPTIONS.rates.rewards;Configuration.GAME_OPTIONS.rates.rewards=1;
        var server=TestPlayers.server();
        var expeditionField=GameServer.class.getDeclaredField("expeditionSystem");expeditionField.setAccessible(true);
        var system=new ExpeditionSystem(server);expeditionField.set(server,system);
        system.getExpeditionRewardDataList().clear();
        system.getExpeditionRewardDataList().put(SPOT,List.of(JsonUtils.decode("{hourTime:4,expeditionRewardData:[{itemId:"+ITEM+",minCount:2,maxCount:2}]}",ExpeditionRewardDataList.class)));
        player=new TestPlayer();player.setSession(new GameSession(server));
        session=new GameSession(server){@Override public Player getPlayer(){return player;}@Override public void send(BasePacket p){player.sent.add(p);}};
        oldItem=GameData.getItemDataMap().put(ITEM,JsonUtils.decode("{id:"+ITEM+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:1000}",ItemData.class));
        stock=new GameItem(GameData.getItemDataMap().get(ITEM),10){@Override public void save(){}};
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(stock);
        player.addExpeditionInfo(GUID,SPOT,4,Utils.getCurrentSeconds()-16000);
    }
    @AfterEach void restore(){
        var cfg=Grasscutter.getConfig().databaseInfo;cfg.game.collection=oldGame;cfg.server.collection=oldServer;
        Configuration.GAME_OPTIONS.rates.rewards=oldRate;
        if(oldItem==null)GameData.getItemDataMap().remove(ITEM);else GameData.getItemDataMap().put(ITEM,oldItem);
    }
    void profile(String db){var cfg=Grasscutter.getConfig().databaseInfo;cfg.game.collection=db;cfg.server.collection=db;}
    AvatarExpeditionGetRewardRsp claim()throws Exception{
        player.sent.clear();new HandlerAvatarExpeditionGetRewardReq().handle(session,null,AvatarExpeditionGetRewardReq.newBuilder().setIsClaimAll(true).build().toByteArray());
        var p=player.sent.stream().filter(q->q.getOpcode()==PacketOpcodes.AvatarExpeditionGetRewardRsp).findFirst().orElseThrow();
        return AvatarExpeditionGetRewardRsp.parseFrom(p.getData());
    }
    void assertClaimCount(int expected)throws Exception{
        var rsp=claim();
        assertEquals(0,rsp.getRetcode());assertEquals(10+expected,stock.getCount());
        assertEquals(1,rsp.getExpeditionRewardListCount());
        assertEquals(expected,rsp.getExpeditionRewardList(0).getItemList(0).getCount());
        assertNull(player.getExpeditionInfo(GUID));assertNotEquals(0,claim().getRetcode());assertEquals(10+expected,stock.getCount());
    }
    @Test void permanentUsesUnboostedConfiguredRange()throws Exception{
        profile(NaturalProfilePolicy.DB);assertTrue(NaturalProfilePolicy.enabled());assertClaimCount(2);
    }
    @Test void naturalQaUsesSameUnboostedRange()throws Exception{
        profile("teyvat_qa_natural_expedition");assertTrue(NaturalProfilePolicy.enabled());assertClaimCount(2);
    }
    @Test void ordinaryQaRetainsExistingConvenienceMultiplier()throws Exception{
        profile("ordinary_expedition_fixture");assertFalse(NaturalProfilePolicy.enabled());assertClaimCount(6);
    }
    static final class TestPlayer extends Player{
        final List<BasePacket> sent=new ArrayList<>();
        @Override public void sendPacket(BasePacket p){sent.add(p);}
        @Override public void save(){}
        @Override public int getExpeditionLimit(){return 2;}
    }
}
