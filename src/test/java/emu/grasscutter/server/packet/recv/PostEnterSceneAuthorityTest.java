package emu.grasscutter.server.packet.recv;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.game.world.Scene;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class PostEnterSceneAuthorityTest {
    private static <T> T allocate(Class<T> type) throws Exception {
        var field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return type.cast(((sun.misc.Unsafe)field.get(null)).allocateInstance(type));
    }
    private Player player;
    private Scene current;
    @BeforeEach void setup()throws Exception {
        player=allocate(Player.class);current=allocate(Scene.class);
        player.setScene(current);player.setEnterSceneToken(12345);
        player.setSceneLoadState(SceneLoadState.LOADED);
    }
    @Test void exactCurrentLoadedTokenAllowed(){
        assertTrue(HandlerPostEnterSceneReq.isCurrentLoadedEntry(player,current,12345));
    }
    @Test void previousTokenRejectedEvenLoaded(){
        assertFalse(HandlerPostEnterSceneReq.isCurrentLoadedEntry(player,current,12344));
    }
    @Test void currentTokenBeforeLoadIsRejected(){
        for(var state:new SceneLoadState[]{SceneLoadState.NONE,SceneLoadState.LOADING,SceneLoadState.INIT}){
            player.setSceneLoadState(state);
            assertFalse(HandlerPostEnterSceneReq.isCurrentLoadedEntry(player,current,12345));
        }
    }
    @Test void priorSceneIdentityRejectedEvenWithMatchingToken()throws Exception{
        assertFalse(HandlerPostEnterSceneReq.isCurrentLoadedEntry(player,allocate(Scene.class),12345));
    }
    @Test void missingPlayerOrSceneRejected(){
        assertFalse(HandlerPostEnterSceneReq.isCurrentLoadedEntry(null,current,12345));
        assertFalse(HandlerPostEnterSceneReq.isCurrentLoadedEntry(player,null,12345));
    }
}
