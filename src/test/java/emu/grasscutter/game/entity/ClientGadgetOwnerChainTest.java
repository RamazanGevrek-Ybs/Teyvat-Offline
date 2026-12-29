package emu.grasscutter.game.entity;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.proto.EvtCreateGadgetNotifyOuterClass.EvtCreateGadgetNotify;
import emu.grasscutter.net.proto.SceneEntityInfoOuterClass.SceneEntityInfo;
import it.unimi.dsi.fastutil.ints.Int2FloatMap;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

/** Real constructors and getTrueOwner; synthetic entity registry, no gameplay or script. */
@ExtendWith(ServerResourceFixture.class)
final class ClientGadgetOwnerChainTest {
    static class S extends Scene {
        Map<Integer,GameEntity> registry;
        S(){super(null,null);}
        @Override public GameEntity getEntityById(int id){return registry.get(id);}
    }
    static S scene() throws Exception {
        var f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);
        S s=(S)((Unsafe)f.get(null)).allocateInstance(S.class);s.registry=new HashMap<>();return s;
    }
    static EntityClientGadget create(S s,int id,int parent,int type){
        var notify=EvtCreateGadgetNotify.newBuilder().setEntityId(id).setOwnerEntityId(parent)
                .setConfigId(type).build();
        var gadget=new EntityClientGadget(s,null,notify);
        s.registry.put(id,gadget);return gadget;
    }
    static final class Root extends GameEntity {
        Root(S s,int id){super(s);this.id=id;}
        @Override public void initAbilities(){}
        @Override public Int2FloatMap getFightProperties(){return new Int2FloatOpenHashMap();}
        @Override public Position getPosition(){return new Position();}
        @Override public Position getRotation(){return new Position();}
        @Override public int getEntityTypeId(){return 1;}
        @Override public SceneEntityInfo toProto(){return null;}
    }
    @Test void ordinaryChainResolvesItsRootAndPreservesImmediateLink() throws Exception {
        var s=scene();var root=new Root(s,100);s.registry.put(root.getId(),root);
        var a=create(s,101,100,70330022);var b=create(s,102,101,70330017);
        assertSame(root,a.getTrueOwner());assertSame(root,b.getTrueOwner());assertSame(root,root.getTrueOwner());
        assertEquals(101,b.getOwnerEntityId());assertEquals(101,b.getOriginalOwnerEntityId());
    }
    @Test void unknownOwnerDoesNotBecomeAnInventedRoot() throws Exception {
        var s=scene();var a=create(s,101,999,70330017);
        assertNull(a.getTrueOwner());assertEquals(999,a.getOwnerEntityId());
    }
    @Test void lateRegistrationRepairsAnAcyclicMissingLink() throws Exception {
        var s=scene();var a=create(s,101,100,70330017);assertNull(a.getTrueOwner());
        var r=new Root(s,100);s.registry.put(100,r);assertSame(r,a.getTrueOwner());
        s.registry.remove(100);assertNull(a.getTrueOwner());
    }
    @Test void twoLateLinksCreateCycleAndOwnerQueryFailsClosed() throws Exception {
        var s=scene();var a=create(s,101,102,70330022);var b=create(s,102,101,70330017);
        assertNull(assertDoesNotThrow(a::getTrueOwner));assertNull(assertDoesNotThrow(b::getTrueOwner));
    }
    @Test void creatingCollectorOnCyclicLinkDoesNotOverflowConstructor() throws Exception {
        var s=scene();create(s,101,102,70330022);create(s,102,101,70330017);
        var c=assertDoesNotThrow(()->create(s,103,101,70330020));
        assertEquals(101,c.getOwnerEntityId());assertNull(c.getTrueOwner());
        assertEquals(3,s.registry.size());
    }
    @Test void selfOwnerFailsClosedInBothQueryAndSubsequentConstruction() throws Exception {
        var s=scene();var a=create(s,101,101,70330022);
        assertNull(assertDoesNotThrow(a::getTrueOwner));
        assertNotNull(assertDoesNotThrow(()->create(s,102,101,70330017)));
    }
    @Test void deepAcyclicChainResolvesWithoutRecursion() throws Exception {
        var s=scene();var root=new Root(s,100);s.registry.put(100,root);
        // Insert from leaf to root: every constructor sees at most one live hop.
        for(int i=30000;i>100;i--)create(s,i,i-1,70330017);
        assertSame(root,assertDoesNotThrow(()->s.registry.get(30000).getTrueOwner()));
    }
}
