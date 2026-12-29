package emu.grasscutter.utils;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.entity.EntityClientGadget;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.world.Scene;
import java.nio.file.*;
import java.util.HashMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

@ExtendWith(ServerResourceFixture.class)
final class QaRockObservationCoverageTest {
    private static <T> T blank(Class<T> c) throws Exception {
        var f=Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true);
        return c.cast(((Unsafe)f.get(null)).allocateInstance(c));
    }
    private static void set(Object o,Class<?> c,String k,Object v)throws Exception {
        var f=c.getDeclaredField(k);f.setAccessible(true);f.set(o,v);
    }
    @Test void knownRemovedEntityAndTeamAbilityRemainObservable() throws Exception {
        boolean enabled="1".equals(System.getenv("TEYVAT_QA_ROCK"));
        var scene=blank(Scene.class);set(scene,Scene.class,"entities",new HashMap<Integer,GameEntity>());
        var p=blank(Player.class);p.setUid(702);set(p,Player.class,"sceneId",20121);set(p,Player.class,"scene",scene);
        var gadget=blank(EntityClientGadget.class);gadget.id=123;gadget.gadgetId=70330020;set(gadget,GameEntity.class,"scene",scene);
        scene.getEntities().put(123,gadget);
        QaRockSeedTrace.observe(p,40,gadget,null,123,70330020,0,0,0);
        scene.getEntities().remove(123);
        QaRockSeedTrace.invoke(p,10,null,null,123,0,456,1,0,-1,0);
        QaRockSeedTrace.invoke(p,12,null,null,999,0,789,1,0,3,5);
        // Negative controls: unknown id with unknown ability, and wrong scene.
        QaRockSeedTrace.invoke(p,10,null,null,888,0,987,1,0,-1,0);
        set(p,Player.class,"sceneId",20122);
        QaRockSeedTrace.invoke(p,12,null,null,999,0,789,1,0,3,5);
        Path trace=Path.of("logs","qa-rock-seed-trace.log");
        if(!enabled){Thread.sleep(300);assertFalse(Files.exists(trace));return;}
        for(int i=0;i<50;i++){
            if(Files.exists(trace)&&Files.readAllLines(trace).size()>=4)break;
            Thread.sleep(50);
        }
        var rows=Files.readAllLines(trace);
        assertEquals(4,rows.size(),()->"only observed "+rows.size()+" rows: "+rows.stream().map(x->x.split(" ")[2]).toList());
        assertTrue(rows.stream().anyMatch(s->s.contains("kind=10 scene=20121")&&s.contains("v16=123")));
        assertTrue(rows.stream().anyMatch(s->s.contains("kind=12 scene=20121")&&s.contains("v21=5")));
        assertTrue(rows.stream().anyMatch(s->s.contains("kind=13 scene=20121")&&s.contains("v21=5")));
        assertTrue(rows.stream().noneMatch(s->s.contains("uid=")||s.contains("session=")));
    }
}
