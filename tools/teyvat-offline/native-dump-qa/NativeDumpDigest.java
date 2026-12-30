import com.mongodb.client.MongoClients;
import org.bson.Document;
import org.bson.json.JsonWriterSettings;
import org.bson.json.JsonMode;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Only synthetic DB names. No data values printed; stable canonical BSON document and index fingerprints. */
public final class NativeDumpDigest {
    private static final Set<String> ALIASES=Set.of("teyvat_qa_cloud_native_fixture","teyvat_qa_cloud_benefits_fixture","teyvat_qa_cloud_bp_fixture","teyvat_qa_cloud_quest_fixture","teyvat_qa_guild_prior_fixture","teyvat_qa_daily_calendar_fixture");
    static String digest(List<Document> docs) throws Exception {
        var settings=JsonWriterSettings.builder().outputMode(JsonMode.EXTENDED).build();
        var md=MessageDigest.getInstance("SHA-256");
        for(var d:docs){byte[] b=d.toJson(settings).getBytes(StandardCharsets.UTF_8);md.update(Integer.toString(b.length).getBytes(StandardCharsets.US_ASCII));md.update((byte)':');md.update(b);}
        return HexFormat.of().formatHex(md.digest());
    }
    public static void main(String[] args) throws Exception{
        if(args.length!=1||!ALIASES.contains(args[0]))throw new IllegalArgumentException("synthetic alias only");
        try(var client=MongoClients.create("mongodb://127.0.0.1:29018/?serverSelectionTimeoutMS=3000")){
            var db=client.getDatabase(args[0]);
            if(!"7.0.50".equals(db.runCommand(new Document("buildInfo",1)).getString("version")))throw new IllegalStateException("unexpected Mongo");
            var names=new TreeSet<String>();db.listCollectionNames().into(names);
            if(names.isEmpty())throw new IllegalStateException("empty source");
            for(String name:names){
                if(name.startsWith("system."))continue;
                var coll=db.getCollection(name);
                var rows=coll.find().sort(new Document("_id",1)).into(new ArrayList<>());
                var indexes=coll.listIndexes().into(new ArrayList<>());
                indexes.sort(Comparator.comparing(i->i.getString("name")));
                System.out.println(name+"\t"+rows.size()+"\t"+digest(rows)+"\t"+indexes.size()+"\t"+digest(indexes));
            }
        }
    }
}
