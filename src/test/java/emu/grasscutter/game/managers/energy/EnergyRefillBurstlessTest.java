package emu.grasscutter.game.managers.energy;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.avatar.AvatarSkillDepotData;
import emu.grasscutter.game.avatar.Avatar;
import emu.grasscutter.game.entity.EntityAvatar;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.player.TeamManager;
import emu.grasscutter.net.proto.PropChangeReasonOuterClass.PropChangeReason;
import emu.grasscutter.utils.JsonUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

/** Quest/team refills tolerate legitimate avatars without a burst (e.g. some trial avatars). */
@ExtendWith(ServerResourceFixture.class)
final class EnergyRefillBurstlessTest {
    private TeamManager team;
    private EnergyManager energy;
    private static final PropChangeReason REASON =
            PropChangeReason.PropChangeReason_PROP_CHANGE_GM;

    @BeforeEach
    void setup() throws Exception {
        var player = blank(Player.class);
        team = new TeamManager(player);
        set(Player.class, player, "teamManager", team);
        energy = new EnergyManager(player);
    }

    @Test
    void activeBurstlessAvatarWithADepotDoesNotThrow() throws Exception {
        var entity = recording("{id:11701,elementType:'None'}");
        team.getActiveTeam().add(entity);
        assertFalse(energy.refillActiveEnergy());
        assertEquals(0, entity.refills);
    }

    @Test
    void activeAvatarWithoutAResolvedDepotDoesNotThrow() throws Exception {
        var entity = recording("null");
        team.getActiveTeam().add(entity);
        assertFalse(energy.refillActiveEnergy());
        assertEquals(0, entity.refills);
    }

    @Test
    void teamRefillSkipsBurstlessMemberAndStillReachesFollowingMember() throws Exception {
        var missing = recording("{id:11701,elementType:'None'}");
        var ordinary = recording("{elementType:'Water',energySkillData:{costElemVal:60}}");
        team.getActiveTeam().add(missing);
        team.getActiveTeam().add(ordinary);
        energy.refillTeamEnergy(REASON, true);
        assertEquals(0, missing.refills);
        assertEquals(1, ordinary.refills);
        assertEquals(60f, ordinary.amount);
        assertEquals(REASON, ordinary.reason);
        assertTrue(ordinary.flat);
    }

    @Test
    void ordinaryActiveRefillStillUsesTheConfiguredBurstCost() throws Exception {
        var ordinary = recording("{elementType:'Water',energySkillData:{costElemVal:60}}");
        team.getActiveTeam().add(ordinary);
        assertTrue(energy.refillActiveEnergy());
        assertEquals(1, ordinary.refills);
        assertEquals(60f, ordinary.amount);
    }

    private static RecordingEntity recording(String json) throws Exception {
        var depot = JsonUtils.decode(json, AvatarSkillDepotData.class);
        var avatar = new Avatar() {
            @Override
            public AvatarSkillDepotData getSkillDepot() { return depot; }
        };
        var entity = blank(RecordingEntity.class);
        set(EntityAvatar.class, entity, "avatar", avatar);
        return entity;
    }

    private static final class RecordingEntity extends EntityAvatar {
        int refills;
        float amount;
        PropChangeReason reason;
        boolean flat;

        private RecordingEntity() { super(null); }

        @Override
        public boolean addEnergy(float amount) {
            this.refills++;
            this.amount = amount;
            return true;
        }

        @Override
        public void addEnergy(float amount, PropChangeReason reason, boolean isFlat) {
            this.refills++;
            this.amount = amount;
            this.reason = reason;
            this.flat = isFlat;
        }
    }

    private static void set(Class<?> type, Object object, String name, Object value) throws Exception {
        var field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(object, value);
    }

    @SuppressWarnings("unchecked")
    private static <T> T blank(Class<T> type) throws Exception {
        var field = Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return (T) ((Unsafe) field.get(null)).allocateInstance(type);
    }
}
