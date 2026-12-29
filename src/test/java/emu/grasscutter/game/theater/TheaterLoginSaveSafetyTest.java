package emu.grasscutter.game.theater;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.net.packet.BasePacket;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class TheaterLoginSaveSafetyTest {
    static final class FixturePlayer extends Player {
        int attemptedMedalWrites, saves;
        boolean rejectWrite, absentRecord;
        final List<String> packets=new ArrayList<>();
        @Override public boolean setToyMedals(int value){
            attemptedMedalWrites++;
            return !rejectWrite && super.setToyMedals(value);
        }
        @Override public void save(){saves++;}
        @Override public void sendPacket(BasePacket packet){packets.add(packet.getClass().getSimpleName());}
        @Override public TheaterRecord getTheaterRecord(){return absentRecord?null:super.getTheaterRecord();}
    }
    static FixturePlayer player(int balance){
        var p=new FixturePlayer();
        // Seed only the synthetic persisted property; actual upstream setToyMedals is used if called.
        p.getProperties().put(PlayerProperty.PROP_PLAYER_ROLE_COMBAT_COIN.getId(),balance);
        return p;
    }
    static void login(FixturePlayer p){
        new TheaterManager(p).onLogin();
        assertTrue(p.packets.contains("PacketRoleCombatDataNotify"));
    }
    static void preserve(FixturePlayer p,int balance,boolean marker){
        assertEquals(balance,p.getToyMedals());assertEquals(marker,p.getTheaterRecord().isMedalsReset());
        assertEquals(0,p.attemptedMedalWrites);assertEquals(0,p.saves);
    }
    @Test void earnedBalanceIsNeverErasedOnOrdinaryLogin(){
        var p=player(37);login(p);preserve(p,37,false);
    }
    @Test void historicalAmountAlsoRequiresSeparatelyReviewedOfflineMigration(){
        var p=player(10000);login(p);preserve(p,10000,false);
    }
    @Test void freshNaturalAccountStaysZeroWithoutInventingMigrationMarker(){
        var p=player(0);login(p);preserve(p,0,false);
    }
    @Test void previousMigrationMarkerAndBalanceStayUnchanged(){
        var p=player(123);p.getTheaterRecord().setMedalsReset(true);login(p);preserve(p,123,true);
    }
    @Test void existingClaimHistoryIsNotTouched(){
        var p=player(91);var record=p.getTheaterRecord();record.setSeason(32);
        record.getTakenFirstActs().add(1);login(p);preserve(p,91,false);
        assertEquals(32,record.getScheduleId());assertEquals(List.of(1),record.getTakenFirstActs());
    }
    @Test void rejectedPropertyWriteCannotMarkMigrationAsComplete(){
        var p=player(12);p.rejectWrite=true;login(p);preserve(p,12,false);
    }
    @Test void repeatLoginIsReadOnlyForBalanceAndMarker(){
        var p=player(10001);login(p);login(p);preserve(p,10001,false);
    }
    @Test void absentLegacyRecordDoesNotForceMigrationOrPreventEmptyRunNotify(){
        var p=player(45);p.absentRecord=true;login(p);
        assertEquals(45,p.getToyMedals());assertEquals(0,p.attemptedMedalWrites);assertEquals(0,p.saves);
    }
}
