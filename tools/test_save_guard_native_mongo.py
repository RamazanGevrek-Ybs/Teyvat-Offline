#!/usr/bin/env python3
"""Explicit synthetic-only local release-gate test; never operate existing databases."""
import argparse,pathlib,subprocess,os,socket,tempfile,time,json,sys,hashlib,signal,re,shutil,importlib.util
from pathlib import Path
os.umask(0o077)
ap=argparse.ArgumentParser(description=__doc__)
ap.add_argument("--confirm-isolated-synthetic",action="store_true")
ap.add_argument("--mongo-bin",type=Path,required=True)
ap.add_argument("--tools-dir",type=Path,required=True)
ap.add_argument("--driver-jar",type=Path,required=True)
a=ap.parse_args(); ap.error("explicit synthetic-only confirmation required") if not a.confirm_isolated_synthetic else None
B=a.mongo_bin.resolve(strict=True); T=a.tools_dir.resolve(strict=True); J=a.driver_jar.resolve(strict=True)
assert hashlib.sha256(J.read_bytes()).hexdigest()=="63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5"
def mem():
 return int(re.search(r"^MemAvailable:\s+(\d+)",Path("/proc/meminfo").read_text(),re.M)[1])
assert mem()>=2_621_440,"RAM floor"
# Refuse when actual game or server visible, do not touch any existing process.
p=subprocess.check_output(["ps","-eo","comm="],text=True)
assert not re.search(r"(?im)(genshin|yuanshen|wine|proton|mongod|grasscutter|java)",p),"game/DB/Java process active"
start=time.monotonic()
with tempfile.TemporaryDirectory(prefix="teyvat-save-native-proof-",dir="/tmp") as td:
 root=Path(td); print("fresh private synthetic scratch; no permanent profile read",flush=True)
 (root/"Fixture.java").write_text("import java.nio.file.*; import java.util.*; import com.mongodb.client.*; import org.bson.*; import org.bson.json.*;\npublic class Fixture {\n static JsonWriterSettings E=JsonWriterSettings.builder().outputMode(JsonMode.EXTENDED).build();\n public static void main(String[] a) throws Exception {\n String uri=\"mongodb://127.0.0.1:\"+a[0]+\"/?directConnection=true&serverSelectionTimeoutMS=2000&connectTimeoutMS=2000&socketTimeoutMS=5000\";\n try(MongoClient c=MongoClients.create(uri)){\n MongoDatabase admin=c.getDatabase(\"admin\"); admin.runCommand(new Document(\"ping\",1)); System.out.println(\"STAGE_PING_OK\");\n Document ss=admin.runCommand(new Document(\"serverStatus\",1));\n if(((Number)ss.get(\"pid\")).longValue()!=Long.parseLong(a[1]))throw new RuntimeException(\"owned PID mismatch\");\n if(!\"8.0.40\".equals(ss.getString(\"version\")))throw new RuntimeException(\"server mismatch\");\n Document f=admin.runCommand(new Document(\"getParameter\",1).append(\"featureCompatibilityVersion\",1));\n if(!\"8.0\".equals(f.get(\"featureCompatibilityVersion\",Document.class).getString(\"version\")))throw new RuntimeException(\"FCV mismatch\");\n System.out.println(\"STAGE_OWNER_AND_VERSION_OK\"); MongoDatabase db=c.getDatabase(a[2]);\n if(a[3].equals(\"seed\")){\n if(db.listCollectionNames().iterator().hasNext())throw new RuntimeException(\"not empty\");\n String[] names={\"accounts\",\"players\",\"avatars\",\"weapons\",\"artifacts\",\"quests\",\"chests\",\"currencies\",\"friendship\",\"housing\",\"dailytasks\",\"guildLedger\"};\n for(String n:names){\n var col=db.getCollection(n); col.insertOne(new Document(\"_id\",1).append(\"fixture\",\"synthetic\").append(\"order\",List.of(1,2)).append(\"progress\",new Document(\"counter\",42L).append(\"status\",true)));\n col.createIndex(new Document(\"fixture\",1).append(\"progress.counter\",-1));\n }\n db.getCollection(\"players\").updateOne(new Document(\"_id\",1),new Document(\"$set\",new Document(\"welkin\",new Document(\"remainingDays\",4).append(\"lastClaim\",new Date(1700000000000L)))));\n db.createCollection(\"emptyProgress\"); System.out.println(\"STAGE_SEED_OK\");\n } else if(!a[3].equals(\"export\"))throw new RuntimeException(\"bad mode\");\n if(a.length>4){ Path dir=Path.of(a[4]); Files.createDirectory(dir); List<Document> entries=new ArrayList<>(); int i=0;\n for(Document desc:db.listCollections()){String n=desc.getString(\"name\"); var col=db.getCollection(n); String file=\"collection-\"+(++i)+\".jsonl\"; List<Document> idx=new ArrayList<>(); for(Document d:col.listIndexes())idx.add(d); long count=col.countDocuments();\n try(var w=Files.newBufferedWriter(dir.resolve(file))){for(Document d:col.find()){w.write(d.toJson(E));w.newLine();}}\n entries.add(new Document(\"name\",n).append(\"file\",file).append(\"count\",count).append(\"options\",desc.get(\"options\",Document.class)).append(\"indexes\",idx));}\n Files.writeString(dir.resolve(\"meta.tmp\"),new Document(\"entries\",entries).toJson(E)); System.out.println(\"STAGE_EXPORT_OK\");}\n }\n }\n}")
 (root/"plain-logback.xml").write_text("<configuration><appender name=\"STDERR\" class=\"ch.qos.logback.core.ConsoleAppender\"><target>System.err</target><encoder><pattern>%level %logger - %msg%n</pattern></encoder></appender><root level=\"WARN\"><appender-ref ref=\"STDERR\"/></root></configuration>\n")
 guard_source=Path(__file__).resolve().with_name("save_guard.py")
 assert hashlib.sha256(guard_source.read_bytes()).hexdigest()=="542a526a5901d0341e9ac437ae334d8e700dbfc6e0e78b4ec548756f7375e6e4","guard SHA mismatch"
 (root/"save_guard.py").write_bytes(guard_source.read_bytes())
 spec=importlib.util.spec_from_file_location("guard",root/"save_guard.py");g=importlib.util.module_from_spec(spec);spec.loader.exec_module(g)
 def run(a,timeout=25):
  assert mem()>=2_621_440,"RAM floor"
  try:r=subprocess.run([str(x) for x in a],cwd=root,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,timeout=timeout)
  except subprocess.TimeoutExpired as e:
   partial=e.output.decode("utf-8","replace") if isinstance(e.output,bytes) else (e.output or "")
   print("tool_timeout",Path(a[0]).name,"markers",re.findall(r"STAGE_[A-Z_]+_OK",partial),flush=True);raise RuntimeError("bounded tool timeout") from None
  print("tool_complete",Path(a[0]).name,r.returncode,"markers",re.findall(r"STAGE_[A-Z_]+_OK",r.stdout),flush=True)
  if r.returncode: raise RuntimeError("tool failure")
  return r.stdout
 run(["javac","-J-Xmx192m","-cp",J,root/"Fixture.java"])
 src="teyvat_permanent_f2p"; rid=os.urandom(8).hex(); dst="teyvat_qa_natural_"+rid+"_0"
 source=root/"source-data"; source.mkdir(); back=root/"backups"; back.mkdir(); restores=root/"restores"; restores.mkdir()
 def port(exclude=()):
  for _ in range(20):
   with socket.socket() as s:
    s.bind(("127.0.0.1",0)); num=s.getsockname()[1]
   if num not in exclude:return num
  raise RuntimeError("port unavailable")
 def launch(p,d):
  assert mem()>=2_621_440,"RAM floor"
  log=d.parent/(d.name+".log")
  with log.open("wb") as f:
   proc=subprocess.Popen([str(B),"--bind_ip","127.0.0.1","--port",str(p),"--dbpath",str(d),"--wiredTigerCacheSizeGB","0.25","--nounixsocket","--setParameter","diagnosticDataCollectionEnabled=false"],cwd=root,stdout=f,stderr=subprocess.STDOUT)
  try:
   for _ in range(100):
    if proc.poll() is not None:raise RuntimeError("owned mongod exited")
    if mem()<2_621_440:raise RuntimeError("RAM floor")
    try:
     with socket.create_connection(("127.0.0.1",p),0.1):break
    except OSError:time.sleep(0.1)
   else:raise RuntimeError("owned mongod not ready")
   return proc
  except BaseException:
   proc.terminate();proc.wait(timeout=20);raise
 def stop(proc):
  proc.terminate()
  try: code=proc.wait(timeout=20)
  except subprocess.TimeoutExpired:
   proc.kill();proc.wait();raise RuntimeError("owned mongod shutdown timeout")
  assert code==0,"owned mongod did not shut down cleanly"
 def fixture(proc,p,db,mode,out):
  assert proc.poll() is None
  run(["java","-Xmx192m","-Dlogback.configurationFile="+str(root/"plain-logback.xml"),"-cp",str(J)+":"+str(root),"Fixture",p,proc.pid,db,mode,out])
  entries=json.loads((out/"meta.tmp").read_text())["entries"]
  for e in entries:e["count"]=int(e["count"]["$numberLong"])
  (out/"meta.tmp").unlink()
  (out/"inventory.json").write_text(json.dumps({"schema":"teyvat-save-export/v1","profile":"permanent","port":p,"roles":{"server":db,"game":db},"all_collections_asserted":True,"quiescent_asserted":True,"databases":{db:entries}}))
  inv=g.fingerprint(out);return inv
 p1=port(); q=launch(p1,source)
 try:
  a=fixture(q,p1,src,"seed",root/"source-export")
  archive=root/"native.archive.gz"
  run([T/"mongodump","--host","127.0.0.1","--port",p1,"--db",src,"--gzip","--archive="+str(archive)])
  assert q.poll() is None
 finally:stop(q)
 # Synthetic artifact pins deliberately cannot be actual deployment evidence.
 for f in ("base","overlay","resources"):(root/f).write_text("synthetic pin "+f)
 h=lambda p:hashlib.sha256(p.read_bytes()).hexdigest()
 pins=g.pins(root/"base",h(root/"base"),root/"overlay",h(root/"overlay"),root/"resources",h(root/"resources"),"1d231a994471056276f3277542a971ea75efcf83","clean")
 cfg=root/"config.json"; cfg.write_text(json.dumps({"databaseInfo":{role:{"collection":src,"connectionUri":"mongodb://127.0.0.1:"+str(p1)} for role in ("server","game")}}))
 rec=root/"source-receipt.json";rec.write_text(json.dumps(a))
 runtime={"server_version":"8.0.40","fcv":"8.0","tools_version":"100.20.1"}
 result=g.capture(back,"proof","permanent",cfg,{src:archive},pins,"update",True,runtime,source.parent/(source.name+".log"),rec)
 p2=port((p1,)); plan=g.plan_restore(back/"proof",restores,rid,p2,[p1],pins,runtime)["plan"]
 assert plan["destination_roles"]=={"server":dst,"game":dst}
 dbpath=Path(plan["dbpath"]); assert dbpath.is_relative_to(root) and not list(dbpath.iterdir())
 q=launch(p2,dbpath)
 try:
  # Read-only native PID verification before invoking restore.
  run(["java","-Xmx192m","-Dlogback.configurationFile="+str(root/"plain-logback.xml"),"-cp",str(J)+":"+str(root),"Fixture",p2,q.pid,dst,"export"])
  for args in plan["argv_review_only"]:
   assert args[0]=="mongorestore" and "--drop" not in args
   run([T/"mongorestore",*args[1:]])
  b=fixture(q,p2,dst,"export",root/"restored-export")
  assert q.poll() is None
 finally:stop(q)
 rec2=root/"restore-receipt.json";rec2.write_text(json.dumps(b))
 result2=g.update_review(back/"proof",restores/rid,rec2,pins)
 assert a["collections"][src]==b["collections"][dst]
 print(json.dumps({"status":"NATIVE_SYNTHETIC_BACKUP_RESTORE_PASS","collections":len(a["collections"][src]),"documents":sum(v["count"] for v in a["collections"][src].values()),"archive_bytes":archive.stat().st_size,"archive_sha":h(archive),"archive_manifest_sha":result["manifest_sha256"],"gate":result2["status"],"all_document_index_options_match":True,"source_and_restore_owned_pid_verified":True,"native_mongo_shutdowns":2,"synthetic_artifact_pins_only":True,"elapsed_seconds":round(time.monotonic()-start,2),"memavailable_after_kib":mem()}),flush=True)
