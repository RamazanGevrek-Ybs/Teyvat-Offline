package emu.grasscutter.game.managers;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.BuyResinRspOuterClass.BuyResinRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.plugin.PluginManager;
import emu.grasscutter.server.event.EventHandler;
import emu.grasscutter.server.event.HandlerPriority;
import emu.grasscutter.server.event.player.PlayerPropertyChangeEvent;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerBuyResinReq;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerResourceFixture.class)
class NaturalResinPurchaseTest {
    static final PlayerProperty RESIN=PlayerProperty.PROP_PLAYER_RESIN;
    static final PlayerProperty PRIMO=PlayerProperty.PROP_PLAYER_HCOIN;
    static final class Fixture extends Player {
        final List<BasePacket> packets=new ArrayList<>();
        int saves;
        final GameSession session;
        Fixture(int resin,int primos,int timer){
            getProperties().put(RESIN.getId(),resin);getProperties().put(PRIMO.getId(),primos);
            setNextResinRefresh(timer);
            session=new GameSession(null){@Override public void send(BasePacket p){packets.add(p);}};
            session.setPlayer(this);
        }
        @Override public void save(){saves++;}
        @Override public void sendPacket(BasePacket p){packets.add(p);}
        int buy()throws Exception{
            new HandlerBuyResinReq().handle(session,null,new byte[0]);
            return BuyResinRsp.parseFrom(packets.getLast().getData()).getRetcode();
        }
        void state(int resin,int primos,int count,int timer){
            assertEquals(resin,getProperty(RESIN));assertEquals(primos,getPrimogems());
            assertEquals(count,getResinBuyCount());assertEquals(timer,getNextResinRefresh());
        }
    }
    @FunctionalInterface interface Checked {void run()throws Exception;}
    static void profile(String alias,Checked operation)throws Exception{
        var d=Grasscutter.getConfig().databaseInfo;
        var oldGame=d.game.collection;var oldServer=d.server.collection;
        var opts=Grasscutter.getConfig().server.game.gameOptions.resinOptions;
        boolean oldUsage=opts.resinUsage;int oldCap=opts.cap;int oldRecharge=opts.rechargeTime;
        var items=GameData.getItemDataMap();
        var prior=items.put(106,JsonUtils.decode("{\"id\":106,\"itemType\":\"ITEM_VIRTUAL\"}",ItemData.class));
        try{
            d.game.collection=alias;d.server.collection=alias;opts.resinUsage=true;opts.cap=200;opts.rechargeTime=480;
            operation.run();
        }finally{
            d.game.collection=oldGame;d.server.collection=oldServer;opts.resinUsage=oldUsage;opts.cap=oldCap;opts.rechargeTime=oldRecharge;
            if(prior==null)items.remove(106);else items.put(106,prior);
        }
    }
    static void listener(Consumer<PlayerPropertyChangeEvent> action,Checked op)throws Exception{
        var u=Unsafe.class.getDeclaredField("theUnsafe");u.setAccessible(true);
        var pm=(PluginManager)((Unsafe)u.get(null)).allocateInstance(PluginManager.class);
        var handlers=PluginManager.class.getDeclaredField("handlers");handlers.setAccessible(true);handlers.set(pm,new LinkedHashMap<>());
        pm.registerListener(new EventHandler<>(PlayerPropertyChangeEvent.class).priority(HandlerPriority.NORMAL)
                .listener(e->action.accept(e)));
        var installed=Grasscutter.class.getDeclaredField("pluginManager");installed.setAccessible(true);var previous=installed.get(null);
        installed.set(null,pm);try{op.run();}finally{installed.set(null,previous);}
    }
    @Test void hardResinCapRejectsBeforeCharging()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture(1960,300,0);
            assertEquals(Retcode.RET_RESIN_EXCEED_LIMIT_VALUE,p.buy());
            p.state(1960,300,0,0);assertEquals(0,p.saves);assertEquals(1,p.packets.size());
        });
    }
    @Test void exactPurchaseEventsRejectBothBeforeMutation()throws Exception{
        profile("teyvat_qa_natural_resin_purchase",()->{
            for(var prop:List.of(PRIMO,RESIN)){
                for(boolean cancel:new boolean[]{true,false}){
                    listener(e->{if(e.getProperty()==prop){if(cancel)e.cancel();else e.setNewValue(e.getNewValue()+1);}},()->{
                        var p=new Fixture(100,300,123);
                        assertEquals(Retcode.RET_RESIN_GAIN_FAILED_VALUE,p.buy());
                        p.state(100,300,0,123);assertEquals(0,p.saves);assertEquals(1,p.packets.size());
                    });
                }
            }
        });
    }
    @Test void validNaturalPurchaseKeepsPriceLadderAndActualTimer()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture(100,300,123);
            assertEquals(Retcode.RET_SUCC_VALUE,p.buy());p.state(160,250,1,123);
            assertEquals(Retcode.RET_SUCC_VALUE,p.buy());p.state(220,150,2,0);
            assertEquals(2,p.saves);
            assertEquals(2,p.packets.stream().filter(q->q.getOpcode()==PacketOpcodes.ItemAddHintNotify).count());
        });
    }
    @Test void validPurchaseMayReachActualPropertyCap()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture(1940,300,0);
            assertEquals(Retcode.RET_SUCC_VALUE,p.buy());p.state(2000,250,1,0);
        });
    }
    @Test void notEnoughAndDailyLimitStillRejectNaturally()throws Exception{
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture(100,49,123);
            assertEquals(Retcode.RET_HCOIN_NOT_ENOUGH_VALUE,p.buy());p.state(100,49,0,123);
            var q=new Fixture(100,300,123);q.setResinBuyCount(6);
            assertEquals(Retcode.RET_RESIN_BOUGHT_COUNT_EXCEEDED_VALUE,q.buy());q.state(100,300,6,123);
        });
    }
    @Test void ordinaryQaValidPurchaseUnchanged()throws Exception{
        profile("ordinary_resin_purchase_fixture",()->{
            var p=new Fixture(100,300,123);
            assertEquals(Retcode.RET_SUCC_VALUE,p.buy());p.state(160,250,1,123);
        });
    }
}
