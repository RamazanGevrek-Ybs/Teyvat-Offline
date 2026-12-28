package emu.grasscutter.game.ability;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.entity.EntityTeam;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.player.TeamManager;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

/** Team-scoped lunar predicates must distinguish an absent value from a reported zero. */
@ExtendWith(ServerResourceFixture.class)
final class ColumbinaTeamGlobalValueTest {
    private EntityTeam team;
    private EntityTeam local;
    private Ability ability;

    @BeforeEach
    void setUp() throws Exception {
        var player = blank(Player.class);
        var manager = new TeamManager(player);
        set(Player.class, player, "teamManager", manager);
        team = entity();
        manager.setEntity(team);
        local = entity();
        ability = blank(Ability.class);
        set(Ability.class, ability, "playerOwner", player);
    }

    @Test
    void spentDewCannotBeResurrectedByAnOlderLocalCopy() {
        for (String key :
                new String[] {ColumbinaMountainDew.ORDINARY_DEW, ColumbinaMountainDew.MOUNTAIN_DEW}) {
            local.getGlobalAbilityValues().put(key, 2f);
            team.getGlobalAbilityValues().put(key, 0f);
            assertTrue(matches(key, "Equal", 0), key);
            assertFalse(matches(key, "MoreThan", 0), key);
        }
    }

    @Test
    void anEndedFieldIsNotStillActiveOnThePreviousAvatar() {
        var field = "_ABILITY_Columbina_IsTeamInField";
        local.getGlobalAbilityValues().put(field, 1f);
        team.getGlobalAbilityValues().put(field, 0f);
        assertTrue(matches(field, "Equal", 0));
        assertFalse(matches(field, "MoreThan", 0));
    }

    @Test
    void anUnreportedTeamValueStillAllowsTheExistingLocalFallback() {
        var key = ColumbinaMountainDew.ORDINARY_DEW;
        local.getGlobalAbilityValues().put(key, 2f);
        assertTrue(matches(key, "Equal", 2));
        team.getGlobalAbilityValues().put(key, 1f);
        assertTrue(matches(key, "Equal", 1));
    }

    @Test
    void ordinaryLocalPredicatesKeepTheirOwnValue() {
        local.getGlobalAbilityValues().put("UnrelatedLocal", 2f);
        team.getGlobalAbilityValues().put("UnrelatedLocal", 0f);
        assertTrue(matches("UnrelatedLocal", "Equal", 2));
        assertTrue(matches("Unreported", "Equal", 0));
    }

    private boolean matches(String key, String compare, int value) {
        return PredicateEvaluator.evaluate(
                Map.of("$type", "ByTargetGlobalValue", "target", "Self",
                       "key", key, "compareType", compare, "value", value),
                ability, local, local, null);
    }

    private static EntityTeam entity() throws Exception {
        var e = blank(EntityTeam.class);
        set(GameEntity.class, e, "globalAbilityValues", new ConcurrentHashMap<String, Float>());
        return e;
    }

    private static void set(Class<?> type, Object object, String name, Object value)
            throws Exception {
        var field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(object, value);
    }

    /** Avoid creating a live World or connecting to a database for these pure state tests. */
    @SuppressWarnings("unchecked")
    private static <T> T blank(Class<T> type) throws Exception {
        var field = Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return (T) ((Unsafe) field.get(null)).allocateInstance(type);
    }
}
