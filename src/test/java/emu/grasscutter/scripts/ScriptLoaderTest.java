package emu.grasscutter.scripts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.concurrent.CompletableFuture;
import javax.script.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public final class ScriptLoaderTest {
    @Test
    @DisplayName("require names are parsed from CRLF lines")
    public void requireWithCarriageReturnIsParsed() {
        assertEquals(
                "SeaLampParkour",
                ScriptLoader.extractRequiredScriptName("require \"SeaLampParkour\"\r"));
    }

    @Test
    @DisplayName("surrounding whitespace does not affect require parsing")
    public void whitespaceIsIgnored() {
        assertEquals(
                "CommonConfig",
                ScriptLoader.extractRequiredScriptName("   require \"CommonConfig\"   \r"));
    }

    @Test
    @DisplayName("ordinary Lua lines are not parsed as requires")
    public void nonRequireLineIsIgnored() {
        assertNull(ScriptLoader.extractRequiredScriptName("local value = \"CommonConfig\""));
    }

    @Test
    @DisplayName("malformed require lines are left alone")
    public void malformedRequireIsIgnored() {
        assertNull(ScriptLoader.extractRequiredScriptName("require \"CommonConfig"));
        assertNull(ScriptLoader.extractRequiredScriptName("require CommonConfig"));
        assertNull(ScriptLoader.extractRequiredScriptName(null));
    }

    private interface Body {
        void run() throws ScriptException;
    }

    private static CompiledScript script(Body body) {
        return new CompiledScript() {
            @Override
            public Object eval(ScriptContext context) throws ScriptException {
                body.run();
                return null;
            }

            @Override
            public Object eval(Bindings bindings) throws ScriptException {
                body.run();
                return null;
            }

            @Override
            public ScriptEngine getEngine() {
                return null;
            }
        };
    }

    @Test
    @DisplayName("a second require still belongs to the script that asks for it")
    public void secondRequireKeepsItsScript() throws ScriptException {
        var group = new SimpleBindings();
        ScriptLoader.eval(
                script(
                        () -> {
                            ScriptLoader.eval(script(() -> {}), group);
                            assertSame(group, ScriptLoader.evaluating());
                        }),
                group);
        assertNull(ScriptLoader.evaluating());
    }

    @Test
    @DisplayName("groups loading at the same time do not mix")
    public void threadsDoNotMix() throws ScriptException {
        var group = new SimpleBindings();
        ScriptLoader.eval(
                script(
                        () -> {
                            CompletableFuture.runAsync(
                                            () -> {
                                                try {
                                                    ScriptLoader.eval(
                                                            script(() -> {}), new SimpleBindings());
                                                } catch (ScriptException e) {
                                                    throw new IllegalStateException(e);
                                                }
                                            })
                                    .join();
                            assertSame(group, ScriptLoader.evaluating());
                        }),
                group);
    }

    @Test
    @DisplayName("a required script sees the settings of the group")
    public void topLevelLocalsAreShared() {
        assertEquals(
                "defs = {\n\tid = 1\n}\nfunction f()\n\tlocal x = 1\nend\nlocal a, b = 1, 2",
                ScriptLoader.shareLocals(
                        "local defs = {\n\tid = 1\n}\nlocal function f()\n\tlocal x = 1\nend\n"
                                + "local a, b = 1, 2"));
    }
}
