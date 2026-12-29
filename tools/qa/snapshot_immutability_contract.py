#!/usr/bin/env python3
"""Compile exact StoryWalkSnapshot against deterministic in-memory Mongo/Player doubles."""
import hashlib
from pathlib import Path
import subprocess
import sys
import tempfile

STUBS={
"com/mongodb/WriteConcern.java":"""package com.mongodb;
public class WriteConcern {public static final WriteConcern ACKNOWLEDGED=new WriteConcern();}""",
"org/bson/Document.java":"""package org.bson;
import java.util.*;
public class Document extends LinkedHashMap<String,Object>{
 public Document(String k,Object v){put(k,v);}public Document append(String k,Object v){put(k,v);return this;}
 public String getString(String k){return (String)get(k);}
 public Integer getInteger(String k){return (Integer)get(k);}
 public Integer getInteger(String k,int d){return containsKey(k)?getInteger(k):d;}
}""",
"com/mongodb/client/MongoCursor.java":"""package com.mongodb.client;
import java.util.*;
public class MongoCursor<T> implements Iterator<T>,AutoCloseable{
 private final Iterator<T> i;public MongoCursor(List<T> v){i=v.iterator();}
 public boolean hasNext(){return i.hasNext();}public T next(){return i.next();}public void close(){}
}""",
"com/mongodb/client/MongoIterable.java":"""package com.mongodb.client;
import java.util.*;import org.bson.Document;
public class MongoIterable<T> implements Iterable<T>{
 final List<T> data;MongoIterable(List<T> x){data=x;}
 public MongoCursor<T> iterator(){return new MongoCursor<>(data);}
 public T first(){return data.isEmpty()?null:data.get(0);}
 public MongoIterable<T> sort(Document by){return this;}
}""",
"com/mongodb/client/MongoClients.java":"""package com.mongodb.client;
import java.util.*;import java.util.concurrent.*;
public class MongoClients {
 private static final Map<String,MongoDatabase> dbs=new ConcurrentHashMap<>();
 public static volatile String failCollection;
 public static volatile String raceDatabase;
 public static volatile CyclicBarrier raceBarrier;
 public static void reset(){dbs.clear();failCollection=null;raceDatabase=null;raceBarrier=null;}
 public static MongoDatabase db(String n){return dbs.computeIfAbsent(n,MongoDatabase::new);}
 public static Client create(String ignored){return new Client();}
 public static class Client implements AutoCloseable{
 public MongoDatabase getDatabase(String n){return db(n);}public void close(){}
 }}""",
"com/mongodb/client/MongoDatabase.java":"""package com.mongodb.client;
import java.util.*;import java.util.concurrent.*;import org.bson.Document;import com.mongodb.WriteConcern;
public class MongoDatabase {
 final String name;final Map<String,List<Document>> collections=new LinkedHashMap<>();public int drops;
 MongoDatabase(String n){name=n;}public String getName(){return name;}
 public MongoDatabase withWriteConcern(WriteConcern ignored){return this;}
 public MongoIterable<String> listCollectionNames(){
  List<String> v; synchronized(this){v=new ArrayList<>(collections.keySet());}
  if(v.isEmpty()&&name.equals(MongoClients.raceDatabase)&&MongoClients.raceBarrier!=null){
    try{MongoClients.raceBarrier.await(3,TimeUnit.SECONDS);}catch(Exception e){throw new RuntimeException(e);}
  }
  return new MongoIterable<>(v);
 }
 public MongoCollection getCollection(String n){return new MongoCollection(this,n);}
 public synchronized void drop(){drops++;collections.clear();}
}""",
"com/mongodb/client/MongoCollection.java":"""package com.mongodb.client;
import java.util.*;import org.bson.Document;
public class MongoCollection {
 final MongoDatabase db;final String name;MongoCollection(MongoDatabase d,String n){db=d;name=n;}
 public void insertOne(Document doc){synchronized(db){
  if(name.equals(MongoClients.failCollection))throw new IllegalStateException("synthetic insert interruption");
  var list=db.collections.computeIfAbsent(name,k->new ArrayList<>());
  if(doc.containsKey("_id")&&list.stream().anyMatch(x->Objects.equals(x.get("_id"),doc.get("_id"))))
   throw new IllegalStateException("synthetic duplicate _id");
  list.add(doc);
 }}
 public void insertMany(List<Document> values){for(var d:values)insertOne(d);}
 public MongoIterable<Document> find(){synchronized(db){return new MongoIterable<>(new ArrayList<>(db.collections.getOrDefault(name,List.of())));}}
 public MongoIterable<Document> find(Document filter){synchronized(db){
  var list=new ArrayList<Document>();
  for(var d:db.collections.getOrDefault(name,List.of()))if(filter.entrySet().stream().allMatch(x->Objects.equals(d.get(x.getKey()),x.getValue())))list.add(d);
  return new MongoIterable<>(list);
 }}
}""",
"emu/grasscutter/config/Configuration.java":"""package emu.grasscutter.config;
public class Configuration {public static final Config DATABASE=new Config();
public static class Config{public final Game game=new Game();}
public static class Game{public String connectionUri="synthetic-only";}}""",
"dev/morphia/annotations/Transient.java":"""package dev.morphia.annotations;public @interface Transient{}""",
"emu/grasscutter/database/DatabaseHelper.java":"""package emu.grasscutter.database;
import java.util.concurrent.*;import emu.grasscutter.game.player.Player;
public class DatabaseHelper {
 private static final ThreadPoolExecutor pool=(ThreadPoolExecutor)Executors.newFixedThreadPool(1);
 public static ThreadPoolExecutor getEventExecutor(){return pool;}
 public static ThreadPoolExecutor getEventExecutorItem(){return pool;}
 public static ThreadPoolExecutor getEventExecutorGroup(){return pool;}
 public static Player getPlayerByUid(int uid){return new Player();}
}""",
"emu/grasscutter/database/DatabaseManager.java":"""package emu.grasscutter.database;
public class DatabaseManager {public static int saves;public static String active;private static final Store store=new Store();
public static Store getGameDatastore(){return store;}
public static class Store {public void save(Object o){saves++;} public com.mongodb.client.MongoDatabase getDatabase(){return com.mongodb.client.MongoClients.db(active);}}}""",
"emu/grasscutter/game/player/Player.java":"""package emu.grasscutter.game.player;
import java.util.*;
public class Player {
 public Player(){} public int getUid(){return 1;} private void onLoad(){}
 public Avatars getAvatars(){return new Avatars();}public Inventory getInventory(){return new Inventory();}
 public QuestManager getQuestManager(){return new QuestManager();}public Progress getPlayerProgress(){return new Progress();}
 public static class Avatar{public boolean isTrialAvatar(){return false;}}
 public static class Avatars extends ArrayList<Avatar>{public void loadFromDatabase(){}}
 public static class Inventory extends ArrayList<Object>{public void loadFromDatabase(){}}
 public static class QuestManager{public void loadFromDatabase(){}public Map<Integer,Object>getMainQuests(){return Map.of();}}
 public static class Progress{public void setPlayer(Player p){}}
}""",
"emu/grasscutter/game/quest/SnapshotContract.java":"""package emu.grasscutter.game.quest;
import com.mongodb.client.*;import emu.grasscutter.database.DatabaseManager;import emu.grasscutter.game.player.Player;import org.bson.Document;
import java.util.*;import java.util.concurrent.*;
public class SnapshotContract {
 static int passed,failed;
 static final String SNAP=StoryWalkSnapshot.database("original");
 static final String NEXT=StoryWalkSnapshot.database("next");
 static final String WALK="grasscutter_storywalk_aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
 static final String WALK2="grasscutter_storywalk_bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
 static final String META="storywalk_snapshot",JOURNAL="storywalk_journal",RES="storywalk_reservation";
 interface Action{void run() throws Exception;}
 static void yes(boolean v,String m){if(!v)throw new AssertionError(m);}
 static void check(String name,Action a){MongoClients.reset();DatabaseManager.saves=0;DatabaseManager.active=WALK;try{a.run();System.out.println("PASS "+name);passed++;}
 catch(Throwable e){System.out.println("FAIL "+name+" "+e);failed++;}}
 static MongoDatabase db(String n){return MongoClients.db(n);}
 static void doc(String n,String c,String k,String v){db(n).getCollection(c).insertOne(new Document(k,v));}
 static Object field(String n,String c,String k){var d=db(n).getCollection(c).find().first();return d==null?null:d.get(k);}
 static boolean refused(Action a){try{a.run();return false;}catch(IllegalArgumentException|IllegalStateException expected){return true;}catch(Exception e){throw new RuntimeException(e);}}
 static void legacy(){doc(SNAP,"players","name","old");db(SNAP).getCollection(META).insertOne(new Document("savedAt","t").append("startedFrom","fixture").append("steps",1).append("rank",1));}
 static void save(String name,String walk)throws Exception{StoryWalkSnapshot.save(new Player(),walk,new StoryWalkSnapshot.Meta(name,"t2","fixture",2,1),Map.of(1,"done"));}
 public static void main(String[] args){
 check("existing_restore_target_preserved",()->{legacy();doc(WALK,"players","name","untouched");
  yes(refused(()->StoryWalkSnapshot.restore("original",WALK)),"restore accepted occupied target");
  yes("untouched".equals(field(WALK,"players","name"))&&db(WALK).drops==0,"target changed");});
 check("same_source_target_preserved",()->{legacy();
  yes(refused(()->StoryWalkSnapshot.restore("original",SNAP)),"same accepted");
  yes("old".equals(field(SNAP,"players","name"))&&db(SNAP).drops==0,"source changed");});
 check("legacy_snapshot_into_fresh_walk",()->{legacy();doc(SNAP,JOURNAL,"how","done");
  StoryWalkSnapshot.restore("original",WALK);
  yes("old".equals(field(WALK,"players","name")),"source not copied");
  yes(field(WALK,META,"savedAt")==null&&field(WALK,JOURNAL,"how")==null,"metadata leaked");
  yes("old".equals(field(SNAP,"players","name")),"legacy source changed");});
 check("existing_snapshot_save_preserved",()->{legacy();doc(WALK,"players","name","new");
  yes(refused(()->save("original",WALK)),"overwrite accepted");
  yes("old".equals(field(SNAP,"players","name"))&&db(SNAP).drops==0&&DatabaseManager.saves==0,"source/destination write occurred");});
 check("fresh_snapshot_saved",()->{doc(WALK,"players","name","new");save("next",WALK);
  yes("new".equals(field(NEXT,"players","name"))&&StoryWalkSnapshot.meta("next")!=null&&"done".equals(field(NEXT,JOURNAL,"how")),"incomplete");});
 check("journal_interruption_not_published",()->{doc(WALK,"players","name","new");MongoClients.failCollection=JOURNAL;
  yes(refused(()->save("next",WALK)),"expected insertion failure");yes(StoryWalkSnapshot.meta("next")==null,"partial published");});
 check("marker_only_interrupted_target_not_reused",()->{doc(NEXT,RES,"_id","reserved");doc(WALK,"players","name","new");
  yes(refused(()->save("next",WALK)),"partial reused");
  yes("reserved".equals(field(NEXT,RES,"_id"))&&db(NEXT).drops==0&&StoryWalkSnapshot.meta("next")==null,"partial mutated");});
 check("competing_restore_only_one_wins",()->{legacy();MongoClients.raceDatabase=WALK;MongoClients.raceBarrier=new CyclicBarrier(2);
  var pool=Executors.newFixedThreadPool(2);try{
   Callable<Boolean> attempt=()->!refused(()->StoryWalkSnapshot.restore("original",WALK));
   var first=pool.submit(attempt);var second=pool.submit(attempt);
   boolean a=first.get(8,TimeUnit.SECONDS),b=second.get(8,TimeUnit.SECONDS);
   yes(a!=b,"both succeed/fail: "+a+"/"+b);yes(db(WALK).drops==0,"target dropped");
  }finally{pool.shutdownNow();}
 });
 check("separate_next_snapshot_preserves_prior",()->{legacy();StoryWalkSnapshot.restore("original",WALK);doc(WALK,"progress","step","next");save("next",WALK);
  yes("old".equals(field(SNAP,"players","name"))&&StoryWalkSnapshot.meta("original")!=null,"old missing");
  yes("next".equals(field(NEXT,"progress","step"))&&StoryWalkSnapshot.meta("next")!=null&&field(NEXT,RES,"_id")!=null,"next incomplete");
  yes(db(SNAP).drops==0&&db(WALK).drops==0&&db(NEXT).drops==0,"unexpected drop");});
 check("production_named_target_rejected",()->{legacy();doc("grasscutter","players","name","untouched");
  yes(refused(()->StoryWalkSnapshot.restore("original","grasscutter")),"prod-like accepted");
  yes("untouched".equals(field("grasscutter","players","name"))&&db("grasscutter").drops==0,"changed");});
 check("cleanup_token_ownership",()->{legacy();Object restored=StoryWalkSnapshot.restore("original",WALK);
  var cleanup=StoryWalkSnapshot.class.getDeclaredMethod("dropOwnedWalkDatabase",String.class,String.class);
  var token=restored.getClass().getDeclaredMethod("reservation");String owner=(String)token.invoke(restored);
  cleanup.invoke(null,WALK,"not-owner");yes(db(WALK).drops==0,"wrong owner dropped walk");
  cleanup.invoke(null,WALK,owner);yes(db(WALK).drops==1&&db(SNAP).drops==0,"owned cleanup");});
 check("datastore_mismatch_no_write",()->{doc(WALK,"players","name","new");DatabaseManager.active="grasscutter";
  yes(refused(()->save("next",WALK)),"mismatched datastore accepted");yes(DatabaseManager.saves==0&&StoryWalkSnapshot.meta("next")==null,"write occurred");});
 check("copy_interruption_not_published",()->{doc(WALK,"players","name","new");MongoClients.failCollection="players";
  yes(refused(()->save("next",WALK)),"expected copy interruption");yes(StoryWalkSnapshot.meta("next")==null,"partial published");});
 System.out.printf("PASS=%d FAIL=%d TOTAL=%d%n",passed,failed,passed+failed);if(failed!=0)System.exit(1);
 }
}""",
}

def main():
    if len(sys.argv)!=2:
        print("usage: python3 snapshot_immutability_contract.py <StoryWalkSnapshot.java>",file=sys.stderr)
        return 2
    exact=Path(sys.argv[1]).read_bytes()
    print("source SHA256="+hashlib.sha256(exact).hexdigest(),flush=True)
    with tempfile.TemporaryDirectory(prefix="story-snapshot-contract-") as temp:
        root=Path(temp);files=[]
        for name,data in {**STUBS,"emu/grasscutter/game/quest/StoryWalkSnapshot.java":exact}.items():
            p=root/"src"/name;p.parent.mkdir(parents=True,exist_ok=True)
            p.write_bytes(data.encode() if isinstance(data,str) else data);files.append(str(p))
        out=root/"classes";out.mkdir()
        compiled=subprocess.run(["java","--module","jdk.compiler/com.sun.tools.javac.Main","-d",str(out),*files],timeout=30)
        if compiled.returncode:return compiled.returncode
        print("Actual snapshot class compiled against isolated in-memory driver doubles",flush=True)
        return subprocess.run(["java","-cp",str(out),"emu.grasscutter.game.quest.SnapshotContract"],timeout=30).returncode

if __name__=="__main__":
    sys.exit(main())
