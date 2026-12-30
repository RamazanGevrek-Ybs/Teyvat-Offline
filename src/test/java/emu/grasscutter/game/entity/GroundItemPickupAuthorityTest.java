package emu.grasscutter.game.entity;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.*;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.GadgetInteractReqOuterClass.GadgetInteractReq;
import emu.grasscutter.utils.JsonUtils;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerResourceFixture.class)
class GroundItemPickupAuthorityTest {
    static final int ITEM=991412;
    static final GadgetInteractReq REQUEST=GadgetInteractReq.getDefaultInstance();
    static final class Fixture extends Player {
        final AtomicInteger attempts=new AtomicInteger();
        final AtomicInteger questCredit=new AtomicInteger();
        volatile boolean allow=true, throwAfter, throwQuest;
        CountDownLatch entered,release;
        final Inventory bag=new Inventory(this){
            @Override public boolean addItem(GameItem item,ActionReason reason){
                int n=attempts.incrementAndGet();
                if(n==1 && entered!=null){
                    entered.countDown();
                    try{if(!release.await(5,TimeUnit.SECONDS))throw new IllegalStateException("fixture timed out");}
                    catch(InterruptedException e){Thread.currentThread().interrupt();throw new AssertionError(e);}
                }
                if(!allow)return false;
                boolean accepted=super.addItem(item,reason);
                if(accepted && throwAfter)throw new IllegalStateException("synthetic ambiguous add");
                return accepted;
            }
        };
        Fixture(int uid){setUid(uid);}
        @Override public Inventory getInventory(){return bag;}
        @Override public void save(){}
        @Override public void sendPacket(BasePacket packet){}
        @Override public void onGadgetInteracted(int id){
            if(throwQuest)throw new IllegalStateException("synthetic optional quest fault");
            questCredit.incrementAndGet();
        }
        int stock(){var i=bag.getFirstItem(ITEM);return i==null?0:i.getCount();}
    }
    static final class DropFixture implements AutoCloseable {
        final Fixture player=new Fixture(991410);
        final TestWorld.TestScene scene;
        final EntityItem item;
        final ItemData previous;
        DropFixture(boolean shared){
            var metadata=JsonUtils.decode("{\"id\":"+ITEM+",\"itemType\":\"ITEM_MATERIAL\",\"materialType\":\"MATERIAL_NONE\",\"stackLimit\":99}",ItemData.class);
            metadata.onLoad();
            previous=GameData.getItemDataMap().put(ITEM,metadata);
            boolean script=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
            Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
            try{
                var world=TestWorld.create(player);
                scene=new TestWorld.TestScene(world,3,SceneType.SCENE_WORLD);
                player.setScene(scene);
                item=new EntityItem(scene,player,metadata,new Position(),1,shared);
                scene.getEntities().put(item.getId(),item);
            }finally{Grasscutter.getConfig().server.game.enableScriptInBigWorld=script;}
        }
        void pick(){item.onInteract(player,REQUEST);}
        @Override public void close(){
            if(previous==null)GameData.getItemDataMap().remove(ITEM);
            else GameData.getItemDataMap().put(ITEM,previous);
        }
    }
    @Test void staleObjectCannotPayAfterSuccessfulPickup(){
        try(var f=new DropFixture(true)){
            f.pick();assertEquals(1,f.player.stock());assertNull(f.scene.getEntities().get(f.item.getId()));
            f.pick();assertEquals(1,f.player.stock());assertEquals(1,f.player.attempts.get());
            assertEquals(1,f.player.questCredit.get());
        }
    }
    @Test void entityRemovedBeforePickupIsNotAuthority(){
        try(var f=new DropFixture(true)){
            f.scene.getEntities().remove(f.item.getId());
            f.pick();assertEquals(0,f.player.stock());assertEquals(0,f.player.attempts.get());
        }
    }
    @Test void explicitRefusalRetainsDropAndAllowsLegitimateRetry(){
        try(var f=new DropFixture(true)){
            f.player.allow=false;f.pick();assertSame(f.item,f.scene.getEntities().get(f.item.getId()));
            assertEquals(0,f.player.stock());assertEquals(0,f.player.questCredit.get());
            f.player.allow=true;f.pick();assertEquals(1,f.player.stock());assertNull(f.scene.getEntities().get(f.item.getId()));
            assertEquals(2,f.player.attempts.get());assertEquals(1,f.player.questCredit.get());
        }
    }
    @Test void concurrentRequestsHaveOneWinner()throws Exception{
        try(var f=new DropFixture(true);var executor=Executors.newFixedThreadPool(2)){
            f.player.entered=new CountDownLatch(1);f.player.release=new CountDownLatch(1);
            var first=executor.submit(f::pick);
            try{
                assertTrue(f.player.entered.await(5,TimeUnit.SECONDS));
                var second=executor.submit(f::pick);
                second.get(5,TimeUnit.SECONDS);
            }finally{f.player.release.countDown();}
            first.get(5,TimeUnit.SECONDS);
            assertEquals(1,f.player.stock());assertEquals(1,f.player.attempts.get());
        }
    }
    @Test void optionalQuestFaultAfterCreditDoesNotKeepPayableDrop(){
        try(var f=new DropFixture(true)){
            f.player.throwQuest=true;
            assertDoesNotThrow(f::pick);
            assertEquals(1,f.player.stock());
            f.player.throwQuest=false;f.pick();
            assertEquals(1,f.player.stock());assertNull(f.scene.getEntities().get(f.item.getId()));
        }
    }
    @Test void ambiguousPostMutationFailureQuarantinesRetry(){
        try(var f=new DropFixture(true)){
            f.player.throwAfter=true;
            assertDoesNotThrow(f::pick);assertEquals(1,f.player.stock());
            f.player.throwAfter=false;f.pick();
            assertEquals(1,f.player.stock());assertEquals(1,f.player.attempts.get());
        }
    }
    @Test void privateDropStillRejectsOtherPlayersAndAllowsOwner(){
        try(var f=new DropFixture(false)){
            var stranger=new Fixture(991411);f.item.onInteract(stranger,REQUEST);
            assertEquals(0,stranger.attempts.get());assertEquals(0,stranger.stock());
            f.pick();assertEquals(1,f.player.stock());assertNull(f.scene.getEntities().get(f.item.getId()));
        }
    }
}
