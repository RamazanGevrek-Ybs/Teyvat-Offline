package emu.grasscutter.game.avatar;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.data.excels.ProudSkillData;
import emu.grasscutter.data.excels.avatar.AvatarData;
import emu.grasscutter.data.excels.avatar.AvatarSkillData;
import emu.grasscutter.data.excels.avatar.AvatarSkillDepotData;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.inventory.ItemType;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.AvatarSkillUpgradeReqOuterClass.AvatarSkillUpgradeReq;
import emu.grasscutter.net.proto.AvatarSkillUpgradeRspOuterClass.AvatarSkillUpgradeRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerAvatarSkillUpgradeReq;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.lang.management.ManagementFactory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real skill upgrade packets, actual books/Mora debit, deterministic overlapping requests. */
@ExtendWith(ServerResourceFixture.class)
final class TalentUpgradeAuthorityTest {
    static final int SKILL=998981,GROUP=998982,BOOK=998983;
    static final int STEP2=GROUP*100+2,STEP3=GROUP*100+3;
    TestPlayer player;TestAvatar avatar;GameSession session;GameItem books;
    ItemData priorBook;AvatarSkillData priorSkill;ProudSkillData prior2,prior3;
    static ProudSkillData stage(int level,int count,int mora,int breakLevel){
        return JsonUtils.decode("{proudSkillId:"+(GROUP*100+level)+",proudSkillGroupId:"+GROUP+",level:"+level+",breakLevel:"+breakLevel+",coinCost:"+mora+",costItems:[{id:"+BOOK+",count:"+count+"}]}",ProudSkillData.class);
    }
    @BeforeEach void setup()throws Exception{
        priorBook=GameData.getItemDataMap().put(BOOK,JsonUtils.decode("{id:"+BOOK+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:1000}",ItemData.class));
        priorSkill=GameData.getAvatarSkillDataMap().put(SKILL,JsonUtils.decode("{id:"+SKILL+",proudSkillGroupId:"+GROUP+"}",AvatarSkillData.class));
        prior2=GameData.getProudSkillDataMap().put(STEP2,stage(2,2,100,1));
        prior3=GameData.getProudSkillDataMap().remove(STEP3);
        player=new TestPlayer();player.setMora(1000);
        avatar=new TestAvatar();
        set(avatar,"avatarId",998984);
        set(avatar,"skillDepot",JsonUtils.decode("{id:998985,skills:["+SKILL+"],talents:[998986]}",AvatarSkillDepotData.class));
        set(avatar,"skillLevelMap",new HashMap<>(Map.of(SKILL,1)));
        avatar.setOwner(player);avatar.setPromoteLevel(1);player.avatar=avatar;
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
        if(priorSkill==null)GameData.getAvatarSkillDataMap().remove(SKILL);else GameData.getAvatarSkillDataMap().put(SKILL,priorSkill);
        if(prior2==null)GameData.getProudSkillDataMap().remove(STEP2);else GameData.getProudSkillDataMap().put(STEP2,prior2);
        if(prior3==null)GameData.getProudSkillDataMap().remove(STEP3);else GameData.getProudSkillDataMap().put(STEP3,prior3);
    }
    static void set(Avatar avatar,String name,Object value)throws Exception{
        var field=Avatar.class.getDeclaredField(name);field.setAccessible(true);field.set(avatar,value);
    }
    void request()throws Exception{
        var req=AvatarSkillUpgradeReq.newBuilder().setAvatarGuid(avatar.getGuid()).setAvatarSkillId(SKILL).build();
        new HandlerAvatarSkillUpgradeReq().handle(session,new byte[0],req.toByteArray());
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
    List<AvatarSkillUpgradeRsp> responses()throws Exception{
        var result=new ArrayList<AvatarSkillUpgradeRsp>();
        for(var packet:player.packets)if(packet.getOpcode()==PacketOpcodes.AvatarSkillUpgradeRsp)result.add(AvatarSkillUpgradeRsp.parseFrom(packet.getData()));
        return result;
    }
    int level(){return avatar.getSkillLevelMap().get(SKILL);}
    @Test void duplicateOverlapAtLastAvailableStageCannotSpendTwice()throws Exception{
        overlap();
        assertEquals(18,books.getCount());assertEquals(900,player.getMora());assertEquals(2,level());assertEquals(1,avatar.saves);
        var replies=responses();assertEquals(2,replies.size());
        assertEquals(1,replies.stream().filter(r->r.getRetcode()==0&&r.getOldLevel()==1&&r.getCurLevel()==2).count());
        assertEquals(1,replies.stream().filter(r->r.getRetcode()==Retcode.RET_FAIL_VALUE).count());
    }
    @Test void overlappingValidUpgradesUseDistinctStageCosts()throws Exception{
        GameData.getProudSkillDataMap().put(STEP3,stage(3,3,150,1));
        overlap();
        assertEquals(15,books.getCount());assertEquals(750,player.getMora());assertEquals(3,level());assertEquals(2,avatar.saves);
        var replies=responses();assertEquals(2,replies.size());
        assertEquals(Set.of(2,3),new HashSet<>(replies.stream().map(AvatarSkillUpgradeRsp::getCurLevel).toList()));
        assertTrue(replies.stream().allMatch(r->r.getRetcode()==0));
    }
    @Test void sequentialUpgradeAndRetryAtLastStageRetainOrdinaryBehavior()throws Exception{
        request();request();assertEquals(18,books.getCount());assertEquals(900,player.getMora());assertEquals(2,level());assertEquals(1,avatar.saves);
    }
    @Test void ascensionGateStillBlocksWithoutCharge()throws Exception{
        avatar.setPromoteLevel(0);request();assertEquals(20,books.getCount());assertEquals(1000,player.getMora());assertEquals(1,level());assertEquals(0,avatar.saves);
        assertEquals(Retcode.RET_FAIL_VALUE,responses().getFirst().getRetcode());
    }
    static final class TestAvatar extends Avatar{
        int saves;
        TestAvatar(){setAvatarData(JsonUtils.decode("{id:998984,avatarPromoteId:998987}",AvatarData.class));}
        @Override public void save(){saves++;}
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
