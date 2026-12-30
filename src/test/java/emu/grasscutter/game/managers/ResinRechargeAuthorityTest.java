package emu.grasscutter.game.managers;

import static org.junit.jupiter.api.Assertions.*;
import static emu.grasscutter.config.Configuration.GAME_OPTIONS;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.ResinChangeNotifyOuterClass.ResinChangeNotify;
import emu.grasscutter.plugin.PluginManager;
import emu.grasscutter.server.event.EventHandler;
import emu.grasscutter.server.event.HandlerPriority;
import emu.grasscutter.server.event.player.PlayerPropertyChangeEvent;
import emu.grasscutter.utils.Utils;
import java.lang.reflect.Field;
import java.util.function.Consumer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real accrual manager, real PlayerPropertyChangeEvent, and actual notification protobuf. */
@ExtendWith(ServerResourceFixture.class)
final class ResinRechargeAuthorityTest {
    static final PlayerProperty RESIN=PlayerProperty.PROP_PLAYER_RESIN;
    TestPlayers.TestPlayer player;
    Field pluginField;
    PluginManager previous;
    Consumer<PlayerPropertyChangeEvent> adjustment=e->{};
    int oldCap,oldTime;
    boolean oldUsage;
    @BeforeEach void setup() throws Exception {
        var options=GAME_OPTIONS.resinOptions;
        oldCap=options.cap;oldTime=options.rechargeTime;oldUsage=options.resinUsage;
        options.cap=200;options.rechargeTime=480;options.resinUsage=true;
        player=new TestPlayers.TestPlayer(TestPlayers.server(),998901);
        pluginField=Grasscutter.class.getDeclaredField("pluginManager");pluginField.setAccessible(true);
        previous=(PluginManager)pluginField.get(null);
        var manager=new PluginManager();pluginField.set(null,manager);
        new EventHandler<>(PlayerPropertyChangeEvent.class).priority(HandlerPriority.NORMAL)
                .listener(e->{if(e.getPlayer()==player&&e.getProperty()==RESIN)adjustment.accept(e);})
                .register(null);
    }
    @AfterEach void cleanup() throws Exception {
        pluginField.set(null,previous);
        var options=GAME_OPTIONS.resinOptions;
        options.cap=oldCap;options.rechargeTime=oldTime;options.resinUsage=oldUsage;
    }
    int due(int balance,int elapsedIntervals) {
        adjustment=e->{};
        assertTrue(player.setProperty(RESIN,balance));
        int firstDue=Utils.getCurrentSeconds()-(elapsedIntervals-1)*480-2;
        player.setNextResinRefresh(firstDue);
        player.sent.clear();
        return firstDue;
    }
    void notifyMatches(int amount,int timer)throws Exception {
        var packet=player.sent.stream().filter(p->p.getOpcode()==PacketOpcodes.ResinChangeNotify).toList().getLast();
        var proto=ResinChangeNotify.parseFrom(packet.getData());
        assertEquals(amount,proto.getCurValue());assertEquals(timer,proto.getNextAddTimestamp());
    }
    @Test void rejectedCapFillRetainsTimerAndLaterRetryCreditsExactlyOnce()throws Exception {
        int first=due(198,3);adjustment=PlayerPropertyChangeEvent::cancel;
        player.getResinManager().rechargeResin();
        assertEquals(198,player.getProperty(RESIN));assertEquals(first,player.getNextResinRefresh());
        adjustment=e->{};player.getResinManager().rechargeResin();
        assertEquals(200,player.getProperty(RESIN));assertEquals(0,player.getNextResinRefresh());
        notifyMatches(200,0);
        player.getResinManager().rechargeResin();assertEquals(200,player.getProperty(RESIN));
    }
    @Test void rejectedBelowCapPreservesAllElapsedIntervals(){
        int first=due(100,4);adjustment=PlayerPropertyChangeEvent::cancel;
        player.getResinManager().rechargeResin();
        assertEquals(100,player.getProperty(RESIN));assertEquals(first,player.getNextResinRefresh());
    }
    @Test void partialCapFillDoesNotDisableRechargeAndRetryConsumesRemainder()throws Exception {
        int first=due(196,4);adjustment=e->e.setNewValue(e.getOldValue()+1);
        player.getResinManager().rechargeResin();
        assertEquals(197,player.getProperty(RESIN));assertEquals(first+480,player.getNextResinRefresh());
        notifyMatches(197,first+480);
        adjustment=e->{};player.getResinManager().rechargeResin();
        assertEquals(200,player.getProperty(RESIN));assertEquals(0,player.getNextResinRefresh());
        notifyMatches(200,0);
    }
    @Test void successfulButUnchangedPropertyDoesNotSpendTime()throws Exception {
        int first=due(100,4);adjustment=e->e.setNewValue(e.getOldValue());
        player.getResinManager().rechargeResin();
        assertEquals(100,player.getProperty(RESIN));assertEquals(first,player.getNextResinRefresh());
        notifyMatches(100,first);
    }
    @Test void ordinaryOfflineAccrualPreservesTimerCadence()throws Exception {
        int first=due(100,4);
        player.getResinManager().rechargeResin();
        assertEquals(104,player.getProperty(RESIN));assertEquals(first+4*480,player.getNextResinRefresh());
        notifyMatches(104,first+4*480);
    }
    @Test void eventAdjustedAboveCapStopsNaturalRecharge()throws Exception {
        due(190,1);adjustment=e->e.setNewValue(203); // valid property range, above natural cap
        player.getResinManager().rechargeResin();
        assertEquals(203,player.getProperty(RESIN));assertEquals(0,player.getNextResinRefresh());
        notifyMatches(203,0);
    }

    @Test void rejectedResinAdditionCannotClearExistingTimer()throws Exception {
        int first=due(190,2);adjustment=PlayerPropertyChangeEvent::cancel;
        player.getResinManager().addResin(60);
        assertEquals(190,player.getProperty(RESIN));assertEquals(first,player.getNextResinRefresh());
        assertTrue(player.sent.stream().noneMatch(p->p.getOpcode()==PacketOpcodes.ResinChangeNotify));
    }
    @Test void reducedResinAdditionKeepsTimerAndActualNotify()throws Exception {
        int first=due(190,2);adjustment=e->e.setNewValue(195);
        player.getResinManager().addResin(60);
        assertEquals(195,player.getProperty(RESIN));assertEquals(first,player.getNextResinRefresh());
        notifyMatches(195,first);
    }
    @Test void ordinaryResinAdditionBelowCapKeepsTimer()throws Exception {
        int first=due(100,2);player.getResinManager().addResin(60);
        assertEquals(160,player.getProperty(RESIN));assertEquals(first,player.getNextResinRefresh());
        notifyMatches(160,first);
    }
    @Test void ordinaryResinAdditionAboveCapStopsNaturalTimer()throws Exception {
        due(190,2);player.getResinManager().addResin(60);
        assertEquals(250,player.getProperty(RESIN));assertEquals(0,player.getNextResinRefresh());
        notifyMatches(250,0);
    }
    @Test void upwardAdjustedResinAdditionStopsTimerUsingActualBalance()throws Exception {
        due(100,2);adjustment=e->e.setNewValue(203);
        player.getResinManager().addResin(60);
        assertEquals(203,player.getProperty(RESIN));assertEquals(0,player.getNextResinRefresh());
        notifyMatches(203,0);
    }
    @Test void propertyRangeRejectedGrantCannotClearTimer()throws Exception {
        int first=due(190,2);
        player.getResinManager().addResin(2000);
        assertEquals(190,player.getProperty(RESIN));assertEquals(first,player.getNextResinRefresh());
    }
}
