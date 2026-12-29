package emu.grasscutter.game.ability.actions;

import static org.junit.jupiter.api.Assertions.*;
import com.google.protobuf.ByteString;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.binout.AbilityData;
import emu.grasscutter.data.binout.AbilityModifier.AbilityModifierAction;
import emu.grasscutter.data.common.DynamicFloat;
import emu.grasscutter.game.ability.Ability;
import emu.grasscutter.game.ability.AbilityManager;
import emu.grasscutter.game.entity.EntityClientGadget;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.scripts.data.controller.EntityController;
import it.unimi.dsi.fastutil.objects.Object2FloatOpenHashMap;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

@ExtendWith(ServerResourceFixture.class)
final class RockSeedCallbackContractTest {
    private static final String SEED = "SceneObj_Gear_ElemForce_RockSeed";
    private static final String ABSORB = "SceneObj_Gear_ElemForce_Rock_AbsorbBullet";

    private static <T> T blank(Class<T> type) throws Exception {
        var f = Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true);
        return type.cast(((Unsafe)f.get(null)).allocateInstance(type));
    }
    private static void set(Object instance, Class<?> declaring, String name, Object value)
            throws Exception {
        var f=declaring.getDeclaredField(name); f.setAccessible(true); f.set(instance,value);
    }
    private static Scene scene() throws Exception {
        var scene=blank(Scene.class);
        set(scene,Scene.class,"entities",new HashMap<Integer,GameEntity>());
        return scene;
    }
    private static EntityClientGadget source(Scene scene,int gadgetId,int ownerId) throws Exception {
        var s=blank(EntityClientGadget.class);
        s.gadgetId=gadgetId; s.id=11;
        set(s,EntityClientGadget.class,"ownerEntityId",ownerId);
        set(s,GameEntity.class,"scene",scene);
        scene.getEntities().put(s.id,s);
        return s;
    }
    private static class Controller extends EntityController {
        int calls; GameEntity recipient; int p1,p2,p3;
        Controller(){super(null,null);}
        @Override public int onClientExecuteRequest(GameEntity e,int a,int b,int c){
            calls++;recipient=e;p1=a;p2=b;p3=c; return 0;
        }
    }
    private static EntityGadget receiver(Scene scene,int gadgetId,int id,Controller ctl)
            throws Exception {
        var g=blank(EntityGadget.class);g.id=id;
        set(g,GameEntity.class,"scene",scene);
        set(g,EntityGadget.class,"gadgetId",gadgetId);
        set(g,GameEntity.class,"globalAbilityValues",new HashMap<>(Map.of("IS_ROCKFORCE_BASE",1f)));
        g.setEntityController(ctl);
        scene.getEntities().put(id,g); return g;
    }
    private static Ability ability(GameEntity owner,String name) throws Exception {
        var a=blank(Ability.class);var data=new AbilityData(); data.abilityName=name;
        set(a,Ability.class,"data",data);set(a,Ability.class,"owner",owner);
        set(a,Ability.class,"abilitySpecials",new Object2FloatOpenHashMap<String>());
        return a;
    }
    private static AbilityModifierAction action(String target,boolean predicate) {
        var a=new AbilityModifierAction();a.type=AbilityModifierAction.Type.ExecuteGadgetLua;
        a.target=target;a.param1=new DynamicFloat(201);
        if(predicate)a.predicates=List.of(Map.of("$type","ByTargetGlobalValue","key","IS_ROCKFORCE_BASE","target","Target","value",1.0));
        return a;
    }
    private static boolean run(Ability a,AbilityModifierAction action,GameEntity target) {
        return new ActionExecuteGadgetLua().execute(a,action,ByteString.EMPTY,target);
    }
    @Test void nativeSeedCallbackReachesItsLinkedController() throws Exception {
        var s=scene();var ctl=new Controller();var controller=receiver(s,70330021,22,ctl);
        var source=source(s,70330022,22);
        assertTrue(run(ability(source,SEED),action("Owner",false),source));
        assertEquals(1,ctl.calls);assertSame(controller,ctl.recipient);
        assertEquals(201,ctl.p1);assertEquals(0,ctl.p2);assertEquals(0,ctl.p3);
    }
    @Test void nativeAbsorbCallbackReachesReportedRecipient() throws Exception {
        var s=scene();var ctl=new Controller();var target=receiver(s,70330019,22,ctl);
        var source=source(s,70330020,0);
        assertTrue(run(ability(source,ABSORB),action("Target",true),target));
        assertEquals(1,ctl.calls);assertSame(target,ctl.recipient);assertEquals(201,ctl.p1);
    }
    @Test void missingOrWrongLinkedControllerIsRejected() throws Exception {
        var s=scene();var ctl=new Controller();var source=source(s,70330022,22);
        assertFalse(run(ability(source,SEED),action("Owner",false),source));
        receiver(s,70330019,22,ctl);
        assertFalse(run(ability(source,SEED),action("Owner",false),source));
        assertEquals(0,ctl.calls);
    }
    @Test void absentWrongOrCrossSceneRecipientDoesNotDispatch() throws Exception {
        var s=scene();var ctl=new Controller();var source=source(s,70330020,0);
        var a=ability(source,ABSORB);var action=action("Target",false);
        assertFalse(run(a,action,null));
        var wrong=receiver(s,70330021,22,ctl);assertFalse(run(a,action,wrong));
        var other=receiver(scene(),70330019,22,ctl);assertFalse(run(a,action,other));
        assertEquals(0,ctl.calls);
    }
    @Test void failedAuthoredPredicateDoesNotDispatch() throws Exception {
        var s=scene();var ctl=new Controller();var source=source(s,70330020,0);
        var target=receiver(s,70330019,22,ctl);target.getGlobalAbilityValues().clear();
        assertTrue(run(ability(source,ABSORB),action("Target",true),target));
        assertEquals(0,ctl.calls);
    }
    @Test void invalidSourceParamAndServerOwnedChainsNeverDispatch() throws Exception {
        var s=scene();var ctl=new Controller();var target=receiver(s,70330019,22,ctl);
        var source=source(s,70330017,0);
        assertFalse(run(ability(source,ABSORB),action("Target",false),target));
        source.gadgetId=70330020;
        var action=action("Target",false);action.param1=new DynamicFloat(202);
        assertFalse(run(ability(source,ABSORB),action,target));
        var a=ability(source,ABSORB);
        AbilityManager.runServerOwned(()->assertFalse(run(a,action("Target",false),target)));
        s.getEntities().remove(source.id);
        assertFalse(run(a,action("Target",false),target));
        assertEquals(0,ctl.calls);
    }
    @Test void otherAbilityKeepsLegacyOwnerCallback() throws Exception {
        var s=scene();var ctl=new Controller();var owner=receiver(s,999,22,ctl);
        assertTrue(run(ability(owner,"unrelated"),action("Target",false),null));
        assertSame(owner,ctl.recipient);assertEquals(1,ctl.calls);
    }
}