package emu.grasscutter.game.entity;

import static emu.grasscutter.config.Configuration.GAME_OPTIONS;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.avatar.AvatarSkillDepotData;
import emu.grasscutter.game.avatar.Avatar;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.FightProperty;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.PropChangeReasonOuterClass.PropChangeReason;
import emu.grasscutter.utils.JsonUtils;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

/** Actual gain methods and Avatar fight-property state; recording scene/save sinks only. */
@ExtendWith(ServerResourceFixture.class)
final class BurstlessAvatarEnergyGainTest {
    private static final PropChangeReason REASON=PropChangeReason.PropChangeReason_PROP_CHANGE_ABILITY;
    boolean old;
    @BeforeEach void enable(){old=GAME_OPTIONS.energyUsage;GAME_OPTIONS.energyUsage=true;}
    @AfterEach void restore(){GAME_OPTIONS.energyUsage=old;}
    static <T> T allocate(Class<T> type) throws Exception {
        var f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);
        return type.cast(((Unsafe)f.get(null)).allocateInstance(type));
    }
    static class SceneSink extends Scene {
        int packets;
        SceneSink(){super(null,null);}
        @Override public void broadcastPacket(BasePacket p){packets++;}
    }
    static class AvatarSink extends Avatar {
        final AvatarSkillDepotData depot;
        final Player player;
        int saves;
        AvatarSink(String json,Player owner){super();depot=JsonUtils.decode(json,AvatarSkillDepotData.class);player=owner;}
        @Override public AvatarSkillDepotData getSkillDepot(){return depot;}
        @Override public Player getPlayer(){return player;}
        @Override public void save(){saves++;}
    }
    static final class Fixture {
        final Player player=new Player();
        final AvatarSink avatar;
        final EntityAvatar entity=allocate(EntityAvatar.class);
        final SceneSink scene=allocate(SceneSink.class);
        Fixture(String json) throws Exception {
            avatar=new AvatarSink(json,player);
            var f=EntityAvatar.class.getDeclaredField("avatar");f.setAccessible(true);f.set(entity,avatar);
            f=GameEntity.class.getDeclaredField("scene");f.setAccessible(true);f.set(entity,scene);
        }
        void assertNoGain(){
            assertAll(
                ()->assertFalse(entity.addEnergy(5f)),
                ()->assertDoesNotThrow(()->entity.addEnergy(5f,REASON)),
                ()->assertDoesNotThrow(()->entity.addEnergy(5f,REASON,true)),
                ()->assertDoesNotThrow(()->entity.addAbilityEnergy(5f)),
                ()->assertTrue(avatar.getFightProperties().isEmpty()),
                ()->assertEquals(0,avatar.saves),
                ()->assertEquals(0,scene.packets));
        }
    }
    @Test void missingDepotDoesNotThrowForAnyGainPath() throws Exception {
        new Fixture("null").assertNoGain();
    }
    @Test void noBurstSkillDoesNotCreateWindOrElementEnergy() throws Exception {
        new Fixture("{id:11701,elementType:'None'}").assertNoGain();
        new Fixture("{id:11702,elementType:'Fire'}").assertNoGain();
    }
    @Test void validElementalGainStillUpdatesAndCapsActualState() throws Exception {
        var f=new Fixture("{id:11703,elementType:'Fire',energySkillData:{costElemVal:60}}");
        var cur=FightProperty.FIGHT_PROP_CUR_FIRE_ENERGY;
        var max=FightProperty.FIGHT_PROP_MAX_FIRE_ENERGY;
        f.avatar.setFightProperty(cur,10f);f.avatar.setFightProperty(max,60f);
        assertTrue(f.entity.addEnergy(5f));
        assertEquals(15f,f.avatar.getFightProperty(cur));
        f.entity.addEnergy(10f,REASON,true);
        assertEquals(25f,f.avatar.getFightProperty(cur));
        f.entity.addAbilityEnergy(40f);
        assertEquals(60f,f.avatar.getFightProperty(cur));
        assertFalse(f.entity.addEnergy(1f));
        assertEquals(3,f.avatar.saves);
        assertTrue(f.scene.packets>=3);
    }
    @Test void specialAbilityGainIsStillExcluded() throws Exception {
        var f=new Fixture("{id:11704,elementType:'Fire',energySkillData:{costElemVal:60,specialEnergyMin:1}}");
        f.avatar.setFightProperty(FightProperty.FIGHT_PROP_CUR_FIRE_ENERGY,10f);
        f.avatar.setFightProperty(FightProperty.FIGHT_PROP_MAX_FIRE_ENERGY,60f);
        f.entity.addAbilityEnergy(5f);
        assertEquals(10f,f.avatar.getFightProperty(FightProperty.FIGHT_PROP_CUR_FIRE_ENERGY));
        assertEquals(0,f.avatar.saves);assertEquals(0,f.scene.packets);
    }
}
