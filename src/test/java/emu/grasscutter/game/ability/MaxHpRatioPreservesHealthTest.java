package emu.grasscutter.game.ability;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.data.binout.AbilityModifier;
import emu.grasscutter.data.common.DynamicFloat;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.props.FightProperty;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.net.proto.SceneEntityInfoOuterClass.SceneEntityInfo;
import it.unimi.dsi.fastutil.ints.Int2FloatMap;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Shared non-avatar max-HP modifier path must not implicitly heal or resurrect the target. */
final class MaxHpRatioPreservesHealthTest {
    private static final String BUFF = "Synthetic_MaxHpRatio_Buff";
    private final TestEntity entity = new TestEntity();

    @AfterEach
    void clear() {
        AbilityMaxHpRatioHelper.clear(entity);
    }

    @Test
    void addingAndRemovingAMaxHpBonusNeverResurrectsAZeroHpTarget() {
        initialize(0f);
        var bonus = bonus();
        AbilityMaxHpRatioHelper.onModifierAdded(null, BUFF, bonus, entity);
        assertEquals(125f, entity.getFightProperty(FightProperty.FIGHT_PROP_MAX_HP));
        assertEquals(0f, entity.getFightProperty(FightProperty.FIGHT_PROP_CUR_HP));
        AbilityMaxHpRatioHelper.onModifierRemoved(BUFF, bonus, entity, 0);
        assertEquals(100f, entity.getFightProperty(FightProperty.FIGHT_PROP_MAX_HP));
        assertEquals(0f, entity.getFightProperty(FightProperty.FIGHT_PROP_CUR_HP));
    }

    @Test
    void removingABonusAfterHpReachesZeroDoesNotRestoreHealth() {
        initialize(100f);
        var bonus = bonus();
        AbilityMaxHpRatioHelper.onModifierAdded(null, BUFF, bonus, entity);
        entity.setFightProperty(FightProperty.FIGHT_PROP_CUR_HP, 0f);
        AbilityMaxHpRatioHelper.onModifierRemoved(BUFF, bonus, entity, 0);
        assertEquals(100f, entity.getFightProperty(FightProperty.FIGHT_PROP_MAX_HP));
        assertEquals(0f, entity.getFightProperty(FightProperty.FIGHT_PROP_CUR_HP));
    }

    @Test
    void aLivingTargetsHealthFractionStillSurvivesBothUpdates() {
        initialize(40f);
        var bonus = bonus();
        AbilityMaxHpRatioHelper.onModifierAdded(null, BUFF, bonus, entity);
        assertEquals(125f, entity.getFightProperty(FightProperty.FIGHT_PROP_MAX_HP));
        assertEquals(50f, entity.getFightProperty(FightProperty.FIGHT_PROP_CUR_HP), 0.001f);
        AbilityMaxHpRatioHelper.onModifierRemoved(BUFF, bonus, entity, 0);
        assertEquals(100f, entity.getFightProperty(FightProperty.FIGHT_PROP_MAX_HP));
        assertEquals(40f, entity.getFightProperty(FightProperty.FIGHT_PROP_CUR_HP), 0.001f);
    }

    private void initialize(float hp) {
        entity.setFightProperty(FightProperty.FIGHT_PROP_BASE_HP, 100f);
        entity.setFightProperty(FightProperty.FIGHT_PROP_MAX_HP, 100f);
        entity.setFightProperty(FightProperty.FIGHT_PROP_CUR_HP, hp);
    }

    private static AbilityModifier bonus() {
        var data = new AbilityModifier();
        data.properties = new AbilityModifier.AbilityModifierProperty();
        data.properties.Actor_MaxHPRatio = new DynamicFloat(0.25f);
        return data;
    }

    private static final class TestEntity extends GameEntity {
        private final Int2FloatMap props = new Int2FloatOpenHashMap();

        TestEntity() {
            super(null);
            setId(987615);
        }

        @Override
        public void initAbilities() {}

        @Override
        public int getEntityTypeId() { return 0; }

        @Override
        public Int2FloatMap getFightProperties() { return props; }

        @Override
        public Position getPosition() { return new Position(); }

        @Override
        public Position getRotation() { return new Position(); }

        @Override
        public SceneEntityInfo toProto() { return SceneEntityInfo.getDefaultInstance(); }
    }
}
