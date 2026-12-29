package emu.grasscutter.server.packet.recv;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.config.ConfigContainer;
import org.junit.jupiter.api.Test;
final class PermanentWelcomeMailTest {
    @Test void generatedNaturalProfileProducesOneActualWelcomeMailWithNoItems(){
        var c=NaturalProfilePolicy.create(27041,18081,22121,false);
        var mails=HandlerSetPlayerBornDataReq.welcomeMails(c.server.game.joinOptions);
        assertEquals(1,mails.size());
        assertTrue(mails.getFirst().itemList.isEmpty());
        var qa=HandlerSetPlayerBornDataReq.welcomeMails(new ConfigContainer.JoinOptions());
        assertTrue(qa.size()>1);assertFalse(qa.getFirst().itemList.isEmpty());
    }
}
