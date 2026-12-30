package emu.grasscutter.game.guild;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import emu.grasscutter.game.guild.NaturalGuildLedger.*;
import emu.grasscutter.utils.JsonUtils;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class GuildPriorRewardRetryTest {
    static final Instant LAST=Instant.parse("2026-12-28T00:59:59Z"),NEXT=LAST.plusSeconds(1);
    static final int UID=998831, ITEM=998832;
    Memory store;NaturalGuildLedger ledger;Player player;GameItem material;ItemData old;
    final List<String> notices=new ArrayList<>();
    @BeforeEach void setup(){
        store=new Memory();ledger=new NaturalGuildLedger(store);
        old=GameData.getItemDataMap().put(ITEM,JsonUtils.decode("{id:"+ITEM+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:20}",ItemData.class));
        player=new Player(){@Override public void save(){}@Override public void sendPacket(emu.grasscutter.net.packet.BasePacket p){}};
        material=new GameItem(GameData.getItemDataMap().get(ITEM),20){@Override public void save(){}};
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(material);
    }
    @AfterEach void cleanup(){if(old==null)GameData.getItemDataMap().remove(ITEM);else GameData.getItemDataMap().put(ITEM,old);}
    boolean grant(Period p,java.util.function.BooleanSupplier reserve){
        // Actual inventory admission and CAS boundary. Fixture material is isolated, not a new configured guild reward.
        return player.getInventory().addItems(List.of(new GameItem(ITEM,p.advice)),ActionReason.ActivityWatcher,InventoryAddPolicy.ALL_OR_NOTHING,reserve,()->{}).allAccepted();
    }
    void earn(Instant time,int count){for(int i=0;i<count;i++)ledger.credit(UID,12,time,new Event(Activity.GATHER,"fixture:"+i),this::grant,notices::add);}
    State status(Period p,Instant time){return store.read(p.key(UID,time),p);}
    @Test void completedDayAndWeekBlockedBeforeRolloverCanRetryAfterLogin(){
        earn(LAST,30);assertEquals(new State(8,Stage.OPEN),status(Period.DAILY,LAST));assertEquals(new State(30,Stage.OPEN),status(Period.WEEKLY,LAST));
        assertTrue(player.getInventory().payItem(ITEM,5));
        new NaturalGuildLedger(store).onLogin(UID,12,NEXT,this::grant,notices::add);
        assertEquals(19,material.getCount());assertEquals(Stage.DELIVERED,status(Period.DAILY,LAST).stage());assertEquals(Stage.DELIVERED,status(Period.WEEKLY,LAST).stage());
        assertEquals(new State(0,Stage.OPEN),status(Period.DAILY,NEXT));assertEquals(new State(0,Stage.OPEN),status(Period.WEEKLY,NEXT));
        assertTrue(notices.stream().anyMatch(s->s.contains(Period.DAILY.date(LAST).toString())));
        new NaturalGuildLedger(store).onLogin(UID,12,NEXT,this::grant,notices::add);assertEquals(19,material.getCount());
    }
    @Test void priorReservedIncompleteAndFutureRecordsNeverReplay(){
        earn(LAST,30);assertTrue(store.reserve(Period.DAILY.key(UID,LAST),Period.DAILY));
        Instant incomplete=LAST.minusSeconds(86400);store.credit(Period.DAILY.key(UID,incomplete),Period.DAILY,"GATHER:one");
        Instant future=NEXT.plusSeconds(86400*2);for(int i=0;i<8;i++)store.credit(Period.DAILY.key(UID,future),Period.DAILY,"GATHER:f"+i);
        for(int i=0;i<8;i++)store.credit(Period.DAILY.key(UID+1,LAST),Period.DAILY,"GATHER:other"+i);
        assertTrue(player.getInventory().payItem(ITEM,5));
        ledger.onLogin(UID,12,NEXT,this::grant,notices::add);
        assertEquals(18,material.getCount());assertEquals(Stage.RESERVED,status(Period.DAILY,LAST).stage());
        assertEquals(Stage.OPEN,status(Period.DAILY,incomplete).stage());assertEquals(Stage.OPEN,status(Period.DAILY,future).stage());
        assertEquals(Stage.OPEN,store.read(Period.DAILY.key(UID+1,LAST),Period.DAILY).stage());
        assertEquals(Stage.DELIVERED,status(Period.WEEKLY,LAST).stage());
    }
    @Test void currentPeriodRetryRemainsUnchanged(){
        earn(NEXT,8);assertEquals(Stage.OPEN,status(Period.DAILY,NEXT).stage());
        assertTrue(player.getInventory().payItem(ITEM,2));
        ledger.onLogin(UID,12,NEXT,this::grant,notices::add);
        assertEquals(19,material.getCount());assertEquals(Stage.DELIVERED,status(Period.DAILY,NEXT).stage());
    }
    static final class Memory implements Store{
        final Map<String,Set<String>> events=new HashMap<>();final Map<String,Stage> stages=new HashMap<>();
        @Override public State read(String key,Period p){return new State(events.getOrDefault(key,Set.of()).size(),stages.getOrDefault(key,Stage.OPEN));}
        @Override public State credit(String key,Period p,String event){if(read(key,p).count()<p.target&&read(key,p).stage()==Stage.OPEN)events.computeIfAbsent(key,k->new HashSet<>()).add(event);return read(key,p);}
        @Override public boolean reserve(String key,Period p){if(read(key,p).count()!=p.target||read(key,p).stage()!=Stage.OPEN)return false;stages.put(key,Stage.RESERVED);return true;}
        @Override public boolean complete(String key,Period p){if(read(key,p).stage()!=Stage.RESERVED)return false;stages.put(key,Stage.DELIVERED);return true;}
        public List<String> completedOpenPriorKeys(int uid,Period p,Instant now){
            String current=p.key(uid,now),prefix=current.substring(0,current.lastIndexOf(':')+1);
            return events.keySet().stream().filter(k->k.startsWith(prefix)&&k.compareTo(current)<0&&read(k,p).count()==p.target&&read(k,p).stage()==Stage.OPEN).sorted().limit(32).toList();
        }
    }
}
