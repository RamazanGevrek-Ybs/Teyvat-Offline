package emu.grasscutter.game.gcg;

import static org.junit.jupiter.api.Assertions.*;

import com.google.protobuf.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** The button on the card table that turns autoplay on and off. */
final class GcgAutoButtonTest {
    private static String text(byte[] script) {
        return new String(script, StandardCharsets.ISO_8859_1);
    }

    @Test
    void theScriptKnowsTheStateAndTheLanguage() {
        var german = GcgAutoButton.script(true, 5);
        assertTrue(text(german).contains("1de  "));
        assertFalse(text(german).contains("?????"));
        assertTrue(text(GcgAutoButton.script(false, 0)).contains("0en  "));
        assertTrue(text(GcgAutoButton.script(false, 99)).contains("0en  "));
        assertEquals(german.length, GcgAutoButton.script(false, 1).length);
    }

    private static byte[] login(int platform, String version) throws IOException {
        var bytes = new ByteArrayOutputStream();
        var out = CodedOutputStream.newInstance(bytes);
        out.writeString(8, "token");
        out.writeUInt32(6, platform);
        out.writeString(14, version);
        out.flush();
        return bytes.toByteArray();
    }

    @Test
    void phonesDoNotGetTheScriptOfTheWindowsClient() throws IOException {
        assertFalse(GcgAutoButton.isMobile(login(3, "OSRELWin7.3.0")));
        assertTrue(GcgAutoButton.isMobile(login(2, "OSRELWin7.3.0")));
        assertTrue(GcgAutoButton.isMobile(login(3, "OSRELAndroid7.3.0")));
        assertFalse(GcgAutoButton.isMobile(new byte[0]));
        assertTrue(GcgAutoButton.isMobile(new byte[] {(byte) 0xff}));
    }

    @Test
    void theLoginNamesTheLanguage() throws IOException {
        var bytes = new ByteArrayOutputStream();
        var out = CodedOutputStream.newInstance(bytes);
        out.writeString(8, "token");
        out.writeUInt32(11, 5);
        out.writeUInt32(1702, 7);
        out.flush();
        assertEquals(5, GcgAutoButton.languageOf(bytes.toByteArray()));
        assertEquals(0, GcgAutoButton.languageOf(new byte[0]));
        assertEquals(0, GcgAutoButton.languageOf(new byte[] {(byte) 0xff}));
    }
}
