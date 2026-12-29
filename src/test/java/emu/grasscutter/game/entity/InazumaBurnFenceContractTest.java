package emu.grasscutter.game.entity;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.config.ConfigEntityGadget;
import emu.grasscutter.data.excels.GadgetData;
import emu.grasscutter.game.props.ElementType;
import emu.grasscutter.game.props.FightProperty;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.scripts.data.SceneGadget;
import emu.grasscutter.server.event.entity.EntityDamageEvent;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

@ExtendWith(ServerResourceFixture.class)
final class InazumaBurnFenceContractTest {
    private static final int ID=70710408, GROUP=133209024;
    private static final String NAME="SceneObj_Area_Dq_Property_Ani_Prop_Fence_01";
    private static <T> T blank(Class<T> c)throws Exception {
        var f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);
        return c.cast(((Unsafe)f.get(null)).allocateInstance(c));
    }
    private static void set(Object o,Class<?> c,String field,Object value)throws Exception {
        var f=c.getDeclaredField(field);f.setAccessible(true);f.set(o,value);
    }
    private static final class FixtureScene extends Scene {
        int sceneId,kills; GameEntity killed;
        private FixtureScene(){super(null,null);}
        @Override public int getId(){return sceneId;}
        @Override public GameEntity getEntityById(int id){return null;}
        @Override public void broadcastPacket(BasePacket p){}
        @Override public void killEntity(GameEntity g,int killer){kills++;killed=g;}
    }
    private static FixtureScene scene(int id)throws Exception {
        var s=blank(FixtureScene.class);s.sceneId=id;var w=blank(World.class);
        set(w,World.class,"nextEntityId",new AtomicInteger());
        set(s,Scene.class,"world",w);return s;
    }
    private static final class Fence extends EntityGadget {
        Fence(Scene s,int id){super(s,id,new Position(),new Position(),null,0,0,false);}
        @Override public void runLuaCallbacks(EntityDamageEvent event){}
    }
    private static Fence fence(FixtureScene scene,int id,String name,int group,int config,
            int metaId,int metaConfig,boolean lock)throws Exception {
        var gson=new Gson();
        var gadget=gson.fromJson("{\"id\":"+id+",\"jsonName\":\""+name+"\"}",GadgetData.class);
        var configData=gson.fromJson("{\"combat\":{\"property\":{\"HP\":800,\"isInvincible\":true,\"isLockHP\":"+lock+"}}}",ConfigEntityGadget.class);
        var oldG=GameData.getGadgetDataMap().put(id,gadget);
        var oldC=GameData.getGadgetConfigData().put(name,configData);
        try {
            var f=new Fence(scene,id);f.setGroupId(group);f.setConfigId(config);
            var meta=new SceneGadget();meta.gadget_id=metaId;meta.config_id=metaConfig;
            f.setMetaGadget(meta);return f;
        } finally {
            if(oldG==null)GameData.getGadgetDataMap().remove(id);else GameData.getGadgetDataMap().put(id,oldG);
            if(oldC==null)GameData.getGadgetConfigData().remove(name);else GameData.getGadgetConfigData().put(name,oldC);
        }
    }
    private static Fence exact(FixtureScene scene,int cfg)throws Exception {
        return fence(scene,ID,NAME,GROUP,cfg,ID,cfg,false);
    }
    private static float hp(Fence f){return f.getFightProperty(FightProperty.FIGHT_PROP_CUR_HP);}
    @Test void bothAuthoredConfigsRestoreOnlyTheirConfiguredHealth()throws Exception {
        var s=scene(3);var a=exact(s,24007);var b=exact(s,24031);
        assertEquals(800f,hp(a));assertEquals(800f,hp(b));
        assertEquals(800f,a.getFightProperty(FightProperty.FIGHT_PROP_MAX_HP));
    }
    @Test void actualPyroDamageAccumulatesAndCallsNormalDeathExactlyOnce()throws Exception {
        var s=scene(3);var f=exact(s,24007);
        f.damage(300,0,ElementType.Fire);assertEquals(500f,hp(f));assertEquals(0,s.kills);
        f.damage(400,0,ElementType.Fire);assertEquals(100f,hp(f));assertFalse(f.isDead());
        f.damage(100,0,ElementType.Fire);assertEquals(0f,hp(f));assertTrue(f.isDead());
        assertEquals(1,s.kills);assertSame(f,s.killed);
        f.damage(100,0,ElementType.Fire);assertEquals(1,s.kills);
    }
    @Test void physicalUnknownAndOtherElementsCannotDamageOrKillFence()throws Exception {
        var s=scene(3);var f=exact(s,24031);var before=hp(f);
        for(var element:new ElementType[]{ElementType.None,ElementType.Default,ElementType.Rock,
                ElementType.Water,ElementType.Wind,ElementType.Ice,ElementType.Electric,ElementType.Grass})
            f.damage(900,0,element);
        assertEquals(before,hp(f));assertFalse(f.isDead());assertEquals(0,s.kills);
    }
    @Test void invalidDamageAndRepeatedMetadataDoNotResetProgress()throws Exception {
        var s=scene(3);var f=exact(s,24031);
        f.damage(100,0,ElementType.Fire);assertEquals(700f,hp(f));
        f.damage(Float.NaN,0,ElementType.Fire);f.damage(-25f,0,ElementType.Fire);
        f.setMetaGadget(f.getMetaGadget());
        assertEquals(700f,hp(f));assertEquals(0,s.kills);
    }
    @Test void exactIdNameSceneGroupConfigAndMetadataAllRequired()throws Exception {
        assertTrue(Float.isInfinite(hp(fence(scene(4),ID,NAME,GROUP,24007,ID,24007,false))));
        assertTrue(Float.isInfinite(hp(fence(scene(3),ID,NAME,133209025,24007,ID,24007,false))));
        assertTrue(Float.isInfinite(hp(fence(scene(3),ID,NAME,GROUP,24008,ID,24008,false))));
        assertTrue(Float.isInfinite(hp(fence(scene(3),ID,NAME+"X",GROUP,24007,ID,24007,false))));
        assertTrue(Float.isInfinite(hp(fence(scene(3),70710409,NAME,GROUP,24007,70710409,24007,false))));
        assertTrue(Float.isInfinite(hp(fence(scene(3),ID,NAME,GROUP,24007,70710409,24007,false))));
        assertTrue(Float.isInfinite(hp(fence(scene(3),ID,NAME,GROUP,24007,ID,24031,false))));
    }
    @Test void explicitConfigLockStillBlocksPartialPyroDamage()throws Exception {
        var s=scene(3);var f=fence(s,ID,NAME,GROUP,24007,ID,24007,true);
        assertTrue(f.isLockHP());var before=hp(f);
        f.damage(100,0,ElementType.Fire);assertEquals(before,hp(f));assertEquals(0,s.kills);
    }
}