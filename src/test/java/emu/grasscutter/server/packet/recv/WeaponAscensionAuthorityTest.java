package emu.grasscutter.server.packet.recv;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.data.excels.weapon.WeaponPromoteData;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.game.systems.InventorySystem;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.WeaponPromoteReqOuterClass.WeaponPromoteReq;
import emu.grasscutter.net.proto.WeaponPromoteRspOuterClass.WeaponPromoteRsp;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.utils.JsonUtils;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.lang.management.ManagementFactory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real handler, inventory debit, weapon field, response; only database save is recorded. */
@ExtendWith(ServerResourceFixture.class)
final class WeaponAscensionAuthorityTest {
    static final int ITEM=998941, PROMOTION=998942;
    static final long TARGET=998943L;
    TestPlayers.TestPlayer player;
    GameSession session;
    TestWeapon weapon;
    WeaponPromoteData old0,old1;
    ItemData oldItem;
    int id0,id1;
    @BeforeEach void setup()throws Exception{
        var server=TestPlayers.server();
        var system=GameServer.class.getDeclaredField("inventorySystem");system.setAccessible(true);
        system.set(server,new InventorySystem(server));
        player=new TestPlayers.TestPlayer(server,998944);
        player.setProperty(PlayerProperty.PROP_PLAYER_LEVEL,20);
        player.setMora(1000);
        session=new GameSession(server){
            @Override public Player getPlayer(){return player;}
        };
        var item=JsonUtils.decode("{id:"+ITEM+",itemType:'ITEM_WEAPON',weaponPromoteId:"+PROMOTION+",rankLevel:4}",ItemData.class);
        oldItem=GameData.getItemDataMap().put(ITEM,item);
        var stage0=JsonUtils.decode("{weaponPromoteId:"+PROMOTION+",promoteLevel:0,unlockMaxLevel:20,costItems:[]}",WeaponPromoteData.class);
        var stage1=JsonUtils.decode("{weaponPromoteId:"+PROMOTION+",promoteLevel:1,unlockMaxLevel:40,requiredPlayerLevel:15,coinCost:100,costItems:[]}",WeaponPromoteData.class);
        id0=stage0.getId();id1=stage1.getId();
        old0=GameData.getWeaponPromoteDataMap().put(id0,stage0);
        old1=GameData.getWeaponPromoteDataMap().put(id1,stage1);
        weapon=new TestWeapon(item);weapon.setLevel(20);
        var guid=GameItem.class.getDeclaredField("guid");guid.setAccessible(true);guid.set(weapon,TARGET);
        player.getInventory().getItems().put(TARGET,weapon);
        player.sent.clear();
    }
    @AfterEach void cleanup(){
        if(oldItem==null)GameData.getItemDataMap().remove(ITEM);else GameData.getItemDataMap().put(ITEM,oldItem);
        if(old0==null)GameData.getWeaponPromoteDataMap().remove(id0);else GameData.getWeaponPromoteDataMap().put(id0,old0);
        if(old1==null)GameData.getWeaponPromoteDataMap().remove(id1);else GameData.getWeaponPromoteDataMap().put(id1,old1);
    }
    void request()throws Exception{
        var req=WeaponPromoteReq.newBuilder().setTargetWeaponGuid(TARGET).build();
        new HandlerWeaponPromoteReq().handle(session,new byte[0],req.toByteArray());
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
        assertEquals(900,player.getMora());assertEquals(1,weapon.getPromoteLevel());assertEquals(1,weapon.saves);
        var response=player.sent.stream().filter(p->p.getOpcode()==PacketOpcodes.WeaponPromoteRsp).toList();
        assertEquals(1,response.size());
        var proto=WeaponPromoteRsp.parseFrom(response.getFirst().getData());
        assertEquals(TARGET,proto.getTargetWeaponGuid());assertEquals(0,proto.getOldPromoteLevel());assertEquals(1,proto.getCurPromoteLevel());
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
            assertSame(weapon,player.getInventory().getItems().remove(TARGET));
        }
        done(pending,error);
        assertEquals(1000,player.getMora());assertEquals(0,weapon.getPromoteLevel());assertEquals(0,weapon.saves);
        assertTrue(player.sent.stream().noneMatch(p->p.getOpcode()==PacketOpcodes.WeaponPromoteRsp));
    }
    @Test void insufficientMoraCannotPromote()throws Exception{
        player.setMora(99);player.sent.clear();request();
        assertEquals(99,player.getMora());assertEquals(0,weapon.getPromoteLevel());assertEquals(0,weapon.saves);
    }
    static final class TestWeapon extends GameItem{
        int saves;
        TestWeapon(ItemData data){super(data);}
        @Override public void save(){saves++;}
    }
}
