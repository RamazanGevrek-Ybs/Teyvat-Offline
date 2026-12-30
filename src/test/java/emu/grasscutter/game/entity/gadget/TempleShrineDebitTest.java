package emu.grasscutter.game.entity.gadget;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.GadgetData;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.inventory.Inventory;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.GadgetInteractReqOuterClass.GadgetInteractReq;
import emu.grasscutter.scripts.SceneScriptManager;
import emu.grasscutter.scripts.constants.EventType;
import emu.grasscutter.scripts.constants.ScriptGadgetState;
import emu.grasscutter.scripts.data.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual generic gadget wrapper, TempleShrineHelper, and actual updateState; synthetic sibling
 * chest tag using the existing source-verified Mondstadt key mapping. Lua dispatch recorded. */
@ExtendWith(ServerResourceFixture.class)
final class TempleShrineDebitTest {
    static final int GADGET=992501,GROUP=992502,CONFIG=992503,KEY=107006;
    static final Gson JSON=new Gson();
    GadgetData oldGadget; boolean oldScripts;
    P host,guest;S scene;EntityGadget gate;
    static class P extends Player {
        int held=2,debits,calls;boolean admit=true;List<Integer> credits=new ArrayList<>();
        final Inventory bag=new Inventory(this){
            @Override public int getItemCountById(int id){assertEquals(KEY,id);return held;}
            @Override public synchronized boolean removeItemById(int id,int count){
                assertEquals(KEY,id);assertEquals(1,count);calls++;
                if(!admit||held<count)return false;
                held-=count;debits++;return true;
            }
        };
        @Override public Inventory getInventory(){return bag;}
        @Override public void onGadgetInteracted(int id){credits.add(id);}
        @Override public void sendPacket(BasePacket p){}
    }
    static class S extends Scene {
        final SceneGroup group=SceneGroup.of(GROUP);
        final SceneGadget chest=new SceneGadget();
        final SceneScriptManager capture;
        final List<ScriptArgs> events=new ArrayList<>();
        final List<BasePacket> packets=new ArrayList<>();
        int kills;
        S(P p){
            super(TestWorld.create(p),TestWorld.sceneData(3,SceneType.SCENE_WORLD));
            chest.drop_tag="灵龛蒙德";group.gadgets=new HashMap<>(Map.of(1,chest));
            capture=new SceneScriptManager(this){
                @Override public SceneGroup getGroupById(int groupId){return groupId==GROUP?group:null;}
                @Override public Future<?> callEvent(ScriptArgs args){events.add(args);return CompletableFuture.completedFuture(null);}
            };
        }
        @Override public SceneScriptManager getScriptManager(){return capture;}
        @Override public void broadcastPacket(BasePacket packet){packets.add(packet);}
        @Override public void killEntity(emu.grasscutter.game.entity.GameEntity target,int attackerId){kills++;}
    }
    @BeforeEach void setup(){
        oldScripts=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        host=new P();host.setUid(992511);guest=new P();guest.setUid(992512);scene=new S(host);host.setScene(scene);guest.setScene(scene);
        oldGadget=GameData.getGadgetDataMap().put(GADGET,JSON.fromJson("{id:"+GADGET+",type:'Gadget',jsonName:'SceneObj_Gear_Gate_Temple01'}",GadgetData.class));
        gate=new EntityGadget(scene,GADGET,new Position(1,2,3));gate.setGroupId(GROUP);gate.setConfigId(CONFIG);
        gate.buildContent();assertInstanceOf(GadgetObject.class,gate.getContent());assertTrue(TempleShrineHelper.isTempleGate(gate));
    }
    @AfterEach void restore(){
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScripts;
        if(oldGadget==null)GameData.getGadgetDataMap().remove(GADGET);else GameData.getGadgetDataMap().put(GADGET,oldGadget);
    }
    void interact(P p){gate.onInteract(p,GadgetInteractReq.getDefaultInstance());}
    void opened(P p){
        assertEquals(1,p.debits);assertEquals(List.of(GADGET),p.credits);assertEquals(ScriptGadgetState.GearStart,gate.getState());
        assertEquals(1,scene.events.size());var e=scene.events.getFirst();
        assertEquals(EventType.EVENT_GADGET_STATE_CHANGE,e.type);assertEquals(GROUP,e.group_id);
        assertEquals(ScriptGadgetState.GearStart,e.param1);assertEquals(CONFIG,e.param2);assertEquals(ScriptGadgetState.Default,e.param3);
        assertEquals(Integer.toString(CONFIG),e.source);
        assertEquals(1,scene.packets.stream().filter(a->a.getOpcode()==PacketOpcodes.GadgetStateNotify).count());assertEquals(0,scene.kills);
    }
    void untouched(P p){assertEquals(0,p.debits);assertTrue(p.credits.isEmpty());assertEquals(ScriptGadgetState.Default,gate.getState());
        assertTrue(scene.events.isEmpty());assertTrue(scene.packets.isEmpty());assertEquals(0,scene.kills);}
    @Test void oneAcceptedKeyOpensThroughActualNativeStateEvent(){interact(host);opened(host);assertEquals(1,host.held);}
    @Test void secondInteractionBeforeLuaRemovesGateDoesNotDebitOrCreditAgain(){
        interact(host);interact(host);opened(host);assertEquals(1,host.held);
    }
    @Test void alreadyOpenGateDoesNotDebitAnotherPlayersKey(){
        interact(host);interact(guest);opened(host);assertEquals(2,guest.held);assertEquals(0,guest.debits);assertTrue(guest.credits.isEmpty());
    }
    @Test void noKeyDoesNotEmitQuestCreditOrStateTransition(){
        host.held=0;interact(host);untouched(host);assertEquals(0,host.calls);
    }
    @Test void refusedDebitDoesNotEmitQuestCreditAndRetryCanOpen(){
        host.admit=false;interact(host);untouched(host);assertEquals(2,host.held);
        host.admit=true;interact(host);opened(host);assertEquals(1,host.held);
    }
    @Test void preopenedGateDoesNotDebitAgainWithoutExistingTransition(){
        gate.setState(ScriptGadgetState.GearStart);interact(host);
        assertEquals(2,host.held);assertEquals(0,host.debits);assertTrue(host.credits.isEmpty());assertTrue(scene.events.isEmpty());assertTrue(scene.packets.isEmpty());
    }
    @Test void unrecognizedTagRetainsExistingLegacyGenericFallback(){
        scene.chest.drop_tag="unknown";interact(host);
        assertEquals(2,host.held);assertEquals(0,host.calls);assertEquals(List.of(GADGET),host.credits);
        assertEquals(ScriptGadgetState.Default,gate.getState());assertTrue(scene.events.isEmpty());assertEquals(0,scene.kills);
    }
}
