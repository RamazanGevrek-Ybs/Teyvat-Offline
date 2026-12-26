package emu.grasscutter.scripts;

import emu.grasscutter.net.proto.BeginCameraSceneLookNotifyOuterClass.BeginCameraSceneLookNotify;
import org.luaj.vm2.*;

/** Reads the table a script hands to {@code BeginCameraSceneLook}. */
final class CameraLooks {
    private CameraLooks() {}

    /** The camera move the table describes, or null if it names nothing to look at. */
    static BeginCameraSceneLookNotify read(LuaTable table) {
        var target = table.get("look_pos");
        int entityId = table.get("entity_id").optint(0);
        if (!target.istable() && entityId == 0) return null;

        var look =
                BeginCameraSceneLookNotify.newBuilder()
                        .setDuration(number(table, "duration"))
                        .setIsAllowInput(flag(table, "is_allow_input"))
                        .setIsForceWalk(flag(table, "is_force_walk"))
                        .setIsRecoverKeepCurrent(flag(table, "is_recover_keep_current"))
                        .setBlendDuration(number(table, "blend_duration"))
                        .setKeepRotType(table.get("keep_rot_type").optint(0))
                        .setCustomRadius(number(table, "custom_radius"))
                        .setEntityId(entityId);
        if (target.istable()) look.setLookPos(ScriptUtils.luaToPos(target).toProto());

        var camera = table.get("follow_pos");
        if (flag(table, "is_set_follow_pos") && camera.istable()) {
            look.setIsSetFollowPos(true)
                    .setIsAbsFollowPos(flag(table, "is_abs_follow_pos"))
                    .setFollowPos(ScriptUtils.luaToPos(camera).toProto());
        }
        // Scripts write this name in two ways.
        if (flag(table, "is_set_screen_XY") || flag(table, "is_set_screenXY")) {
            look.setIsSetScreenXy(true)
                    .setScreenX(number(table, "screen_x"))
                    .setScreenY(number(table, "screen_y"));
        }
        var params = table.get("other_params");
        for (int i = 1; params.istable() && i <= params.length(); i++) {
            look.addOtherParams(params.get(i).tojstring());
        }
        return look.build();
    }

    static float number(LuaTable table, String name) {
        return (float) table.get(name).optdouble(0);
    }

    static boolean flag(LuaTable table, String name) {
        return table.get(name).optboolean(false);
    }
}
