package emu.grasscutter.scripts;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.GameData;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.gadget.GadgetWorktop;
import emu.grasscutter.game.entity.gadget.platform.ConfigRoute;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.game.world.SceneGroupInstance;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/** Opt-in private local QA, read-only. No quest, challenge, route or save mutation. */
public final class QaEscortTrace {
    static final int GROUP=133209024, QUEST=201309, WORKTOP=24005, PLATFORM=24004, ROUTE=320900002;
    private static final int CAP=256;
    private static final AtomicInteger rows=new AtomicInteger();
    private static final int UID=parseUid(System.getenv("TEYVAT_QA_UID"));
    private static final boolean ENABLED="1".equals(System.getenv("TEYVAT_QA_ESCORT"))
            && UID>0 && validSession(System.getenv("TEYVAT_QA_SESSION"));
    private QaEscortTrace(){}
    static int parseUid(String value){try{return Integer.parseInt(value);}catch(RuntimeException ex){return 0;}}
    static boolean validSession(String value){return value!=null&&value.matches("[a-f0-9]{32}");}
    static boolean scoped(boolean enabled,int expectedUid,int actualUid,int scene,int group){
        return enabled&&expectedUid>0&&expectedUid==actualUid&&scene==3&&group==GROUP;
    }
    private static int bit(boolean value){return value?1:0;}
    private static int var(Map<String,Integer> vars,String key){return vars==null?-1:vars.getOrDefault(key,-1);}
    static record Snapshot(int activeSuite,int targetSuite,int tombstone,int worktop,int option7,
            int platform,int route,int routeStarted,int routeIndex,int routePoints,
            int challengeGroup,int challengeIndex,int challengeData,int challengeRunning,int challengeType,
            int questState,int obstacle0,int obstacle1,int gadget1,int gadget2,int monster3,int deadFence1,int deadFence2) {}
    static Snapshot snapshot(Scene scene,SceneGroupInstance instance){
        if(scene==null||instance==null||scene.getId()!=3||instance.getGroupId()!=GROUP)return null;
        var worktop=scene.getEntityByConfigId(WORKTOP,GROUP);
        var balloon=scene.getEntityByConfigId(PLATFORM,GROUP);
        int option=worktop instanceof EntityGadget g && g.getContent() instanceof GadgetWorktop w
                ?bit(w.getWorktopOptions().contains(7)):-1;
        var route=balloon instanceof EntityGadget g && g.getRouteConfig() instanceof ConfigRoute r?r:null;
        var routeData=scene.getSceneRouteById(ROUTE);
        var challenge=scene.getChallenge();
        var type=GameData.getDungeonChallengeConfigDataMap().get(15);
        var host=scene.getWorld()==null?null:scene.getWorld().getHost();
        var qm=host==null?null:host.getQuestManager();
        var quest=qm==null?null:qm.getQuestById(QUEST);
        var vars=instance.getCachedVariables();
        var dead=instance.getDeadEntities();
        return new Snapshot(instance.getActiveSuiteId(),instance.getTargetSuiteId(),
                bit(instance.isScriptGadgetDestroyed(WORKTOP)),bit(worktop!=null),option,bit(balloon!=null),
                route==null?-1:route.getRouteId(),route==null?-1:bit(route.isStarted()),route==null?-1:route.getStartIndex(),
                routeData==null||routeData.getPoints()==null?-1:routeData.getPoints().length,
                challenge==null||challenge.getGroup()==null?-1:challenge.getGroup().id,
                challenge==null?-1:challenge.getChallengeIndex(),challenge==null?-1:challenge.getChallengeId(),
                challenge==null?-1:bit(challenge.inProgress()),
                type==null||type.getChallengeType()==null?-1:type.getChallengeType().ordinal(),
                quest==null||quest.getState()==null?-1:quest.getState().getValue(),
                var(vars,"isObstacle0Available"),var(vars,"isObstacle1Available"),var(vars,"gadget1"),
                var(vars,"gadget2"),var(vars,"monster3"),dead==null?-1:bit(dead.contains(24007)),
                dead==null?-1:bit(dead.contains(24031)));
    }
    /** phase numbers: 1/2 restore, 3/4 explicit refresh, 5/6 Lua trigger, 7 challenge return,
     * 8 platform start return, 9 platform stop return. -1 result means exception or unknown. */
    public static void note(SceneScriptManager manager,int group,int phase,int a,int b,int c,int result){
        if(!ENABLED||group!=GROUP||manager==null||rows.get()>=CAP)return;
        try{
            var scene=manager.getScene();
            var host=scene==null||scene.getWorld()==null?null:scene.getWorld().getHost();
            if(host==null||!scoped(true,UID,host.getUid(),scene.getId(),group))return;
            var data=snapshot(scene,manager.getGroupInstanceById(group));
            if(data==null)return;
            int row=rows.incrementAndGet();if(row>CAP)return;
            Grasscutter.getLogger().info("QA_ESCORT seq={} phase={} a={} b={} c={} result={} state={}",
                    row,phase,a,b,c,result,data);
        }catch(RuntimeException ignored){/* Diagnostics cannot alter gameplay. */}
    }
}
