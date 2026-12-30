package emu.grasscutter.game.avatar;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.data.excels.avatar.AvatarTalentData;
import emu.grasscutter.data.excels.avatar.AvatarData;
import emu.grasscutter.data.excels.avatar.AvatarSkillDepotData;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.inventory.ItemType;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.UnlockAvatarTalentReqOuterClass.UnlockAvatarTalentReq;
import emu.grasscutter.net.proto.UnlockAvatarTalentRspOuterClass.UnlockAvatarTalentRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerUnlockAvatarTalentReq;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.lang.management.ManagementFactory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real constellation packets, actual material debit, deterministic overlapping requests. */
@ExtendWith(ServerResourceFixture.class)
final class ConstellationUnlockAuthorityTest {
    static final int TALENT=998981,SECOND=998982,BOOK=998983;
    TestPlayer player;TestAvatar avatar;GameSession session;GameItem books;
    ItemData priorBook;AvatarTalentData priorTalent,priorSecond;
    static AvatarTalentData stage(int id){
        return JsonUtils.decode("{talentId:"+id+",mainCostItemId:"+BOOK+",mainCostItemCount:1,openConfig:'fixture'}",AvatarTalentData.class);
    }
    @BeforeEach void setup()throws Exception{
        priorBook=GameData.getItemDataMap().put(BOOK,JsonUtils.decode("{id:"+BOOK+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:1000}",ItemData.class));
        priorTalent=GameData.getAvatarTalentDataMap().put(TALENT,stage(TALENT));
        priorSecond=GameData.getAvatarTalentDataMap().put(SECOND,stage(SECOND));
        player=new TestPlayer();
        avatar=new TestAvatar();
        set(avatar,"avatarId",998984);
        set(avatar,"talentIdList",new HashSet<Integer>());
        set(avatar,"skillDepot",JsonUtils.decode("{id:998985,skills:[],talents:["+TALENT+","+SECOND+"]}",AvatarSkillDepotData.class));
        avatar.setOwner(player);player.avatar=avatar;
        books=new GameItem(GameData.getItemDataMap().get(BOOK),20){@Override public void save(){}};
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(books);
        session=new GameSession(null){
            @Override public Player getPlayer(){return player;}
            @Override public void send(BasePacket p){player.sendPacket(p);}
        };
        player.packets.clear();
    }
    @AfterEach void cleanup(){
        if(priorBook==null)GameData.getItemDataMap().remove(BOOK);else GameData.getItemDataMap().put(BOOK,priorBook);
        if(priorTalent==null)GameData.getAvatarTalentDataMap().remove(TALENT);else GameData.getAvatarTalentDataMap().put(TALENT,priorTalent);
        if(priorSecond==null)GameData.getAvatarTalentDataMap().remove(SECOND);else GameData.getAvatarTalentDataMap().put(SECOND,priorSecond);
    }
    static void set(Avatar avatar,String name,Object value)throws Exception{
        var field=Avatar.class.getDeclaredField(name);field.setAccessible(true);field.set(avatar,value);
    }
    void request()throws Exception{request(TALENT);}
    void request(int talent)throws Exception{
        var req=UnlockAvatarTalentReq.newBuilder().setAvatarGuid(avatar.getGuid()).setTalentId(talent).build();
        new HandlerUnlockAvatarTalentReq().handle(session,new byte[0],req.toByteArray());
    }
    Thread worker(AtomicReference<Throwable> error){
        var thread=new Thread(()->{try{request();}catch(Throwable failure){error.set(failure);}},"fixture-talent-upgrade");
        thread.setDaemon(true);thread.start();return thread;
    }
    void awaitInventoryBlock(Thread thread)throws Exception{
        int expected=System.identityHashCode(player.getInventory());long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(3);
        while(System.nanoTime()<end){
            var info=ManagementFactory.getThreadMXBean().getThreadInfo(thread.threadId());
            if(info!=null&&info.getThreadState()==Thread.State.BLOCKED&&info.getLockInfo()!=null&&info.getLockInfo().getIdentityHashCode()==expected)return;
            if(!thread.isAlive())fail("handler returned before expected inventory monitor");
            Thread.sleep(2);
        }
        fail("handler did not block on actual inventory monitor");
    }
    void overlap()throws Exception{
        var e1=new AtomicReference<Throwable>();var e2=new AtomicReference<Throwable>();Thread first,second;
        synchronized(player.getInventory()){
            first=worker(e1);awaitInventoryBlock(first);second=worker(e2);awaitInventoryBlock(second);
        }
        first.join(5000);second.join(5000);assertFalse(first.isAlive());assertFalse(second.isAlive());assertNull(e1.get());assertNull(e2.get());
    }
    List<UnlockAvatarTalentRsp> responses()throws Exception{
        var result=new ArrayList<UnlockAvatarTalentRsp>();
        for(var packet:player.packets)if(packet.getOpcode()==PacketOpcodes.UnlockAvatarTalentRsp)result.add(UnlockAvatarTalentRsp.parseFrom(packet.getData()));
        return result;
    }
    @Test void duplicateConcurrentUnlockCannotSpendTwice()throws Exception{
        overlap();assertEquals(19,books.getCount());assertEquals(Set.of(TALENT),avatar.getTalentIdList());assertEquals(1,avatar.saves);
        var replies=responses();assertEquals(2,replies.size());
        assertEquals(1,replies.stream().filter(r->r.getRetcode()==0).count());
        assertEquals(1,replies.stream().filter(r->r.getRetcode()==Retcode.RET_FAIL_VALUE).count());
    }
    @Test void sequentialDuplicateAndNextStageRetainNormalBehavior()throws Exception{
        request();request();request(SECOND);assertEquals(18,books.getCount());assertEquals(Set.of(TALENT,SECOND),avatar.getTalentIdList());assertEquals(2,avatar.saves);
    }
    @Test void outOfOrderUnlockDoesNotSpend()throws Exception{
        request(SECOND);assertEquals(20,books.getCount());assertTrue(avatar.getTalentIdList().isEmpty());assertEquals(0,avatar.saves);
        assertEquals(Retcode.RET_FAIL_VALUE,responses().getFirst().getRetcode());
    }
    @Test void insufficientPaymentDoesNotUnlock()throws Exception{
        assertTrue(player.getInventory().payItem(BOOK,20));request();assertTrue(avatar.getTalentIdList().isEmpty());assertEquals(0,avatar.saves);
        assertEquals(Retcode.RET_FAIL_VALUE,responses().getFirst().getRetcode());
    }
    static final class TestAvatar extends Avatar{
        int saves;
        TestAvatar(){setAvatarData(JsonUtils.decode("{id:998984,avatarPromoteId:998987}",AvatarData.class));}
        @Override public void save(){saves++;}
        @Override public void recalcStats(boolean force){ }
    }
    static final class TestPlayer extends Player{
        TestAvatar avatar;
        final List<BasePacket> packets=Collections.synchronizedList(new ArrayList<>());
        final AvatarStorage roster=new AvatarStorage(this){
            @Override public Avatar getAvatarByGuid(long guid){return avatar!=null&&avatar.getGuid()==guid?avatar:null;}
        };
        @Override public AvatarStorage getAvatars(){return roster;}
        @Override public void sendPacket(BasePacket packet){packets.add(packet);}
        @Override public void save(){}
    }
}
