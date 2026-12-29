package emu.grasscutter.utils;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.PacketOpcodes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerResourceFixture.class)
final class QaEventTraceTest {
    @Test void optInAndSelectedAccountOnly() throws Exception {
        boolean enabled = "701".equals(System.getenv("TEYVAT_QA_UID"));
        var target=new Player();target.setUid(701);
        var other=new Player();other.setUid(702);
        assertEquals(enabled,QaEventTrace.enabledFor(target));
        assertFalse(QaEventTrace.enabledFor(other));
        QaEventTrace.note(other,QaEventTrace.Kind.SCENE_ACK,7777,0,0);
        QaEventTrace.note(target,QaEventTrace.Kind.SCENE_ACK,1075,0,0);
        QaEventTrace.packet(target,true,PacketOpcodes.NpcTalkReq);
        QaEventTrace.packet(target,true,-1);
        Path f=Path.of("logs","qa-event-trace.log");
        if (!enabled) {
            Thread.sleep(350);
            assertFalse(Files.exists(f));
            return;
        }
        String text="";
        for(int i=0;i<40;i++){
            Thread.sleep(50);
            if(Files.isRegularFile(f)) text=Files.readString(f);
            if(text.lines().count()==2)break;
        }
        assertEquals(2,text.lines().count());
        assertTrue(text.contains("kind=scene_ack"));
        assertTrue(text.contains("kind=packet_in"));
        assertFalse(text.contains("7777"));
        assertFalse(text.contains("uid="));
        assertEquals(java.util.Set.of(java.nio.file.attribute.PosixFilePermission.OWNER_READ,
                java.nio.file.attribute.PosixFilePermission.OWNER_WRITE),Files.getPosixFilePermissions(f));
    }
}
