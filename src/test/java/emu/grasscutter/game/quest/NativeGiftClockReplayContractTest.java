package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;
import static emu.grasscutter.game.quest.enums.QuestContent.*;
import static emu.grasscutter.game.quest.enums.QuestState.*;

import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.data.excels.giving.GivingData;
import emu.grasscutter.data.excels.giving.GivingGroupData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.game.quest.content.ContentGameTimeTick;
import emu.grasscutter.game.quest.enums.*;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.World;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.ClientSetGameTimeReqOuterClass.ClientSetGameTimeReq;
import emu.grasscutter.net.proto.ClientSetGameTimeRspOuterClass.ClientSetGameTimeRsp;
import emu.grasscutter.net.proto.ItemGivingReqOuterClass.ItemGivingReq;
import emu.grasscutter.net.proto.ItemGivingRspOuterClass.ItemGivingRsp;
import emu.grasscutter.net.proto.ItemParamOuterClass.ItemParam;
import emu.grasscutter.net.proto.PacketHeadOuterClass.PacketHead;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerClientSetGameTimeReq;
import emu.grasscutter.server.packet.recv.HandlerItemGivingReq;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Test-only replay contracts from native summary, not a raw packet replay.
 * Gift IDs/count/item match public recorded facts; fixture groups are intentionally minimal.
 * World clock tests use recorded 550 -> 1132 minutes; header sequence is synthetic.
 * Plot token for 201207 was not recorded; generic synthetic retry controls deliberately
 * do not use the actual 201207 ID as a packet parameter.
 */
@ExtendWith(ServerResourceFixture.class)
class NativeGiftClockReplayContractTest {
    static final Gson GSON = new Gson();
    static final int GIFT_A=201201, GROUP_A=20120101, STEP_A=201210, ITEM_A=100024;
    static final int GIFT_B=201202, GROUP_B=20120201, STEP_B=201216, ITEM_B=100027;
    static final int CLOCK_STEP=201306, SYNTH_PLOT_TOKEN=990021;
    private final Map<Integer,ItemData> oldItems=new HashMap<>();
    private final Map<Integer,GivingData> oldGivings=new HashMap<>();
    private final Map<Integer,GivingGroupData> oldGroups=new HashMap<>();
    private final List<BasePacket> replies=new CopyOnWriteArrayList<>();
    private GameServer server;
    private FixturePlayer player;
    private GameSession session;

    static final class FixturePlayer extends Player {
        final FixtureInventory inventory=new FixtureInventory(this);
        int saves;
        final List<Integer> notices=new CopyOnWriteArrayList<>();
        @Override public Inventory getInventory(){ return inventory; }
        @Override public void save(){ saves++; } // no DB in resource-free fixture
        @Override public void sendPacket(BasePacket p){ notices.add(p.getOpcode()); }
    }

    static final class FixtureInventory extends Inventory {
        FixtureInventory(Player player){super(player);}
        GameItem stock(int id,int count){
            var item=new GameItem(id,count);item.setOwner(getPlayer());
            getItems().put(item.getGuid(),item);
            getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(item);
            return item;
        }
        @Override public synchronized boolean removeItem(GameItem item,int count){
            if (item==null || count<=0 || item.getCount()<count)return false;
            item.setCount(item.getCount()-count);return true;
        }
    }

    @BeforeEach void setup()throws Exception{
        for(int id:new int[]{ITEM_A,ITEM_B}){
            var item=GSON.fromJson("{\"id\":"+id+",\"itemType\":\"ITEM_MATERIAL\",\"stackLimit\":100}",ItemData.class);
            oldItems.put(id,GameData.getItemDataMap().put(id,item));
        }
        seedGiving(GIFT_A,GROUP_A,ITEM_A);
        seedGiving(GIFT_B,GROUP_B,ITEM_B);
        server=TestPlayers.server();
        var q=GameServer.class.getDeclaredField("questSystem");q.setAccessible(true);
        q.set(server,new QuestSystem(server));
        player=new FixturePlayer();player.setUid(991920);
        session=new GameSession(server){
            @Override public void send(BasePacket packet){replies.add(packet);}
        };
        session.setState(GameSession.SessionState.ACTIVE);
        session.setPlayer(player);player.setSession(session);
    }
    void seedGiving(int give,int group,int item){
        // Minimal authored-style test fixture: only the actually granted accepted item.
        var data=GSON.fromJson("""
            {"Id":%d,"givingType":"GIVING_TYPE_QUEST","givingMethod":"GIVING_METHOD_GROUP",
             "givingGroupIds":[%d],"givingGroupCount":1,"isRemoveItem":true}
            """.formatted(give,group),GivingData.class);
        var groupData=GSON.fromJson("{\"Id\":"+group+",\"ItemIds\":["+item+"]}",GivingGroupData.class);
        oldGivings.put(give,GameData.getGivingDataMap().put(give,data));
        oldGroups.put(group,GameData.getGivingGroupDataMap().put(group,groupData));
    }
    @AfterEach void restore()throws Exception{
        awaitEvents();
        oldItems.forEach((k,v)->{if(v==null)GameData.getItemDataMap().remove(k.intValue());else GameData.getItemDataMap().put(k.intValue(),v);});
        oldGivings.forEach((k,v)->{if(v==null)GameData.getGivingDataMap().remove(k.intValue());else GameData.getGivingDataMap().put(k.intValue(),v);});
        oldGroups.forEach((k,v)->{if(v==null)GameData.getGivingGroupDataMap().remove(k.intValue());else GameData.getGivingGroupDataMap().put(k.intValue(),v);});
    }
    static void awaitEvents()throws Exception{QuestManager.eventExecutor.submit(()->{}).get(5,TimeUnit.SECONDS);}

    GameQuest activeQuest(int subId, String cond,String fail){
        int mainId=subId/100;
        var data=GSON.fromJson("""
              {"subId":%d,"mainId":%d,"finishCondComb":"LOGIC_AND",
               "finishCond":[%s],"failCond":[%s]}
              """.formatted(subId,mainId,cond,fail),QuestData.class);
        var parent=new GameMainQuest(){
            final Map<Integer,GameQuest> children=new HashMap<>();
            @Override public Player getOwner(){return player;}
            @Override public Map<Integer,GameQuest> getChildQuests(){return children;}
            @Override public List<GameQuest> getActiveQuests(){return children.values().stream().filter(x->x.getState()==QUEST_STATE_UNFINISHED).toList();}
            @Override public ParentQuestState getState(){return ParentQuestState.PARENT_QUEST_STATE_NONE;}
            @Override public void save(){}
        };
        try {var talks=GameMainQuest.class.getDeclaredField("talks");talks.setAccessible(true);talks.set(parent,new HashMap<>());}
        catch(ReflectiveOperationException e){throw new AssertionError(e);}
        parent.setAddedByCommand(true); // fixture state only; not a real GM quest action
        var quest=new GameQuest(parent,data){
            @Override public void finish(){setState(QUEST_STATE_FINISHED);} // record reached finish boundary, no story side effects
            @Override public void save(){}
        };
        quest.setState(QUEST_STATE_UNFINISHED);
        parent.getChildQuests().put(subId,quest);
        player.getQuestManager().getMainQuests().put(mainId,parent);
        return quest;
    }

    GameQuest giftQuest(int step,int giving,int group){
        // Public report proved giving/group association, not exact encoded second condition param;
        // use explicit matching group as stricter synthetic fixture; separate wildcard control below.
        return activeQuest(step,"{\"type\":\"QUEST_CONTENT_FINISH_ITEM_GIVING\",\"param\":["+giving+","+group+"]}","");
    }
    ItemGivingRsp give(int id,int material,int count)throws Exception{
        replies.clear();
        var req=ItemGivingReq.newBuilder().setGivingId(id);
        if(material!=0)req.addItemParamList(ItemParam.newBuilder().setItemId(material).setCount(count).build());
        new HandlerItemGivingReq().handle(session,new byte[0],req.build().toByteArray());
        awaitEvents();
        return ItemGivingRsp.parseFrom(replies.stream().filter(p->p.getOpcode()==PacketOpcodes.ItemGivingRsp).findFirst().orElseThrow().getData());
    }
    void successAndNoDuplicate(int step,int giving,int group,int material)throws Exception{
        var q=giftQuest(step,giving,group);var stock=player.inventory.stock(material,3);
        var r=give(giving,material,1);
        assertEquals(0,r.getRetcode());assertEquals(giving,r.getGivingId());assertEquals(group,r.getGivingGroupId());
        assertArrayEquals(new int[]{1},q.getFinishProgressList());
        assertEquals(QUEST_STATE_FINISHED,q.getState());assertEquals(2,stock.getCount());
        assertNotEquals(0,give(giving,material,1).getRetcode());assertEquals(2,stock.getCount());
    }

    @Test void observedGift201210MatchesItsGroupAndPaysOnlyOnce()throws Exception{successAndNoDuplicate(STEP_A,GIFT_A,GROUP_A,ITEM_A);}
    @Test void observedGift201216MatchesItsGroupAndPaysOnlyOnce()throws Exception{successAndNoDuplicate(STEP_B,GIFT_B,GROUP_B,ITEM_B);}
    @Test void invalidAmountWrongGroupAndMissingItemCannotAdvanceGift()throws Exception{
        var q=giftQuest(STEP_A,GIFT_A,GROUP_A);
        var a=player.inventory.stock(ITEM_A,3);var b=player.inventory.stock(ITEM_B,3);
        assertNotEquals(0,give(GIFT_A,ITEM_A,2).getRetcode());
        assertNotEquals(0,give(GIFT_A,ITEM_B,1).getRetcode());
        assertNotEquals(0,give(GIFT_A,0,0).getRetcode());
        assertEquals(3,a.getCount());assertEquals(3,b.getCount());
        a.setCount(0);assertNotEquals(0,give(GIFT_A,ITEM_A,1).getRetcode());
        assertArrayEquals(new int[]{0},q.getFinishProgressList());assertEquals(QUEST_STATE_UNFINISHED,q.getState());
    }
    @Test void wrongGivingIdAndUnstartedQuestDoNotCharge()throws Exception{
        var q=giftQuest(STEP_A,GIFT_A,GROUP_A);
        var a=player.inventory.stock(ITEM_A,3);var b=player.inventory.stock(ITEM_B,3);
        assertNotEquals(0,give(GIFT_B,ITEM_B,1).getRetcode());assertEquals(3,b.getCount());
        q.setState(QUEST_STATE_UNSTARTED);
        assertNotEquals(0,give(GIFT_A,ITEM_A,1).getRetcode());assertEquals(3,a.getCount());
    }
    @Test void wildcardGroupAuthoredStyleStillAcceptsKnownGiving()throws Exception{
        // Generic compatibility control; actual second quest field unknown.
        var q=giftQuest(STEP_A,GIFT_A,0);var a=player.inventory.stock(ITEM_A,2);
        assertEquals(0,give(GIFT_A,ITEM_A,1).getRetcode());
        assertEquals(1,a.getCount());assertEquals(QUEST_STATE_FINISHED,q.getState());
    }

    World world(boolean locked,int minute)throws Exception{
        player.setProperty(PlayerProperty.PROP_IS_GAME_TIME_LOCKED,locked?1:0,false);
        player.recordPlayerGameTime(minute*1000L);
        var world=new World(player);player.setWorld(world);world.getPlayers().add(player);
        // Freeze test clock to remove wall-clock drift; not a production lock bypass.
        var paused=World.class.getDeclaredField("isPaused");paused.setAccessible(true);paused.setBoolean(world,true);
        return world;
    }
    ClientSetGameTimeRsp clockRequest(int minute)throws Exception{
        replies.clear();
        var req=ClientSetGameTimeReq.newBuilder().setGameTime(minute).setClientGameTime(minute).build();
        var header=PacketHead.newBuilder().setClientSequenceId(123).build(); // synthetic, raw native header not observed
        new HandlerClientSetGameTimeReq().handle(session,header.toByteArray(),req.toByteArray());
        awaitEvents();
        return ClientSetGameTimeRsp.parseFrom(replies.stream().filter(p->p.getOpcode()==PacketOpcodes.ClientSetGameTimeRsp).findFirst().orElseThrow().getData());
    }
    GameQuest clockQuest(){
        return activeQuest(CLOCK_STEP,"{\"type\":\"QUEST_CONTENT_GAME_TIME_TICK\",\"param\":[0,0],\"param_str\":\"18,24\"}","");
    }
    @Test void persistedLockBlocksClockAndLeavesQuestUnchanged()throws Exception{
        var w=world(true,550);var q=clockQuest();q.setStartGameDay(w.getTotalGameTimeDays());
        assertTrue(w.isTimeLocked());
        var r=clockRequest(1132);
        assertEquals(Retcode.RET_PLAYER_TIME_LOCKED_VALUE,r.getRetcode());assertEquals(550,w.getTotalGameTimeMinutes());
        assertArrayEquals(new int[]{0},q.getFinishProgressList());assertEquals(QUEST_STATE_UNFINISHED,q.getState());
        assertFalse(player.notices.contains(PacketOpcodes.PlayerGameTimeNotify));
    }
    @Test void fixtureUnlockRequiresNewWorldThenRecordedClockRequestAdvancesPredicate()throws Exception{
        var old=world(true,550);var q=clockQuest();q.setStartGameDay(old.getTotalGameTimeDays());
        player.setProperty(PlayerProperty.PROP_IS_GAME_TIME_LOCKED,0,false);
        assertTrue(old.isTimeLocked(),"persisted change alone must not retroactively mutate the existing world");
        // Fresh constructor is the relog world boundary; no client reconnect simulation.
        var fresh=world(false,550);
        assertFalse(fresh.isTimeLocked());
        var r=clockRequest(1132);
        assertEquals(0,r.getRetcode());assertEquals(1132,fresh.getTotalGameTimeMinutes());assertEquals(1132000L,player.getPlayerGameTime());
        assertTrue(player.notices.contains(PacketOpcodes.PlayerGameTimeNotify));
        assertArrayEquals(new int[]{1},q.getFinishProgressList());assertEquals(QUEST_STATE_FINISHED,q.getState());
    }
    @Test void authored18To24BoundariesUseExclusiveEnd()throws Exception{
        var w=world(false,1079);var q=clockQuest();q.setStartGameDay(w.getTotalGameTimeDays());
        var predicate=new ContentGameTimeTick();var cond=q.getQuestData().getFinishCond().getFirst();
        assertFalse(predicate.execute(q,cond,""));
        w.changeTime(1080_000L);assertTrue(predicate.execute(q,cond,""));
        w.changeTime(1439_000L);assertTrue(predicate.execute(q,cond,""));
        w.changeTime(1440_000L);assertFalse(predicate.execute(q,cond,""));
    }
    @Test void plotRetryGenericControlsDoNotClaimUnknown201207PacketToken(){
        int syntheticStep=990020;
        String fin="{\"type\":\"QUEST_CONTENT_FINISH_PLOT\",\"param\":["+SYNTH_PLOT_TOKEN+",0],\"param_str\":\"synthetic\"}";
        String fail="{\"type\":\"QUEST_CONTENT_NOT_FINISH_PLOT\",\"param\":["+SYNTH_PLOT_TOKEN+",0],\"param_str\":\"synthetic\"}";
        var q=activeQuest(syntheticStep,fin,fail);var system=new QuestSystem(null);
        var qd=q.getQuestData();
        assertFalse(GameMainQuest.updateContentProgress(system,q,qd.getFinishCond(),q.getFinishProgressList(),QUEST_CONTENT_FINISH_PLOT,"synthetic",990022));
        assertTrue(GameMainQuest.updateContentProgress(system,q,qd.getFailCond(),q.getFailProgressList(),true,QUEST_CONTENT_NOT_FINISH_PLOT,"synthetic",SYNTH_PLOT_TOKEN));
        assertArrayEquals(new int[]{1},q.getFailProgressList());
        // Fresh synthetic attempt, not a forced reset of observed 201207.
        q=activeQuest(syntheticStep,fin,fail);qd=q.getQuestData();
        assertTrue(GameMainQuest.updateContentProgress(system,q,qd.getFinishCond(),q.getFinishProgressList(),QUEST_CONTENT_FINISH_PLOT,"synthetic",SYNTH_PLOT_TOKEN));
        assertFalse(GameMainQuest.updateContentProgress(system,q,qd.getFinishCond(),q.getFinishProgressList(),QUEST_CONTENT_FINISH_PLOT,"synthetic",SYNTH_PLOT_TOKEN));
    }
}

