import java.nio.file.*;
import java.util.*;
import com.mongodb.client.*;
import org.bson.*;
import org.bson.json.*;
/** Standalone read-only metadata and EJSON helper; never starts Grasscutter. */
public class PermanentSaveInventory {
    static final JsonWriterSettings E=JsonWriterSettings.builder().outputMode(JsonMode.EXTENDED).build();
    public static void main(String[] a) throws Exception {
        if (a.length != 5 && a.length != 6) throw new IllegalArgumentException("args");
        var uri="mongodb://127.0.0.1:"+Integer.parseInt(a[0])+"/?directConnection=true&serverSelectionTimeoutMS=2000&connectTimeoutMS=2000&socketTimeoutMS=10000";
        try (var c=MongoClients.create(uri)) {
            var admin=c.getDatabase("admin"); admin.runCommand(new Document("ping",1));
            var ss=admin.runCommand(new Document("serverStatus",1));
            if (((Number)ss.get("pid")).longValue()!=Long.parseLong(a[1]) || !a[2].equals(ss.getString("version"))) throw new IllegalStateException("owned PID/version mismatch");
            var f=admin.runCommand(new Document("getParameter",1).append("featureCompatibilityVersion",1));
            if (!a[3].equals(f.get("featureCompatibilityVersion",Document.class).getString("version"))) throw new IllegalStateException("FCV mismatch");
            if (a[4].equals("check") && a.length==5) {System.out.println("OWNER_VERSION_FCV_OK");return;}
            if (!a[4].equals("teyvat_permanent_f2p") || a.length!=6) throw new IllegalArgumentException("scope");
            var db=c.getDatabase(a[4]);Path out=Path.of(a[5]);Files.createDirectory(out);
            List<Document> entries=new ArrayList<>();int i=0;
            for (Document d:db.listCollections()) {
                String n=d.getString("name"), file="collection-"+(++i)+".jsonl";
                if (!"collection".equals(d.getString("type"))) throw new IllegalStateException("view or unsupported collection");
                var col=db.getCollection(n);List<Document> indexes=new ArrayList<>();
                for (Document index:col.listIndexes())indexes.add(index);
                long count=col.countDocuments();
                try (var writer=Files.newBufferedWriter(out.resolve(file))) {
                    for (Document row:col.find()) {writer.write(row.toJson(E));writer.newLine();}
                }
                entries.add(new Document("name",n).append("file",file).append("count",count).append("options",d.get("options",Document.class)).append("indexes",indexes));
            }
            Files.writeString(out.resolve("meta.tmp"),new Document("entries",entries).toJson(E));
            System.out.println("READ_ONLY_EXPORT_OK");
        }
    }
}
