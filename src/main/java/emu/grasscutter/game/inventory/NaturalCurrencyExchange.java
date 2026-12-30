package emu.grasscutter.game.inventory;

import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.server.event.player.PlayerPropertyChangeEvent;
import emu.grasscutter.server.packet.send.PacketPlayerPropChangeNotify;
import emu.grasscutter.server.packet.send.PacketPlayerPropNotify;

/** Exact, paid 1:1 offline conversion. Never accept independently supplied credit. */
public final class NaturalCurrencyExchange {
    private NaturalCurrencyExchange() {}

    public static boolean exchange(Player player, int cost, int credit) {
        if (!NaturalProfilePolicy.enabled() || player == null || cost <= 0 || credit != cost) {
            return false;
        }
        synchronized (player.getInventory()) {
            synchronized (player.offlineWelkinWriteLock()) {
                var crystal = PlayerProperty.PROP_PLAYER_MCOIN;
                var primo = PlayerProperty.PROP_PLAYER_HCOIN;
                int oldCrystals = player.getCrystals();
                int oldPrimos = player.getPrimogems();
                long nextCrystals = (long) oldCrystals - cost;
                long nextPrimos = (long) oldPrimos + cost;
                if (oldCrystals < cost || oldPrimos < 0 || nextCrystals < 0
                        || nextCrystals < player.getPropertyMin(crystal)
                        || nextCrystals > player.getPropertyMax(crystal)
                        || nextPrimos < player.getPropertyMin(primo)
                        || nextPrimos > player.getPropertyMax(primo)) {
                    return false;
                }
                // Use the native property change events before either balance is modified.
                // A veto or adjusted transfer aborts both; never try a compensating credit.
                if (!approved(player, crystal, oldCrystals, (int) nextCrystals)
                        || !approved(player, primo, oldPrimos, (int) nextPrimos)
                        || player.getCrystals() != oldCrystals || player.getPrimogems() != oldPrimos) {
                    return false;
                }
                player.getProperties().put(crystal.getId(), (int) nextCrystals);
                player.getProperties().put(primo.getId(), (int) nextPrimos);
                player.save();
                player.sendPacket(new PacketPlayerPropNotify(player, crystal));
                player.sendPacket(new PacketPlayerPropChangeNotify(player, crystal, -cost));
                player.sendPacket(new PacketPlayerPropNotify(player, primo));
                player.sendPacket(new PacketPlayerPropChangeNotify(player, primo, cost));
                return true;
            }
        }
    }

    private static boolean approved(Player player, PlayerProperty prop, int oldValue, int nextValue) {
        var event = new PlayerPropertyChangeEvent(player, prop, oldValue, nextValue);
        return event.call() && event.getProperty() == prop && event.getNewValue() == nextValue;
    }
}
