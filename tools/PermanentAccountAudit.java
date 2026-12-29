import java.io.*;
import java.util.*;
import com.mongodb.client.*;
import com.mongodb.client.model.Filters;
import org.bson.Document;
/** Read only, credential-free audit. Identity arrives on stdin, never argv or output. */
public class PermanentAccountAudit {
    static final String DB="teyvat_permanent_f2p";
    public static void main(String[] a) {
        try {
            if(a.length!=4)throw new IllegalArgumentException("args");
            int port=Integer.parseInt(a[0]);long pid=Long.parseLong(a[1]);
            if(port<1024||port>65535)throw new IllegalArgumentException("port");
            String line=new BufferedReader(new InputStreamReader(System.in)).readLine();
            var input=Document.parse(line);String mode=input.getString("mode");
            if(!Set.of("empty","registered").contains(mode))throw new IllegalArgumentException("mode");
            try(var c=MongoClients.create("mongodb://127.0.0.1:"+port+"/?directConnection=true&serverSelectionTimeoutMS=2000&connectTimeoutMS=2000&socketTimeoutMS=5000")){
                var admin=c.getDatabase("admin");admin.runCommand(new Document("ping",1));
                var ss=admin.runCommand(new Document("serverStatus",1));
                var f=admin.runCommand(new Document("getParameter",1).append("featureCompatibilityVersion",1));
                if(((Number)ss.get("pid")).longValue()!=pid||!a[2].equals(ss.getString("version"))||!a[3].equals(f.get("featureCompatibilityVersion",Document.class).getString("version")))throw new IllegalStateException("owner/version");
                for(String name:c.listDatabaseNames())if(!Set.of("admin","config","local",DB).contains(name))throw new IllegalStateException("other database");
                var db=c.getDatabase(DB);long count=db.getCollection("accounts").countDocuments();
                if(mode.equals("empty")){
                    if(count!=0 || db.listCollectionNames().iterator().hasNext())throw new IllegalStateException("existing objects");
                    System.out.println("PERMANENT_EMPTY_DB_OK");return;
                }
                String username=input.getString("username"),uid=input.getString("uid");
                if(username==null||!username.matches("[A-Za-z0-9_-]{3,32}")||uid==null||!uid.matches("[0-9]{1,10}"))throw new IllegalArgumentException("identity");
                var account=db.getCollection("accounts").find(Filters.eq("username",username)).first();
                if(account==null||count!=1||!uid.equals(account.getString("_id")))throw new IllegalStateException("identity");
                String hash=account.getString("password"), session=account.getString("sessionKey");Object perms=account.get("permissions"), reserved=account.get("reservedPlayerId");
                if(hash==null||!hash.matches("\\$2[aby]\\$12\\$[./A-Za-z0-9]{53}")||session==null||session.isBlank()||!(perms==null||perms instanceof List<?> l&&l.isEmpty())||!(reserved==null||Integer.valueOf(0).equals(reserved)))throw new IllegalStateException("account policy");
                int nonemptyOther=0;long playerCount=db.getCollection("players").countDocuments();
                for(String name:db.listCollectionNames())if(!Set.of("accounts","counters").contains(name)&&db.getCollection(name).countDocuments()!=0)nonemptyOther++;
                if(playerCount!=0||nonemptyOther!=0)throw new IllegalStateException("unexpected player progress");
                System.out.println("PERMANENT_ACCOUNT_AUDIT_OK");
            }
        }catch(Exception ignored){System.out.println("PERMANENT_ACCOUNT_AUDIT_BLOCKED");System.exit(1);}
    }
}
