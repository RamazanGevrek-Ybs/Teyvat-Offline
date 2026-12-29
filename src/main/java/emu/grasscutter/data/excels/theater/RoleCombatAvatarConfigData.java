package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import java.util.List;
import lombok.Getter;

/** The line-up of a season: elements, opening characters and special guests. */
@Getter
@ResourceType(name = "RoleCombatAvatarConfigExcelConfigData.json")
public class RoleCombatAvatarConfigData extends GameResource {
    private int avatarConfigId;
    private List<Integer> elementList = List.of();
    private List<Integer> buffAvatarList = List.of();
    /** For every opening character, in the same order, the one that is lent. */
    @SerializedName("GCLLBFHCLFK")
    private List<Integer> trialAvatarList = List.of();

    private List<Integer> inviteAvatarList = List.of();

    @Override
    public int getId() {
        return avatarConfigId;
    }
}
