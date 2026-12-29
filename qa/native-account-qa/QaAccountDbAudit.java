import com.mongodb.client.*;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import org.bson.Document;
import java.util.*;
public final class QaAccountDbAudit {
 public static void main(String[] args){
  if(args.length!=4 || !args[1].matches("teyvat_qa_natural_[a-z0-9_]{1,32}"))System.exit(2);
  int port=Integer.parseInt(args[0]);if(port<1024||port>65535)System.exit(2);
  String alias=args[1], username=args[2],uid=args[3];
  if(!username.matches("qa_[a-z0-9]{8,24}")||!uid.matches("[0-9]{1,10}"))System.exit(2);
  try(var client=MongoClients.create("mongodb://127.0.0.1:"+port+"/?serverSelectionTimeoutMS=3000&connectTimeoutMS=2000&socketTimeoutMS=3000")){
   boolean isolated=true;for(String db:client.listDatabaseNames())if(!Set.of("admin","config","local",alias).contains(db))isolated=false;
   var db=client.getDatabase(alias);
   long accounts=db.getCollection("accounts").countDocuments();
   Document doc=db.getCollection("accounts").find(Filters.eq("username",username))
     .projection(Projections.include("_id","username","password","permissions","reservedPlayerId","sessionKey")).first();
   boolean uidMatch=doc!=null&&uid.equals(doc.getString("_id"));
   String hash=doc==null?null:doc.getString("password");
   boolean hashed=hash!=null&&hash.matches("\\$2[aby]\\$12\\$[./A-Za-z0-9]{53}");
   Object permissions=doc==null?null:doc.get("permissions");
   boolean noPerms=doc!=null&&(permissions==null||(permissions instanceof List<?>l&&l.isEmpty()));
   boolean session=doc!=null&&doc.getString("sessionKey")!=null&&!doc.getString("sessionKey").isBlank();
   boolean noReserved=doc!=null&&(doc.get("reservedPlayerId")==null||Integer.valueOf(0).equals(doc.get("reservedPlayerId")));
   long players=db.getCollection("players").countDocuments(),items=db.getCollection("items").countDocuments(),
    mail=db.getCollection("mail").countDocuments(),gacha=db.getCollection("gachas").countDocuments(),bp=db.getCollection("battlepass").countDocuments();
   boolean pass=isolated&&accounts==1&&uidMatch&&hashed&&noPerms&&session&&noReserved&&players==0&&items==0&&mail==0&&gacha==0&&bp==0;
   // Never serialize the account, hash, username, UID or token.
   System.out.printf("QA_DB_AUDIT {\"pass\":%b,\"isolated\":%b,\"accounts\":%d,\"uid_match\":%b,\"bcrypt12\":%b,\"no_permissions\":%b,\"session_present\":%b,\"no_reserved_uid\":%b,\"players\":%d,\"items\":%d,\"mail\":%d,\"gacha\":%d,\"battlepass\":%d}%n",pass,isolated,accounts,uidMatch,hashed,noPerms,session,noReserved,players,items,mail,gacha,bp);
   if(!pass)System.exit(1);
  }catch(Exception ignored){System.out.println("QA_DB_AUDIT {\"pass\":false,\"reason\":\"db_query_failed\"}");System.exit(1);}
 }
}
