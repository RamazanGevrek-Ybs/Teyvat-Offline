package emu.grasscutter.game.guild;

import com.mongodb.MongoWriteException;
import com.mongodb.WriteConcern;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Projections;
import emu.grasscutter.database.DatabaseManager;
import emu.grasscutter.database.DatabaseHelper;
import emu.grasscutter.game.guild.NaturalGuildLedger.*;
import org.bson.Document;
import java.util.List;
import java.util.ArrayList;
import java.time.Instant;

/** A single document per player/period, atomic credit and claim reservation. No TTL. */
final class NaturalGuildMongoStore implements Store {
    static final String COLLECTION = "natural_guild_periods";
    private MongoCollection<Document> collection() {
        return DatabaseManager.getGameDatabase().getCollection(COLLECTION)
                .withWriteConcern(WriteConcern.JOURNALED);
    }
    private void ensure(String key, Period p) {
        try {
            DatabaseHelper.runSynchronousDatabaseWrite(()->collection().insertOne(new Document("_id",key).append("schema",NaturalGuildLedger.SCHEMA)
                    .append("period",p.name()).append("target",p.target)
                    .append("count",0).append("events",List.of())
                    .append("stage",Stage.OPEN.name()).append("rewards",rewards(p))));
        } catch(MongoWriteException conflict) {
            if(conflict.getError()==null || conflict.getError().getCode()!=11000) throw conflict;
        }
    }
    private static Document rewards(Period p) {
        return new Document("201",p.primogems).append("102",p.adventureExp)
                .append("202",p.mora).append("104001",p.advice);
    }
    private org.bson.conversions.Bson identity(String key, Period p) {
        return Filters.and(Filters.eq("_id",key),Filters.eq("schema",NaturalGuildLedger.SCHEMA),
                Filters.eq("period",p.name()),Filters.eq("target",p.target));
    }
    @Override public State read(String key, Period p) {
        Document d=collection().find(Filters.eq("_id",key)).first();
        if(d==null) return new State(0,Stage.OPEN);
        if(!Integer.valueOf(NaturalGuildLedger.SCHEMA).equals(d.getInteger("schema"))
                || !p.name().equals(d.getString("period"))
                || !Integer.valueOf(p.target).equals(d.getInteger("target"))
                || !rewards(p).equals(d.get("rewards")))
            throw new IllegalStateException("Unsupported guild ledger schema; migration required");
        Integer count=d.getInteger("count");
        List<String> events=d.getList("events",String.class);
        if(count==null || count<0 || count>p.target || events==null || count!=events.size()
                || new java.util.HashSet<>(events).size()!=events.size())
            throw new IllegalStateException("Guild ledger integrity check failed");
        Stage stage=Stage.valueOf(d.getString("stage"));
        if(stage!=Stage.OPEN && count!=p.target) throw new IllegalStateException("invalid guild receipt");
        return new State(count,stage);
    }
    @Override public List<String> completedOpenPriorKeys(int uid,Period p,Instant now) {
        String current=p.key(uid,now);
        String prefix="guild-v1:"+uid+":"+p.name()+":";
        // _id prefix and strict older date separate users/periods without a schema migration.
        // Do not replay RESERVED/DELIVERED receipts or incomplete periods.
        var query=Filters.and(Filters.regex("_id","^"+prefix+"[0-9]{4}-[0-9]{2}-[0-9]{2}$"),
                Filters.lt("_id",current),Filters.eq("schema",NaturalGuildLedger.SCHEMA),
                Filters.eq("period",p.name()),Filters.eq("target",p.target),
                Filters.eq("count",p.target),Filters.eq("stage",Stage.OPEN.name()));
        var keys=new ArrayList<String>();
        for(var row:collection().find(query).projection(Projections.include("_id"))
                .sort(Sorts.ascending("_id")).limit(NaturalGuildLedger.PRIOR_RETRY_LIMIT))
            keys.add(row.getString("_id"));
        return List.copyOf(keys);
    }
    @Override public State credit(String key,Period p,String event) {
        State before=read(key,p);
        if(before.count()>=p.target || before.stage()!=Stage.OPEN) return before;
        ensure(key,p);
        read(key,p); // refuse unsupported/malformed data before any write
        DatabaseHelper.runSynchronousDatabaseWrite(()->collection().updateOne(Filters.and(identity(key,p),Filters.eq("stage",Stage.OPEN.name()),
                        Filters.lt("count",p.target),Filters.ne("events",event)),
                Updates.combine(Updates.addToSet("events",event),Updates.inc("count",1))));
        return read(key,p);
    }
    @Override public boolean reserve(String key,Period p) {
        return DatabaseHelper.callSynchronousDatabaseWrite(()->collection().updateOne(Filters.and(identity(key,p),Filters.eq("stage",Stage.OPEN.name()),
                        Filters.eq("count",p.target)),
                Updates.set("stage",Stage.RESERVED.name())).getModifiedCount()==1);
    }
    @Override public boolean complete(String key,Period p) {
        return DatabaseHelper.callSynchronousDatabaseWrite(()->collection().updateOne(Filters.and(identity(key,p),Filters.eq("stage",Stage.RESERVED.name()),
                        Filters.eq("count",p.target)),
                Updates.set("stage",Stage.DELIVERED.name())).getModifiedCount()==1);
    }
}
