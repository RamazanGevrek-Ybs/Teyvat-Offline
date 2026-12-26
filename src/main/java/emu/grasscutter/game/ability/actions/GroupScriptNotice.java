package emu.grasscutter.game.ability.actions;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.binout.AbilityModifier.AbilityModifierAction;
import emu.grasscutter.data.binout.AbilityModifier.AbilityModifierAction.LuaCallType;
import emu.grasscutter.game.ability.Ability;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.scripts.constants.EventType;
import emu.grasscutter.scripts.data.ScriptArgs;

/**
 * ServerLuaTriggerEvent: an object tells a group script that something happened to it, such as the
 * core of a Withering Zone that was just destroyed.
 *
 * <p>Like {@link GadgetStateChange} no {@link AbilityActionHandler}: only the client knows when it
 * applies, so only its reports count.
 */
public final class GroupScriptNotice {
    private GroupScriptNotice() {}

    public static void send(Ability ability, AbilityModifierAction action, GameEntity target) {
        var speaker = action.isTarget || ability.getOwner() == null ? target : ability.getOwner();
        var args = arguments(ability, action, speaker.getGroupId());
        if (args == null || speaker.getScene() == null) return;
        args.setSourceEntityId(speaker.getId()).setTargetEntityId(target.getId());
        Grasscutter.getLogger()
                .debug(
                        "Gadget {} (group {}, config {}) reports {} to group {}",
                        speaker.getId(),
                        speaker.getGroupId(),
                        speaker.getConfigId(),
                        action.sourceName,
                        args.getGroupId());
        speaker.getScene().getScriptManager().callEvent(args);
    }

    /** The event for the script, or null when it is not known which group is meant. */
    static ScriptArgs arguments(Ability ability, AbilityModifierAction action, int ownGroup) {
        if (action.sourceName == null || action.sourceName.isBlank()) return null;
        int group = 0;
        if (action.luaCallType == LuaCallType.FromGroup) {
            group = ownGroup;
        } else if (action.luaCallType == LuaCallType.SpecificGroup
                && action.callParamList != null
                && action.callParamList.length > 0) {
            group = action.callParamList[0];
        }
        // Group 0 would reach every loaded group.
        if (group <= 0) return null;

        var args = new ScriptArgs(group, EventType.EVENT_LUA_NOTIFY);
        args.setEventSource(action.sourceName);
        if (action.paramNum >= 1) args.setParam1((int) action.param1.get(ability));
        if (action.paramNum >= 2) args.setParam2((int) action.param2.get(ability));
        if (action.paramNum >= 3) args.setParam3((int) action.param3.get(ability));
        return args;
    }
}
