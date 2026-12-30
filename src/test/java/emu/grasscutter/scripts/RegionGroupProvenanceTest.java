package emu.grasscutter.scripts;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.entity.EntityRegion;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.game.world.TestWorld.TestPlayer;
import emu.grasscutter.game.world.TestWorld.TestScene;
import emu.grasscutter.scripts.constants.EventType;
import emu.grasscutter.scripts.constants.ScriptRegionShape;
import emu.grasscutter.scripts.data.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Future;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.props.EntityIdType;
import emu.grasscutter.net.proto.SceneEntityInfoOuterClass.SceneEntityInfo;
import it.unimi.dsi.fastutil.ints.Int2FloatMap;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import javax.script.Bindings;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
class RegionGroupProvenanceTest {
    static boolean previous;
    @BeforeAll static void setup() throws Exception {
        ScriptLoader.init();
        previous=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
    }
    @AfterAll static void restore() { Grasscutter.getConfig().server.game.enableScriptInBigWorld=previous; }
    static class RecordingPlayer extends TestPlayer {
        final List<Integer> enters=new ArrayList<>();
        final List<Integer> leaves=new ArrayList<>();
        @Override public void onEnterRegion(SceneRegion region){ enters.add(region.getGroupId()); }
        @Override public void onLeaveRegion(SceneRegion region){ leaves.add(region.getGroupId()); }
    }
    record Counter(Bindings bindings,String variable) {}
    static class Fixture {
        final RecordingPlayer player=new RecordingPlayer();
        final TestWorld world=TestWorld.create(player);
        final TestScene scene=new TestScene(world,3,SceneType.SCENE_WORLD) {
            @Override public GameEntity getEntityById(int id){ return getEntities().get(id); }
        };
        final Set<SceneTrigger> triggers=new HashSet<>();
        final List<Future<?>> dispatched=new ArrayList<>();
        final SceneScriptManager manager=new SceneScriptManager(scene) {
            @Override public Future<?> callEvent(ScriptArgs args) {
                var actual=super.callEvent(args); dispatched.add(actual); return actual;
            }
            @Override public Set<SceneTrigger> getTriggersByEvent(int id) {
                var matching=new HashSet<SceneTrigger>();
                for(var t:triggers) if(t.getEvent()==id) matching.add(t);
                return matching;
            }
        };
        final SceneGroup a=new SceneGroup(), b=new SceneGroup();
        final EntityRegion ra,rb;
        Fixture() throws Exception {
            scene.getPlayers().add(player);
            a.id=133000001; b.id=133000002; // synthetic group metadata
            ra=region(a,0); rb=region(b,100);
        }
        EntityRegion region(SceneGroup group,int x) {
            var meta=new SceneRegion(); meta.group=group; meta.config_id=2033;
            meta.shape=ScriptRegionShape.SPHERE; meta.radius=2; meta.pos=new Position(x,0,0);
            var result=new EntityRegion(scene,meta); manager.registerRegion(result); return result;
        }
        Counter trigger(SceneGroup group,int event,String source) throws Exception {
            var bindings=ScriptLoader.getEngine().createBindings();
            String variable="count"+group.id, condition="ok"+group.id, action="action"+group.id;
            ScriptLoader.getEngine().eval("local runs=0; function "+condition+"(context,evt) return true end; function "+action+"(context,evt) runs=runs+1 return 0 end; function "+variable+"() return runs end",bindings);
            group.setBindings(bindings);
            var t=new SceneTrigger();
            t.currentGroup=group; t.setName((event==EventType.EVENT_ENTER_REGION?"ENTER_REGION_":"LEAVE_REGION_")+"2033");
            t.setConfig_id(2033); t.setEvent(event); t.setSource(source); t.setCondition(condition); t.setAction(action); t.setTrigger_count(0);
            triggers.add(t); return new Counter(bindings,variable);
        }
        void dispatch(int group,int event,int source) throws Exception {
            manager.callEvent(new ScriptArgs(group,event,2033).setEventSource(1).setSourceEntityId(source)).get(5,TimeUnit.SECONDS);
        }
        int ran(Counter b){ return ((org.luaj.vm2.LuaValue)b.bindings().get(b.variable())).call().checkint(); }
    }
    @Test void actualMembershipTickDispatchesOnlyEnteredGroup() throws Exception {
        var f=new Fixture(); var a=f.trigger(f.a,EventType.EVENT_ENTER_REGION,"1"); var b=f.trigger(f.b,EventType.EVENT_ENTER_REGION,"1");
        var entity=new GameEntity(f.scene) {
            final Position pos=new Position(100,0,0);
            @Override public void initAbilities(){}
            @Override public int getEntityTypeId(){return 0;}
            @Override public Int2FloatMap getFightProperties(){return new Int2FloatOpenHashMap();}
            @Override public Position getPosition(){return pos;}
            @Override public Position getRotation(){return new Position();}
            @Override public SceneEntityInfo toProto(){return null;}
        };
        entity.setId((EntityIdType.AVATAR.getId()<<emu.grasscutter.GameConstants.ENTITY_ID_BIT_SHIFT)+99);
        f.scene.getEntities().put(entity.getId(),entity);
        RegionMembershipTick.check(f.manager,Map.of(f.ra.getId(),f.ra,f.rb.getId(),f.rb));
        assertEquals(1,f.dispatched.size());
        f.dispatched.getFirst().get(5,TimeUnit.SECONDS);
        assertAll(()->assertEquals(0,f.ran(a)),()->assertEquals(1,f.ran(b)),()->assertEquals(List.of(f.b.id),f.player.enters));
    }
    @Test void enterOnlyRunsAddressedGroupAndExactRegionCallback() throws Exception {
        var f=new Fixture(); var a=f.trigger(f.a,EventType.EVENT_ENTER_REGION,"1"); var b=f.trigger(f.b,EventType.EVENT_ENTER_REGION,"1");
        f.dispatch(f.b.id,EventType.EVENT_ENTER_REGION,f.rb.getId());
        assertAll(()->assertEquals(0,f.ran(a)),()->assertEquals(1,f.ran(b)),()->assertEquals(List.of(f.b.id),f.player.enters));
    }
    @Test void leaveOnlyRunsAddressedGroupAndExactRegionCallback() throws Exception {
        var f=new Fixture(); var a=f.trigger(f.a,EventType.EVENT_LEAVE_REGION,"1"); var b=f.trigger(f.b,EventType.EVENT_LEAVE_REGION,"1");
        f.dispatch(f.b.id,EventType.EVENT_LEAVE_REGION,f.rb.getId());
        assertAll(()->assertEquals(0,f.ran(a)),()->assertEquals(1,f.ran(b)),()->assertEquals(List.of(f.b.id),f.player.leaves));
    }
    @Test void wrongSourceEntityCannotCreditARegionWithSameConfig() throws Exception {
        var f=new Fixture(); var b=f.trigger(f.b,EventType.EVENT_ENTER_REGION,"1");
        f.dispatch(f.b.id,EventType.EVENT_ENTER_REGION,f.ra.getId());
        assertEquals(1,f.ran(b)); // already queued native Lua event semantics unchanged
        assertTrue(f.player.enters.isEmpty());
    }
    @Test void removedSourceCannotCreditReplacement() throws Exception {
        var f=new Fixture(); var b=f.trigger(f.b,EventType.EVENT_ENTER_REGION,"1");
        f.manager.deregisterRegion(f.rb.getMetaRegion()); f.region(f.b,100);
        f.dispatch(f.b.id,EventType.EVENT_ENTER_REGION,f.rb.getId());
        assertEquals(1,f.ran(b));
        assertTrue(f.player.enters.isEmpty());
    }
    @Test void legacyGroupZeroWithoutCollisionStillWorks() throws Exception {
        var f=new Fixture(); var a=f.trigger(f.a,EventType.EVENT_ENTER_REGION,"");
        f.manager.deregisterRegion(f.rb.getMetaRegion());
        f.dispatch(0,EventType.EVENT_ENTER_REGION,0);
        assertEquals(1,f.ran(a)); assertEquals(List.of(f.a.id),f.player.enters);
    }
    @Test void legacyGroupZeroAmbiguityRetainsBroadcastButNoArbitraryCredit() throws Exception {
        var f=new Fixture(); var a=f.trigger(f.a,EventType.EVENT_ENTER_REGION,""); var b=f.trigger(f.b,EventType.EVENT_ENTER_REGION,"");
        f.dispatch(0,EventType.EVENT_ENTER_REGION,0);
        assertEquals(1,f.ran(a)); assertEquals(1,f.ran(b)); assertTrue(f.player.enters.isEmpty());
    }
    @Test void existingSourceFilterStillRejectsWrongEntityType() throws Exception {
        var f=new Fixture(); var b=f.trigger(f.b,EventType.EVENT_ENTER_REGION,"2");
        f.dispatch(f.b.id,EventType.EVENT_ENTER_REGION,f.rb.getId());
        assertEquals(0,f.ran(b)); assertTrue(f.player.enters.isEmpty());
    }
}
