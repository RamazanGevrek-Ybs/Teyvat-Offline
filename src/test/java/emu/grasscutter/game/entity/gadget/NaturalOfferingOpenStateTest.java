package emu.grasscutter.game.entity.gadget;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.GadgetData;
import emu.grasscutter.utils.JsonUtils;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.PlayerOfferingRspOuterClass.PlayerOfferingRsp;
import emu.grasscutter.net.proto.PlayerOfferingDataNotifyOuterClass.PlayerOfferingDataNotify;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.game.world.Position;
import java.util.ArrayList;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerResourceFixture.class)
class NaturalOfferingOpenStateTest {
    static final int SAKURA=OfferingHelper.OFFERING_ORAIONOKAMI;
    static final int STATE=OfferingHelper.OPEN_STATE_ORAIONOKAMI;
    static final int GADGET=OfferingHelper.GADGET_SACRED_SAKURA;
    static class Fixture extends TestWorld.TestPlayer {
        final ArrayList<BasePacket> packets=new ArrayList<>();
        int forced() {
            return (int) packets.stream().filter(p->p.getOpcode()==PacketOpcodes.OpenStateChangeNotify).count();
        }
        Fixture() {
            super();
            setUid(99039000);
            var session=new GameSession(null) {
                @Override public void send(BasePacket packet) { packets.add(packet); }
            };
            session.setPlayer(this);
            session.setState(GameSession.SessionState.ACTIVE);
        }
        @Override public void sendPacket(BasePacket packet) { packets.add(packet); }
        @Override public void save() {}
        EntityGadget gadget() {
            boolean script=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
            Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
            var previous=GameData.getGadgetDataMap().put(GADGET,
                    JsonUtils.decode("{\"id\":"+GADGET+"}",GadgetData.class));
            try {
                var world=TestWorld.create(this);
                var scene=new TestWorld.TestScene(world,3,SceneType.SCENE_WORLD);
                setScene(scene);
                return new EntityGadget(scene,GADGET,new Position());
            } finally {
                Grasscutter.getConfig().server.game.enableScriptInBigWorld=script;
                if (previous==null) GameData.getGadgetDataMap().remove(GADGET);
                else GameData.getGadgetDataMap().put(GADGET,previous);
            }
        }
        boolean advertised() throws IOException {
            var packet=packets.stream().filter(p->p.getOpcode()==PacketOpcodes.PlayerOfferingDataNotify).reduce((a,b)->b).orElseThrow();
            return PlayerOfferingDataNotify.parseFrom(packet.getData()).getOfferingDataListList()
                    .stream().anyMatch(d->d.getOfferingId()==SAKURA);
        }
        int result() throws IOException {
            var packet=packets.stream().filter(p->p.getOpcode()==PacketOpcodes.PlayerOfferingRsp).reduce((a,b)->b).orElseThrow();
            return PlayerOfferingRsp.parseFrom(packet.getData()).getRetcode();
        }
    }
    @FunctionalInterface interface Checked { void run() throws Exception; }
    static void profile(String alias,Checked operation) throws Exception {
        var d=Grasscutter.getConfig().databaseInfo;
        var oldGame=d.game.collection;
        var oldServer=d.server.collection;
        try { d.game.collection=alias; d.server.collection=alias; operation.run(); }
        finally { d.game.collection=oldGame; d.server.collection=oldServer; }
    }
    @Test void permanentClosedLoginKeepsStateAndDoesNotAdvertise() throws Exception {
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture();
            OfferingHelper.onPlayerLogin(p);
            assertEquals(0,p.forced()); assertEquals(0,p.getProgressManager().getOpenState(STATE));
            assertFalse(p.advertised());
        });
    }
    @Test void naturalQaClosedInteractionRejectsAndDoesNotAdvertise() throws Exception {
        profile("teyvat_qa_natural_offering_fixture",()->{
            var p=new Fixture();
            assertTrue(OfferingHelper.tryInteract(p,p.gadget()));
            assertEquals(0,p.forced()); assertEquals(0,p.getProgressManager().getOpenState(STATE));
            assertEquals(Retcode.RET_OFFERING_NOT_OPEN_VALUE,p.result());
            assertFalse(p.packets.stream().anyMatch(b->b.getOpcode()==PacketOpcodes.GadgetInteractRsp));
            OfferingHelper.syncOfferingNotify(p);
            assertFalse(p.advertised());
        });
    }
    @Test void earnedOpenStateStillAdvertisesAndInteractsNormally() throws Exception {
        profile(NaturalProfilePolicy.DB,()->{
            var p=new Fixture();
            p.getOpenStates().put(STATE,1);
            OfferingHelper.onPlayerLogin(p);
            assertEquals(0,p.forced()); assertTrue(p.advertised());
            assertTrue(OfferingHelper.tryInteract(p,p.gadget()));
            assertEquals(Retcode.RET_SUCC_VALUE,p.result()); assertEquals(1,p.getProgressManager().getOpenState(STATE));
            assertEquals(0,p.forced());
        });
    }
    @Test void ordinaryProfileRetainsBothCompatibilityPaths() throws Exception {
        profile("ordinary_offering_fixture",()->{
            var p=new Fixture();
            OfferingHelper.onPlayerLogin(p);
            assertEquals(1,p.forced()); assertTrue(p.advertised());
            var q=new Fixture();
            assertTrue(OfferingHelper.tryInteract(q,q.gadget()));
            assertEquals(1,q.forced()); assertEquals(Retcode.RET_SUCC_VALUE,q.result());
            assertTrue(q.advertised());
        });
    }
}
