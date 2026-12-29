package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import java.util.List;
import lombok.Getter;

/** One difficulty of a season: how many acts it has and where their fights come from. */
@Getter
@ResourceType(name = "RoleCombatDifficultyExcelConfigData.json")
public class RoleCombatDifficultyData extends GameResource {
    private int difficultyId;
    private int difficultyLevel;
    private int poolId;

    /** The Arcana challenges of the hardest difficulty, 0 in all others. */
    private int hardPoolId;

    private int minAvatarLevel;

    @SerializedName("bossMaxRoomNumber")
    private int actCount;

    /** The characters of the main cast that have to be chosen beside the opening characters. */
    @SerializedName("difficultyIdelConfig")
    private int minCast;

    /** Fantastical Flowers at the start, and more for every character beyond the minimum. */
    @SerializedName("NBCAHEEOOGJ")
    private int startCoins;

    @SerializedName("GANMEMNPPFA")
    private int extraCastCoins;

    /** At most so many characters beyond the minimum, each worth so many blessing levels. */
    @SerializedName("canInvitePoolAdd")
    private int maxExtraCast;

    @SerializedName("LOKHCNHAMPI")
    private int extraCastLevels;

    /** The brilliant blessings of the season; none in the first two. */
    @SerializedName("MPFMAKCBDPD")
    private List<Integer> buildGroups = List.of();

    /** How many characters are offered after an act and by a companion event. */
    @SerializedName("IPNGCOCMHIK")
    private int candidateCount;

    /** Seems to be how often the events can be drawn again. */
    @SerializedName("APHLFCDLKJI")
    private int eventResets;

    @Override
    public int getId() {
        return difficultyId;
    }
}
