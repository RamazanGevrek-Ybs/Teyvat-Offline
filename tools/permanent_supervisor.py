#!/usr/bin/env python3
"""Dedicated foreground permanent server; never starts client, changes save or deploys updates."""
import argparse, fcntl, hashlib, json, os, re, signal, socket, subprocess, sys, time
from pathlib import Path
import save_guard as g
DB=g.PERMANENT_DB
MARK="Permanent save shutdown drain completed"
FAIL="Permanent save shutdown drain incomplete"
FLOOR=2621440
BASE_SHA="63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5"
PACK_COMMIT="6adf030a9f27b8cfff47433cab43918a7d1a342e"
CRITICAL={"ExcelBinOutput/"+x+"ExcelConfigData.json" for x in ("Material","Weapon","Reliquary","Avatar","BattlePassMission","BattlePassReward")}
STOP=False
class Blocked(RuntimeError):pass
def require(ok,why):
    if not ok:raise Blocked(why)
def write(path,data):g.write_new(path,g.canonical(data)+b"\n");g.fsync_dir(path.parent)
def private(p):
    p=g.abs_path(p);require(p.is_dir() and p.stat().st_mode&0o077==0,"private dir required");return p
def rootpath(p):
    p=private(p);require(p.name=="permanent-f2p-v16","dedicated permanent profile required");return p
def inside(root,path):
    require(not Path(path).is_absolute(),"relative path required")
    p=g.abs_path(root/path);require(p.is_relative_to(root),"path escapes profile");return p
def directory(root,name):
    p=root/name
    if not p.exists():p.mkdir(mode=0o700)
    return private(p)
def resource_hash(path):
    fd,stat=g.file_fd(path);h=hashlib.sha256()
    with os.fdopen(fd,"rb") as f:
        require(stat.st_size<=g.MAX_ARCHIVE,"resource file too large")
        for block in iter(lambda:f.read(g.CHUNK),b""):h.update(block)
        require(g.stable(stat,os.fstat(f.fileno())),"resource changed during hash")
    return h.hexdigest()
def resource_proof(resources,manifest,full=False):
    m=g.js(manifest)
    require(set(m) in ({"schema","resource_pack_commit","setup","critical","files"},{"schema","resource_pack_commit","setup","critical","files","source_archive_sha256"}) and m["schema"]=="teyvat-resource-proof/v1" and m["resource_pack_commit"]==PACK_COMMIT,"wrong resource manifest schema/pack")
    setup=m["setup"];require(set(setup)=={"kind","sha256"} and setup["kind"] in ("verified_archive_sha256","tree_manifest_sha256"),"resource setup provenance absent");g.valid_hash(setup["sha256"])
    critical=m["critical"];require(isinstance(critical,dict) and CRITICAL.issubset(critical),"critical item/avatar/BP inputs missing")
    def verify(entries):
        for name,sha in entries.items():
            p=inside(resources,name);require(p.is_file(),"resource file missing");g.valid_hash(sha);g.require(resource_hash(p)==sha,"resource hash mismatch")
    verify(critical)
    files=m["files"];require(isinstance(files,dict),"invalid resource tree map")
    if setup["kind"]=="tree_manifest_sha256":
        require(bool(files) and g.digest(g.canonical(files))==setup["sha256"] and all(files.get(k)==v for k,v in critical.items()),"setup tree manifest hash or critical mismatch")
    if full:
        require(setup["kind"]=="tree_manifest_sha256","full setup tree proof required before update; archive-ID-only evidence insufficient")
        actual=set()
        for d,dirs,names in os.walk(resources,followlinks=False):
            for name in dirs:
                require(not (Path(d)/name).is_symlink(),"symlink in resource tree")
            for name in names:
                p=Path(d)/name;require(not p.is_symlink() and p.is_file(),"nonregular resource tree entry")
                actual.add(p.relative_to(resources).as_posix())
        require(actual==set(files),"resource tree membership changed");verify(files)
    return True
def preflight(root,manifest="runtime-manifest.json"):
    root=rootpath(root);mf=inside(root,manifest);raw=g.read_small(mf);m=g.loads(raw)
    require(set(m)=={"schema","profile","kind","version","commit","config","base","overlay","resource_manifest","banner","resource_root","anchor","ports","mongo_runtime","java","mongod","tools_dir"},"manifest schema")
    require((m["schema"],m["profile"],m["kind"],m["version"])==("teyvat-permanent-runtime/v1","permanent","clean","7.3.0"),"wrong profile/release")
    files={};hashes={}
    for k in ("config","base","overlay","resource_manifest","banner"):
        entry=m[k];require(set(entry)=={"path","sha256"},"artifact descriptor")
        files[k]=inside(root,entry["path"]);hashes[k]=g.pin(files[k],entry["sha256"])
    require(files["config"]==root/"config.json" and files["banner"]==root/"data/Banners.private.json","wrong config/banner")
    require(files["base"]==root/"package/upstream-7.3.0-16.jar" and files["overlay"]==root/"package/Teyvat-v16-natural-release-qa-overlay.jar","wrong package path")
    require(hashes["base"]["sha256"]==BASE_SHA,"wrong official JAR")
    resources=Path(m["resource_root"])
    require(resources==root.parent/"resource-pack-6adf030/resources" and (root/"resources").is_symlink() and (root/"resources").resolve(strict=True)==resources.resolve(strict=True),"wrong shared resources link")
    resource_proof(resources,files["resource_manifest"])
    ports=m["ports"];require(set(ports)=={"mongo","http","game"} and len(set(ports.values()))==3,"distinct ports required")
    for port in ports.values():g.valid_port(port)
    info=g.inspect_config(files["config"]);g.permanent_roles(info["databases"]);require(info["port"]==ports["mongo"],"Mongo port mismatch")
    s=g.js(files["config"])["server"];require(s["runMode"]=="HYBRID" and s["game"]["enableConsole"] is False,"HYBRID/no console required")
    for k in ("http","game"):require(s[k]["bindAddress"]=="127.0.0.1" and s[k]["bindPort"]==ports[k] and s[k]["accessAddress"]=="127.0.0.1" and s[k]["accessPort"] in (0,ports[k]),"loopback exact bind/access service port required")
    require(s["http"]["webConsole"]["enabled"] is False,"web console must be disabled")
    require(s["game"]["logPackets"]=="NONE" and all(s["game"][k] is False for k in ("isShowPacketPayload","isShowPacketRawFields","isShowLoopPackets")),"packet payload logging refused")
    plugins=root/"plugins"
    require(not plugins.is_symlink() and (not plugins.exists() or (plugins.is_dir() and not any(plugins.iterdir()))),"unreviewed plugin refused")
    require(type(m["anchor"]) is int and 1500000000<=m["anchor"]<=4000000000,"invalid BP anchor")
    g.valid_commit(m["commit"]);g.validate_runtime(m["mongo_runtime"])
    for k in ("java","mongod","tools_dir"):require(Path(m[k]).is_absolute(),"runtime path must be absolute")
    for x in (Path(m["java"]),Path(m["mongod"]),Path(m["tools_dir"])/"mongodump",Path(m["tools_dir"])/"mongorestore"):require(x.is_file() and os.access(x,os.X_OK),"native binary missing")
    pins={"game_version":"7.3.0","kind":"clean","commit":m["commit"],"base":hashes["base"],"overlay":hashes["overlay"],"resources":hashes["resource_manifest"]}
    return dict(root=root,manifest=manifest,m=m,manifest_sha=g.digest(raw),files=files,hashes=hashes,pins=pins,ports=ports)
def unchanged(p):
    q=preflight(p["root"],p["manifest"]);require(q["manifest_sha"]==p["manifest_sha"],"runtime pins changed")
def lock(root):
    fd=os.open(root/"supervisor.lock",os.O_RDWR|os.O_CREAT|os.O_NOFOLLOW,0o600)
    try:require(os.fstat(fd).st_nlink==1,"lock alias");fcntl.flock(fd,fcntl.LOCK_EX|fcntl.LOCK_NB);return fd
    except BaseException:os.close(fd);raise
def owned_socket(pid,port,proto):
    try:
        links=set()
        for f in (Path("/proc")/str(pid)/"fd").iterdir():
            try:
                match=re.fullmatch(r"socket:\[(\d+)\]",os.readlink(f))
                if match:links.add(match[1])
            except FileNotFoundError:pass
        for family,addr in ((proto,"0100007F"),(proto+"6","0000000000000000FFFF00000100007F")):
            table=Path("/proc")/str(pid)/"net"/family
            if not table.exists():continue
            rows=table.read_text().splitlines()[1:]
            if any(len(c:=row.split())>=10 and c[1]==f"{addr}:{port:04X}" and c[9] in links and c[3]==("0A" if proto=="tcp" else "07") for row in rows):return True
        return False
    except OSError:return False
def free(port,proto):
    with socket.socket(socket.AF_INET,socket.SOCK_STREAM if proto=="tcp" else socket.SOCK_DGRAM) as s:s.bind(("127.0.0.1",port))
def mem():return int(re.search(r"^MemAvailable:\s+(\d+)",Path("/proc/meminfo").read_text(),re.M)[1])
def drain(log):
    g.shutdown_scan(log);count=0
    with log.open("r",encoding="utf-8",errors="replace") as f:
        for line in f:
            s=re.sub(r"\x1b\[[0-9;]*[A-Za-z]","",line).strip()
            require(FAIL not in s,"explicit incomplete drain")
            if s==MARK or s.endswith("> "+MARK) or s.endswith(": "+MARK):count+=1
    require(count==1,"owned positive drain marker missing/ambiguous")
def request(root,session,reason):
    s=private(inside(rootpath(root),"sessions/"+g.valid_id(session)))
    require((s/"START.json").is_file() and not (s/"RESULT.json").exists(),"not active session")
    write(s/"STOP",{"reason":reason})
def stop_reason(s):
    if not (s/"STOP").exists():return None
    q=g.js(s/"STOP");require(set(q)=={"reason"} and q["reason"] in ("session-end","pre-update"),"bad stop");return q["reason"]
def env(p):
    e={k:v for k,v in os.environ.items() if not k.startswith("TEYVAT_") and k not in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH")}
    e.update(TEYVAT_PERMANENT_F2P="1",TEYVAT_PRIVATE_BANNER_SHA256=p["hashes"]["banner"]["sha256"],TEYVAT_NATURAL_BP_ANCHOR=str(p["m"]["anchor"]))
    return e
class Host:
    def check(self,p):
        require(mem()>=FLOOR,"RAM floor")
        for k,proto in (("mongo","tcp"),("http","tcp"),("game","udp")):free(p["ports"][k],proto)
        m=p["m"];v=m["mongo_runtime"]
        for path,expected in [(Path(m["mongod"]),"db version v"+v["server_version"]),(Path(m["tools_dir"])/"mongodump","mongodump version: "+v["tools_version"]),(Path(m["tools_dir"])/"mongorestore","mongorestore version: "+v["tools_version"])]:
            r=subprocess.run([str(path),"--version"],capture_output=True,text=True,timeout=10)
            require(r.returncode==0 and expected in r.stdout.splitlines(),"native runtime mismatch")
    def spawn(self,args,p,log,e=None):
        with log.open("xb") as f:return subprocess.Popen([str(x) for x in args],cwd=p["root"],stdout=f,stderr=subprocess.STDOUT,stdin=subprocess.DEVNULL,env=e,start_new_session=True)
    def mongo(self,p,data,log):
        return self.spawn([p["m"]["mongod"],"--bind_ip","127.0.0.1","--port",p["ports"]["mongo"],"--dbpath",data,"--wiredTigerCacheSizeGB","0.25","--nounixsocket","--setParameter","diagnosticDataCollectionEnabled=false"],p,log)
    def verify_mongo(self,p,mongo,stage):
        from permanent_inventory import invoke
        invoke(p,mongo,stage,owned_socket,"check")
    def java(self,p,log):
        return self.spawn([p["m"]["java"],"-Xmx2200m","-XX:ActiveProcessorCount=2","-cp",str(p["files"]["overlay"])+":"+str(p["files"]["base"]),"emu.grasscutter.Grasscutter"],p,log,env(p))
    def ready(self,proc,sockets,seconds):
        end=time.monotonic()+seconds
        while time.monotonic()<end:
            require(proc.poll() is None,"child exited before ready")
            if all(owned_socket(proc.pid,port,proto) for port,proto in sockets):return
            time.sleep(.25)
        raise Blocked("owned socket readiness deadline")
    def wait_stop(self,j,s):
        while j.poll() is None:
            reason=stop_reason(s)
            if reason:return reason
            if STOP:return "session-end"
            time.sleep(.25)
        raise Blocked("unrequested Java exit")
    def stop(self,proc,java):
        if proc.poll() is None:proc.terminate();code=proc.wait(timeout=35 if java else 25)
        else:code=proc.returncode
        require(code in (0,143,-15) if java else code==0,"unclean child exit")
    def dump(self,p,mongo,stage):
        require(mongo.poll() is None and owned_socket(mongo.pid,p["ports"]["mongo"],"tcp"),"owned Mongo lost")
        archive=stage/"archive.gz"
        with (stage/"dump.log").open("xb") as f:
            r=subprocess.run([str(Path(p["m"]["tools_dir"])/"mongodump"),"--host","127.0.0.1","--port",str(p["ports"]["mongo"]),"--db",DB,"--gzip","--archive="+str(archive)],stdout=f,stderr=subprocess.STDOUT,timeout=120)
        require(r.returncode==0 and mongo.poll() is None and owned_socket(mongo.pid,p["ports"]["mongo"],"tcp"),"dump failed or ownership lost")
        g.gzip_integrity(archive);return archive
    def inventory(self,p,mongo,stage):
        # Existing pinned Java driver, no game appender; temporary read-only EJSON export.
        from permanent_inventory import capture_inventory
        return capture_inventory(p,mongo,stage,owned_socket)
def verify_bootstrap(p):
    root=p["root"];b=private(root/"bootstrap");r=g.js(b/"RESULT.json")
    require(set(r)=={"status","manifest_sha256","approval_sha256","snapshot_id","snapshot_manifest_sha256","players","registration_closed","active_banner_details"} and r["status"]=="BOOTSTRAP_ACCOUNT_ONLY_ARCHIVE_VERIFIED" and r["manifest_sha256"]==p["manifest_sha"] and r["snapshot_id"]=="bootstrap-initial" and r["players"]==0 and r["registration_closed"] is True and r["active_banner_details"]==3,"verified one-time bootstrap required")
    g.valid_hash(r["approval_sha256"]);g.valid_hash(r["snapshot_manifest_sha256"])
    v=g.verify_snapshot(root/"backups/bootstrap-initial")
    require(v["manifest_sha256"]==r["snapshot_manifest_sha256"] and v["manifest"]["pins"]==p["pins"] and v["manifest"]["source"]["config_sha256"]==p["hashes"]["config"]["sha256"] and v["manifest"]["trigger"]=="manual","bootstrap initial archive/pins differ")
    return True
def run(p,session,host=None):
    host=host or Host();root=p["root"];fd=lock(root);s=None;j=None;m=None;jstop=False;mstop=False
    try:
        unchanged(p);verify_bootstrap(p);host.check(p)
        backups=directory(root,"backups");sessions=directory(root,"sessions")
        for prior in sessions.iterdir():
            prior=private(prior);require((prior/"RESULT.json").is_file(),"unresolved prior session; manual recovery review required")
            result=g.js(prior/"RESULT.json");require(result.get("status")=="VERIFIED_ARCHIVE_NOT_CLIENT_RESTORE","unresolved prior session; manual recovery review required")
            require(result.get("manifest_sha256")==p["manifest_sha"],"release/config changed since verified session; separate restored QA review required")
            v=g.verify_snapshot(backups/result["snapshot_id"]);require(v["manifest_sha256"]==result["snapshot_manifest_sha256"],"prior backup verification failed")
        s=g.reserve(sessions,session);stage=g.reserve(directory(root,"staging"),session)
        due=g.backup_due(backups,"permanent","daily")
        write(s/"START.json",{"manifest_sha256":p["manifest_sha"],"daily":due,"profile":"permanent"})
        m=host.mongo(p,directory(root,"mongo"),s/"mongo.log");host.ready(m,[(p["ports"]["mongo"],"tcp")],20);host.verify_mongo(p,m,stage)
        j=host.java(p,s/"java.log");host.ready(j,[(p["ports"]["http"],"tcp"),(p["ports"]["game"],"udp")],120)
        write(s/"READY.json",{"status":"OWNED_SOCKETS_READY_NOT_NATIVE_CLIENT_VERIFIED"});print("READY "+session,flush=True)
        reason=host.wait_stop(j,s)
        jstop=True;host.stop(j,True);require(j.poll() is not None,"Java still running");drain(s/"java.log");unchanged(p)
        host.verify_mongo(p,m,stage);arc=host.dump(p,m,stage);inv=host.inventory(p,m,stage) if reason=="pre-update" else None
        mstop=True;host.stop(m,False);require(m.poll() is not None,"Mongo still running");unchanged(p)
        v=g.capture(backups,session,"permanent",p["files"]["config"],{DB:arc},p["pins"],"update" if reason=="pre-update" else "session-end",True,p["m"]["mongo_runtime"],s/"java.log",inv)
        receipt={"status":"VERIFIED_ARCHIVE_NOT_CLIENT_RESTORE","snapshot_id":session,"snapshot_manifest_sha256":v["manifest_sha256"],"manifest_sha256":p["manifest_sha"],"banner_sha256":p["hashes"]["banner"]["sha256"],"anchor":p["m"]["anchor"],"trigger":reason}
        write(s/"RESULT.json",receipt);return receipt
    except BaseException as e:
        if s is not None and not (s/"RESULT.json").exists():write(s/"RESULT.json",{"status":"BLOCKED_PRESERVE_STATE","error":type(e).__name__,"owned_java_pid":j.pid if j else None,"owned_mongo_pid":m.pid if m else None})
        raise
    finally:
        try:
            if j is not None and j.poll() is None and not jstop:host.stop(j,True)
            if m is not None and m.poll() is None and not mstop and (j is None or j.poll() is not None):host.stop(m,False)
        finally:os.close(fd)
def restore_review(p,session,rid,port,full_proof=None):
    fd=lock(p["root"])
    try:
        unchanged(p);r=p["root"];receipt=g.js(private(inside(r,"sessions/"+g.valid_id(session)))/"RESULT.json")
        require(receipt["status"]=="VERIFIED_ARCHIVE_NOT_CLIENT_RESTORE" and receipt["trigger"]=="pre-update" and receipt["manifest_sha256"]==p["manifest_sha"],"matching pre-update session required")
        snap=r/"backups"/session;v=g.verify_snapshot(snap)
        require(v["manifest_sha256"]==receipt["snapshot_manifest_sha256"] and v["manifest"]["source_inventory"] is not None,"source inventory missing or mismatch")
        original=p["files"]["resource_manifest"];proof=original;orig=g.js(original)
        if full_proof is not None:
            require(orig["setup"]["kind"]=="verified_archive_sha256","supplement only for archive-bootstrap proof")
            proof=inside(r,full_proof);full=g.js(proof)
            require(full.get("source_archive_sha256")==orig["setup"]["sha256"] and full.get("critical")==orig["critical"],"supplemental full tree not tied to pinned archive/critical inputs")
        resource_proof(Path(p["m"]["resource_root"]),proof,full=True)
        free(port,"tcp");review_root=directory(r,"restore-review");plan=g.plan_restore(snap,review_root,rid,port,list(p["ports"].values()),p["pins"],p["m"]["mongo_runtime"])
        write(review_root/(rid+"-resource-proof.json"),{"status":"FULL_RESOURCE_TREE_MATCH","source_runtime_manifest_sha256":p["manifest_sha"],"resource_proof_sha256":g.file_hash(proof)["sha256"],"restore_plan_sha256":plan["manifest_sha256"]})
        return plan
    finally:os.close(fd)
def signal_stop(*_):
    global STOP
    STOP=True
def main():
    os.umask(0o077);ap=argparse.ArgumentParser(description=__doc__);ap.add_argument("--root",type=Path,required=True);ap.add_argument("--manifest",default="runtime-manifest.json");sp=ap.add_subparsers(dest="cmd",required=True)
    sp.add_parser("preflight")
    a=sp.add_parser("run");a.add_argument("--session",required=True)
    a=sp.add_parser("stop");a.add_argument("--session",required=True);a.add_argument("--pre-update",action="store_true")
    a=sp.add_parser("restore-review");a.add_argument("--session",required=True);a.add_argument("--restore-id",required=True);a.add_argument("--port",type=int,required=True);a.add_argument("--full-resource-proof")
    a=ap.parse_args()
    try:
        if a.cmd=="stop":request(a.root,a.session,"pre-update" if a.pre_update else "session-end");return 0
        p=preflight(a.root,a.manifest)
        if a.cmd=="preflight":out={"status":"PIN_MATCH_NOT_NATIVE_READY","manifest_sha256":p["manifest_sha"]}
        elif a.cmd=="run":signal.signal(signal.SIGTERM,signal_stop);signal.signal(signal.SIGINT,signal_stop);out=run(p,a.session)
        else:
            v=restore_review(p,a.session,a.restore_id,a.port,a.full_resource_proof);out={"status":v["status"],"manifest_sha256":v["manifest_sha256"]}
        print(json.dumps(out));return 0
    except (Blocked,g.GuardError,OSError,ValueError,KeyError,TypeError,subprocess.TimeoutExpired) as e:
        print(json.dumps({"status":"BLOCKED","reason":str(e) if isinstance(e,(Blocked,g.GuardError)) else type(e).__name__}),file=sys.stderr);return 2
if __name__=="__main__":raise SystemExit(main())
