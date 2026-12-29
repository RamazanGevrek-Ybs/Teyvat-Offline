package emu.grasscutter.game.entity.gadget;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.data.excels.scene.SceneData;
import emu.grasscutter.game.entity.*;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.GadgetInteractReqOuterClass.GadgetInteractReq;
import emu.grasscutter.net.proto.SceneGadgetInfoOuterClass.SceneGadgetInfo;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import java.util.*;

/** Real server gather point construction, protocol and interaction; synthetic metadata only. */
@ExtendWith(ServerResourceFixture.class)
final class GatherPointMetadataGuardTest {
    static final int POINT=991281, PARENT=991282, CHILD=991283, ITEM=991284;
    static final Gson JSON=new Gson();
    GadgetData priorParent, priorChild;
    GatherData priorGather;
    ItemData priorItem;
    static class P extends Player {
        int credits, grants; boolean accept=true;
        final Inventory bag=new Inventory(this) {
            @Override public synchronized boolean addItem(GameItem item, ActionReason reason) {
                assertEquals(ITEM,item.getItemId());assertEquals(1,item.getCount());assertEquals(ActionReason.Gather,reason);
                if(accept)grants++;
                return accept;
            }
        };
        @Override public Inventory getInventory(){return bag;}
        @Override public void sendPacket(BasePacket p){}
        @Override public void onGadgetInteracted(int id){credits++;}
    }
    static class S extends Scene {
        final List<GameEntity> added=new ArrayList<>();
        S(P p){super(new World(p),JSON.fromJson("{id:3,type:'SCENE_WORLD'}",SceneData.class));}
        @Override public synchronized void addEntity(GameEntity e){added.add(e);}
    }
    P p; S s;
    @BeforeEach void setup(){
        var server=TestPlayers.server();p=new P();p.setUid(991285);p.setSession(new emu.grasscutter.server.game.GameSession(server));s=new S(p);
        priorParent=GameData.getGadgetDataMap().put(PARENT,JSON.fromJson("{id:"+PARENT+",type:'GatherPoint'}", GadgetData.class));
        priorChild=GameData.getGadgetDataMap().put(CHILD,JSON.fromJson("{id:"+CHILD+",type:'GatherObject'}", GadgetData.class));
        priorGather=GameData.getGatherDataMap().put(POINT,JSON.fromJson("{pointType:"+POINT+",gadgetId:"+CHILD+",itemId:"+ITEM+"}", GatherData.class));
        priorItem=GameData.getItemDataMap().put(ITEM,JSON.fromJson("{id:"+ITEM+",itemType:'ITEM_MATERIAL',stackLimit:999}", ItemData.class));
    }
    @AfterEach void restore(){
        restore(GameData.getGadgetDataMap(),PARENT,priorParent);restore(GameData.getGadgetDataMap(),CHILD,priorChild);
        restore(GameData.getGatherDataMap(),POINT,priorGather);restore(GameData.getItemDataMap(),ITEM,priorItem);
    }
    static <T> void restore(Map<Integer,T> map,int key,T old){if(old==null)map.remove(key);else map.put(key,old);}
    EntityGadget point(){
        var g=new EntityGadget(s,PARENT,new Position(1,2,3));
        g.setConfigId(101);g.setGroupId(102);g.setPointType(POINT);
        g.buildContent();return g;
    }
    static SceneGadgetInfo protocol(EntityGadget g){
        var b=SceneGadgetInfo.newBuilder();g.getContent().onBuildProto(b);return b.build();
    }
    void assertUnavailable(){
        var g=assertDoesNotThrow(this::point);assertTrue(g.getChildren().isEmpty());
        assertTrue(s.added.isEmpty());assertFalse(g.isInteractEnabled());
        assertFalse(protocol(g).hasGatherGadget());
        assertFalse(g.getContent().onInteract(p,GadgetInteractReq.getDefaultInstance()));
        assertEquals(0,p.grants);assertEquals(0,p.credits);
    }
    @Test void absentExactGatherRowDoesNotAbortGroup(){GameData.getGatherDataMap().remove(POINT);assertUnavailable();}
    @Test void absentChildGadgetMetadataDoesNotAdvertisePhantomLoot(){GameData.getGadgetDataMap().remove(CHILD);assertUnavailable();}
    @Test void absentItemMetadataDoesNotSpawnUnpayableChild(){GameData.getItemDataMap().remove(ITEM);assertUnavailable();}
    @Test void rowWithZeroItemDoesNotSpawnUnpayableChild(){
        GameData.getGatherDataMap().put(POINT,JSON.fromJson("{pointType:"+POINT+",gadgetId:"+CHILD+",itemId:0}",GatherData.class));
        assertUnavailable();
    }
    @Test void validMetadataCreatesChildAndGrantsExactlyOnceAfterAdmission(){
        var g=point();assertEquals(1,g.getChildren().size());assertEquals(1,s.added.size());assertSame(s.added.get(0),g.getChildren().get(0));
        var child=(EntityGadget)s.added.get(0);assertEquals(101,child.getConfigId());assertEquals(102,child.getGroupId());
        assertTrue(protocol(g).hasGatherGadget());assertEquals(ITEM,protocol(g).getGatherGadget().getItemId());
        p.accept=false;assertFalse(g.getContent().onInteract(p,GadgetInteractReq.getDefaultInstance()));assertEquals(0,p.credits);
        p.accept=true;assertTrue(g.getContent().onInteract(p,GadgetInteractReq.getDefaultInstance()));
        assertFalse(g.getContent().onInteract(p,GadgetInteractReq.getDefaultInstance()));assertEquals(1,p.grants);assertEquals(1,p.credits);
    }
    @Test void forbiddenGuestDoesNotGrantOrCredit(){
        GameData.getGatherDataMap().put(POINT,JSON.fromJson("{pointType:"+POINT+",gadgetId:"+CHILD+",itemId:"+ITEM+",isForbidGuest:true}",GatherData.class));
        var g=point();var guest=new P();guest.setUid(991286);
        assertFalse(g.getContent().onInteract(guest,GadgetInteractReq.getDefaultInstance()));
        assertEquals(0,guest.grants);assertEquals(0,guest.credits);
        assertTrue(g.getContent().onInteract(p,GadgetInteractReq.getDefaultInstance()));
        assertEquals(1,p.grants);assertEquals(1,p.credits);
    }
    @Test void itemRemovedAfterSpawnIsNotAdvertised(){
        var g=point();GameData.getItemDataMap().remove(ITEM);
        assertFalse(protocol(g).hasGatherGadget());
    }
    @Test void itemRemovedAfterSpawnIsRejectedWithoutCredit(){
        var g=point();GameData.getItemDataMap().remove(ITEM);
        assertFalse(assertDoesNotThrow(()->g.getContent().onInteract(p,GadgetInteractReq.getDefaultInstance())));
        assertEquals(0,p.grants);assertEquals(0,p.credits);
    }
}
