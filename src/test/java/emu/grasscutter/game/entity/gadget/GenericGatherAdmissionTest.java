package emu.grasscutter.game.entity.gadget;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.game.entity.*;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.GadgetInteractReqOuterClass.GadgetInteractReq;
import emu.grasscutter.net.proto.GadgetInteractRspOuterClass.GadgetInteractRsp;
import emu.grasscutter.scripts.SceneScriptManager;
import emu.grasscutter.scripts.constants.EventType;
import emu.grasscutter.scripts.data.ScriptArgs;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual generic GadgetObject through actual EntityGadget.onInteract. Synthetic metadata only;
 * inventory result, Lua dispatch, network broadcast and removal boundaries recorded. */
@ExtendWith(ServerResourceFixture.class)
final class GenericGatherAdmissionTest {
    static final int GADGET=991931,POINT=991932,ITEM=991933,GROUP=991934,CONFIG=991935;
    static final Gson JSON=new Gson();
    GadgetData oldGadget;GatherData oldGather;ItemData oldItem;boolean oldScripts;
    P p;S s;
    static class P extends Player {
        int grants;boolean accept=true;List<Integer> credits=new ArrayList<>();List<BasePacket> sent=new ArrayList<>();
        final Inventory bag=new Inventory(this) {
            @Override public boolean addItem(GameItem i,ActionReason r){
                assertEquals(ITEM,i.getItemId());assertEquals(1,i.getCount());assertEquals(ActionReason.Gather,r);
                if(accept)grants++;return accept;
            }
        };
        @Override public Inventory getInventory(){return bag;}
        @Override public void sendPacket(BasePacket packet){sent.add(packet);}
        @Override public void onGadgetInteracted(int id){credits.add(id);}
    }
    static class S extends Scene {
        final List<ScriptArgs> events=new ArrayList<>();
        final List<BasePacket> packets=new ArrayList<>();
        int kills;
        final SceneScriptManager capture;
        S(Player p){
            super(TestWorld.create(p),TestWorld.sceneData(3,SceneType.SCENE_WORLD));
            capture=new SceneScriptManager(this){
                @Override public Future<?> callEvent(ScriptArgs args){events.add(args);return CompletableFuture.completedFuture(null);}
            };
        }
        @Override public SceneScriptManager getScriptManager(){return capture;}
        @Override public void broadcastPacket(BasePacket packet){packets.add(packet);}
        @Override public void killEntity(GameEntity target,int attackerId){kills++;}
    }
    @BeforeEach void setup(){
        oldScripts=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        p=new P();p.setUid(991936);s=new S(p);p.setScene(s);
        oldGadget=GameData.getGadgetDataMap().put(GADGET,JSON.fromJson("{id:"+GADGET+",type:'Gadget',jsonName:'FixtureGenericGather'}",GadgetData.class));
        oldGather=GameData.getGatherDataMap().put(POINT,JSON.fromJson("{pointType:"+POINT+",gadgetId:"+GADGET+",itemId:"+ITEM+"}",GatherData.class));
        oldItem=GameData.getItemDataMap().put(ITEM,JSON.fromJson("{id:"+ITEM+",itemType:'ITEM_MATERIAL',stackLimit:999}",ItemData.class));
    }
    @AfterEach void restore(){
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScripts;
        restore(GameData.getGadgetDataMap(),GADGET,oldGadget);restore(GameData.getGatherDataMap(),POINT,oldGather);
        restore(GameData.getItemDataMap(),ITEM,oldItem);
    }
    static <T>void restore(Map<Integer,T> map,int key,T old){if(old==null)map.remove(key);else map.put(key,old);}
    EntityGadget gadget(){
        var g=new EntityGadget(s,GADGET,new Position(1,2,3));g.setPointType(POINT);g.setGroupId(GROUP);g.setConfigId(CONFIG);
        g.buildContent();assertInstanceOf(GadgetObject.class,g.getContent());return g;
    }
    void interact(EntityGadget g){g.onInteract(p,GadgetInteractReq.getDefaultInstance());}
    void zero(){assertEquals(0,p.grants);assertTrue(p.credits.isEmpty());assertTrue(s.events.isEmpty());assertTrue(s.packets.isEmpty());assertEquals(0,s.kills);}
    void one()throws Exception{
        assertEquals(1,p.grants);assertEquals(List.of(GADGET),p.credits);assertEquals(1,s.events.size());
        var e=s.events.get(0);assertEquals(EventType.EVENT_GATHER,e.type);assertEquals(GROUP,e.group_id);assertEquals(CONFIG,e.param1);
        assertEquals(1,s.packets.size());var rsp=GadgetInteractRsp.parseFrom(s.packets.get(0).getData());
        assertEquals(0,rsp.getRetcode());assertEquals(GADGET,rsp.getGadgetId());assertEquals(1,s.kills);
    }
    @Test void rejectedAddLeavesGatherObjectAndQuestAvailable()throws Exception{
        var g=gadget();p.accept=false;interact(g);zero();assertEquals(1,p.sent.size());
        assertNotEquals(0,GadgetInteractRsp.parseFrom(p.sent.get(0).getData()).getRetcode());
        p.accept=true;interact(g);one();
    }
    @Test void repeatedStaleInteractionCannotPayOrEmitTwice()throws Exception{
        var g=gadget();interact(g);one();
        // Instrumented kill boundary keeps reference so a late retry can exercise the same content.
        interact(g);one();
    }
    @Test void positiveMappedItemMissingDoesNotCreditOrDelete()throws Exception{
        var g=gadget();GameData.getItemDataMap().remove(ITEM);interact(g);zero();assertEquals(1,p.sent.size());
    }
    @Test void incompleteItemTypeDoesNotThrowOrCredit()throws Exception{
        GameData.getItemDataMap().put(ITEM,JSON.fromJson("{id:"+ITEM+"}",ItemData.class));
        var g=gadget();assertDoesNotThrow(()->interact(g));zero();
    }
    @Test void ordinaryAcceptedInteractionStillPaysAndEmitsOneNativeEvent()throws Exception{
        var g=gadget();interact(g);one();
    }
    @Test void noGatherRowKeepsLegacyGenericMechanismCreditAndNoDeletion(){
        GameData.getGatherDataMap().remove(POINT);var g=gadget();interact(g);
        assertEquals(0,p.grants);assertEquals(List.of(GADGET),p.credits);
        assertTrue(s.events.isEmpty());assertTrue(s.packets.isEmpty());assertEquals(0,s.kills);
    }
}
