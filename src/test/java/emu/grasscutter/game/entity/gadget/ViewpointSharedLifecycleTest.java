package emu.grasscutter.game.entity.gadget;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.GadgetData;
import emu.grasscutter.data.excels.codex.CodexViewData;
import emu.grasscutter.game.entity.*;
import emu.grasscutter.game.player.*;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.CodexDataUpdateNotifyOuterClass.CodexDataUpdateNotify;
import emu.grasscutter.net.proto.GadgetInteractReqOuterClass.GadgetInteractReq;
import emu.grasscutter.net.proto.GadgetInteractRspOuterClass.GadgetInteractRsp;
import java.lang.reflect.Field;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real viewpoint content and PlayerCodex through EntityGadget.onInteract. Synthetic row,
 * recording packet/save/removal boundary, no real client or Mongo. */
@ExtendWith(ServerResourceFixture.class)
final class ViewpointSharedLifecycleTest {
    static final int GADGET=992401,VIEW=992402,GROUP=992403,CONFIG=992404;
    static final Gson JSON=new Gson();
    P host,guest; S scene;
    GadgetData oldGadget;CodexViewData oldView,oldByGadget;Field byGadget;
    boolean oldScripts;
    static class P extends Player {
        int saves;List<Integer> credits=new ArrayList<>();List<BasePacket> sent=new ArrayList<>();
        @Override public void save(){saves++;}
        @Override public void sendPacket(BasePacket p){sent.add(p);}
        @Override public void onGadgetInteracted(int id){credits.add(id);}
    }
    static class S extends Scene {
        int kills;
        S(P p){super(TestWorld.create(p),TestWorld.sceneData(3,SceneType.SCENE_WORLD));getPlayers().add(p);}
        @Override public void broadcastPacket(BasePacket p){}
        @Override public void killEntity(GameEntity target,int killerId){kills++;getEntities().remove(target.getId());}
    }
    @SuppressWarnings("unchecked")
    Map<Long,CodexViewData> index()throws Exception{return (Map<Long,CodexViewData>)byGadget.get(null);}
    long key(){return ((long)GROUP<<32)|(CONFIG&0xffffffffL);}
    @BeforeEach void setup()throws Exception {
        oldScripts=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        host=new P();host.setUid(992411);guest=new P();guest.setUid(992412);
        scene=new S(host);host.setScene(scene);guest.setScene(scene);
        oldGadget=GameData.getGadgetDataMap().put(GADGET,JSON.fromJson("{id:"+GADGET+",type:'ViewPoint',jsonName:'FixtureView'}",GadgetData.class));
        byGadget=CodexViewData.class.getDeclaredField("BY_GADGET");byGadget.setAccessible(true);oldByGadget=index().get(key());
        oldView=GameData.getCodexViewDataMap().get(VIEW);
        JSON.fromJson("{id:"+VIEW+",sceneId:3,groupId:"+GROUP+",configId:"+CONFIG+",gadgetId:"+GADGET+"}",CodexViewData.class).onLoad();
    }
    @AfterEach void cleanup()throws Exception{
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScripts;
        if(oldGadget==null)GameData.getGadgetDataMap().remove(GADGET);else GameData.getGadgetDataMap().put(GADGET,oldGadget);
        if(oldView==null)GameData.getCodexViewDataMap().remove(VIEW);else GameData.getCodexViewDataMap().put(VIEW,oldView);
        if(byGadget!=null){if(oldByGadget==null)index().remove(key());else index().put(key(),oldByGadget);}
    }
    EntityGadget gadget(){
        var g=new EntityGadget(scene,GADGET,new Position(1,2,3));g.setGroupId(GROUP);g.setConfigId(CONFIG);g.buildContent();
        assertInstanceOf(GadgetViewPoint.class,g.getContent());scene.getEntities().put(g.getId(),g);return g;
    }
    void interact(P p,EntityGadget g){g.onInteract(p,GadgetInteractReq.getDefaultInstance());}
    long updates(P p){return p.sent.stream().filter(a->a.getOpcode()==PacketOpcodes.CodexDataUpdateNotify).count();}
    void one(P p)throws Exception{
        assertEquals(Set.of(VIEW),p.getCodex().getUnlockedView());assertEquals(1,p.saves);assertEquals(List.of(GADGET),p.credits);assertEquals(1,updates(p));
        var packet=p.sent.stream().filter(a->a.getOpcode()==PacketOpcodes.CodexDataUpdateNotify).findFirst().orElseThrow();
        var n=CodexDataUpdateNotify.parseFrom(packet.getData());assertEquals(7,n.getTypeValue());assertEquals(VIEW,n.getId());
    }
    @Test void sharedViewpointSurvivesFirstViewerAndRetiresAfterLastViewer()throws Exception{
        scene.getPlayers().add(guest);var g=gadget();interact(host,g);one(host);
        assertEquals(0,scene.kills);assertSame(g,scene.getEntities().get(g.getId()));assertTrue(guest.getCodex().getUnlockedView().isEmpty());
        interact(guest,g);one(guest);assertEquals(1,scene.kills);assertFalse(scene.getEntities().containsKey(g.getId()));
        assertTrue(GadgetViewPoint.seenByAll(scene.getPlayers(),GROUP,CONFIG));
    }
    @Test void repeatedViewerDoesNotCreditAgainWhileOtherViewerStillNeedsIt()throws Exception{
        scene.getPlayers().add(guest);var g=gadget();interact(host,g);interact(host,g);one(host);
        assertEquals(0,scene.kills);assertSame(g,scene.getEntities().get(g.getId()));
        assertFalse(GadgetViewPoint.seenByAll(scene.getPlayers(),GROUP,CONFIG));
    }
    @Test void soloViewpointRetainsOneTimeUnlockAndRetirement()throws Exception{
        var g=gadget();interact(host,g);one(host);assertEquals(1,scene.kills);
        assertTrue(GadgetViewPoint.seenByAll(scene.getPlayers(),GROUP,CONFIG));
    }
    @Test void staleRetiredRequestCannotRecreditOrKillTwice()throws Exception{
        var g=gadget();interact(host,g);interact(host,g);one(host);assertEquals(1,scene.kills);
    }
    @Test void missingViewRowDoesNotEmitSuccessQuestCreditOrRetire()throws Exception{
        index().remove(key());var g=gadget();interact(host,g);
        assertTrue(host.getCodex().getUnlockedView().isEmpty());assertEquals(0,host.saves);assertTrue(host.credits.isEmpty());
        assertEquals(0,updates(host));assertEquals(0,scene.kills);assertEquals(1,host.sent.size());
        assertNotEquals(0,GadgetInteractRsp.parseFrom(host.sent.getFirst().getData()).getRetcode());
    }
    @Test void alreadySeenOtherViewerDoesNotBlockLastNewViewer()throws Exception{
        scene.getPlayers().add(guest);guest.getCodex().getUnlockedView().add(VIEW);var g=gadget();interact(host,g);
        one(host);assertEquals(0,guest.saves);assertEquals(1,scene.kills);
    }
}
