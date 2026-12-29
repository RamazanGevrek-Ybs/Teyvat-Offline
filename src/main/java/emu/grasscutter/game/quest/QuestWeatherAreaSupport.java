package emu.grasscutter.game.quest;

import emu.grasscutter.data.excels.world.WeatherData;
import emu.grasscutter.game.props.ClimateType;

/** Validated forms of quest weather that the area/climate notification can represent. */
public final class QuestWeatherAreaSupport {
    private QuestWeatherAreaSupport() {}

    public static boolean hasDefinition(WeatherData data) {
        if (data == null) return false;
        // Preserve existing gadget-backed entries.
        if (data.getGadgetID() > 0) return true;

        // WeatherExcel also contains area/profile-only rows, with no gadget ID. Require their
        // explicit climate and nonblank profile rather than guessing a missing gadget or climate.
        return data.getGadgetID() == 0
                && data.getSceneID() > 0
                && data.getDefaultClimate() != null
                && data.getDefaultClimate() != ClimateType.CLIMATE_NONE
                && data.getProfileName() != null
                && !data.getProfileName().isBlank();
    }
}
