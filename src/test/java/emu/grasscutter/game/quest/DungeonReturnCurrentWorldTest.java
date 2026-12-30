package emu.grasscutter.game.quest;

import static emu.grasscutter.game.quest.enums.QuestState.*;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.game.world.TestWorld.TestScene;
import emu.grasscutter.net.packet.BasePacket;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
class DungeonReturnCurrentWorldTest {
    private static final Gson JSON=new Gson();
    static final int PARENT=11004;
    static final String ROLLBACK="\"failCond\":[{\"type\":\"QUEST_CONTENT_FAIL_DUNGEON\",\"param\":[1010,0]}],\"failExec\":[{\"type\":\"QUEST_EXEC_ROLLBACK_QUEST\",\"param\":[\"1100401\"]}]";
    static final String NO_ROLLBACK="\"failCond\":[],\"failExec\":[]";
    boolean prevScripts,prevQuesting;
    emu.grasscutter.data.binout.config.ConfigGlobalCombat previousCombat;
    @BeforeEach void enable(){
        var config=Grasscutter.getConfig().server.game;
        prevScripts=config.enableScriptInBigWorld;prevQuesting=config.gameOptions.questing.enabled;
        config.enableScriptInBigWorld=true;config.gameOptions.questing.enabled=true;
        previousCombat=GameData.getConfigGlobalCombat();
    }
    @AfterEach void restore(){
        var config=Grasscutter.getConfig().server.game;
        config.enableScriptInBigWorld=prevScripts;config.gameOptions.questing.enabled=prevQuesting;
        GameData.setConfigGlobalCombat(previousCombat);
    }
    static class Fixture {
        final Player player=new Player(){@Override public void sendPacket(BasePacket p){}};
        final TestWorld own=TestWorld.create(player);
        final TestScene open,dungeon,room;
        int starts,saves;
        final GameMainQuest parent=new GameMainQuest(player,PARENT){@Override public void save(){saves++;}};
        final GameQuest enter=step(1100401,1,"QUEST_CONTENT_ENTER_DUNGEON",1010,NO_ROLLBACK);
        final GameQuest hidden=step(1100499,2,"QUEST_CONTENT_LUA_NOTIFY",0,NO_ROLLBACK);
        final GameQuest guarded=step(1100402,4,"QUEST_CONTENT_LUA_NOTIFY",0,ROLLBACK);
        Fixture(){
            // Avoid loading game resources: construct the world scenes with scripts disabled,
            // then re-enable quest queue policy for the actual event executor.
            var config=Grasscutter.getConfig().server.game;
            config.enableScriptInBigWorld=false;
            try {
                open=new TestScene(own,3,SceneType.SCENE_WORLD);
                dungeon=new TestScene(own,20005,SceneType.SCENE_DUNGEON);
                room=new TestScene(own,1075,SceneType.SCENE_ROOM);
            }finally{config.enableScriptInBigWorld=true;}
            player.getQuestManager().getMainQuests().put(PARENT,parent);
            parent.getChildQuests().clear();
            for(var q:new GameQuest[]{enter,hidden,guarded})parent.getChildQuests().put(q.getSubQuestId(),q);
            enter.setState(QUEST_STATE_FINISHED); hidden.setState(QUEST_STATE_UNFINISHED);guarded.setState(QUEST_STATE_UNSTARTED);
            move(open,SceneLoadState.LOADED);
        }
        GameQuest step(int id,int order,String type,int param,String fail) {
            var data=JSON.fromJson("{\"subId\":"+id+",\"mainId\":"+PARENT+",\"order\":"+order+",\"isRewind\":"+(order==1)+",\"acceptCond\":[],\"finishCond\":[{\"type\":\""+type+"\",\"param\":["+param+",0],\"param_str\":\"fixture\"}],"+fail+"}",QuestData.class);
            return new GameQuest(parent,data){
                @Override public void start(){starts++;assertEquals(QUEST_STATE_UNSTARTED,getState());setState(QUEST_STATE_UNFINISHED);}
            };
        }
        void move(Scene scene,SceneLoadState state){player.setWorld(scene.getWorld());player.setScene(scene);player.setSceneId(scene.getId());player.setSceneLoadState(state);}
        void queueThen(Runnable beforeDrain)throws Exception {
            var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
            var blocker=QuestManager.eventExecutor.submit(()->{entered.countDown();try{assertTrue(release.await(5,TimeUnit.SECONDS));}catch(InterruptedException e){Thread.currentThread().interrupt();throw new AssertionError(e);}});
            try {
                assertTrue(entered.await(5,TimeUnit.SECONDS));
                player.getQuestManager().queueDungeonReturn();
                beforeDrain.run();
            }finally{release.countDown();}
            blocker.get(5,TimeUnit.SECONDS);
            QuestManager.eventExecutor.submit(()->{}).get(5,TimeUnit.SECONDS);
        }
        void preserved(){
            assertAll(()->assertEquals(0,starts),()->assertEquals(0,saves),()->assertEquals(QUEST_STATE_FINISHED,enter.getState()),()->assertEquals(QUEST_STATE_UNFINISHED,hidden.getState()));
        }
        void rewound(){
            assertAll(()->assertEquals(1,starts),()->assertTrue(saves>=2),()->assertEquals(QUEST_STATE_UNFINISHED,enter.getState()),()->assertEquals(QUEST_STATE_UNSTARTED,hidden.getState()));
        }
    }
    @Test void stillInOwnLoadedOverworldKeepsOriginalRewind()throws Exception{
        var f=new Fixture();f.queueThen(()->{});f.rewound();
    }
    @Test void queuedReturnCannotRewindAfterReenteringDungeon()throws Exception{
        var f=new Fixture();f.queueThen(()->f.move(f.dungeon,SceneLoadState.LOADED));f.preserved();
    }
    @Test void queuedReturnCannotRewindWhileSceneLoading()throws Exception{
        var f=new Fixture();f.queueThen(()->f.player.setSceneLoadState(SceneLoadState.LOADING));f.preserved();
    }
    @Test void queuedReturnCannotRewindInRoom()throws Exception{
        var f=new Fixture();f.queueThen(()->f.move(f.room,SceneLoadState.LOADED));f.preserved();
    }
    @Test void queuedReturnCannotRewindAfterJoiningOtherHost()throws Exception{
        var f=new Fixture();var guestWorld=TestWorld.create(new Player());
        var config=Grasscutter.getConfig().server.game;config.enableScriptInBigWorld=false;
        TestScene other;try{other=new TestScene(guestWorld,3,SceneType.SCENE_WORLD);}finally{config.enableScriptInBigWorld=true;}
        f.queueThen(()->f.move(other,SceneLoadState.LOADED));f.preserved();
    }
    @Test void queuedReturnCannotRewindAfterDisconnect()throws Exception{
        var f=new Fixture();f.queueThen(()->{f.player.setScene(null);f.player.setWorld(null);});f.preserved();
    }
}
