package emu.grasscutter.scripts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ScriptLibGameTimeTest {
    @Test
    void theClockIsTheHourAndTheMinuteOfTheDay() {
        var time = ScriptLib.gameTimeTable(12 * 60 + 7);
        assertEquals(2, time.length());
        assertEquals(12, time.get(1).toint());
        assertEquals(727, time.get(2).toint());
    }
}
