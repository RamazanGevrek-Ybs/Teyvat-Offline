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
import emu.grasscutter.net.packet.BasePacket;
import java.util.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.game.systems.InventorySystem;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.AvatarPromoteReqOuterClass.AvatarPromoteReq;
import emu.grasscutter.net.proto.AvatarPromoteRspOuterClass.AvatarPromoteRsp;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.utils.JsonUtils;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.lang.management.ManagementFactory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real handler, inventory debit, avatar field, response; only database save is recorded. */
@ExtendWith(ServerResourceFixture.class)
final class AvatarAscensionAuthorityTest {
    static final int ITEM=998941, PROMOTION=998942, MATERIAL=998945;
    TestPlayer player;
    GameSession session;
    TestAvatar avatar;
    GameItem material;
    AvatarPromoteData old0,old1;
    ItemData oldItem;
    int id0,id1;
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
        oldItem=GameData.getItemDataMap().put(MATERIAL,JsonUtils.decode("{id:"+MATERIAL+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:1000}",ItemData.class));
        material=new GameItem(GameData.getItemDataMap().get(MATERIAL),10){@Override public void save(){}};
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(material);
        var stage0=JsonUtils.decode("{avatarPromoteId:"+PROMOTION+",promoteLevel:0,unlockMaxLevel:20,costItems:[]}",AvatarPromoteData.class);
        var stage1=JsonUtils.decode("{avatarPromoteId:"+PROMOTION+",promoteLevel:1,unlockMaxLevel:40,requiredPlayerLevel:15,scoinCost:100,costItems:[{id:"+MATERIAL+",count:2}]}",AvatarPromoteData.class);
        id0=stage0.getId();id1=stage1.getId();
        old0=GameData.getAvatarPromoteDataMap().put(id0,stage0);
        old1=GameData.getAvatarPromoteDataMap().put(id1,stage1);
        avatar=new TestAvatar();avatar.setLevel(20);avatar.setOwner(player);
        player.avatar=avatar;
        player.sent.clear();
    }
    @AfterEach void cleanup(){
        if(oldItem==null)GameData.getItemDataMap().remove(MATERIAL);else GameData.getItemDataMap().put(MATERIAL,oldItem);
        if(old0==null)GameData.getAvatarPromoteDataMap().remove(id0);else GameData.getAvatarPromoteDataMap().put(id0,old0);
        if(old1==null)GameData.getAvatarPromoteDataMap().remove(id1);else GameData.getAvatarPromoteDataMap().put(id1,old1);
    }
    void request()throws Exception{
        var req=AvatarPromoteReq.newBuilder().setGuid(avatar.getGuid()).build();
        new HandlerAvatarPromoteReq().handle(session,new byte[0],req.toByteArray());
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
        assertEquals(900,player.getMora());assertEquals(8,material.getCount());assertEquals(1,avatar.getPromoteLevel());assertEquals(1,avatar.saves);
        var response=player.sent.stream().filter(p->p.getOpcode()==PacketOpcodes.AvatarPromoteRsp).toList();
        assertEquals(1,response.size());
        var proto=AvatarPromoteRsp.parseFrom(response.getFirst().getData());
        assertEquals(avatar.getGuid(),proto.getGuid());assertEquals(0,proto.getRetcode());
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
    @Test void targetRemovedWhileHandlerWaitsCannotBeChargedOrPromoted()throws Exception{
        var error=new AtomicReference<Throwable>();
        Thread pending;
        synchronized(player.getInventory()){
            pending=worker(error);awaitInventoryBlock(pending);
            // Simulate inventory membership changed by a different locked operation.
            player.avatar=null;
        }
        done(pending,error);
        assertEquals(1000,player.getMora());assertEquals(10,material.getCount());assertEquals(0,avatar.getPromoteLevel());assertEquals(0,avatar.saves);
        assertTrue(player.sent.stream().noneMatch(p->p.getOpcode()==PacketOpcodes.AvatarPromoteRsp));
    }
    @Test void insufficientMoraCannotPromote()throws Exception{
        player.setMora(99);player.sent.clear();request();
        assertEquals(99,player.getMora());assertEquals(10,material.getCount());assertEquals(0,avatar.getPromoteLevel());assertEquals(0,avatar.saves);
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
