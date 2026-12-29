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
final class QaRockSeedTraceTest {
    private static <T> T blank(Class<T> cl) throws Exception {
        var f=Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true);
        return cl.cast(((Unsafe)f.get(null)).allocateInstance(cl));
    }
    private static void set(Object o,Class<?> cl,String key,Object value)throws Exception {
        var f=cl.getDeclaredField(key);f.setAccessible(true);f.set(o,value);
    }
    @Test void onlyKnownGadgetsAndExactSceneQualify() {
        for(int i=70330017;i<=70330022;i++) {
            assertTrue(QaRockSeedTrace.known(i));
            assertTrue(QaRockSeedTrace.eligible(20121,i,0));
            assertTrue(QaRockSeedTrace.eligible(20121,0,i));
            assertFalse(QaRockSeedTrace.eligible(20122,i,0));
        }
        assertFalse(QaRockSeedTrace.eligible(20121,70330016,70330023));
    }
    @Test void lineIsFixedNumericWithoutEntitySerialization() {
        var s=QaRockSeedTrace.line(1,30,20121,17,70330019,0,0,201);
        assertTrue(s.matches("[0-9T:.Z-]+ seq=1 kind=30 scene=20121 v0=17 v1=70330019 v2=0 v3=0 v4=201\\n"));
    }
    private static Player player(int uid,int sceneId,Scene scene) throws Exception {
        var p=blank(Player.class);p.setUid(uid);
        set(p,Player.class,"sceneId",sceneId);set(p,Player.class,"scene",scene);
        return p;
    }
    @Test void writerScopeAndOptIn() throws Exception {
        boolean enabled="1".equals(System.getenv("TEYVAT_QA_ROCK"));
        var scene=blank(Scene.class);
        set(scene,Scene.class,"entities",new HashMap<Integer,GameEntity>());
        var gadget=blank(EntityClientGadget.class);
        gadget.id=12;gadget.gadgetId=70330020;
        set(gadget,GameEntity.class,"scene",scene);scene.getEntities().put(12,gadget);
        var wrong=blank(EntityClientGadget.class);wrong.id=13;wrong.gadgetId=70330023;
        set(wrong,GameEntity.class,"scene",scene);scene.getEntities().put(13,wrong);
        QaRockSeedTrace.observe(player(999,20121,scene),30,gadget,null,999,0,0,0,0);
        QaRockSeedTrace.observe(player(702,20122,scene),30,gadget,null,888,0,0,0,0);
        QaRockSeedTrace.observe(player(702,20121,scene),30,wrong,null,777,0,0,0,0);
        QaRockSeedTrace.observe(player(702,20121,scene),30,gadget,null,201,0,0,0,0);
        Path file=Path.of("logs","qa-rock-seed-trace.log");
        if (!enabled) {
            Thread.sleep(300);
            assertFalse(Files.exists(file));return;
        }
        for(int i=0;i<50 && (!Files.exists(file)||Files.size(file)==0);i++)Thread.sleep(50);
        var rows=Files.readAllLines(file);
        assertEquals(1,rows.size());
        assertTrue(rows.getFirst().contains("kind=30 scene=20121"));
        assertTrue(rows.getFirst().contains("v1=70330020"));
        assertFalse(rows.getFirst().contains("uid="));
        assertFalse(rows.getFirst().contains("session="));
        assertEquals("rw-------",java.nio.file.attribute.PosixFilePermissions.toString(Files.getPosixFilePermissions(file)));
    }
}