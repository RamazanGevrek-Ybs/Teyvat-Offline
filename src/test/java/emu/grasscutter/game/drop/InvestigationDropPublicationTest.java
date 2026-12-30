package emu.grasscutter.game.drop;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.data.excels.monster.MonsterData;
import emu.grasscutter.game.entity.*;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.*;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import java.lang.reflect.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real InvestigationMonsterDropHelper and Scene.prepareItemEntities; synthetic deterministic
 * rates and injected preparation/publication failure, recording inventory and packet boundary. */
@ExtendWith(ServerResourceFixture.class)
final class InvestigationDropPublicationTest {
    static final int MONSTER=992021,A=992022,B=992023,MORA=202;
    static final Gson JSON=new Gson();
    ItemData oldMora,oldA,oldB;Field rates;Object oldRates;boolean oldScripts;
    P p;S s;EntityMonster monster;
    static class P extends Player {
        int fallbackCalls;List<GameItem> received=new ArrayList<>();boolean accept=true;
        final Inventory bag=new Inventory(this){
            @Override public InventoryAddResult addItems(Collection<GameItem> items,ActionReason reason){
                assertEquals(ActionReason.MonsterDie,reason);fallbackCalls++;
                if(!accept)return InventoryAddResult.rejected(items,InventoryAddResult.Status.CAPACITY_FULL);
                received.addAll(items);
                return new InventoryAddResult(items.stream().map(i->new InventoryAddResult.Entry(i.getItemId(),i.getCount(),i.getCount(),InventoryAddResult.Status.ADDED)).toList());
            }
        };
        @Override public Inventory getInventory(){return bag;}
    }
    static class S extends Scene {
        int prepFailureItem,publishCalls;boolean failAfterOne;
        S(P p){super(TestWorld.create(p),TestWorld.sceneData(3,SceneType.SCENE_WORLD));getPlayers().add(p);}
        @Override public void broadcastPacket(BasePacket packet){}
        @Override public List<EntityItem> prepareItemEntities(int id,int count,GameEntity bornFrom){
            if(id==prepFailureItem)throw new IllegalStateException("synthetic prepare failure");
            return super.prepareItemEntities(id,count,bornFrom);
        }
        @Override public void addEntities(Collection<? extends GameEntity> entities){
            publishCalls++;
            if(failAfterOne){
                // Real scene registration of first pickup, then injected delivery exception.
                super.addEntities(List.of(entities.iterator().next()));
                throw new IllegalStateException("synthetic publication failure after registration");
            }
            super.addEntities(entities);
        }
        Map<Integer,Integer> ground(){
            Map<Integer,Integer> out=new HashMap<>();
            for(var e:getEntities().values())if(e instanceof EntityItem item)out.merge(item.getItemData().getId(),item.getCount(),Integer::sum);
            return out;
        }
    }
    @BeforeEach void setup()throws Exception{
        oldScripts=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        p=new P();p.setUid(992024);s=new S(p);p.setScene(s);
        oldMora=GameData.getItemDataMap().put(MORA,data(MORA,"ITEM_VIRTUAL"));
        oldA=GameData.getItemDataMap().put(A,data(A,"ITEM_MATERIAL"));oldB=GameData.getItemDataMap().put(B,data(B,"ITEM_MATERIAL"));
        rates=InvestigationMonsterDropHelper.class.getDeclaredField("byMonsterId");rates.setAccessible(true);oldRates=rates.get(null);
        Class<?> rate=Class.forName(InvestigationMonsterDropHelper.class.getName()+"$MatRate");
        var ctor=rate.getDeclaredConstructor(int.class,double.class);ctor.setAccessible(true);
        rates.set(null,Map.of(MONSTER,List.of(ctor.newInstance(A,2.0),ctor.newInstance(B,1.0))));
        monster=new EntityMonster(s,JSON.fromJson("{id:"+MONSTER+",type:'MONSTER_ORDINARY'}",MonsterData.class),new Position(1,2,3),new Position(),20);
    }
    @AfterEach void restore()throws Exception{
        if(rates!=null)rates.set(null,oldRates);
        restore(MORA,oldMora);restore(A,oldA);restore(B,oldB);
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScripts;
    }
    static ItemData data(int id,String type){return JSON.fromJson("{id:"+id+",itemType:'"+type+"',materialType:'MATERIAL_NONE',gadgetId:70600001,stackLimit:99999}",ItemData.class);}
    static void restore(int id,ItemData old){if(old==null)GameData.getItemDataMap().remove(id);else GameData.getItemDataMap().put(id,old);}
    @Test void successfulGroundBatchPreservesOriginalRewardQuantities(){
        InvestigationMonsterDropHelper.tryDrop(monster);
        var actual=s.ground();assertEquals(2,actual.get(A));assertEquals(1,actual.get(B));
        assertTrue(actual.get(MORA)>=20&&actual.get(MORA)<=31);
        assertEquals(0,p.fallbackCalls);assertTrue(p.received.isEmpty());
    }
    @Test void latePreparationFailureFallbackRunsBeforeAnyPublication(){
        s.prepFailureItem=B;
        InvestigationMonsterDropHelper.tryDrop(monster);
        assertTrue(s.ground().isEmpty());assertEquals(0,s.publishCalls);
        assertEquals(1,p.fallbackCalls);assertEquals(3,p.received.size());
        assertEquals(2,p.received.get(1).getCount());assertEquals(1,p.received.get(2).getCount());
    }
    @Test void publicationFailureAfterRegistrationNeverReplaysInventoryBatch(){
        s.failAfterOne=true;InvestigationMonsterDropHelper.tryDrop(monster);
        assertEquals(1,s.ground().size());assertTrue(s.ground().containsKey(MORA));
        assertEquals(1,s.publishCalls);assertEquals(0,p.fallbackCalls);assertTrue(p.received.isEmpty());
    }
    @Test void refusedSafeFallbackDoesNotPublishOrRetry(){
        s.prepFailureItem=B;p.accept=false;InvestigationMonsterDropHelper.tryDrop(monster);
        assertTrue(s.ground().isEmpty());assertEquals(0,s.publishCalls);
        assertEquals(1,p.fallbackCalls);assertTrue(p.received.isEmpty());
    }
}
