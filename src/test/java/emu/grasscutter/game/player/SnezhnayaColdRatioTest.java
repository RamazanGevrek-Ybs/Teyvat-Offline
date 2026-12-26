package emu.grasscutter.game.player;

import static org.junit.jupiter.api.Assertions.assertEquals;

import emu.grasscutter.data.binout.AbilityData;
import emu.grasscutter.utils.JsonUtils;
import java.util.List;
import org.junit.jupiter.api.Test;

class SnezhnayaColdRatioTest {
    private static final AbilityData ABILITY =
            JsonUtils.decode(
                            """
                            {"abilityName": "Cold", "modifiers": {
                              "Breath": {},
                              "Fire": {"modifierMixins": [{"$type": "DKNKIHOPIFC", "ratio": -0.2}]},
                              "Wet": {"modifierMixins": [{"$type": "DKNKIHOPIFC", "ratio": 0.2}]},
                              "Swim": {"modifierMixins": [{"$type": "DKNKIHOPIFC", "ratio": 1.8}]},
                              "Warm": {"modifierMixins": [{"$type": "DKNKIHOPIFC", "ratio": -999}]}}}
                            """,
                            AbilityData.class);

    private static float ratio(Integer... localIds) {
        return SnezhnayaFrigid.coldRatio(ABILITY, List.of(localIds), 2);
    }

    /** The client's file has two modifiers more than the resource pack's, so its ids are higher. */
    @Test
    void theStateOfTheCharacterChangesHowFastItGetsCold() {
        assertEquals(1f, ratio(), 0.001f);
        assertEquals(1f, ratio(2), 0.001f);
        assertEquals(0.8f, ratio(3), 0.001f);
        assertEquals(1.2f, ratio(4), 0.001f);
        assertEquals(3f, ratio(4, 5), 0.001f);
        assertEquals(0f, ratio(6), 0.001f);
        assertEquals(1f, ratio(40), 0.001f);
    }
}
