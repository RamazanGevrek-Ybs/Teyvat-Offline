package emu.grasscutter.game.theater;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.data.excels.theater.RoleCombatExtraLevelTargetData;
import emu.grasscutter.game.theater.TheaterFights.Mode;
import java.util.List;
import org.junit.jupiter.api.Test;

class TheaterWavesTest {
    private static final List<Integer> CROWD = List.of(1, 2, 3, 4);

    @Test
    void aNormalActEndsWithTheLastWave() {
        var waves = new TheaterWaves(Mode.ALL, List.of(CROWD, List.of(5)), 0);
        assertEquals(5, waves.total());
        waves.next();
        assertFalse(waves.isDue(1, 0));
        assertTrue(waves.isDue(0, 0));
        waves.next();
        assertFalse(waves.isDue(0, 0));
    }

    @Test
    void enemiesKeepComing() {
        var waves = new TheaterWaves(Mode.HOLD, List.of(CROWD, List.of(5)), 0);
        waves.next();
        assertTrue(waves.isDue(1, 0));
        assertEquals(1, waves.next().size());
        assertFalse(waves.isDue(1, 0));
        assertTrue(waves.isDue(0, 0));
        assertEquals(CROWD, waves.next().others());
    }

    @Test
    void strongEnemiesAreTheBounties() {
        var waves = new TheaterWaves(Mode.BOUNTY, List.of(CROWD, List.of(5), List.of(6, 7)), 0);
        assertEquals(3, waves.bounties());
        assertEquals(List.of(5), waves.next().bounties());
        assertFalse(waves.isDue(0, 1));
        assertTrue(waves.isDue(4, 0));

        assertEquals(3, new TheaterWaves(Mode.BOUNTY, List.of(CROWD, CROWD), 0).bounties());
        assertEquals(
                4,
                new TheaterWaves(Mode.BOUNTY, List.of(List.of(1, 2), List.of(3, 4)), 0)
                        .bounties());
    }

    private static RoleCombatExtraLevelTargetData target(String type, String params) {
        return new Gson()
                .fromJson(
                        "{\"type\":\"" + type + "\",\"descParamList\":[" + params + "]}",
                        RoleCombatExtraLevelTargetData.class);
    }

    @Test
    void targetsAreCounted() {
        var swirl = target("TRIGGER_ELEMENT_REACTION", "\"{1,10}\",\"2\",\"\"");
        var life = target("KEEP_TEAM_HP", "\"30\",\"\",\"\"");
        var guard = target("PROTECT_TARGET_HP_REMAIN", "\"35\",\"\",\"\"");
        var kills = target("KILL_MONSTER", "\"{}\",\"9\",\"\"");
        var targets = new TheaterTargets(List.of(swirl, life, guard, kills));
        assertEquals(3, targets.abilities().size());
        assertEquals(0.3f, targets.values().get("SGV_RoleCombat_Bonus_SustainHP"));
        assertEquals(9, targets.kills());

        targets.count(TheaterTargets.CALL + "Trigger_Element", 1);
        assertFalse(targets.isReached(swirl, 0, 0, 100));
        targets.count(TheaterTargets.CALL + "Trigger_Element", 10);
        assertTrue(targets.isReached(swirl, 0, 0, 100));
        assertTrue(targets.isReached(life, 0, 0, 100));
        targets.count(TheaterTargets.CALL + "Avatar_HP_Keep", 0);
        assertFalse(targets.isReached(life, 0, 0, 100));
        assertTrue(targets.isReached(guard, 0, 0, 35));
        assertFalse(targets.isReached(guard, 0, 0, 34));
        assertTrue(targets.isReached(kills, 0, 9, 0));
    }
}
