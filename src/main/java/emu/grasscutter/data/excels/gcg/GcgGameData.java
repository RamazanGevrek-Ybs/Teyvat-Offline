package emu.grasscutter.data.excels.gcg;

import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

/** The games against the server: which decks meet. */
@ResourceType(name = "GCGGameExcelConfigData.json")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public class GcgGameData extends GameResource {
    int id;
    /** The deck the player has to use; 0 for the own one. */
    int cardGroupId;

    int enemyCardGroupId;
    String initHand;
    /** AI plays with cards and dice, PVE is an adventure, see {@link #isAdventure}. */
    String gameType;

    int ruleId;

    /** The opponent has no cards; it announces its skills instead. */
    public boolean isAdventure() {
        return this.gameType != null && this.gameType.startsWith("PVE");
    }

    @Override
    public int getId() {
        return this.id;
    }
}
