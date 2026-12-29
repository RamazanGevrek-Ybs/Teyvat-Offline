package emu.grasscutter.game.world;

import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.data.GameData;
import emu.grasscutter.game.dungeons.challenge.enums.ChallengeType;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.game.quest.QuestManager;
import emu.grasscutter.game.quest.enums.*;
import emu.grasscutter.scripts.constants.EventType;
import emu.grasscutter.scripts.data.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Only the reviewed 201309 escort's lost cold attempt. A new worktop interaction is still required.
 * No quest state, progress counter, challenge, route or Lua event is created here.
 */
public final class InazumaEscortRetrySupport {
    public static final int GROUP=133209024;
    static final int QUEST=201309, READY=201308, WORKTOP=24005, CONTROLLER=24004;
    static final Set<String> VARS=Set.of("isObstacle0Available","isObstacle1Available","gadget1","gadget2","monster3");
    static final Set<Integer> SUITE1=Set.of(24004,24005,24007,24031,24039,24040,24041,24042,24043);
    static final Set<Integer> WAVE3=Set.of(24002,24020,24021,24022);
    static final Set<Integer> WAVE4=Set.of(24016,24023,24024,24025,24026);
    static final Set<Integer> RESET_DEAD=Set.of(24004,24005,24007,24031,24002,24020,24021,24022,24016,24023,24024,24025,24026);
    private static final Set<ChallengeType> SUPPORTED_TYPES=Set.of(
            ChallengeType.CHALLENGE_KILL_COUNT_GUARD_HP,ChallengeType.CHALLENGE_KILL_COUNT,
            ChallengeType.CHALLENGE_KILL_MONSTER_IN_TIME,ChallengeType.CHALLENGE_KILL_COUNT_IN_TIME,
            ChallengeType.CHALLENGE_KILL_COUNT_FAST,ChallengeType.CHALLENGE_KILL_COUNT_FROZEN_LESS,
            ChallengeType.CHALLENGE_SURVIVE,ChallengeType.CHALLENGE_TRIGGER_IN_TIME,
            ChallengeType.CHALLENGE_TRIGGER_IN_TIME_FLY,ChallengeType.CHALLENGE_TRIGGER_COUNT,
            ChallengeType.CHALLENGE_TIME_FLY);
    private InazumaEscortRetrySupport(){}

    public static boolean prepare(Scene scene,SceneGroupInstance instance) {
        // Read-only eligibility can see malformed resource/legacy save metadata. Refuse before any
        // state mutation; never turn a missing field into recovery authority.
        try { if (!eligible(scene, instance)) return false; }
        catch (RuntimeException malformed) { return false; }
        return instance.resetReviewedInazumaEscortAttempt();
    }
    private static boolean eligible(Scene scene,SceneGroupInstance instance) {
        if(!QuestManager.isQuestingActive() || scene==null || scene.getId()!=3
                || scene.getSceneType()!=SceneType.SCENE_WORLD || instance==null
                || instance.getGroupId()!=GROUP || instance.getActiveSuiteId()!=1
                || instance.getTargetSuiteId()!=0 || instance.isDead()
                || scene.getChallenge()!=null || scene.getWorld()==null
                || scene.getEntities()==null
                || scene.getEntities().values().stream().anyMatch(e->e.getGroupId()==GROUP))return false;
        var host=scene.getWorld().getHost();
        if(host==null || !instance.ownerMatches(host.getUid()) || host.getQuestManager()==null || host.getPlayerProgress()==null
                || scene.getWorld().getPlayers()==null || scene.getWorld().getPlayers().size()!=1
                || scene.getWorld().getPlayers().get(0)!=host)return false;
        // The authored endpoint is point24. Do not recover a start if runtime route/config data
        // needed by the actual Lua action is absent. No guess at the actual challenge type.
        var route=scene.getSceneRouteById(320900002);
        var challengeData=GameData.getDungeonChallengeConfigDataMap().get(15);
        if(route==null || route.getPoints()==null || route.getPoints().length<25
                || route.getPoints()[24]==null || !route.getPoints()[24].isHasReachEvent()
                || challengeData==null || challengeData.getChallengeType()==null
                || !SUPPORTED_TYPES.contains(challengeData.getChallengeType()))return false;
        var quest=host.getQuestManager().getQuestById(QUEST);
        if(!activeRewoundQuest(quest) || quest.getOwner()!=host)return false;
        // A completion/failure report may still be waiting to settle: do not restart over it.
        for(String key:List.of("133209024","13320902401")) {
            int v=host.getPlayerProgress().getCurrentProgress(key);
            if(v!=0 && v!=-1)return false;
        }
        return reviewedMetadata(instance.getLuaGroup());
    }

    static boolean activeRewoundQuest(GameQuest quest) {
        if(quest==null || quest.getSubQuestId()!=QUEST || quest.getState()!=QuestState.QUEST_STATE_UNFINISHED
                || quest.getMainQuest()==null || quest.getMainQuest().isFinished()
                || quest.getMainQuest().getState()!=ParentQuestState.PARENT_QUEST_STATE_NONE
                || quest.getQuestData()==null || !quest.getQuestData().isRewind())return false;
        var prior=quest.getMainQuest().getChildQuestById(READY);
        if(prior==null || prior.getState()!=QuestState.QUEST_STATE_FINISHED
                || prior.getMainQuest()!=quest.getMainQuest()
                || quest.getMainQuest().getParentQuestId()!=quest.getMainQuestId())return false;
        var accept=quest.getQuestData().getAcceptCond();
        if(accept==null || accept.size()!=1 || accept.get(0).getType()!=QuestCond.QUEST_COND_STATE_EQUAL
                || !Arrays.equals(accept.get(0).getParam(),new int[]{READY,3}))return false;
        var conditions=quest.getQuestData().getFinishCond();
        if(conditions==null || conditions.size()!=1
                || conditions.get(0).getType()!=QuestContent.QUEST_CONTENT_LUA_NOTIFY
                || !"133209024".equals(conditions.get(0).getParamStr()))return false;
        var failures=quest.getQuestData().getFailCond();
        if(failures==null || failures.size()!=3
                || failures.stream().noneMatch(c->c.getType()==QuestContent.QUEST_CONTENT_LUA_NOTIFY
                    && "13320902401".equals(c.getParamStr()))
                || failures.stream().noneMatch(c->c.getType()==QuestContent.QUEST_CONTENT_NOT_FINISH_PLOT)
                || failures.stream().noneMatch(c->c.getType()==QuestContent.QUEST_CONTENT_TEAM_DEAD))return false;
        return zero(quest.getFinishProgressList(),conditions.size())
                && zero(quest.getFailProgressList(),failures.size());
    }
    private static boolean zero(int[] values,int count){
        return values!=null&&values.length==count&&Arrays.stream(values).allMatch(v->v==0);
    }
    static boolean reviewedMetadata(SceneGroup group) {
        if(group==null || group.id!=GROUP || group.isFlowGroup() || group.gadgets==null
                || group.monsters==null || group.triggers==null || group.variables==null
                || group.variables.size()!=VARS.size()
                || group.variables.stream().anyMatch(v->v==null||v.no_refresh||v.value!=1)
                || !group.variables.stream().map(v->v.name).collect(Collectors.toSet()).equals(VARS))return false;
        var s1=group.getSuiteByIndex(1);var s2=group.getSuiteByIndex(2);
        var s3=group.getSuiteByIndex(3);var s4=group.getSuiteByIndex(4);
        if(s1==null||s2==null||s3==null||s4==null
                || !configs(s1.sceneGadgets,SUITE1) || !s1.sceneMonsters.isEmpty()
                || !s2.sceneGadgets.isEmpty() || !s2.sceneMonsters.isEmpty()
                || !configs(s3.sceneMonsters,WAVE3) || !configs(s4.sceneMonsters,WAVE4))return false;
        var worktop=group.gadgets.get(WORKTOP);var controller=group.gadgets.get(CONTROLLER);
        if(!ordinary(worktop,WORKTOP,70360001) || !ordinary(group.gadgets.get(24007),24007,70710408)
                || !ordinary(group.gadgets.get(24031),24031,70710408)
                || controller==null || controller.config_id!=CONTROLLER || controller.gadget_id!=70710438
                || !controller.persistent || controller.isOneoff || controller.route_id!=320900002
                || controller.start_route || controller.is_use_point_array)return false;
        if(!trigger(group,"GADGET_CREATE_24009",EventType.EVENT_GADGET_CREATE)
                || !trigger(group,"SELECT_OPTION_24010",EventType.EVENT_SELECT_OPTION))return false;
        return s1.sceneTriggers.stream().anyMatch(t->t==group.triggers.get("GADGET_CREATE_24009"))
                && s1.sceneTriggers.stream().anyMatch(t->t==group.triggers.get("SELECT_OPTION_24010"));
    }
    private static boolean trigger(SceneGroup g,String name,int event){
        var t=g.triggers.get(name);return t!=null&&t.getEvent()==event&&name.equals(t.getName());
    }
    private static boolean ordinary(SceneGadget g,int cfg,int id){
        return g!=null&&g.config_id==cfg&&g.gadget_id==id&&!g.persistent&&!g.isOneoff;
    }
    private static boolean configs(List<? extends SceneObject> list,Set<Integer> expected){
        return list!=null && list.size()==expected.size()
                && list.stream().allMatch(Objects::nonNull)
                && list.stream().map(x->x.config_id).collect(Collectors.toSet()).equals(expected);
    }
}
