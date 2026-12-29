package emu.grasscutter.game.guild;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.data.GameData;
import emu.grasscutter.game.entity.*;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.*;
import emu.grasscutter.game.guild.NaturalGuildLedger.*;
import java.time.Instant;
import java.util.ArrayList;

/** Integrates only verified server-side action gates; not a client-controlled mission API. */
public final class NaturalGuildMissions {
    private NaturalGuildMissions() {}
    public static boolean enabled() {
        return NaturalProfilePolicy.enabled() && "1".equals(System.getenv("TEYVAT_NATURAL_GUILD_ENABLED"));
    }
    private static boolean valid(Player player) {
        return enabled() && player!=null && player.isOnline() && player.getUid()>0;
    }
    private static String spawnIdentity(GameEntity entity) {
        var spawn=entity.getSpawnEntry();
        if(spawn==null || spawn.getGroup()==null || spawn.getConfigId()<=0 ||
                spawn.getGroup().getGroupId()<=0 || spawn.getGroup().getSceneId()!=entity.getScene().getId())
            return null;
        return entity.getScene().getId()+":"+spawn.getGroup().getGroupId()+":"+spawn.getConfigId();
    }
    private static boolean worldHost(Player player, GameEntity entity) {
        return valid(player) && entity!=null && player.getScene()==entity.getScene()
                && entity.getScene().getSceneType()==SceneType.SCENE_WORLD
                && entity.getScene().getWorld().getHost()==player;
    }
    /** Only after successful inventory receipt of an interactable authored world spawn. */
    public static void gathered(Player p,EntityGadget e) {
        if(!enabled()) return;
        safely(()->{
            if(!worldHost(p,e)) return;
            String id=spawnIdentity(e);
            if(id!=null) record(p,new Event(Activity.GATHER,id));
        });
    }
    /** Normal server HP-to-zero, confirmed actor, authored open-world enemy; no script kills. */
    public static void enemyDefeated(EntityMonster e,int attackerId) {
        if(!enabled()) return;
        safely(()->enemyDefeatedChecked(e,attackerId));
    }
    private static void enemyDefeatedChecked(EntityMonster e,int attackerId) {
        if(e==null || attackerId<=0 || e.isAlive() || e.getFightProperty(FightProperty.FIGHT_PROP_CUR_HP)!=0f)
            return;
        if(e.getMonsterData()==null || (e.getMonsterData().getType()!=MonsterType.MONSTER_ORDINARY
                && e.getMonsterData().getType()!=MonsterType.MONSTER_BOSS)) return;
        var actor=e.getScene().getEntityById(attackerId);
        // Unverified gadget ownership isn't sufficient for permanent rewards.
        if(!(actor instanceof EntityAvatar avatar)) return;
        Player p=avatar.getPlayer();
        if(!worldHost(p,e)) return;
        String id=spawnIdentity(e);
        if(id!=null) record(p,new Event(Activity.ENEMY,id));
    }
    /** Called only after native material payment and admitted craft output. */
    public static void crafted(Player p,int recipeId) {
        if(valid(p) && recipeId>0) record(p,new Event(Activity.CRAFT,Integer.toString(recipeId)));
    }
    /** Called only after native domain reward journal completed, not a completion notification. */
    public static void domainPaid(Player p,String receiptOperationId) {
        receipted(p,Activity.DOMAIN,receiptOperationId);
    }
    public static void worldBossPaid(Player p,String receiptOperationId) {
        receipted(p,Activity.BOSS,receiptOperationId);
    }
    /** Only the durable first opening of an authored, permanent treasure chest. */
    public static void chestOpened(Player p, EntityGadget chest,emu.grasscutter.database.RewardGrantJournal journal, emu.grasscutter.database.RewardGrantJournal.Key key) {
        if(!enabled()) return;
        safely(()->{
            String receiptOperationId=key.operationId();
            if(worldHost(p,chest) && journal.completed(key) && receiptOperationId!=null
                    && receiptOperationId.matches("chest\\.[1-9][0-9]*\\.[1-9][0-9]*\\.[1-9][0-9]*"))
                receipted(p,Activity.EXPLORE,receiptOperationId);
        });
    }
    private static void receipted(Player p,Activity kind,String operationId) {
        if(valid(p) && operationId!=null && operationId.matches("[A-Za-z0-9.:_-]{1,100}"))
            record(p,new Event(kind,operationId));
    }
    private static NaturalGuildLedger ledger() { return new NaturalGuildLedger(new NaturalGuildMongoStore()); }
    public static void onLogin(Player p) {
        if(!valid(p)) return;
        safely(()->ledger().onLogin(p.getUid(),p.getLevel(),Instant.now(),(t,r)->grant(p,t,r),p::dropMessage));
    }
    private static void record(Player p,Event event) {
        safely(()->ledger().credit(p.getUid(),p.getLevel(),Instant.now(),event,(t,r)->grant(p,t,r),p::dropMessage));
    }
    private static boolean grant(Player p,Period period,java.util.function.BooleanSupplier reserve) {
        var items=new ArrayList<GameItem>();
        for(int[] reward:new int[][]{{201,period.primogems},{102,period.adventureExp},
                {202,period.mora},{104001,period.advice}}) {
            var data=GameData.getItemDataMap().get(reward[0]);
            if(data==null) return false;
            items.add(new GameItem(data,reward[1]));
        }
        // Under inventory's full-admission lock, a durable reservation precedes mutations.
        // Any ambiguous failure after reservation requires reconciliation; no automatic replay.
        var result=p.getInventory().addItems(items,ActionReason.ActivityWatcher,
                InventoryAddPolicy.ALL_OR_NOTHING,reserve,()->{});
        if(!result.allAccepted()) return false;
        emu.grasscutter.database.DatabaseHelper.savePlayerNow(p);
        return true;
    }
    private static void safely(Runnable job) {
        try { job.run(); }
        catch(RuntimeException ex) {
            Grasscutter.getLogger().error("Guild activity deferred; no receipt replay",ex);
        }
    }
}
