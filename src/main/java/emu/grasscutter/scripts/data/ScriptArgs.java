package emu.grasscutter.scripts.data;

import emu.grasscutter.game.player.Player;
import lombok.ToString;

@ToString
public class ScriptArgs {
    public int param1;
    public int param2;
    public int param3;
    public int source_eid; // Source entity
    public int target_eid;
    public int group_id;
    public String source; // source string, used for timers
    /** The same text under the name most scripts ask for; never nil, they join it into messages. */
    @ToString.Exclude
    public String source_name = "";

    /** The player behind the event, nil for scripts when none is known. */
    @ToString.Exclude
    public Integer uid;

    public int type; // lua event type, used by scripts and the ScriptManager

    // Server-only admission from the validated native worktop packet; never a wire field.
    @ToString.Exclude
    private emu.grasscutter.game.quest.SumeruWorktopProgressCompatibility.Admission sumeruWorktopAdmission;

    public ScriptArgs setSumeruWorktopAdmission(
            emu.grasscutter.game.quest.SumeruWorktopProgressCompatibility.Admission admission) {
        this.sumeruWorktopAdmission = admission;
        return this;
    }

    public emu.grasscutter.game.quest.SumeruWorktopProgressCompatibility.Admission
            getSumeruWorktopAdmission() {
        return sumeruWorktopAdmission;
    }

    public ScriptArgs(int groupId, int eventType) {
        this(groupId, eventType, 0, 0);
    }

    public ScriptArgs(int groupId, int eventType, int param1) {
        this(groupId, eventType, param1, 0);
    }

    public ScriptArgs(int groupId, int eventType, int param1, int param2) {
        this.group_id = groupId;
        this.type = eventType;
        this.param1 = param1;
        this.param2 = param2;
    }

    public int getParam1() {
        return param1;
    }

    public ScriptArgs setParam1(int param1) {
        this.param1 = param1;
        return this;
    }

    public int getParam2() {
        return param2;
    }

    public ScriptArgs setParam2(int param2) {
        this.param2 = param2;
        return this;
    }

    public int getParam3() {
        return param3;
    }

    public ScriptArgs setParam3(int param3) {
        this.param3 = param3;
        return this;
    }

    public int getSourceEntityId() {
        return source_eid;
    }

    public ScriptArgs setSourceEntityId(int source_eid) {
        this.source_eid = source_eid;
        return this;
    }

    public int getTargetEntityId() {
        return target_eid;
    }

    public ScriptArgs setTargetEntityId(int target_eid) {
        this.target_eid = target_eid;
        return this;
    }

    public String getEventSource() {
        return source;
    }

    public ScriptArgs setEventSource(String source) {
        this.source = source;
        this.source_name = source == null ? "" : source;
        return this;
    }

    public ScriptArgs setEventSource(int source) {
        return this.setEventSource(Integer.toString(source));
    }

    public ScriptArgs setPlayer(Player player) {
        this.uid = player == null ? null : player.getUid();
        return this;
    }

    public int getGroupId() {
        return group_id;
    }

    public ScriptArgs setGroupId(int group_id) {
        this.group_id = group_id;
        return this;
    }
}
