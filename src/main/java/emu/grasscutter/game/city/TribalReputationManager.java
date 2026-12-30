package emu.grasscutter.game.city;

import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.GetCityTribalReputationInfoRspOuterClass.GetCityTribalReputationInfoRsp;
import emu.grasscutter.net.proto.TribalReputationDataNotifyOuterClass.TribalReputationDataNotify;
import emu.grasscutter.net.proto.TribalReputationExpNotifyOuterClass.TribalReputationExpNotify;
import emu.grasscutter.net.proto.TribalReputationInfoOuterClass.*;
import java.util.*;

/**
 * The reputation of Natlan's tribes: points from finished quest lines, levels and their rewards.
 *
 * <p>Requests, bounties, exploration and the rewards for all tribes together are not offered yet.
 */
public final class TribalReputationManager {
    private final Player player;

    public TribalReputationManager(Player player) {
        this.player = player;
    }

    public static boolean hasReputation(int tribeId) {
        return GameData.getTribalReputationDataMap().containsKey(tribeId);
    }

    private CityReputationData data(int tribeId) {
        if (player.getTribalReputation() == null) player.setTribalReputation(new HashMap<>());
        return player.getTribalReputation()
                .computeIfAbsent(tribeId, id -> new CityReputationData());
    }

    /** The levels of a tribe in their order: the first one is level 1. */
    static List<TribalReputationLevelData> levels(int tribeId) {
        return GameData.getTribalReputationLevelDataMap().values().stream()
                .filter(l -> l.getTribeId() == tribeId)
                .sorted(Comparator.comparingInt(TribalReputationLevelData::getId))
                .toList();
    }

    /** The level's row, or null if the tribe has no such level. */
    static TribalReputationLevelData level(int tribeId, int level) {
        var levels = levels(tribeId);
        return level < 1 || level > levels.size() ? null : levels.get(level - 1);
    }

    /** How many tribes of this city are at their last level. */
    public int finishedTribes(int cityId) {
        return (int) tribes(cityId).stream()
                .filter(id -> data(id).getLevel() >= levels(id).size())
                .count();
    }

    private static List<Integer> tribes(int cityId) {
        return GameData.getTribalReputationDataMap().values().stream()
                .filter(t -> t.getCityId() == cityId)
                .map(TribalReputationData::getTribeId)
                .sorted()
                .toList();
    }

    private TribalReputationSimpleInfo simpleInfo(int tribeId) {
        return TribalReputationSimpleInfo.newBuilder()
                .setTribeId(tribeId)
                .setLevel(data(tribeId).getLevel())
                .setMaxLevel(levels(tribeId).size())
                .setIsOpen(true)
                .build();
    }

    public void sendLevels() {
        var notify = TribalReputationDataNotify.newBuilder();
        for (int tribeId : new TreeSet<>(GameData.getTribalReputationDataMap().keySet()))
            notify.addBriefInfoList(simpleInfo(tribeId));
        send(PacketOpcodes.TribalReputationDataNotify, notify.build());
    }

    public void sendCityInfo(int cityId) {
        var rsp = GetCityTribalReputationInfoRsp.newBuilder().setCityId(cityId);
        for (int tribeId : tribes(cityId)) rsp.addTribeInfoList(simpleInfo(tribeId));
        send(PacketOpcodes.GetCityTribalReputationInfoRsp, rsp.build());
    }

    public TribalReputationInfo info(int tribeId) {
        var data = data(tribeId);
        var finished =
                GameData.getTribalReputationQuestDataMap().values().stream()
                        .filter(q -> q.getTribeId() == tribeId)
                        .map(TribalReputationQuestData::getParentQuestId)
                        .filter(this::isFinished)
                        .sorted()
                        .toList();
        return TribalReputationInfo.newBuilder()
                .setTribeId(tribeId)
                .setLevel(data.getLevel())
                .setMaxLevel(levels(tribeId).size())
                .setExp(data.getExp())
                .addAllTakenLevelRewardList(data.getTakenLevels())
                .setQuestInfo(
                        TribalReputationQuestInfo.newBuilder()
                                .setIsOpen(true)
                                .addAllFinishedParentQuestList(finished)
                                .addAllTakenParentQuestRewardList(data.getTakenQuests()))
                .setHuntInfo(TribalReputationHuntInfo.newBuilder())
                .setExploreInfo(TribalReputationExploreInfo.newBuilder())
                .build();
    }

    private boolean isFinished(int parentQuestId) {
        var quest = player.getQuestManager().getMainQuestById(parentQuestId);
        return quest != null && quest.isFinished();
    }

    /** Points arrive as the tribe's virtual item. */
    public boolean addPoints(int itemId, int count) {
        for (var tribe : GameData.getTribalReputationDataMap().values()) {
            if (tribe.getVirtualItemId() != itemId) continue;
            int tribeId = tribe.getTribeId();
            var data = data(tribeId);
            int before = data.getLevel();
            CityReputationManager.addPoints(
                    data,
                    count,
                    level -> {
                        var row = level(tribeId, level);
                        return row == null ? 0 : row.getNextLevelExp();
                    });
            send(
                    PacketOpcodes.TribalReputationExpNotify,
                    TribalReputationExpNotify.newBuilder()
                            .setTribeId(tribeId)
                            .setOldLevel(before)
                            .setLevel(data.getLevel())
                            .setExp(data.getExp())
                            .build());
            if (data.getLevel() > before) player.getProgressManager().tryUnlockOpenStates();
            return true;
        }
        return false;
    }

    /** Gives the reward of a reached level once. */
    public boolean takeLevelReward(int tribeId, int level) {
        synchronized (player.getInventory()) {
            return takeLevelRewardLocked(tribeId, level);
        }
    }

    private boolean takeLevelRewardLocked(int tribeId, int level) {
        var row = level(tribeId, level);
        if (row == null || !hasReputation(tribeId)) return false;
        var data = data(tribeId);
        if (level > data.getLevel() || data.getTakenLevels().contains(level)) return false;
        if (CityReputationManager.give(
                        player, List.of(row.getRewardId()), ActionReason.CityReputationLevel)
                .isEmpty()) return false;
        data.getTakenLevels().add(level);
        player.save();
        return true;
    }

    /** The items for the finished quest lines among the given ones, or an empty list. */
    public List<GameItem> takeQuestRewards(int tribeId, Collection<Integer> parentQuests) {
        synchronized (player.getInventory()) {
            return takeQuestRewardsLocked(tribeId, parentQuests);
        }
    }

    private List<GameItem> takeQuestRewardsLocked(int tribeId, Collection<Integer> parentQuests) {
        if (!hasReputation(tribeId)) return List.of();
        var data = data(tribeId);
        var open =
                parentQuests.stream()
                        .distinct()
                        .map(id -> GameData.getTribalReputationQuestDataMap().get((int) id))
                        .filter(q -> q != null && q.getTribeId() == tribeId)
                        .filter(q -> !data.getTakenQuests().contains(q.getParentQuestId()))
                        .filter(q -> isFinished(q.getParentQuestId()))
                        .toList();
        var items =
                CityReputationManager.give(
                        player,
                        open.stream().map(TribalReputationQuestData::getRewardId).toList(),
                        ActionReason.CityReputationQuest);
        if (!items.isEmpty()) {
            open.forEach(q -> data.getTakenQuests().add(q.getParentQuestId()));
            player.save();
        }
        return items;
    }

    private void send(int opcode, com.google.protobuf.GeneratedMessage message) {
        var packet = new BasePacket(opcode);
        packet.setData(message.toByteArray());
        player.sendPacket(packet);
    }
}
