package emu.grasscutter.game.theater;

import dev.morphia.UpdateOptions;
import dev.morphia.query.filters.Filters;
import dev.morphia.query.updates.UpdateOperators;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.theater.RoleCombatAvatarConfigData;
import emu.grasscutter.database.DatabaseHelper;
import emu.grasscutter.database.DatabaseManager;
import emu.grasscutter.game.avatar.Avatar;
import emu.grasscutter.game.friends.Friendship;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ElementType;
import emu.grasscutter.game.theater.TheaterSeasons.Season;
import emu.grasscutter.net.proto.RoleCombatFriendAvatarRspOuterClass.RoleCombatFriendAvatarRsp;
import emu.grasscutter.net.proto.RoleCombatFriendAvatarRspOuterClass.RoleCombatFriendAvatarRsp.Friend.Reason;
import emu.grasscutter.net.proto.RoleCombatFriendAvatarRspOuterClass.RoleCombatGuestAvatar;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Guest characters: the ones a player offers to friends, and the ones friends offer. */
public final class TheaterGuests {
    private static final int MAX_OFFERED = 7;

    /** The numbers of the elements in the seasons' line-ups. */
    private static final Map<Integer, ElementType> ELEMENTS =
            Map.of(
                    2, ElementType.Fire,
                    3, ElementType.Water,
                    4, ElementType.Grass,
                    5, ElementType.Electric,
                    6, ElementType.Ice,
                    7, ElementType.Wind,
                    8, ElementType.Rock);

    private final Player player;

    /** The friend whose character was chosen last, by the character's id. */
    private final Map<Integer, Integer> chosen = new HashMap<>();

    TheaterGuests(Player player) {
        this.player = player;
    }

    /** Chooses the characters friends can invite; returns those that were taken. */
    public List<Integer> offer(Collection<Integer> avatarIds) {
        var ids =
                avatarIds.stream()
                        .distinct()
                        .filter(id -> this.player.getAvatars().getAvatarById(id) != null)
                        .limit(MAX_OFFERED)
                        .toList();
        this.player.getTheaterRecord().setGuestAvatars(new ArrayList<>(ids));
        this.player.save();
        return ids;
    }

    /** Whom the own characters have helped in this season. */
    public List<TheaterSupport> supports() {
        var season = TheaterManager.season();
        return season == null
                ? List.of()
                : this.player.getTheaterRecord().supports(season.scheduleId());
    }

    /** The friends with characters that suit the season. */
    public List<RoleCombatFriendAvatarRsp.Friend> friends() {
        var season = TheaterManager.season();
        if (season == null) return List.of();
        var result = new ArrayList<RoleCombatFriendAvatarRsp.Friend>();
        for (var friendship : List.copyOf(this.player.getFriendsList().getFriends().values())) {
            var friend = this.friend(friendship, season);
            if (friend != null) result.add(friend);
        }
        return result;
    }

    private RoleCombatFriendAvatarRsp.Friend friend(Friendship friendship, Season season) {
        var owner = this.owner(friendship.getFriendId());
        if (owner == null) return null;
        var offered = offered(owner);
        if (offered.isEmpty()) return null;
        var lineUp = TheaterManager.lineUp(season);
        var friend = RoleCombatFriendAvatarRsp.Friend.newBuilder();
        // In the order the friend has chosen.
        var avatars = DatabaseHelper.getAvatars(owner);
        for (int id : offered)
            avatars.stream()
                    .filter(a -> a.getAvatarId() == id)
                    .map(a -> Avatar.guest(a, List.of(), this.player))
                    .filter(a -> a != null && suits(a, lineUp))
                    .forEach(a -> friend.addAvatarList(brief(a)));
        if (friend.getAvatarListCount() == 0) return null;
        return friend.setReason(this.reason(owner, season))
                .setFriendBrief(friendship.toProto())
                .build();
    }

    /** Whether a friend can still help in this season. */
    private Reason reason(Player owner, Season season) {
        if (this.player.getTheaterRecord().getInvitedFrom().contains(owner.getUid()))
            return Reason.Reason_RENT_REPEATED;
        int limit =
                GameData.getRoleCombatScheduleDataMap().get(season.scheduleId()).getSupportLimit();
        int supports = owner.getTheaterRecord().supports(season.scheduleId()).size();
        return supports >= limit ? Reason.Reason_RENT_LIMIT : Reason.Reason_RENT_SUCC;
    }

    /** The start of a run names only the character, so its owner is kept from here. */
    public void choose(int uid, Collection<Integer> avatarIds) {
        avatarIds.forEach(id -> this.chosen.put(id, uid));
    }

    /** The friend whose character can join a new run, or 0. */
    int ownerOf(int avatarId, Season season) {
        var owner = this.owner(this.chosen.getOrDefault(avatarId, 0));
        return owner != null
                        && this.player.getFriendsList().getFriends().get(owner.getUid()) != null
                        && offered(owner).contains(avatarId)
                        && this.reason(owner, season) == Reason.Reason_RENT_SUCC
                ? owner.getUid()
                : 0;
    }

    private static RoleCombatGuestAvatar brief(Avatar avatar) {
        return RoleCombatGuestAvatar.newBuilder()
                .setAvatarId(avatar.getAvatarId())
                .setLevel(avatar.getLevel())
                .setCostumeId(avatar.getCostume())
                .setTalentLevel(avatar.getCoreProudSkillLevel())
                .setAvatarElementType(avatar.getSkillDepot().getElementType().getValue())
                .build();
    }

    /** Characters of the season's elements and its special guests. */
    static boolean suits(Avatar avatar, RoleCombatAvatarConfigData lineUp) {
        if (lineUp == null || avatar.getSkillDepot() == null) return false;
        return lineUp.getInviteAvatarList().contains(avatar.getAvatarId())
                || lineUp.getElementList().stream()
                        .map(ELEMENTS::get)
                        .filter(Objects::nonNull)
                        .anyMatch(e -> e == avatar.getSkillDepot().getElementType());
    }

    /** Copies of a friend's characters with their equipment. */
    public List<Avatar> guests(int uid, Collection<Integer> avatarIds) {
        if (this.player.getFriendsList().getFriends().get(uid) == null) return List.of();
        var owner = this.owner(uid);
        if (owner == null) return List.of();
        var worn = DatabaseHelper.getEquippedItems(uid);
        return DatabaseHelper.getAvatars(owner).stream()
                .filter(a -> avatarIds.contains(a.getAvatarId()))
                .map(a -> Avatar.guest(
                        a,
                        worn.stream()
                                .filter(i -> i.getEquipCharacter() == a.getAvatarId())
                                .toList(),
                        this.player))
                .filter(Objects::nonNull)
                .toList();
    }

    private static List<Integer> offered(Player owner) {
        var chosen = owner.getTheaterRecord().getGuestAvatars();
        if (chosen != null && !chosen.isEmpty()) return chosen;
        var shown = owner.getShowAvatarList();
        return shown == null ? List.of() : shown.stream().distinct().limit(MAX_OFFERED).toList();
    }

    /** Number 0 is nobody: the server itself has an account under it that cannot be loaded. */
    private Player owner(int uid) {
        return uid == 0 ? null : this.player.getServer().getPlayerByUid(uid, true);
    }

    /** Saves with the owners of the invited characters how far this run came. */
    void support(TheaterRun run) {
        for (var member : run.getMembers())
            if (member.getFriendId() != 0)
                this.support(run, member.getAvatarId(), member.getFriendId());
    }

    private void support(TheaterRun run, int avatarId, int uid) {
        var owner = this.owner(uid);
        if (owner == null) return;
        var record = owner.getTheaterRecord();
        var supports =
                new ArrayList<>(
                        record.getSupports().stream()
                                .filter(s ->
                                        s.uid != this.player.getUid()
                                                || s.scheduleId != run.getScheduleId())
                                .toList());
        var support = new TheaterSupport();
        support.scheduleId = run.getScheduleId();
        support.uid = this.player.getUid();
        support.nickname = this.player.getNickname();
        support.headImage = this.player.getHeadImage();
        support.avatarId = avatarId;
        DatabaseHelper.getAvatars(owner).stream()
                .filter(a -> a.getAvatarId() == avatarId)
                .forEach(a -> support.costume = a.getCostume());
        support.difficultyId = run.getDifficultyId();
        support.act = run.getWonLevels().size();
        support.stars = run.starActs().size();
        support.time = (int) (System.currentTimeMillis() / 1000);
        supports.add(support);
        if (owner.isOnline()) {
            record.setSupports(supports);
            owner.save();
            return;
        }
        // Only this field: the owner may be logging in right now.
        DatabaseManager.getGameDatastore()
                .find(Player.class)
                .filter(Filters.eq("_id", uid))
                .update(new UpdateOptions(), UpdateOperators.set("theaterRecord.supports", supports));
    }
}
