package emu.grasscutter.game.entity.gadget;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import com.mongodb.client.*;
import com.mongodb.MongoClientSettings;
import org.bson.conversions.Bson;
import dev.morphia.Datastore;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.data.excels.scene.SceneData;
import emu.grasscutter.database.DatabaseManager;
import emu.grasscutter.game.entity.*;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.GadgetInteractReqOuterClass.GadgetInteractReq;
import org.bson.Document;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import java.lang.reflect.*;
import java.util.*;

/** Actual parent pickup and actual OpenWorldSpawnHelper.persistGather. Mongo is a recording proxy.
 * Uses the public source fixture OculusIndexTest's scene/group/config/point/item identity,
 * other metadata (including child gadget id and refresh id) is synthetic. */
@ExtendWith(ServerResourceFixture.class)
final class GatherPointPersistenceTest {
    static final int POINT=4001001,PARENT=70500000,CHILD=991403,ITEM=107001,OWNER=991405;
    static final int GROUP=133001801,CFG=1826;
    static final Gson JSON=new Gson();
    GadgetData oldParent,oldChild; GatherData oldGather; ItemData oldItem;
    Field dbField,cacheField; Object oldDb;
    List<Document> writes=new ArrayList<>();
    List<Object> filters=new ArrayList<>();
    static class P extends Player {
        int credits,grants; boolean accept=true;
        final Inventory bag=new Inventory(this) {
            @Override public synchronized boolean addItem(GameItem item,ActionReason reason){
                assertEquals(ITEM,item.getItemId());assertEquals(ActionReason.Gather,reason);
                if(accept)grants++;
                return accept;
            }
        };
        @Override public Inventory getInventory(){return bag;}
        @Override public void sendPacket(BasePacket p){}
        @Override public void onGadgetInteracted(int id){credits++;}
    }
    static class S extends Scene {
        S(P p,int sceneId){super(new World(p),JSON.fromJson("{id:"+sceneId+",type:'SCENE_WORLD'}",SceneData.class));}
        @Override public synchronized void addEntity(GameEntity e){}
    }
    P p;
    @SuppressWarnings("unchecked")
    private Map<String,?> localCache() throws Exception {
        return (Map<String,?>)cacheField.get(null);
    }
    @BeforeEach void setup()throws Exception {
        dbField=DatabaseManager.class.getDeclaredField("gameDatastore");dbField.setAccessible(true);
        oldDb=dbField.get(null);assertNull(oldDb,"Never run against a live datastore");
        cacheField=OpenWorldSpawnHelper.class.getDeclaredField("LOCAL_COOLDOWN");cacheField.setAccessible(true);
        var server=TestPlayers.server();p=new P();p.setUid(OWNER);
        p.setSession(new emu.grasscutter.server.game.GameSession(server));
        oldParent=GameData.getGadgetDataMap().put(PARENT,JSON.fromJson("{id:"+PARENT+",type:'GatherPoint'}",GadgetData.class));
        oldChild=GameData.getGadgetDataMap().put(CHILD,JSON.fromJson("{id:"+CHILD+",type:'GatherObject'}",GadgetData.class));
        oldGather=GameData.getGatherDataMap().put(POINT,JSON.fromJson("{pointType:"+POINT+",gadgetId:"+CHILD+",itemId:"+ITEM+",refreshId:999921}",GatherData.class));
        oldItem=GameData.getItemDataMap().put(ITEM,JSON.fromJson("{id:"+ITEM+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_ELEM_CRYSTAL',stackLimit:999}",ItemData.class));
        MongoCollection<?> collection=(MongoCollection<?>)Proxy.newProxyInstance(MongoCollection.class.getClassLoader(),new Class<?>[]{MongoCollection.class},(proxy,m,args)->{
            if(m.getName().equals("replaceOne")){
                filters.add(args[0]);writes.add(new Document((Document)args[1]));return null;
            }
            if(m.getName().equals("find") && args!=null && args.length>0 && args[0] instanceof Bson filter){
                var query=filter.toBsonDocument(Document.class,MongoClientSettings.getDefaultCodecRegistry());
                var rows=writes.stream().filter(row -> {
                    var and=query.getArray("$and",new org.bson.BsonArray());
                    return and.size()==4 && and.stream().allMatch(term -> {
                        var field=term.asDocument().entrySet().iterator().next();
                        return row.get(field.getKey()) instanceof Number n && field.getValue().isNumber()
                                && n.intValue()==field.getValue().asNumber().intValue();
                    });
                }).toList();
                return Proxy.newProxyInstance(FindIterable.class.getClassLoader(),new Class<?>[]{FindIterable.class},(find,fm,fa)->{
                    if(fm.getName().equals("first"))return rows.isEmpty()?null:new Document(rows.get(rows.size()-1));
                    throw new UnsupportedOperationException(fm.getName());
                });
            }
            throw new UnsupportedOperationException(m.getName());
        });
        MongoDatabase database=(MongoDatabase)Proxy.newProxyInstance(MongoDatabase.class.getClassLoader(),new Class<?>[]{MongoDatabase.class},(proxy,m,args)->{
            if(m.getName().equals("getCollection")) {assertEquals("open_world_spawns",args[0]);return collection;}
            throw new UnsupportedOperationException(m.getName());
        });
        Datastore datastore=(Datastore)Proxy.newProxyInstance(Datastore.class.getClassLoader(),new Class<?>[]{Datastore.class},(proxy,m,args)->{
            if(m.getName().equals("getDatabase"))return database;
            throw new UnsupportedOperationException(m.getName());
        });
        dbField.set(null,datastore);
    }
    @AfterEach void cleanup() throws Exception{
        if(dbField!=null)dbField.set(null,oldDb);
        if(cacheField!=null)localCache().keySet().removeIf(key->key.startsWith(OWNER+":"));
        restore(GameData.getGadgetDataMap(),PARENT,oldParent);restore(GameData.getGadgetDataMap(),CHILD,oldChild);
        restore(GameData.getItemDataMap(),ITEM,oldItem);restore(GameData.getGatherDataMap(),POINT,oldGather);
    }
    private static <T>void restore(Map<Integer,T> map,int key,T old){if(old==null)map.remove(key);else map.put(key,old);}
    EntityGadget point(int sceneId){
        var scene=new S(p,sceneId);var g=new EntityGadget(scene,PARENT,new Position(1,2,3));
        g.setGroupId(GROUP);g.setConfigId(CFG);g.setPointType(POINT);g.buildContent();return g;
    }
    boolean collect(EntityGadget g){return g.getContent().onInteract(p,GadgetInteractReq.getDefaultInstance());}
    @Test void directParentPickupPersistsExactOculusWorldIdentity()throws Exception{
        var g=point(3);long before=System.currentTimeMillis()/1000;
        assertTrue(collect(g));assertEquals(1,p.grants);assertEquals(1,p.credits);
        assertEquals(1,writes.size());var row=writes.get(0);
        assertEquals(OWNER,row.getInteger("ownerUid"));assertEquals(3,row.getInteger("sceneId"));
        assertEquals(GROUP,row.getInteger("groupId"));assertEquals(CFG,row.getInteger("configId"));
        assertEquals(PARENT,row.getInteger("gadgetId"));assertEquals(ITEM,row.getInteger("gatherItemId"));
        assertEquals(999921,row.getInteger("refreshId"));assertEquals(0,row.getInteger("monsterId"));
        assertTrue(row.getLong("consumedAt")>=before);assertTrue(OpenWorldSpawnHelper.isPermanentGather(ITEM));
        assertTrue(localCache().containsKey(OWNER+":3:"+GROUP+":"+CFG));
        assertFalse(collect(g));assertEquals(1,writes.size());assertEquals(1,p.credits);
    }
    @Test void persistedOculusBlocksRespawnAfterLocalCacheEvictionEvenWhenAncient()throws Exception{
        var g=point(3);assertTrue(collect(g));assertEquals(1,writes.size());
        // Age the recorded data, then evict cache as a process restart would.
        writes.get(0).put("consumedAt",System.currentTimeMillis()/1000-3600L*240);
        localCache().remove(OWNER+":3:"+GROUP+":"+CFG);
        assertTrue(OpenWorldSpawnHelper.isEntityRespawnBlocked(g.getScene(),GROUP,CFG));
        assertFalse(OpenWorldSpawnHelper.isEntityRespawnBlocked(g.getScene(),GROUP,CFG+1));
    }
    @Test void rejectedInventoryDoesNotPersistAndRetryDoes()throws Exception{
        var g=point(3);p.accept=false;assertFalse(collect(g));
        assertTrue(writes.isEmpty());assertTrue(localCache().isEmpty()||!localCache().containsKey(OWNER+":3:"+GROUP+":"+CFG));assertEquals(0,p.credits);
        p.accept=true;assertTrue(collect(g));assertEquals(1,writes.size());assertEquals(1,p.credits);
    }
    @Test void nonOpenWorldSceneDoesNotCreateWorldCooldown(){
        assertTrue(collect(point(20121)));assertTrue(writes.isEmpty());assertEquals(1,p.credits);assertEquals(1,p.grants);
    }
    @Test void ordinaryRepeatablePlantAlsoUsesItsAuthoredRefresh(){
        GameData.getItemDataMap().put(ITEM,JSON.fromJson("{id:"+ITEM+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:999}",ItemData.class));
        var g=point(3);assertTrue(collect(g));assertEquals(1,writes.size());
        assertEquals(999921,writes.get(0).getInteger("refreshId"));assertFalse(OpenWorldSpawnHelper.isPermanentGather(ITEM));
    }
}
