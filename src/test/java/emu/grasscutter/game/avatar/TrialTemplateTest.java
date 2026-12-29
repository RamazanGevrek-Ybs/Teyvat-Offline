package emu.grasscutter.game.avatar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

public class TrialTemplateTest {
    @Test
    void takesTheHighestTemplateBelowTheLevel() {
        var templates = List.of(1, 10, 20, 30, 40, 45, 55, 65, 75, 85);
        assertEquals(1, Avatar.trialTemplate(templates, 5));
        assertEquals(40, Avatar.trialTemplate(templates, 40));
        assertEquals(45, Avatar.trialTemplate(templates, 50));
        assertEquals(75, Avatar.trialTemplate(templates, 80));
        assertEquals(85, Avatar.trialTemplate(templates, 90));
    }

    @Test
    void replacesASubstatThatIsAlreadyTheMainStat() {
        assertEquals(List.of(20, 22, 6, 23), TrialBuilds.chooseSubstats(List.of(20, 22, 6, 23), 0));
        assertEquals(List.of(20, 22, 23, 28), TrialBuilds.chooseSubstats(List.of(20, 22, 6, 23), 6));
    }
}
