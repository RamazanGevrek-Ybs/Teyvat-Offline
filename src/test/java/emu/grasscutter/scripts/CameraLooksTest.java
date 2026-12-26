package emu.grasscutter.scripts;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.net.proto.BeginCameraSceneLookNotifyOuterClass.BeginCameraSceneLookNotify;
import org.junit.jupiter.api.Test;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.lib.jse.JsePlatform;

class CameraLooksTest {
    private static BeginCameraSceneLookNotify look(String table) {
        return CameraLooks.read(
                (LuaTable) JsePlatform.standardGlobals().load("return " + table).call());
    }

    @Test
    void anOrdinaryMoveOnlyTurnsTheCamera() {
        var look =
                look(
                        "{look_pos={x=1,y=2.5,z=3}, is_allow_input=false, duration=2.5, is_force=true,"
                                + " is_recover_keep_current=true, delay=0, is_set_follow_pos=false,"
                                + " follow_pos={x=0,y=0,z=0}, is_set_screenXY=false, screen_x=0}");
        assertEquals(2.5f, look.getLookPos().getY());
        assertEquals(2.5f, look.getDuration());
        assertTrue(look.getIsRecoverKeepCurrent());
        assertFalse(look.getIsAllowInput());
        assertFalse(look.hasFollowPos());
        assertFalse(look.getIsSetScreenXy());
    }

    @Test
    void theCameraCanStandAtAFixedPlace() {
        var look =
                look(
                        "{look_pos={x=1,y=2,z=3}, duration=3, is_set_follow_pos=true,"
                                + " is_abs_follow_pos=true, follow_pos={x=9,y=8,z=7},"
                                + " is_set_screen_XY=true, screen_y=2}");
        assertTrue(look.getIsSetFollowPos());
        assertTrue(look.getIsAbsFollowPos());
        assertEquals(9, look.getFollowPos().getX());
        assertTrue(look.getIsSetScreenXy());
        assertEquals(2, look.getScreenY());
    }

    @Test
    void nothingToLookAtIsNoMove() {
        assertNull(look("{duration=3}"));
        assertEquals(5, look("{entity_id=5, duration=3}").getEntityId());
    }

    /** The numbers measured in the 7.3 client. */
    @Test
    void theFieldNumbersAreThoseOfTheClient() {
        assertEquals(2, BeginCameraSceneLookNotify.LOOK_POS_FIELD_NUMBER);
        assertEquals(11, BeginCameraSceneLookNotify.FOLLOW_POS_FIELD_NUMBER);
        assertEquals(14, BeginCameraSceneLookNotify.DURATION_FIELD_NUMBER);
        assertEquals(6, BeginCameraSceneLookNotify.IS_SET_FOLLOW_POS_FIELD_NUMBER);
    }
}
