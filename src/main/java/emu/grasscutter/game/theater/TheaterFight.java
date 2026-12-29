package emu.grasscutter.game.theater;

import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.theater.RoleCombatExtraLevelTargetData;
import emu.grasscutter.data.excels.theater.RoleCombatLevelData;
import emu.grasscutter.game.dungeons.challenge.DungeonChallenge;
import emu.grasscutter.game.dungeons.challenge.WorldChallenge;
import emu.grasscutter.game.dungeons.challenge.trigger.ChallengeTrigger;
import emu.grasscutter.game.entity.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.player.TeamAbilityToggle;
import emu.grasscutter.game.props.FightProperty;
import emu.grasscutter.game.theater.TheaterFights.Effect;
import emu.grasscutter.game.theater.TheaterFights.Mode;
import emu.grasscutter.game.theater.TheaterFights.Rule;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.net.proto.VisionTypeOuterClass.VisionType;
import emu.grasscutter.scripts.data.SceneGroup;
import emu.grasscutter.server.packet.send.*;
import java.util.*;
import java.util.function.Consumer;

/** One act on the stage: the enemies come in waves, the kind of the act says when it is won. */
final class TheaterFight extends ChallengeTrigger {
    private static final int GROUP_OFFSET = 200000000;
    private static final int WAVE_DELAY = 2;
    private static final int NEXT_DELAY = 1;

    /** "So many as possible" is won with this part of what the star asks for. */
    private static final float ENOUGH = 0.73f;

    /** ... or with this many when the star is something else; then it always takes all the time. */
    private static final int ENOUGH_KILLS = 8;

    /** What the enemies attack is invisible, the monolith itself stands in the same place. */
    private static final int GUARD = 70350508;

    private static final int MONOLITH = 70350519;
    private static final int BOUNTY_AFFIX = 6510;

    /** More enemies than this do not stand on the stage at once. */
    private static final int MAX_ALIVE = 8;

    /** Where the stage's own script puts its enemies: x, z and the direction they look in. */
    private static final float[][] PLACES = {
        {0f, 9.25f, 180f},
        {-5.08f, 9.27f, 180f},
        {5.07f, 9.21f, 180f},
        {0f, 12.87f, 180f},
        {-5.05f, 12.52f, 180f},
        {5.03f, 12.59f, 180f},
        {10.02f, 0f, 270f},
        {-10.07f, 0f, 90f},
        {10.02f, 4.01f, 270f},
        {-10.07f, 4.01f, 90f}
    };

    private static final Position MIDDLE = new Position(0.015f, 56.703f, -0.008f);
    private static final float STAGE_Y = 56.75f;

    private final Player player;
    private final Scene scene;
    private final int level;
    private final Consumer<Boolean> end;
    private final Rule rule;
    private final List<Effect> effects;
    private final TheaterTargets targets;
    private final TheaterWaves waves;
    private final int starKills;
    private final SceneGroup group = new SceneGroup();
    private final List<GameEntity> objects = new ArrayList<>();
    private final Map<Effect, EntityGadget> timed = new HashMap<>();
    private final Set<Integer> bounties = new HashSet<>();
    private final Map<Integer, TheaterScore> scores = new HashMap<>();
    private DungeonChallenge challenge;

    private EntityGadget guard;
    private int guardLife = 100;
    private int alive;
    private int spawned;
    private int goal;
    private int caught;
    private boolean waiting;

    TheaterFight(
            Player player, RoleCombatLevelData act, int level, Consumer<Boolean> end) {
        this.player = player;
        this.scene = player.getScene();
        this.level = level;
        this.end = end;
        this.rule = TheaterFights.rule(act.getKind());
        this.effects = TheaterFights.effects(act.getEffectIds()).toList();
        this.targets =
                new TheaterTargets(
                        act.getTargetIds().stream()
                                .map(GameData.getRoleCombatExtraLevelTargetDataMap()::get)
                                .filter(Objects::nonNull)
                                .toList());
        this.starKills = this.targets.kills();
        this.waves =
                new TheaterWaves(
                        this.rule.mode,
                        playable(TheaterFights.waves(act.getLevelId())),
                        this.starKills);
        this.group.id = GROUP_OFFSET + this.scene.getId();
    }

    /** Drops enemies the tables do not know, they would never be defeated. */
    private static List<List<Integer>> playable(List<List<Integer>> waves) {
        return waves.stream()
                .map(w -> w.stream().filter(GameData.getMonsterDataMap()::containsKey).toList())
                .filter(w -> !w.isEmpty())
                .toList();
    }

    boolean start() {
        int total = this.waves.total();
        if (total == 0) return false;
        int seconds = this.rule.seconds(this.targets.seconds());
        this.goal =
                switch (this.rule.mode) {
                    case ALL -> total;
                    case BOUNTY -> this.waves.bounties();
                    case MANY ->
                            this.starKills == 0
                                    ? ENOUGH_KILLS
                                    : Math.max(1, Math.round(this.starKills * ENOUGH));
                    case HOLD -> 0;
                };
        // The countdown of the last arcana names the time first, all others second.
        var params =
                this.rule.mode == Mode.HOLD && !this.rule.guard
                        ? List.of(seconds, this.rule.perKill(this.starKills))
                        : List.of(this.goal, seconds);
        this.challenge =
                new DungeonChallenge(
                        this.scene, this.group, this.rule.challenge, 1, params, seconds,
                        this.goal, List.of(this));
        if (this.rule.guard) this.placeGuard();
        this.effects.stream().filter(e -> e.gadget > 0).forEach(this::placeEffect);
        this.scene.setChallenge(this.challenge);
        this.scene.setDamageListener(this::onDamage);
        this.challenge.start();
        this.setTeamAbilities(true);
        this.timed.keySet().forEach(e -> this.later(e.after, () -> this.growEffect(e, 1)));
        this.effects.stream()
                .filter(e -> !e.drain.isEmpty())
                .forEach(e -> this.later(e.after, () -> this.drain(e, 0)));
        this.effects.stream()
                .filter(e -> e.balance > 0)
                .forEach(e -> this.later(e.balance, () -> this.balance(e.balance)));
        this.nextWave();
        return true;
    }

    private void placeGuard() {
        this.guard = new EntityGadget(this.scene, GUARD, MIDDLE, new Position());
        float life = TheaterFights.guardLife(this.level);
        this.guard.setFightProperty(FightProperty.FIGHT_PROP_BASE_HP, life);
        this.guard.setFightProperty(FightProperty.FIGHT_PROP_MAX_HP, life);
        this.guard.setFightProperty(FightProperty.FIGHT_PROP_CUR_HP, life);
        this.guard.setGroupId(this.group.id);
        this.challenge.setGuardEntity(this.guard);
        this.place(this.guard);
        this.place(new EntityGadget(this.scene, MONOLITH, MIDDLE, new Position()));
    }

    private void placeEffect(Effect effect) {
        var gadget = new EntityGadget(this.scene, effect.gadget, MIDDLE, new Position());
        this.place(gadget);
        if (effect.value != null) this.timed.put(effect, gadget);
    }

    private void place(EntityGadget gadget) {
        this.objects.add(gadget);
        this.scene.addEntity(gadget);
    }

    /** What counts for the targets, and the effects that lie on the team. */
    private void setTeamAbilities(boolean on) {
        var names = new ArrayList<>(this.targets.abilities());
        var values = new LinkedHashMap<>(this.targets.values());
        for (var effect : this.effects) {
            if (effect.teamAbility == null) continue;
            names.add(effect.teamAbility);
            if (effect.value != null) values.put(effect.value, 1f);
        }
        if (names.isEmpty()) return;
        if (on) TeamAbilityToggle.set(this.player, names, true);
        var team = this.player.getTeamManager().getEntity();
        values.forEach((name, value) -> this.setValue(team, name, on ? value : 0));
        if (!on) TeamAbilityToggle.set(this.player, names, false);
    }

    private void setValue(GameEntity entity, String name, float value) {
        this.scene.broadcastPacket(new PacketServerGlobalValueChangeNotify(entity, name, value));
    }

    int getSeconds() {
        return this.challenge.getFinishedTime();
    }

    /** What the characters did, by their id. */
    synchronized Map<Integer, TheaterScore> scores() {
        return new HashMap<>(this.scores);
    }

    /** Counts for the credits; a hit without a known owner belongs to the active character. */
    private synchronized void onDamage(GameEntity target, int attackerId, float amount) {
        if (target instanceof EntityAvatar avatar) {
            this.score(avatar).taken += amount;
            return;
        }
        if (!(target instanceof EntityMonster) || attackerId == 0) return;
        var attacker = this.scene.getEntityById(attackerId);
        for (int i = 0; i < 5 && attacker instanceof EntityClientGadget gadget; i++)
            attacker = this.scene.getEntityById(gadget.getOwnerEntityId());
        if (attacker instanceof EntityMonster) return;
        var by =
                attacker instanceof EntityAvatar avatar
                        ? avatar
                        : this.player.getTeamManager().getCurrentAvatarEntity();
        if (by == null) return;
        var score = this.score(by);
        score.dealt += amount;
        if (amount >= target.getFightProperty(FightProperty.FIGHT_PROP_CUR_HP)) score.kills++;
    }

    private TheaterScore score(EntityAvatar avatar) {
        return this.scores.computeIfAbsent(
                avatar.getAvatar().getAvatarId(), id -> new TheaterScore());
    }

    boolean isReached(RoleCombatExtraLevelTargetData target) {
        return this.targets.isReached(
                target, this.getSeconds(), this.challenge.getScore().get(), this.guardLife);
    }

    void count(String call, int kind) {
        if (this.isRunning()) this.targets.count(call, kind);
    }

    boolean isRunning() {
        return this.challenge != null
                && this.challenge.inProgress()
                && this.player.getScene() == this.scene;
    }

    /** The whole team has fallen or the player gave up. */
    void lose() {
        if (this.isRunning()) this.challenge.fail();
    }

    private synchronized void nextWave() {
        this.waiting = false;
        if (!this.isRunning()) return;
        var wave = this.waves.next();
        boolean elite = wave.size() <= 2;
        int place = 0;
        for (int id : wave.bounties()) this.spawn(id, place++, true, elite);
        for (int id : wave.others()) {
            if (this.rule.mode == Mode.BOUNTY && this.alive >= MAX_ALIVE) break;
            this.spawn(id, place++, false, elite);
        }
    }

    private void spawn(int id, int index, boolean bounty, boolean elite) {
        var affixes = new ArrayList<Integer>();
        for (var effect : this.effects) {
            int affix = effect.affixFor(index == 0 || elite);
            if (affix > 0) affixes.add(affix);
        }
        if (bounty) affixes.add(BOUNTY_AFFIX);
        var place = PLACES[index % PLACES.length];
        var monster =
                new EntityMonster(
                        this.scene,
                        GameData.getMonsterDataMap().get(id),
                        new Position(place[0], STAGE_Y, place[1]),
                        new Position(0, place[2], 0),
                        this.level,
                        affixes);
        monster.setGroupId(this.group.id);
        monster.setConfigId(++this.spawned);
        if (bounty) this.bounties.add(monster.getId());
        this.alive++;
        this.scene.addEntity(monster);
        this.scene.broadcastPacket(new PacketMonsterForceAlertNotify(monster.getId()));
    }

    @Override
    public void onBegin(WorldChallenge c) {
        this.showCount();
        this.showTime();
    }

    private void showCount() {
        int count = this.challenge.getScore().get();
        if (this.rule.mode == Mode.BOUNTY) count = this.caught;
        if (this.rule.mode != Mode.HOLD) this.show(1, count);
        if (this.rule.guard) this.show(this.rule.mode == Mode.HOLD ? 1 : 2, this.guardLife);
    }

    /** The client wants the time of the scene at which the countdown ends. */
    private void showTime() {
        int limit = this.challenge.getTimeLimit();
        if (limit > 0)
            this.show(
                    this.rule.mode == Mode.HOLD && !this.rule.guard ? 1 : 2,
                    this.challenge.getStartedAt() + limit);
    }

    private void show(int index, int value) {
        this.scene.broadcastPacket(new PacketChallengeDataNotify(this.challenge, index, value));
    }

    @Override
    public synchronized void onMonsterDeath(WorldChallenge c, EntityMonster monster) {
        int kills = c.increaseScore();
        this.alive--;
        if (this.bounties.remove(monster.getId())) this.caught++;
        int less = this.rule.perKill(this.starKills);
        if (less > 0) {
            c.setTimeLimit(Math.max(1, c.getTimeLimit() - less));
            this.showTime();
        }
        this.showCount();
        boolean won =
                switch (this.rule.mode) {
                    case ALL -> kills >= this.goal;
                    case BOUNTY -> this.caught >= this.goal;
                    case MANY -> this.starKills > 0 && kills >= this.starKills;
                    case HOLD -> false;
                };
        if (won) {
            c.done();
            return;
        }
        if (this.waiting || !this.waves.isDue(this.alive, this.bounties.size())) return;
        this.waiting = true;
        this.later(this.rule.mode == Mode.ALL ? WAVE_DELAY : NEXT_DELAY, this::nextWave);
    }

    @Override
    public void onGadgetDamage(WorldChallenge c, EntityGadget gadget) {
        if (gadget != this.guard) return;
        int life = c.getGuardEntityHpPercent();
        if (life == this.guardLife) return;
        this.guardLife = life;
        this.showCount();
        if (life <= 0) c.fail();
    }

    @Override
    public void onGadgetDeath(WorldChallenge c, EntityGadget gadget) {
        if (gadget != this.guard) return;
        this.guardLife = 0;
        c.fail();
    }

    /** Called every second of the scene, only for fights with a time limit. */
    @Override
    public void onCheckTimeout(WorldChallenge c) {
        if (this.elapsed() < c.getTimeLimit()) return;
        boolean won =
                this.rule.mode == Mode.HOLD
                        || this.rule.mode == Mode.MANY && c.getScore().get() >= this.goal;
        if (won) c.done();
        else c.fail();
    }

    private int elapsed() {
        return this.scene.getSceneTimeSeconds() - this.challenge.getStartedAt();
    }

    /** Effects that begin some time into the act and grow from then on. */
    private void growEffect(Effect effect, int step) {
        if (!this.isRunning()) return;
        this.setValue(this.timed.get(effect), effect.value, step);
        if (step < effect.steps) this.later(effect.every, () -> this.growEffect(effect, step + 1));
    }

    /** Nobody falls by this. */
    private void drain(Effect effect, int second) {
        if (!this.isRunning()) return;
        int step = Math.min(second / effect.every, effect.drain.size() - 1);
        for (var avatar : List.copyOf(this.player.getTeamManager().getActiveTeam())) {
            float life = avatar.getFightProperty(FightProperty.FIGHT_PROP_CUR_HP);
            float loss =
                    effect.drain.get(step)
                            * avatar.getFightProperty(FightProperty.FIGHT_PROP_MAX_HP);
            if (life > 1) avatar.loseHpByAbility(Math.min(loss, life - 1), false);
        }
        this.later(1, () -> this.drain(effect, second + 1));
    }

    private void balance(int seconds) {
        if (!this.isRunning()) return;
        var enemies =
                this.scene.getEntities().values().stream()
                        .filter(e -> e instanceof EntityMonster m
                                && m.getGroupId() == this.group.id
                                && m.isAlive())
                        .toList();
        double best = enemies.stream().mapToDouble(TheaterFight::share).max().orElse(0);
        for (var enemy : enemies) {
            float missing =
                    (float) (best - share(enemy))
                            * enemy.getFightProperty(FightProperty.FIGHT_PROP_MAX_HP);
            if (missing > 1) enemy.heal(missing);
        }
        this.later(seconds, () -> this.balance(seconds));
    }

    private static double share(GameEntity enemy) {
        return enemy.getFightProperty(FightProperty.FIGHT_PROP_CUR_HP)
                / enemy.getFightProperty(FightProperty.FIGHT_PROP_MAX_HP);
    }

    private void later(int seconds, Runnable task) {
        TheaterManager.later(this.player, seconds, task);
    }

    @Override
    public void onFinish(WorldChallenge c) {
        this.scene.setDamageListener(null);
        this.setTeamAbilities(false);
        // The mark on the team goes with the value, not with the object.
        this.timed.forEach((effect, gadget) -> this.setValue(gadget, effect.value, 0));
        var left = new ArrayList<GameEntity>(this.objects);
        this.scene.getEntities().values().stream()
                .filter(e -> e instanceof EntityMonster m
                        && m.getGroupId() == this.group.id
                        && m.isAlive())
                .forEach(left::add);
        // Not VISION_DIE: the client keeps an enemy with health left, and it goes on attacking.
        left.removeAll(this.timed.values());
        this.scene.removeEntities(left, VisionType.VisionType_VISION_REMOVE);
        this.later(
                1,
                () ->
                        this.scene.removeEntities(
                                new ArrayList<GameEntity>(this.timed.values()),
                                VisionType.VisionType_VISION_REMOVE));
        this.end.accept(c.isSuccess());
    }
}
