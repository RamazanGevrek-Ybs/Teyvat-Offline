package emu.grasscutter.server.packet.recv;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.game.shop.*;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.McoinExchangeHcoinReqOuterClass.McoinExchangeHcoinReq;
import emu.grasscutter.net.proto.McoinExchangeHcoinRspOuterClass.McoinExchangeHcoinRsp;
import emu.grasscutter.net.proto.McoinExchangeHcoinBuyGoodsReqOuterClass.McoinExchangeHcoinBuyGoodsReq;
import emu.grasscutter.net.proto.McoinExchangeHcoinBuyGoodsRspOuterClass.McoinExchangeHcoinBuyGoodsRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.plugin.PluginManager;
import emu.grasscutter.server.event.EventHandler;
import emu.grasscutter.server.event.HandlerPriority;
import emu.grasscutter.server.event.player.PlayerPropertyChangeEvent;
import emu.grasscutter.server.game.*;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import java.util.function.Consumer;
import sun.misc.Unsafe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerResourceFixture.class)
class NaturalCurrencyExchangeTest {
    static final PlayerProperty GENESIS=PlayerProperty.PROP_PLAYER_MCOIN;
    static final PlayerProperty PRIMO=PlayerProperty.PROP_PLAYER_HCOIN;
    static final int SHOP=991997, GOODS=991998, OUTPUT=991999;
    static class Fixture extends Player {
        int saves;
        final List<BasePacket> packets=new ArrayList<>();
        final GameSession session;
        Fixture(int crystals,int primos,GameServer server) {
            getProperties().put(GENESIS.getId(),crystals);
            getProperties().put(PRIMO.getId(),primos);
            session=new GameSession(server) {
                @Override public void send(BasePacket p) { packets.add(p); }
            };
            session.setPlayer(this);
        }
        @Override public void sendPacket(BasePacket packet) { packets.add(packet); }
        @Override public void save() { saves++; }
        @Override public int getLevel() { return 20; }
        int direct(int cost,int credit) throws Exception {
            new HandlerMcoinExchangeHcoinReq().handle(session,null,
                    McoinExchangeHcoinReq.newBuilder().setMcoinCost(cost).setHcoin(credit).build().toByteArray());
            return McoinExchangeHcoinRsp.parseFrom(packets.getLast().getData()).getRetcode();
        }
        int buy(ShopInfo goods,int cost,int clientCredit) throws Exception {
            new HandlerMcoinExchangeHcoinBuyGoodsReq().handle(session,null,
                    McoinExchangeHcoinBuyGoodsReq.newBuilder().setMcoinCost(cost).setHcoin(clientCredit)
                    .setShopType(SHOP).setGoods(ShopGoodsBuilder.fromShopInfo(goods,0,0))
                    .setBuyCount(1).build().toByteArray());
            return McoinExchangeHcoinBuyGoodsRsp.parseFrom(packets.getLast().getData()).getRetcode();
        }
        void assertBalances(int crystals,int primos) {
            assertEquals(crystals,getCrystals()); assertEquals(primos,getPrimogems());
        }
    }
    @FunctionalInterface interface Checked { void run() throws Exception; }
    static void profile(String alias,Checked op) throws Exception {
        var d=Grasscutter.getConfig().databaseInfo;
        var oldGame=d.game.collection;
        var oldServer=d.server.collection;
        try { d.game.collection=alias; d.server.collection=alias; op.run(); }
        finally { d.game.collection=oldGame; d.server.collection=oldServer; }
    }
    static Unsafe unsafe() throws Exception {
        var field=Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return (Unsafe) field.get(null);
    }
    static void listener(Consumer<PlayerPropertyChangeEvent> treatment,Checked op) throws Exception {
        var manager=(PluginManager)unsafe().allocateInstance(PluginManager.class);
        var handlers=PluginManager.class.getDeclaredField("handlers");handlers.setAccessible(true);
        handlers.set(manager,new LinkedHashMap<>());
        manager.registerListener(new EventHandler<>(PlayerPropertyChangeEvent.class)
                .priority(HandlerPriority.NORMAL).listener(event->treatment.accept(event)));
        var installed=Grasscutter.class.getDeclaredField("pluginManager");installed.setAccessible(true);
        var previous=installed.get(null);installed.set(null,manager);
        try { op.run(); } finally { installed.set(null,previous); }
    }
    @Test void rejectsUnearnedAndInsufficientCredit() throws Exception {
        profile(NaturalProfilePolicy.DB,()->{
            for(var values:new int[][]{{0,30},{10,30},{11,11},{-1,-1},{1,0}}){
                var p=new Fixture(10,25,null);
                assertNotEquals(Retcode.RET_SUCC_VALUE,p.direct(values[0],values[1]));
                p.assertBalances(10,25); assertEquals(0,p.saves);
            }
        });
    }
    @Test void validConversionAndRepeatedRequestsConserveCurrency() throws Exception {
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture(30,25,null);
            assertEquals(Retcode.RET_SUCC_VALUE,p.direct(15,15));
            p.assertBalances(15,40); assertEquals(1,p.saves);
            assertEquals(Retcode.RET_SUCC_VALUE,p.direct(15,15));
            p.assertBalances(0,55);
            assertNotEquals(Retcode.RET_SUCC_VALUE,p.direct(15,15));
            p.assertBalances(0,55); assertEquals(2,p.saves);
        });
    }
    @Test void overflowRejectsWithoutDebit() throws Exception {
        profile("teyvat_qa_natural_exchange_fixture",()->{
            var p=new Fixture(30,Integer.MAX_VALUE-1,null);
            assertNotEquals(Retcode.RET_SUCC_VALUE,p.direct(2,2));
            p.assertBalances(30,Integer.MAX_VALUE-1); assertEquals(0,p.saves);
        });
    }
    @Test void nativePropertyEventVetoOrAdjustmentRejectsBothBalances() throws Exception {
        profile(NaturalProfilePolicy.DB,()->{
            for(var property:List.of(GENESIS,PRIMO)) {
                for(boolean cancel:new boolean[]{true,false}) {
                    listener(event->{
                        if(event.getProperty()==property) {
                            if(cancel) event.cancel(); else event.setNewValue(event.getNewValue()+1);
                        }
                    },()->{
                        var p=new Fixture(30,25,null);
                        assertNotEquals(Retcode.RET_SUCC_VALUE,p.direct(15,15));
                        p.assertBalances(30,25); assertEquals(0,p.saves); assertEquals(1,p.packets.size());
                    });
                }
            }
        });
    }
    @Test void ordinaryValidExchangeUnchanged() throws Exception {
        profile("ordinary_exchange_fixture",()->{
            var p=new Fixture(30,25,null);
            assertEquals(Retcode.RET_SUCC_VALUE,p.direct(10,10));
            p.assertBalances(20,35); assertEquals(1,p.saves);
        });
    }
    static ShopInfo goods() {
        return JsonUtils.decode("{\"goodsId\":"+GOODS+",\"goodsItem\":{\"id\":"+OUTPUT+",\"count\":1},\"hcoin\":10,\"buyLimit\":30}",ShopInfo.class);
    }
    static GameServer server(ShopInfo goods) throws Exception {
        var server=(GameServer)unsafe().allocateInstance(GameServer.class);
        var shop=new ShopSystem(server);shop.getShopData().put(SHOP,List.of(goods));
        var field=GameServer.class.getDeclaredField("shopSystem");field.setAccessible(true);field.set(server,shop);
        return server;
    }
    @Test void naturalWishPurchaseConvertsExactAmountAndPaysNativeShop() throws Exception {
        profile(NaturalProfilePolicy.DB,()->{
            var goods=goods();
            var p=new Fixture(15,0,server(goods));
            var items=GameData.getItemDataMap();
            var previous=items.put(OUTPUT,JsonUtils.decode(
                    "{\"id\":"+OUTPUT+",\"itemType\":\"ITEM_MATERIAL\",\"stackLimit\":999}",ItemData.class));
            var oldCoin=items.put(201,JsonUtils.decode(
                    "{\"id\":201,\"itemType\":\"ITEM_VIRTUAL\"}",ItemData.class));
            try {
                assertEquals(Retcode.RET_SUCC_VALUE,p.buy(goods,10,999));
                p.assertBalances(5,0); assertEquals(1,p.getInventory().getFirstItem(OUTPUT).getCount());
            } finally {
                if(previous==null) items.remove(OUTPUT);else items.put(OUTPUT,previous);
                if(oldCoin==null) items.remove(201);else items.put(201,oldCoin);
            }
        });
    }
    @Test void wishConversionVetoCannotSpendOrReachPurchase() throws Exception {
        profile(NaturalProfilePolicy.DB,()->{
            listener(e->{if(e.getProperty()==GENESIS)e.cancel();},()->{
                // null server is intentional: rejecting exchange must return before shop access.
                var p=new Fixture(15,25,null);
                assertNotEquals(Retcode.RET_SUCC_VALUE,p.buy(goods(),10,10));
                p.assertBalances(15,25); assertEquals(0,p.saves);
            });
        });
    }
}
