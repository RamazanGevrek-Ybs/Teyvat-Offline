package emu.grasscutter.game.managers;

import static emu.grasscutter.config.Configuration.GAME_OPTIONS;

import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.player.*;
import emu.grasscutter.game.props.*;
import emu.grasscutter.net.proto.RetcodeOuterClass;
import emu.grasscutter.server.packet.send.*;
import emu.grasscutter.utils.Utils;

public class ResinManager extends BasePlayerManager {
    public static final int MAX_RESIN_BUYING_COUNT = 15;

    /** Official client UI hardcodes a daily max of 6; clamp notify so the button stays usable. */
    public static final int CLIENT_RESIN_BUY_CAP = 6;

    private static int dailyPurchaseLimit() {
        return emu.grasscutter.config.NaturalProfilePolicy.enabled()
                ? CLIENT_RESIN_BUY_CAP : MAX_RESIN_BUYING_COUNT;
    }

    public static final int AMOUNT_TO_ADD = 60;
    public static final int[] HCOIN_NUM_TO_BUY_RESIN =
            new int[] {50, 100, 100, 150, 200, 200, 200, 200, 200, 200, 200, 200, 200, 200, 200};

    public ResinManager(Player player) {
        super(player);
    }

    /********************
     * Change resin.
     ********************/
    public synchronized boolean useResin(int amount) {
        // Check if resin enabled.
        if (!GAME_OPTIONS.resinOptions.resinUsage) {
            return true;
        }

        int currentResin = this.player.getProperty(PlayerProperty.PROP_PLAYER_RESIN);

        // Check if the player has sufficient resin.
        if (currentResin < amount) {
            return false;
        }

        // Deduct the resin from the player.
        int newResin = currentResin - amount;
        if (!this.player.setProperty(PlayerProperty.PROP_PLAYER_RESIN, newResin)) return false;
        newResin = this.player.getProperty(PlayerProperty.PROP_PLAYER_RESIN);

        // Check if this has taken the player under the recharge cap,
        // starting the recharging process.
        if (this.player.getNextResinRefresh() == 0 && newResin < GAME_OPTIONS.resinOptions.cap) {
            int currentTime = Utils.getCurrentSeconds();
            this.player.setNextResinRefresh(currentTime + GAME_OPTIONS.resinOptions.rechargeTime);
        }

        // Send packets.
        this.player.sendPacket(new PacketResinChangeNotify(this.player));

        // Battle Pass trigger
        // An optional battle-pass failure must not make an already-paid claim retryable.
        try {
            var battlePass = this.player.getBattlePassManager();
            int spent = currentResin - newResin;
            if (battlePass != null && spent > 0) {
                battlePass.triggerMission(WatcherTriggerType.TRIGGER_COST_MATERIAL, 106, spent);
            }
        } catch (RuntimeException e) {
            emu.grasscutter.Grasscutter.getLogger()
                    .warn(
                            "Resin payment succeeded but battle-pass bookkeeping failed uid={}",
                            player.getUid(),
                            e);
        }

        return true;
    }

    public synchronized boolean useCondensedResin(int amount) {
        // Don't deduct if resin disabled.
        if (!GAME_OPTIONS.resinOptions.resinUsage) return true;
        return this.player.getInventory().payItem(220007, amount);
    }

    public synchronized void addResin(int amount) {
        // Check if resin enabled.
        if (!GAME_OPTIONS.resinOptions.resinUsage) {
            return;
        }

        // Add resin.
        int currentResin = this.player.getProperty(PlayerProperty.PROP_PLAYER_RESIN);
        int newResin = currentResin + amount;
        // A property event may reject or adjust the grant. Use the credited value, not the
        // requested amount, so a rejected or reduced grant cannot strand resin below the cap.
        if (!this.player.setProperty(PlayerProperty.PROP_PLAYER_RESIN, newResin)) return;
        newResin = this.player.getProperty(PlayerProperty.PROP_PLAYER_RESIN);

        // Stop recharging if player is now at or over the cap.
        if (newResin >= GAME_OPTIONS.resinOptions.cap) {
            this.player.setNextResinRefresh(0);
        }

        // Send packets.
        this.player.sendPacket(new PacketResinChangeNotify(this.player));
    }

    /********************
     * Recharge resin.
     ********************/
    public synchronized void rechargeResin() {
        // Check if resin enabled.
        if (!GAME_OPTIONS.resinOptions.resinUsage) {
            return;
        }

        int currentResin = this.player.getProperty(PlayerProperty.PROP_PLAYER_RESIN);
        int currentTime = Utils.getCurrentSeconds();

        // Make sure we are currently in "recharging mode".
        // This is denoted by Player.nextResinRefresh being greater than 0.
        if (this.player.getNextResinRefresh() <= 0) {
            return;
        }

        // A saved timer can outlive a cap change or a direct adjustment to the balance.
        if (currentResin >= GAME_OPTIONS.resinOptions.cap) {
            this.player.setNextResinRefresh(0);
            this.player.sendPacket(new PacketResinChangeNotify(this.player));
            return;
        }

        // Determine if we actually need to recharge yet.
        if (currentTime < this.player.getNextResinRefresh()) {
            return;
        }

        // Calculate how much resin we need to refill and update player.
        // Note that this can be more than one in case the player
        // logged off with uncapped resin and is now logging in again.
        int recharge =
                1
                        + (int)
                                ((currentTime - this.player.getNextResinRefresh())
                                        / GAME_OPTIONS.resinOptions.rechargeTime);
        int newResin = Math.min(GAME_OPTIONS.resinOptions.cap, currentResin + recharge);
        // PlayerPropertyChangeEvent may reject or adjust this write. Consume elapsed
        // recharge intervals only for resin actually credited; never erase offline accrual
        // based on a requested (but uncommitted) cap value.
        if (!this.player.setProperty(PlayerProperty.PROP_PLAYER_RESIN, newResin)) return;
        int creditedResin = this.player.getProperty(PlayerProperty.PROP_PLAYER_RESIN);
        int resinChange = Math.max(0, Math.min(recharge, creditedResin - currentResin));

        // Calculate next recharge time from the actual persisted balance.
        if (creditedResin >= GAME_OPTIONS.resinOptions.cap) {
            this.player.setNextResinRefresh(0);
        } else if (resinChange > 0) {
            int nextRecharge =
                    this.player.getNextResinRefresh()
                            + resinChange * GAME_OPTIONS.resinOptions.rechargeTime;
            this.player.setNextResinRefresh(nextRecharge);
        }

        // Send packets.
        this.player.sendPacket(new PacketResinChangeNotify(this.player));
    }

    /********************
     * Player login.
     ********************/
    public synchronized void onPlayerLogin() {
        // If resin usage is disabled, set resin to cap.
        if (!GAME_OPTIONS.resinOptions.resinUsage) {
            this.player.setProperty(
                    PlayerProperty.PROP_PLAYER_RESIN, GAME_OPTIONS.resinOptions.cap);
            this.player.setNextResinRefresh(0);
        }

        // In case server administrators change the resin cap while players are capped,
        // we need to restart recharging here.
        int currentResin = this.player.getProperty(PlayerProperty.PROP_PLAYER_RESIN);
        int currentTime = Utils.getCurrentSeconds();

        if (currentResin < GAME_OPTIONS.resinOptions.cap
                && this.player.getNextResinRefresh() == 0) {
            this.player.setNextResinRefresh(currentTime + GAME_OPTIONS.resinOptions.rechargeTime);
        } else if (currentResin >= GAME_OPTIONS.resinOptions.cap) {
            this.player.setNextResinRefresh(0);
        }

        // Keep map/HUD resin visible (stacks with abyss floor banner).
        this.player.getOpenStates().put(45, 1);
        this.player.sendPacket(new PacketOpenStateChangeNotify(45, 1));
        this.player.sendPacket(new PacketResinChangeNotify(this.player));
    }

    /** Re-assert resin open-state + value (e.g. when opening the map). */
    public synchronized void refreshClientResinUi() {
        this.player.getOpenStates().put(45, 1);
        this.player.sendPacket(new PacketOpenStateChangeNotify(45, 1));
        this.player.sendPacket(new PacketResinChangeNotify(this.player));
        this.player.sendPacket(
                new PacketPlayerPropNotify(this.player, PlayerProperty.PROP_PLAYER_RESIN));
    }

    public synchronized int buy() {
        if (emu.grasscutter.config.NaturalProfilePolicy.enabled()) return buyNatural();
        if (!GAME_OPTIONS.resinOptions.resinUsage) {
            return RetcodeOuterClass.Retcode.RET_RESIN_OPENSTATE_OFF_VALUE;
        }

        if (this.player.getResinBuyCount() >= dailyPurchaseLimit()) {
            return RetcodeOuterClass.Retcode.RET_RESIN_BOUGHT_COUNT_EXCEEDED_VALUE;
        }

        var res =
                this.player
                        .getInventory()
                        .payItem(201, HCOIN_NUM_TO_BUY_RESIN[this.player.getResinBuyCount()]);
        if (!res) {
            return RetcodeOuterClass.Retcode.RET_HCOIN_NOT_ENOUGH_VALUE;
        }

        this.player.setResinBuyCount(this.player.getResinBuyCount() + 1);
        this.player.setProperty(PlayerProperty.PROP_PLAYER_WAIT_SUB_HCOIN, 0);
        this.addResin(AMOUNT_TO_ADD);
        this.player.sendPacket(
                new PacketItemAddHintNotify(
                        new GameItem(106, AMOUNT_TO_ADD), ActionReason.BuyResin));

        return 0;
    }

    /** Natural purchase: preflight both exact property changes before charging or consuming a buy. */
    private int buyNatural() {
        var retOff = RetcodeOuterClass.Retcode.RET_RESIN_OPENSTATE_OFF_VALUE;
        if (!GAME_OPTIONS.resinOptions.resinUsage) return retOff;
        // Reject an exhausted count before accessing the inventory, as in the original path.
        int initialCount = player.getResinBuyCount();
        if (initialCount < 0 || initialCount >= dailyPurchaseLimit())
            return RetcodeOuterClass.Retcode.RET_RESIN_BOUGHT_COUNT_EXCEEDED_VALUE;
        synchronized (player.getInventory()) {
            synchronized (player.offlineWelkinWriteLock()) {
                int used = player.getResinBuyCount();
                if (used < 0 || used >= dailyPurchaseLimit())
                    return RetcodeOuterClass.Retcode.RET_RESIN_BOUGHT_COUNT_EXCEEDED_VALUE;
                int cost = HCOIN_NUM_TO_BUY_RESIN[used];
                var resin = PlayerProperty.PROP_PLAYER_RESIN;
                var primo = PlayerProperty.PROP_PLAYER_HCOIN;
                int beforeResin = player.getProperty(resin);
                int beforePrimo = player.getPrimogems();
                long afterResin = (long) beforeResin + AMOUNT_TO_ADD;
                int afterPrimo = beforePrimo - cost;
                if (beforeResin < 0 || afterResin > player.getPropertyMax(resin))
                    return RetcodeOuterClass.Retcode.RET_RESIN_EXCEED_LIMIT_VALUE;
                if (beforePrimo < cost)
                    return RetcodeOuterClass.Retcode.RET_HCOIN_NOT_ENOUGH_VALUE;
                if (!approvedExactPurchaseChange(primo, beforePrimo, afterPrimo)
                        || !approvedExactPurchaseChange(resin, beforeResin, (int) afterResin)
                        || player.getPrimogems() != beforePrimo
                        || player.getProperty(resin) != beforeResin
                        || player.getResinBuyCount() != used)
                    return RetcodeOuterClass.Retcode.RET_RESIN_GAIN_FAILED_VALUE;

                // Neither property event can fail after one balance changes. No compensating
                // credit is issued; both approved values and the count are staged together.
                player.getProperties().put(primo.getId(), afterPrimo);
                player.getProperties().put(resin.getId(), (int) afterResin);
                player.setResinBuyCount(used + 1);
                if (afterResin >= GAME_OPTIONS.resinOptions.cap) player.setNextResinRefresh(0);
                player.setProperty(PlayerProperty.PROP_PLAYER_WAIT_SUB_HCOIN, 0);
                player.save();
                player.sendPacket(new PacketPlayerPropNotify(player, primo));
                player.sendPacket(new PacketPlayerPropChangeNotify(player, primo, -cost));
                player.sendPacket(new PacketPlayerPropNotify(player, resin));
                player.sendPacket(new PacketPlayerPropChangeNotify(player, resin, AMOUNT_TO_ADD));
                player.sendPacket(new PacketResinChangeNotify(player));
                player.sendPacket(new PacketItemAddHintNotify(
                        new GameItem(106, AMOUNT_TO_ADD), ActionReason.BuyResin));
                return RetcodeOuterClass.Retcode.RET_SUCC_VALUE;
            }
        }
    }

    private boolean approvedExactPurchaseChange(PlayerProperty property, int previous, int next) {
        var event = new emu.grasscutter.server.event.player.PlayerPropertyChangeEvent(
                player, property, previous, next);
        return event.call() && event.getProperty() == property && event.getNewValue() == next;
    }

    /**
     * Domain / ley-line primogem claim — same price ladder and daily count as BuyResin. Does not
     * grant +60 resin; only pays primogems and increments {@code resinBuyCount}.
     */
    public synchronized boolean payHcoinRewardClaim() {
        if (!GAME_OPTIONS.resinOptions.resinUsage) {
            return true;
        }
        int used = this.player.getResinBuyCount();
        if (used >= dailyPurchaseLimit()) {
            return false;
        }
        int cost = HCOIN_NUM_TO_BUY_RESIN[used];
        if (!this.player.getInventory().payItem(201, cost)) {
            return false;
        }
        this.player.setResinBuyCount(used + 1);
        this.player.setProperty(PlayerProperty.PROP_PLAYER_WAIT_SUB_HCOIN, 0);
        this.player.sendPacket(new PacketResinChangeNotify(this.player));
        return true;
    }

    /**
     * Value for {@code ResinChangeNotify.cur_buy_count}. The 7.0 client assumes a daily max of 6;
     * keep the exchange UI unlocked until the server-side 15-buy cap is hit.
     */
    public int getClientResinBuyCount() {
        int actual = this.player.getResinBuyCount();
        if (actual >= dailyPurchaseLimit()) {
            return CLIENT_RESIN_BUY_CAP;
        }
        return Math.min(actual, CLIENT_RESIN_BUY_CAP - 1);
    }
}
