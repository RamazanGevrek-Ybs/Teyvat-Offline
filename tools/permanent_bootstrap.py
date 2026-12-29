#!/usr/bin/env python3
"""One-time permanent account bootstrap. Never executes unless separately explicitly approved."""
import argparse, datetime as dt, getpass, hashlib, http.client, json, os, re, shutil, signal, subprocess, sys, tempfile, threading, time, urllib.parse, zipfile
from pathlib import Path
import permanent_supervisor as s
import save_guard as g
from make_resource_proof import build as resource_build
OFFICIAL=s.BASE_SHA
OVERLAY="0ecea1ea8272ec07135d7147203f50530e9581e577e95a8ff230153a16f08bd9"
COMMIT="33aaec213f856411215f903b4a61e6c6107e4130"
QA_EVIDENCE="5a54edd7c9e238ce6e03cdbda6be1b13c30fbfa289224d43f407a07e676553ae"
CALENDAR="d2bc8c80c0d4a44a42390ecbe21e61ac93a8db7b328db2ce263478f317e41f42"
SOURCE="dfbf3365281e00e4aef593457f1c0aff759c8cd2200b71e36696fabd669ed02a"
ARCHIVE="57991519f8e3e6444252160e84825f798ee37d037207c4dddbfe82538b465f16"
DB=g.PERMANENT_DB
READY={"ready","game_bind","http_bind"}
NEG=("database shutdown incomplete","permanent save shutdown drain incomplete","permanent f2p profile rejected","natural active banner reward pool unavailable","natural active character or weapon banner unavailable","private banner calendar rejected","exception in thread","address already in use","not every player was logged out","logic thread did not terminate","failed to save ","database writer is unavailable","ordered database write capacity is full","database writers are shutting down","database writers were forcibly stopped","database write maintenance barrier is active","save failure","logout save failed.","world save failed.","logout failed.","game server shutdown failed.","database writer failed","async save error")
RELEASE_GATES={"native_first_player_relog","native_earned_gacha","native_battle_pass","native_supervisor_backup","native_mondstadt_daily","welkin_guild_disabled_or_native_pass"}
def need(v,msg):s.require(v,msg)
def clean_env(home,extra=None):
    e={k:os.environ[k] for k in ("PATH","LANG","LC_ALL","JAVA_HOME","LD_LIBRARY_PATH") if k in os.environ}
    e.update(HOME=str(home),TMPDIR=str(home/"tmp"),LC_ALL="C.UTF-8")
    if extra:e.update(extra)
    return e
def private_logger(root,level):
    file=root/("logback-"+level.lower()+".xml")
    g.write_new(file,('<configuration><appender name="C" class="ch.qos.logback.core.ConsoleAppender"><encoder><pattern>%level %msg%n</pattern></encoder></appender><root level="'+level+'"><appender-ref ref="C"/></root></configuration>\n').encode());return file
def cfg_validate(c,ports,open_registration):
    d=c["databaseInfo"];a=c["account"];server=c["server"];game=server["game"];o=game["gameOptions"]
    need(all(d[k]["collection"]==DB and d[k]["connectionUri"]=="mongodb://127.0.0.1:"+str(ports["mongo"]) for k in ("server","game")),"permanent exact DB alias")
    need(a["webRegistration"] is open_registration and not a["autoCreate"] and a["useIntegrationPassword"] and not a["EXPERIMENTAL_RealPassword"] and a["maxPlayer"]==1 and a["defaultPermissions"]==[],"account policy")
    need(server["runMode"]=="HYBRID" and not game["enableConsole"] and not server["http"]["webConsole"]["enabled"] and not server["http"]["policies"]["cors"]["enabled"] and not server["http"]["startImmediately"],"local no console policy")
    for k in ("http","game"):need(server[k]["bindAddress"]==server[k]["accessAddress"]=="127.0.0.1" and server[k]["bindPort"]==ports[k],"loopback policy")
    need(not game["joinOptions"]["welcomeMail"]["items"] and not game["joinOptions"]["extraWelcomeMails"] and not o["birthdayMail"]["gifts"] and o["storyKeys"]==0 and o["miliastraStartCurrency"]==0,"no gifts")
    need(not o["unlockAllOpenStatesOnLogin"] and o["questing"]["enabled"] and not o["questing"]["triggerAllOnLogin"] and o["newAccountIntro"]["enabled"] and not o["bannerRotation"]["enabled"] and o["bannerRotation"]["weaponBanners"] and not o["bannerRotation"]["chronicle"] and not o["battlePassPaidForAll"],"natural progression")
    need(game["logPackets"]=="NONE" and all(not game[k] for k in ("isShowPacketPayload","isShowPacketRawFields","isShowLoopPackets")) and not server["dispatch"]["logRequests"],"raw logging disabled")
def generated_config(java,cp,work,ports,provision):
    logger=private_logger(work,"OFF");(work/"tmp").mkdir(mode=0o700,exist_ok=True)
    cmd=[java,"-Xmx256m","-XX:ActiveProcessorCount=2","-Duser.home="+str(work),"-Dlogback.configurationFile="+str(logger),"-cp",cp,"emu.grasscutter.config.NaturalProfilePolicy",*[str(ports[k]) for k in ("mongo","http","game")]]
    if provision:cmd.append("--provision")
    p=subprocess.run(cmd,cwd=work,env=clean_env(work),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=25)
    need(p.returncode==0 and len(p.stdout)<128*1024,"pinned profile config generator failed")
    c=json.loads(p.stdout);game=c["server"]["game"]
    game.update(logPackets="NONE",isShowPacketPayload=False,isShowPacketRawFields=False,isShowLoopPackets=False)
    c["server"]["dispatch"]["logRequests"]=False
    cfg_validate(c,ports,provision);return c
def prepared_layout(root,official,overlay,archive,resources,java,mongod,tools,qa,anchor,ports):
    root=g.abs_path(root)
    need(root.name=="permanent-f2p-v16" and not root.exists(),"fresh dedicated root only")
    need(resources==root.parent/"resource-pack-6adf030/resources" and resources.is_dir(),"exact installed resource location")
    need(archive==root.parent/"downloads/Teyvat_Resources_7.3_6adf030.tar.xz","exact existing verified archive")
    g.pin(archive,ARCHIVE);g.pin(official,OFFICIAL);g.pin(overlay,OVERLAY);g.pin(qa,QA_EVIDENCE)
    need(type(anchor) is int and abs(time.time()-anchor)<=600,"anchor must be within ten minutes of initial preparation")
    for x in ports.values():g.valid_port(x)
    need(len(set(ports.values()))==3,"distinct ports")
    root.mkdir(mode=0o700);pkg=s.directory(root,"package");data=s.directory(root,"data");b=s.directory(root,"bootstrap");work=s.directory(b,"prepare")
    g.copy_new(official,pkg/"upstream-7.3.0-16.jar");g.copy_new(overlay,pkg/"Teyvat-v16-natural-release-qa-overlay.jar")
    (root/"resources").symlink_to(resources)
    g.copy_new(qa,b/"native-account-qa.json")
    res=resource_build(resources,ARCHIVE);s.write(root/"resource-manifest.json",res)
    gen=Path(__file__).with_name("calendar_generator.py");g.pin(gen,CALENDAR)
    with zipfile.ZipFile(pkg/"upstream-7.3.0-16.jar") as z:raw=z.read("defaults/data/Banners.rotation.json")
    need(hashlib.sha256(raw).hexdigest()==SOURCE,"calendar source hash mismatch")
    # Only private output. Nothing from the calendar is printed or committed.
    src=work/"private-source.json";g.write_new(src,raw)
    (work/"tmp").mkdir(mode=0o700)
    a=dt.datetime.fromtimestamp(anchor,dt.timezone.utc).isoformat()
    q=subprocess.run([sys.executable,str(gen),str(src),str(work/"calendar"),"--anchor",a],cwd=work,env=clean_env(work),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=60)
    need(q.returncode==0,"calendar generator failed")
    g.copy_new(work/"calendar/Banners.private.json",data/"Banners.private.json")
    cp=str(pkg/"Teyvat-v16-natural-release-qa-overlay.jar")+os.pathsep+str(pkg/"upstream-7.3.0-16.jar")
    c=generated_config(str(java),cp,work,ports,False);s.write(root/"config.json",c)
    m={"schema":"teyvat-permanent-runtime/v1","profile":"permanent","kind":"clean","version":"7.3.0","commit":COMMIT,"resource_root":str(resources),"anchor":anchor,"ports":ports,"mongo_runtime":{"server_version":"8.0.40","fcv":"8.0","tools_version":"100.20.1"},"java":str(java),"mongod":str(mongod),"tools_dir":str(tools)}
    for k,rel in (("config","config.json"),("base","package/upstream-7.3.0-16.jar"),("overlay","package/Teyvat-v16-natural-release-qa-overlay.jar"),("resource_manifest","resource-manifest.json"),("banner","data/Banners.private.json")):m[k]={"path":rel,"sha256":g.file_hash(root/rel)["sha256"]}
    s.write(root/"runtime-manifest.json",m);p=s.preflight(root)
    s.write(b/"PREPARED.json",{"status":"LAYOUT_ONLY_NOT_AUTHORIZED_TO_REGISTER","manifest_sha256":p["manifest_sha"],"native_account_qa_sha256":QA_EVIDENCE})
    return {"status":"LAYOUT_ONLY_NOT_AUTHORIZED_TO_REGISTER","manifest_sha256":p["manifest_sha"]}
def approval(p,receipt):
    # A local operator explicitly reviews evidence then supplies this receipt; not an external signature.
    r=g.js(receipt);need(set(r)=={"schema","owner_approved","commit","overlay_sha256","runtime_manifest_sha256","native_account_qa_sha256","gates"},"future release approval required")
    need(r["schema"]=="teyvat-permanent-bootstrap-approval/v1" and r["owner_approved"] is True and r["commit"]==COMMIT and r["overlay_sha256"]==OVERLAY and r["runtime_manifest_sha256"]==p["manifest_sha"] and r["native_account_qa_sha256"]==QA_EVIDENCE,"approval does not match immutable release")
    need(set(r["gates"])==RELEASE_GATES,"remaining native gates not reviewed")
    # Require actual independent report paths+hashes. The receipt is an explicitly reviewed operator assertion.
    seen=set()
    for k,e in r["gates"].items():
        need(set(e)=={"status","path","sha256"} and e["status"]==("PASS_OR_DISABLED" if k=="welkin_guild_disabled_or_native_pass" else "PASS"),"native gate lacks pass/review")
        path=s.inside(p["root"],e["path"]);need(path not in seen,"native gate reports must be independent references");seen.add(path);g.pin(path,e["sha256"])
        evidence=g.js(path)
        need(set(evidence)=={"schema","gate","overlay_sha256","status","source_report","source_sha256"} and evidence["schema"]=="teyvat-permanent-native-gate/v1" and evidence["gate"]==k and evidence["overlay_sha256"]==OVERLAY and evidence["status"] in (("PASS","DISABLED") if k=="welkin_guild_disabled_or_native_pass" else ("PASS",)),"native gate receipt mismatches actual release")
        src=s.inside(p["root"],evidence["source_report"]);need(src!=path,"native receipt cannot cite itself");g.pin(src,evidence["source_sha256"])
    return g.file_hash(receipt)["sha256"]
def identity(user,pw):
    need(re.fullmatch(r"[A-Za-z0-9_-]{3,32}",user) is not None,"account name must use 3-32 safe ASCII characters")
    need(12<=len(pw)<=64 and len(pw.encode())<=72 and "\x00" not in pw and "&&" not in pw,"password length/encoding or reserved separator")
def runtime_safe():
    need(s.mem()>=600*1024,"low RAM during bootstrap")
    for z in Path("/sys/class/thermal").glob("thermal_zone*"):
        try:
            typ=(z/"type").read_text().strip().lower()
            if typ in ("acpitz","x86_pkg_temp","cpu-thermal","cpu_thermal","k10temp"):need(int((z/"temp").read_text())<=92000,"thermal protection")
        except (OSError,ValueError):pass
def request(proc,port,method,path,body=None,content_type="application/json",metadata=True,ownership=s.owned_socket):
    runtime_safe()

    need(ownership(proc.pid,port,"tcp") and proc.poll() is None,"owned HTTP lost")
    need(path.startswith("/") and not path.startswith("//"),"invalid local route")
    conn=http.client.HTTPConnection("127.0.0.1",port,timeout=5)
    try:
        conn.request(method,path,body=body,headers={"Content-Type":content_type,"Connection":"close"})
        r=conn.getresponse();raw=r.read(262145);need(r.status==200 and len(raw)<=262144,"bounded local HTTP response invalid")
        return json.loads(raw) if metadata else True
    except (OSError,ValueError,http.client.HTTPException):raise s.Blocked("bounded local HTTP request failed") from None
    finally:conn.close()
def register(proc,port,user,pw,request_fn=request):
    body=urllib.parse.urlencode({"username":user,"password":pw,"repeat":pw}).encode()
    return request_fn(proc,port,"POST","/account/register",body,"application/x-www-form-urlencoded").get("result")
def login(proc,port,user,pw,request_fn=request):
    data=request_fn(proc,port,"POST","/hk4e_global/mdk/shield/api/login",json.dumps({"account":user+"&&"+pw,"password":"","is_crypto":False}).encode())
    a=data.get("data",{}).get("account",{});uid=a.get("uid");token=a.get("token")
    need(data.get("retcode")==0 and isinstance(uid,str) and re.fullmatch(r"[0-9]{1,10}",uid) and isinstance(token,str) and len(token)>=20,"native login rejected")
    return uid,token
def marker(line):
    # Only fixed labels, never preserve raw text, credentials, token or schedule IDs.
    low=line.lower()
    if any(x in low for x in NEG) or re.search(r"database writer.*(fail|timeout)|async.*save.*(fail|error)",low):return "fatal"
    if line.rstrip().endswith(s.MARK):return "shutdown_completed"
    if "Done! The console is disabled" in line:return "ready"
    if "Game Server started" in line:return "game_bind"
    if "Dispatch server started" in line:return "http_bind"
    return None
class OwnedServer:
    def __init__(self,cmd,work,env):
        self.proc=subprocess.Popen(cmd,cwd=work,env=env,stdin=subprocess.DEVNULL,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,start_new_session=True)
        self.markers=[];self.thread=threading.Thread(target=self.reader,daemon=True);self.thread.start()
    def reader(self):
        # Use bounded readline; oversized or malformed event is not silently ignored.
        while True:
            raw=self.proc.stdout.readline(65537)
            if not raw:break
            if len(raw)>65536:self.markers.append("fatal");continue
            m=marker(raw.decode("utf-8","replace"))
            if m:self.markers.append(m)
    @property
    def pid(self):return self.proc.pid
    @property
    def returncode(self):return self.proc.returncode
    def poll(self):return self.proc.poll()
    def terminate(self):self.proc.terminate()
    def wait(self,timeout):return self.proc.wait(timeout=timeout)
def clean_shutdown(server,log):
    need(server.poll() is None,"unexpected owned server exit")
    server.terminate();code=server.wait(timeout=45);server.thread.join(timeout=3)
    need(not server.thread.is_alive() and code in (0,143,-15) and server.markers.count("shutdown_completed")==1 and "fatal" not in server.markers,"owned shutdown/drain not verified")
    # Scoped sanitized transcript of actual marker labels, not a raw log or invented result.
    g.write_new(log,("OWNED JAVA MARKERS ONLY\n"+s.MARK+"\n").encode())
    return True
class Host:
    def __init__(self):self.h=s.Host()
    def check(self,p):self.h.check(p)
    def mongo(self,p,path,log):
        work=log.parent;(work/"tmp").mkdir(mode=0o700,exist_ok=True)
        cmd=[p["m"]["mongod"],"--bind_ip","127.0.0.1","--port",str(p["ports"]["mongo"]),"--dbpath",str(path),"--wiredTigerCacheSizeGB","0.25","--nounixsocket","--setParameter","diagnosticDataCollectionEnabled=false"]
        owned=OwnedServer(cmd,work,clean_env(work));owned.mongo_marker_log=log;return owned
    def mongo_ready(self,p,m,stage):self.h.ready(m,[(p["ports"]["mongo"],"tcp")],30);self.h.verify_mongo(p,m,stage)
    def mongo_stop(self,m):
        self.h.stop(m,False);m.thread.join(timeout=3)
        need(not m.thread.is_alive() and "fatal" not in m.markers,"Mongo scoped cleanup not verified")
        g.write_new(m.mongo_marker_log,b"OWNED MONGO CLEAN EXIT; RAW OUTPUT NOT STORED\n")
    def audit(self,p,m,stage,user=None,uid=None):
        runtime_safe();helper=Path(__file__).with_name("PermanentAccountAudit.java");need(helper.is_file(),"audit helper absent")
        self.h.verify_mongo(p,m,stage)
        with tempfile.TemporaryDirectory(prefix="private-audit-",dir=stage) as d:
            work=Path(d);logger=private_logger(work,"OFF");(work/"tmp").mkdir(mode=0o700)
            v=p["m"]["mongo_runtime"]
            cmd=[p["m"]["java"],"-Xmx192m","-XX:ActiveProcessorCount=2","-Dlogback.configurationFile="+str(logger),"-cp",str(p["files"]["base"]),str(helper),str(p["ports"]["mongo"]),str(m.pid),v["server_version"],v["fcv"]]
            body={"mode":"empty"} if user is None else {"mode":"registered","username":user,"uid":uid}
            r=subprocess.run(cmd,cwd=work,input=json.dumps(body)+"\n",capture_output=True,text=True,timeout=30,env=clean_env(work))
            need(r.returncode==0 and r.stdout.strip()==("PERMANENT_EMPTY_DB_OK" if user is None else "PERMANENT_ACCOUNT_AUDIT_OK") and s.owned_socket(m.pid,p["ports"]["mongo"],"tcp"),"read-only permanent account audit blocked")
    def server(self,p,phase,provision):
        # Phase-specific cwd: actual normal config and immutable banner remain untouched.
        phase.mkdir(mode=0o700);(phase/"tmp").mkdir(mode=0o700);(phase/"data").mkdir(mode=0o700)
        (phase/"resources").symlink_to(Path(p["m"]["resource_root"]))
        g.copy_new(p["files"]["banner"],phase/"data/Banners.private.json")
        config=g.js(p["files"]["config"]);config["account"]["webRegistration"]=provision;cfg_validate(config,p["ports"],provision);s.write(phase/"config.json",config)
        logger=private_logger(phase,"INFO");flags={"TEYVAT_PERMANENT_F2P":"1","TEYVAT_NATURAL_BP_ANCHOR":str(p["m"]["anchor"]),"TEYVAT_PRIVATE_BANNER_SHA256":p["hashes"]["banner"]["sha256"]}
        if provision:flags["TEYVAT_PERMANENT_PROVISION"]="1"
        cp=str(p["files"]["overlay"])+os.pathsep+str(p["files"]["base"])
        cmd=[p["m"]["java"],"-Xms256m","-Xmx2g","-XX:ActiveProcessorCount=2","-Duser.home="+str(phase),"-Djava.io.tmpdir="+str(phase/"tmp"),"-Dlogback.configurationFile="+str(logger),"-cp",cp,"emu.grasscutter.Grasscutter"]
        return OwnedServer(cmd,phase,clean_env(phase,flags))
    def ready(self,p,server):
        end=time.monotonic()+300
        while time.monotonic()<end:
            need(server.poll() is None and "fatal" not in server.markers,"owned startup failed")
            if READY<=set(server.markers) and s.owned_socket(server.pid,p["ports"]["http"],"tcp") and s.owned_socket(server.pid,p["ports"]["game"],"udp"):return
            runtime_safe()
            time.sleep(.3)
        raise s.Blocked("native startup readiness deadline")
    def register(self,p,server,user,pw):return register(server,p["ports"]["http"],user,pw)
    def login(self,p,server,user,pw):return login(server,p["ports"]["http"],user,pw)
    def account_page(self,p,server):return request(server,p["ports"]["http"],"GET","/account",metadata=False)
    def banners(self,p,server,token):
        now=int(time.time());rows=g.js(p["files"]["banner"]);active=[x for x in rows if x.get("beginTime",0)<=now<=x.get("endTime",0) and x.get("bannerType") in ("CHARACTER","CHARACTER2","EVENT","WEAPON")]
        need(sum(x["bannerType"]=="WEAPON" for x in active)==1 and sum(x["bannerType"]!="WEAPON" for x in active)==2,"active natural banner types")
        for x in active:request(server,p["ports"]["http"],"GET","/gacha/details?"+urllib.parse.urlencode({"s":token,"scheduleId":x["scheduleId"]}),metadata=False)
        return len(active)
    def stop_server(self,server,log):return clean_shutdown(server,log)
    def dump(self,p,m,stage):runtime_safe();return self.h.dump(p,m,stage)
def provision(p,approval_path,user,pw,host=None):
    identity(user,pw);host=host or Host();root=p["root"];fd=s.lock(root);b=root/"bootstrap";stage=b/"run";m=j=None;jstop=False;mstop=False;began=False
    try:
        s.unchanged(p);prepared=g.js(b/"PREPARED.json");need(prepared=={"status":"LAYOUT_ONLY_NOT_AUTHORIZED_TO_REGISTER","manifest_sha256":p["manifest_sha"],"native_account_qa_sha256":QA_EVIDENCE},"prepared layout proof mismatch");g.pin(b/"native-account-qa.json",QA_EVIDENCE)
        need(p["m"]["commit"]==COMMIT and p["hashes"]["overlay"]["sha256"]==OVERLAY,"candidate pin changed");cfg_validate(g.js(p["files"]["config"]),p["ports"],False)
        approved=approval(p,approval_path)
        need(not stage.exists() and not (root/"mongo").exists() and not (root/"sessions").exists() and not (root/"backups").exists() and not (b/"RESULT.json").exists(),"existing or ambiguous bootstrap state; no retry")
        need(0<=int(time.time())-p["m"]["anchor"]<=600,"first-period anchor stale; do not silently rotate")
        host.check(p);stage.mkdir(mode=0o700);began=True;s.write(stage/"ATTEMPT.json",{"status":"ONE_TIME_ATTEMPT_STARTED","manifest_sha256":p["manifest_sha"],"approval_sha256":approved})
        db=s.directory(root,"mongo");m=host.mongo(p,db,stage/"mongo.log");host.mongo_ready(p,m,stage);host.audit(p,m,stage)
        phase1=stage/"provision";j=host.server(p,phase1,True);host.ready(p,j);need(host.account_page(p,j),"native account page unavailable")
        # Registration can succeed ambiguously (lost response). Never retry automatically.
        need(host.register(p,j,user,pw)=="OK","one-time registration rejected/ambiguous; halt")
        uid,tok=host.login(p,j,user,pw);need(host.banners(p,j,tok)==3,"active banner detail mismatch");tok=None
        host.audit(p,m,stage,user,uid)
        jstop=True;host.stop_server(j,stage/"provision-drain.log");j=None;jstop=False
        phase2=stage/"closed";j=host.server(p,phase2,False);host.ready(p,j);need(host.account_page(p,j),"closed account page unavailable")
        # Closed-registration negative uses invalid credentials; cannot create an extra account even if policy broken.
        need(host.register(p,j,"","")=="DISABLED","registration not closed")
        uid2,tok=host.login(p,j,user,pw);need(uid2==uid and host.banners(p,j,tok)==3,"post-close identity/banner mismatch");tok=None
        host.audit(p,m,stage,user,uid)
        jstop=True;host.stop_server(j,stage/"closed-drain.log");j=None;jstop=False
        s.unchanged(p);arc=host.dump(p,m,stage);mstop=True;host.mongo_stop(m);m=None
        backups=s.directory(root,"backups")
        out=g.capture(backups,"bootstrap-initial", "permanent",p["files"]["config"],{DB:arc},p["pins"],"manual",True,p["m"]["mongo_runtime"],stage/"closed-drain.log")
        s.write(b/"RESULT.json",{"status":"BOOTSTRAP_ACCOUNT_ONLY_ARCHIVE_VERIFIED","manifest_sha256":p["manifest_sha"],"approval_sha256":approved,"snapshot_id":"bootstrap-initial","snapshot_manifest_sha256":out["manifest_sha256"],"players":0,"registration_closed":True,"active_banner_details":3})
        return {"status":"BOOTSTRAP_ACCOUNT_ONLY_ARCHIVE_VERIFIED","snapshot_manifest_sha256":out["manifest_sha256"]}
    except BaseException as e:
        # No second attempt, no cleanup of existing/partial DB, no raw error details.
        if began and not (b/"RESULT.json").exists():s.write(b/"RESULT.json",{"status":"BLOCKED_PRESERVE_STATE_NO_RETRY","reason":type(e).__name__})
        raise
    finally:
        try:
            if j is not None and j.poll() is None and not jstop:
                host.stop_server(j,stage/"cleanup-drain.log")
            if m is not None and m.poll() is None and not mstop and (j is None or j.poll() is not None):host.mongo_stop(m)
        finally:os.close(fd)
def main():
    os.umask(0o077);ap=argparse.ArgumentParser(description=__doc__);sp=ap.add_subparsers(dest="cmd",required=True)
    q=sp.add_parser("prepare");q.add_argument("--confirm-new-layout",action="store_true");q.add_argument("--root",type=Path,required=True)
    for x in ("official","overlay","archive","resources","java","mongod","tools","qa"):q.add_argument("--"+x,type=Path,required=True)
    q.add_argument("--anchor",type=int,required=True);q.add_argument("--mongo-port",type=int,required=True);q.add_argument("--http-port",type=int,required=True);q.add_argument("--game-port",type=int,required=True)
    q=sp.add_parser("provision");q.add_argument("--root",type=Path,required=True);q.add_argument("--approval",type=Path,required=True);q.add_argument("--execute-permanent",action="store_true")
    a=ap.parse_args()
    try:
        if a.cmd=="prepare":
            need(a.confirm_new_layout,"explicit new layout confirmation required")
            r=prepared_layout(a.root,a.official,a.overlay,a.archive,a.resources,a.java,a.mongod,a.tools,a.qa,a.anchor,{"mongo":a.mongo_port,"http":a.http_port,"game":a.game_port})
        else:
            need(a.execute_permanent,"explicit future permanent execution approval required");p=s.preflight(a.root);approval(p,a.approval)
            need(sys.stdin.isatty(),"interactive terminal required; no password args/env/files")
            user=getpass.getpass("New permanent username (hidden): ");pw=getpass.getpass("New permanent password (hidden): ");repeat=getpass.getpass("Repeat password: ")
            need(pw==repeat,"password confirmation differs");need(input("Type CREATE ONE PERMANENT ACCOUNT: ")=="CREATE ONE PERMANENT ACCOUNT","explicit confirmation absent")
            try:r=provision(p,a.approval,user,pw)
            finally:user=pw=repeat=None
        print(json.dumps(r));return 0
    except (s.Blocked,g.GuardError,OSError,ValueError,KeyError,TypeError,subprocess.SubprocessError) as e:
        print(json.dumps({"status":"BLOCKED","reason":str(e) if isinstance(e,(s.Blocked,g.GuardError)) else type(e).__name__}));return 2
if __name__=="__main__":raise SystemExit(main())
