package emu.grasscutter.game.guild;

import static org.junit.jupiter.api.Assertions.*;
import com.mongodb.client.MongoClients;
import dev.morphia.Morphia;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.database.DatabaseManager;
import emu.grasscutter.game.guild.NaturalGuildLedger.*;
import org.bson.Document;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;

/** Explicit isolated Mongo7 fixture only. No real account, no seeded game data. */
@ExtendWith(ServerResourceFixture.class)
@EnabledIfSystemProperty(named="qa.guild.phase",matches="write|read|verify")
final class GuildPriorRewardMongoTest {
    static final String URI="mongodb://127.0.0.1:29019/?serverSelectionTimeoutMS=3000";
    static final String DB="teyvat_qa_guild_prior_fixture";
    static final int UID=998831;
    static final Instant LAST=Instant.parse("2026-12-28T00:59:59Z"),NEXT=LAST.plusSeconds(1),RESERVED=LAST.minusSeconds(86400),INCOMPLETE=LAST.minusSeconds(2*86400),FUTURE=NEXT.plusSeconds(86400*2);
    @Test void persistedOlderPeriodRetry()throws Exception{
        String phase=System.getProperty("qa.guild.phase");
        try(var client=MongoClients.create(URI)){
            var db=client.getDatabase(DB);
            assertEquals("7.0.50",db.runCommand(new Document("buildInfo",1)).getString("version"));
            var field=DatabaseManager.class.getDeclaredField("gameDatastore");field.setAccessible(true);var previous=field.get(null);
            field.set(null,Morphia.createDatastore(client,DB));
            try{
                var store=new NaturalGuildMongoStore();
                var ledger=new NaturalGuildLedger(store);
                var collection=db.getCollection(NaturalGuildMongoStore.COLLECTION);
                if(phase.equals("write")){
                    assertEquals(0,collection.countDocuments());
                    for(int i=0;i<30;i++)ledger.credit(UID,12,LAST,new Event(Activity.GATHER,"fixture:"+i),(p,r)->false,s->{});
                    for(int i=0;i<8;i++){
                        store.credit(Period.DAILY.key(UID,RESERVED),Period.DAILY,"GATHER:reserved"+i);
                        store.credit(Period.DAILY.key(UID+1,LAST),Period.DAILY,"GATHER:other"+i);
                        store.credit(Period.DAILY.key(UID,FUTURE),Period.DAILY,"GATHER:future"+i);
                    }
                    assertTrue(store.reserve(Period.DAILY.key(UID,RESERVED),Period.DAILY));
                    store.credit(Period.DAILY.key(UID,INCOMPLETE),Period.DAILY,"GATHER:one");
                    assertEquals(6,collection.countDocuments());
                    assertEquals(new State(8,Stage.OPEN),store.read(Period.DAILY.key(UID,LAST),Period.DAILY));
                    assertEquals(new State(30,Stage.OPEN),store.read(Period.WEEKLY.key(UID,LAST),Period.WEEKLY));
                }else{
                    var paid=new AtomicInteger();var notices=new ArrayList<String>();
                    if(phase.equals("read")){
                        assertEquals(Stage.OPEN,store.read(Period.DAILY.key(UID,LAST),Period.DAILY).stage());
                        assertEquals(Stage.OPEN,store.read(Period.WEEKLY.key(UID,LAST),Period.WEEKLY).stage());
                    }
                    Grant grant=(p,reserve)->{if(!reserve.getAsBoolean())return false;paid.incrementAndGet();return true;};
                    ledger.onLogin(UID,12,NEXT,grant,notices::add);
                    assertEquals(phase.equals("read")?2:0,paid.get());
                    assertEquals(Stage.DELIVERED,store.read(Period.DAILY.key(UID,LAST),Period.DAILY).stage());
                    assertEquals(Stage.DELIVERED,store.read(Period.WEEKLY.key(UID,LAST),Period.WEEKLY).stage());
                    assertEquals(Stage.RESERVED,store.read(Period.DAILY.key(UID,RESERVED),Period.DAILY).stage());
                    assertEquals(Stage.OPEN,store.read(Period.DAILY.key(UID,INCOMPLETE),Period.DAILY).stage());
                    assertEquals(Stage.OPEN,store.read(Period.DAILY.key(UID,FUTURE),Period.DAILY).stage());
                    assertEquals(Stage.OPEN,store.read(Period.DAILY.key(UID+1,LAST),Period.DAILY).stage());
                    assertEquals(6,collection.countDocuments());
                }
            }finally{field.set(null,previous);}
        }
    }
}
