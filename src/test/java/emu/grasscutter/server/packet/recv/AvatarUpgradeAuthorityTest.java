package emu.grasscutter.server.packet.recv;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.data.excels.avatar.AvatarPromoteData;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.inventory.ItemType;
import emu.grasscutter.game.avatar.*;
import emu.grasscutter.data.excels.avatar.AvatarData;
import emu.grasscutter.data.excels.avatar.AvatarLevelData;
import emu.grasscutter.game.props.ItemUseAction.ItemUseAddExp;
import emu.grasscutter.net.proto.ItemParamOuterClass.ItemParam;
import emu.grasscutter.net.packet.BasePacket;
import java.util.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.game.systems.InventorySystem;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.AvatarUpgradeReqOuterClass.AvatarUpgradeReq;
import emu.grasscutter.net.proto.AvatarUpgradeRspOuterClass.AvatarUpgradeRsp;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.utils.JsonUtils;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.lang.management.ManagementFactory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real handler, inventory debit, level cap; persistence and stats boundary fixture. */
@ExtendWith(ServerResourceFixture.class)
final class AvatarUpgradeAuthorityTest {
    static final int ITEM=998941, PROMOTION=998942, MATERIAL=998945;
    TestPlayer player;
    GameSession session;
    TestAvatar avatar;
    GameItem material;
    AvatarPromoteData old0; AvatarLevelData prior19;
    ItemData oldItem;
    int id0;
    @BeforeEach void setup()throws Exception{
        var server=TestPlayers.server();
        var system=GameServer.class.getDeclaredField("inventorySystem");system.setAccessible(true);
        system.set(server,new InventorySystem(server));
        player=new TestPlayer(server);
        player.setProperty(PlayerProperty.PROP_PLAYER_LEVEL,20);
        player.setMora(1000);
        session=new GameSession(server){
            @Override public Player getPlayer(){return player;}
            @Override public void send(BasePacket p){player.sendPacket(p);}
        };
        var item=JsonUtils.decode("{id:"+MATERIAL+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:1000}",ItemData.class);
        var actions=ItemData.class.getDeclaredField("itemUseActions");actions.setAccessible(true);actions.set(item,List.of(new ItemUseAddExp(new String[]{"100"})));
        oldItem=GameData.getItemDataMap().put(MATERIAL,item);
        material=new GameItem(item,10){@Override public void save(){}};
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(material);
        var stage0=JsonUtils.decode("{avatarPromoteId:"+PROMOTION+",promoteLevel:0,unlockMaxLevel:20,costItems:[]}",AvatarPromoteData.class);
        id0=stage0.getId(); old0=GameData.getAvatarPromoteDataMap().put(id0,stage0);
        prior19=GameData.getAvatarLevelDataMap().put(19,JsonUtils.decode("{level:19,exp:100}",AvatarLevelData.class));
        avatar=new TestAvatar();avatar.setLevel(19);avatar.setOwner(player);player.avatar=avatar;
        player.sent.clear();
    }
    @AfterEach void cleanup(){
        if(oldItem==null)GameData.getItemDataMap().remove(MATERIAL);else GameData.getItemDataMap().put(MATERIAL,oldItem);
        if(old0==null)GameData.getAvatarPromoteDataMap().remove(id0);else GameData.getAvatarPromoteDataMap().put(id0,old0);
        if(prior19==null)GameData.getAvatarLevelDataMap().remove(19);else GameData.getAvatarLevelDataMap().put(19,prior19);
    }
    void request()throws Exception{
        var req=AvatarUpgradeReq.newBuilder().setAvatarGuid(avatar.getGuid())
            .addItemParamList(ItemParam.newBuilder().setItemId(MATERIAL).setCount(1)).build();
        new HandlerAvatarUpgradeReq().handle(session,new byte[0],req.toByteArray());
    }
    Thread worker(AtomicReference<Throwable> error){
        var thread=new Thread(()->{try{request();}catch(Throwable failure){error.set(failure);}},"fixture-ascend");
        thread.setDaemon(true);thread.start();return thread;
    }
    void awaitInventoryBlock(Thread thread)throws Exception{
        int expectedLock=System.identityHashCode(player.getInventory());
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(3);
        while(System.nanoTime()<deadline){
            var info=ManagementFactory.getThreadMXBean().getThreadInfo(thread.threadId());
            if(info!=null&&info.getThreadState()==Thread.State.BLOCKED&&info.getLockInfo()!=null
                &&info.getLockInfo().getIdentityHashCode()==expectedLock)return;
            if(!thread.isAlive())fail("handler returned before expected inventory monitor");
            Thread.sleep(2);
        }
        fail("handler did not block on actual inventory monitor");
    }
    void done(Thread thread,AtomicReference<Throwable> error)throws Exception{
        thread.join(5000);assertFalse(thread.isAlive());assertNull(error.get());
    }
    void assertSuccessOnce()throws Exception{
        assertEquals(980,player.getMora());assertEquals(9,material.getCount());assertEquals(20,avatar.getLevel());assertEquals(1,avatar.saves);
        var response=player.sent.stream().filter(p->p.getOpcode()==PacketOpcodes.AvatarUpgradeRsp).toList();
        assertEquals(2,response.size());
        var replies=new ArrayList<AvatarUpgradeRsp>();
        for(var packet:response)replies.add(AvatarUpgradeRsp.parseFrom(packet.getData()));
        assertEquals(1,replies.stream().filter(r->r.getRetcode()==0&&r.getCurLevel()==20&&r.getOldLevel()==19).count());
        assertEquals(1,replies.stream().filter(r->r.getRetcode()==emu.grasscutter.net.proto.RetcodeOuterClass.Retcode.RET_AVATAR_LIMIT_LEVEL_ERROR_VALUE).count());
    }
    @Test void sequentialDuplicateOnlyPaysOnce()throws Exception{
        request();request();assertSuccessOnce();
    }
    @Test void twoOverlappingHandlersCannotPayForSameStageTwice()throws Exception{
        var e1=new AtomicReference<Throwable>();var e2=new AtomicReference<Throwable>();
        Thread first,second;
        synchronized(player.getInventory()){
            first=worker(e1);awaitInventoryBlock(first);
            second=worker(e2);awaitInventoryBlock(second);
        }
        done(first,e1);done(second,e2);assertSuccessOnce();
    }
    @Test void targetRemovedWhileHandlerWaitsCannotBeChargedOrLeveled()throws Exception{
        var error=new AtomicReference<Throwable>();
        Thread pending;
        synchronized(player.getInventory()){
            pending=worker(error);awaitInventoryBlock(pending);
            // Simulate inventory membership changed by a different locked operation.
            player.avatar=null;
        }
        done(pending,error);
        assertEquals(1000,player.getMora());assertEquals(10,material.getCount());assertEquals(19,avatar.getLevel());assertEquals(0,avatar.saves);
        assertTrue(player.sent.stream().noneMatch(p->p.getOpcode()==PacketOpcodes.AvatarUpgradeRsp));
    }
    @Test void insufficientMoraCannotPromote()throws Exception{
        player.setMora(19);player.sent.clear();request();
        assertEquals(19,player.getMora());assertEquals(10,material.getCount());assertEquals(19,avatar.getLevel());assertEquals(0,avatar.saves);
    }
    @Test void legacyPaidEntryRetainsOrdinaryLevelCap() {
        player.getServer().getInventorySystem().upgradeAvatar(player,avatar.getGuid(),MATERIAL,1);
        player.getServer().getInventorySystem().upgradeAvatar(player,avatar.getGuid(),MATERIAL,1);
        assertEquals(980,player.getMora());assertEquals(9,material.getCount());assertEquals(20,avatar.getLevel());
    }
    @Test void sequentialValidPartialExperienceStillAccumulates()throws Exception{
        GameData.getAvatarLevelDataMap().put(19,JsonUtils.decode("{level:19,exp:200}",AvatarLevelData.class));
        request();assertEquals(19,avatar.getLevel());assertEquals(100,avatar.getExp());assertEquals(980,player.getMora());
        request();assertEquals(20,avatar.getLevel());assertEquals(0,avatar.getExp());assertEquals(960,player.getMora());assertEquals(8,material.getCount());
    }
    static final class TestAvatar extends Avatar{
        int saves;
        TestAvatar(){setAvatarData(JsonUtils.decode("{id:"+ITEM+",avatarPromoteId:"+PROMOTION+"}",AvatarData.class));}
        @Override public void save(){saves++;}
        @Override public void recalcStats(boolean force){}
    }
    static final class TestPlayer extends Player{
        TestAvatar avatar;
        final List<BasePacket> sent=Collections.synchronizedList(new ArrayList<>());
        final AvatarStorage roster=new AvatarStorage(this){
            @Override public Avatar getAvatarByGuid(long guid){return avatar!=null&&avatar.getGuid()==guid?avatar:null;}
        };
        final GameServer server;
        TestPlayer(GameServer server){super();this.server=server;}
        @Override public GameServer getServer(){return server;}
        @Override public AvatarStorage getAvatars(){return roster;}
        @Override public void sendPacket(BasePacket packet){sent.add(packet);}
        @Override public void save(){}
    }
}
