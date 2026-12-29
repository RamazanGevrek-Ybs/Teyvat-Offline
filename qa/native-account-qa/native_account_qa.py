#!/usr/bin/env python3
"""Isolated local QA registration/auth harness; never creates a permanent profile."""
import argparse, hashlib, http.client, ipaddress, json, os, pathlib, re, secrets, shutil, signal, socket, subprocess, sys, threading, time, urllib.parse, zipfile
OFFICIAL="63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5"
OVERLAY="0ecea1ea8272ec07135d7147203f50530e9581e577e95a8ff230153a16f08bd9"
HELPER="b29754db8553220e0bb8eb32cf4922d52821c227d17685bfce5eabcb21f30696"
GENERATOR="d2bc8c80c0d4a44a42390ecbe21e61ac93a8db7b328db2ce263478f317e41f42"
SOURCE="dfbf3365281e00e4aef593457f1c0aff759c8cd2200b71e36696fabd669ed02a"
MIB=2**20
MAX_TREE=8*2**30
MAX_FILES=120000
OWNED_HTTP={}
RESOURCE_ALERT=threading.Event()
def host_safe():
    try:
        line=next(l for l in pathlib.Path("/proc/meminfo").read_text().splitlines() if l.startswith("MemAvailable:"))
        if int(line.split()[1])<600*1024:return False
    except (OSError,StopIteration,ValueError,IndexError):return False
    for z in pathlib.Path("/sys/class/thermal").glob("thermal_zone*"):
        try:
            if z.joinpath("type").read_text().strip().lower() in ("acpitz","x86_pkg_temp","cpu-thermal","cpu_thermal","k10temp") and int(z.joinpath("temp").read_text())>92000:return False
        except (OSError,ValueError):pass
    return True
def resource_monitor(stop, active):
    while not stop.wait(2):
        if host_safe():continue
        RESOURCE_ALERT.set()
        proc=active.get("server")
        if proc and proc.proc.poll() is None:
            try:os.killpg(proc.proc.pid,signal.SIGTERM)
            except ProcessLookupError:pass
        return
def resource_check():check(not RESOURCE_ALERT.is_set() and host_safe(),"host resource safety threshold")
ALIAS=re.compile(r"teyvat_qa_natural_[a-z0-9_]{1,32}\Z")
READY="Done! The console is disabled"
STOP="Permanent save shutdown drain completed"
NEG=("Database shutdown incomplete","Permanent save shutdown drain incomplete","Permanent F2P profile rejected","Natural active banner reward pool unavailable","Natural active character or weapon banner unavailable","Private banner calendar rejected","Exception in thread \"main\"","Address already in use")
class Blocked(Exception):pass
def check(cond,msg):
    if not cond:raise Blocked(msg)
def sha(path):
    h=hashlib.sha256()
    with pathlib.Path(path).open("rb") as f:
        for b in iter(lambda:f.read(MIB),b""):h.update(b)
    return h.hexdigest()
def new_file(path,blob):
    with os.fdopen(os.open(path,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600),"wb") as f:
        f.write(blob);f.flush();os.fsync(f.fileno())
def json_bytes(x):return (json.dumps(x,ensure_ascii=True,indent=2)+"\n").encode()
def preflight_ports(ports):
    check(len(set(ports))==3 and all(1024<=p<=65535 for p in ports),"invalid/distinct ports")
    socks=[]
    try:
        for p,kind in ((ports[0],socket.SOCK_STREAM),(ports[1],socket.SOCK_STREAM),(ports[2],socket.SOCK_DGRAM)):
            s=socket.socket(socket.AF_INET,kind);socks.append(s);s.bind(("127.0.0.1",p))
    except OSError:raise Blocked("port already in use")
    finally:
        for s in socks:s.close()
def owned_port(pid,port,proto):
    """Linux proc ownership, no connection to unverified listening process."""
    try:
        fds=set()
        for p in pathlib.Path(f"/proc/{pid}/fd").iterdir():
            try:fds.add(os.readlink(p))
            except OSError:pass
    except OSError:return False
    for name in (proto,proto+"6"):
        try:lines=pathlib.Path("/proc/net/"+name).read_text().splitlines()[1:]
        except OSError:continue
        for line in lines:
            try:
                fields=line.split();addr,hexport=fields[1].split(":");inode=fields[9]
                if int(hexport,16)!=port or f"socket:[{inode}]" not in fds:continue
                if proto=="tcp" and fields[3]!="0A":continue
                raw=bytes.fromhex(addr)
                if len(raw)==4:ip=ipaddress.ip_address(raw[::-1])
                else:
                    ip=ipaddress.ip_address(b"".join(raw[i:i+4][::-1] for i in range(0,16,4)))
                    if ip.ipv4_mapped:ip=ip.ipv4_mapped
                if ip.is_loopback:return True
            except (ValueError,IndexError,AttributeError):continue
    return False
def clean_env(qa=True,anchor=None,pin=None,provision=False,run=None):
    # No inherited trace/session/sandbox/profile flags, and no proxy/header tokens needed.
    allow=("PATH","HOME","LANG","LC_ALL","JAVA_HOME","LD_LIBRARY_PATH","TMPDIR")
    env={k:os.environ[k] for k in allow if k in os.environ}
    env["LC_ALL"]="C.UTF-8"
    if run is not None:
        env["HOME"]=str(run);env["TMPDIR"]=str(pathlib.Path(run)/"tmp")
    if qa:
        env.update(TEYVAT_NATURAL_QA="1",TEYVAT_NATURAL_BP_ANCHOR=str(anchor),TEYVAT_PRIVATE_BANNER_SHA256=pin)
        if provision:env["TEYVAT_PERMANENT_PROVISION"]="1"
    return env
class Owned:
    def __init__(self,cmd,cwd,env):
        self.proc=subprocess.Popen(cmd,cwd=cwd,env=env,stdin=subprocess.DEVNULL,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,start_new_session=True,bufsize=0)
        self.markers=set();self.lock=threading.Lock();self.thread=threading.Thread(target=self.read,daemon=True);self.thread.start()
    def read(self):
        buf=b""
        while True:
            b=self.proc.stdout.read(4096)
            if not b:break
            buf+=b
            # Raw server/DB lines are never written, printed or kept beyond bounded parser buffer.
            while b"\n" in buf:
                ln,buf=buf.split(b"\n",1);self.inspect(ln[:8192])
            if len(buf)>8192:buf=buf[-8192:]
        if buf:self.inspect(buf)
    def inspect(self,b):
        s=b.decode("utf-8","replace")
        matches=set()
        if READY in s:matches.add("ready")
        if STOP in s:matches.add("shutdown_completed")
        if "Game Server started" in s:matches.add("game_bind")
        if "Dispatch server started" in s:matches.add("http_bind")
        if any(x.lower() in s.lower() for x in NEG):matches.add("fatal")
        if re.search(r"(?i)(database writer.*(fail|timeout)|async.*save.*(fail|error)|shutdown drain incomplete)",s):matches.add("save_failure")
        if matches:
            with self.lock:self.markers.update(matches)
    def stop(self,timeout=45):
        if self.proc.poll() is not None:return {"exit":self.proc.returncode,"unexpected_exit":True,"markers":sorted(self.markers)}
        os.killpg(self.proc.pid,signal.SIGTERM)
        forced=False
        try:self.proc.wait(timeout=timeout)
        except subprocess.TimeoutExpired:
            forced=True;os.killpg(self.proc.pid,signal.SIGKILL);self.proc.wait(timeout=10)
        self.thread.join(timeout=2)
        return {"exit":self.proc.returncode,"forced":forced,"markers":sorted(self.markers)}
def wait_ready(proc,ports,timeout,game=False):
    deadline=time.monotonic()+timeout
    while time.monotonic()<deadline:
        resource_check()
        if proc.proc.poll() is not None or "fatal" in proc.markers:raise Blocked("owned service startup failed")
        if all(owned_port(proc.proc.pid,p,proto) for p,proto in ports) and (not game or {"ready","game_bind","http_bind"}<=proc.markers):return
        time.sleep(.3)
    raise Blocked("owned service readiness timeout")
def request(port,method,path,body=None,ctype=None,json_result=True):
    resource_check()
    check(path.startswith("/") and not path.startswith("//"),"unsafe local request path")
    if port in OWNED_HTTP:check(owned_port(OWNED_HTTP[port],port,"tcp"),"HTTP ownership lost")
    conn=http.client.HTTPConnection("127.0.0.1",port,timeout=5)
    try:
        conn.request(method,path,body=body,headers={"Content-Type":ctype or "application/json","Connection":"close"})
        r=conn.getresponse()
        raw=r.read(256*1024+1);check(len(raw)<=256*1024,"response cap exceeded")
        if json_result:
            check(r.status==200,"local HTTP unexpected status")
            try:return json.loads(raw)
            except ValueError:raise Blocked("local HTTP invalid JSON")
        return r.status
    except (OSError,http.client.HTTPException):raise Blocked("local HTTP request failed")
    finally:conn.close()
def register(port,username,password):
    body=urllib.parse.urlencode({"username":username,"password":password,"repeat":password}).encode()
    r=request(port,"POST","/account/register",body,"application/x-www-form-urlencoded")
    return r.get("result")
def login(port,username,password,bare=False):
    body=json.dumps({"account":username if bare else username+"&&"+password,"password":"","is_crypto":False}).encode()
    r=request(port,"POST","/hk4e_global/mdk/shield/api/login",body)
    ret=r.get("retcode");a=r.get("data",{}).get("account",{})
    if ret==0:
        uid,token=a.get("uid"),a.get("token")
        check(isinstance(uid,str) and re.fullmatch(r"[0-9]{1,10}",uid) and isinstance(token,str) and len(token)>=20,"invalid login success metadata")
        return True,uid,token
    check(type(ret)==int and ret!=0 and not a.get("token"),"invalid auth rejection")
    return False,None,None
def auth_round(port,username,password,expected=None):
    wrong=secrets.token_urlsafe(24);unknown="qa_"+secrets.token_hex(8)
    check(not login(port,username,wrong)[0],"wrong-password unexpectedly accepted")
    check(not login(port,username,password,bare=True)[0],"bare username unexpectedly accepted")
    check(not login(port,unknown,password)[0],"unknown account unexpectedly accepted")
    ok,uid,token=login(port,username,password)
    check(ok and (expected is None or uid==expected),"correct login/UID mismatch")
    return uid,token
def tree_info(path):
    n=0;total=0
    check(path.is_dir() and not path.is_symlink(),"resource root not regular directory")
    for parent,dirs,files in os.walk(path,followlinks=False):
        for name in dirs:
            f=pathlib.Path(parent)/name
            check(not f.is_symlink() and f.is_dir(),"resource clone refuses symlink/special directory")
        for name in files:
            f=pathlib.Path(parent)/name
            check(not f.is_symlink() and f.is_file(),"resource clone refuses symlink/special file")
            st=f.stat();n+=1;total+=st.st_size
            check(n<=MAX_FILES and total<=MAX_TREE,"resource clone cap exceeded")
    check(n>0 and (path/"ExcelBinOutput").is_dir() and (path/"BinOutput").is_dir(),"resource layout incomplete")
    return n,total
def config_generate(java,cp,run,ports,alias,provision):
    args=[java,"-Xmx256m","-Duser.home="+str(run),"-cp",cp,"emu.grasscutter.config.NaturalProfilePolicy",*map(str,ports),"--qa",alias]
    if provision:args.append("--provision")
    p=subprocess.run(args,cwd=run,env=clean_env(False,run=run),stdout=subprocess.PIPE,stderr=subprocess.DEVNULL,timeout=20)
    check(p.returncode==0 and len(p.stdout)<128*1024,"QA config generator failed")
    try:c=json.loads(p.stdout)
    except ValueError:raise Blocked("QA config generator non-JSON")
    d=c["databaseInfo"];a=c["account"];s=c["server"];g=s["game"];o=g["gameOptions"]
    uri="mongodb://127.0.0.1:"+str(ports[0])
    check(all(d[k]["collection"]==alias and d[k]["connectionUri"]==uri for k in ("server","game")),"QA db configuration mismatch")
    check(a["webRegistration"]==provision and not a["autoCreate"] and a["useIntegrationPassword"] and not a["EXPERIMENTAL_RealPassword"] and a["maxPlayer"]==1 and a["defaultPermissions"]==[],"QA login permissions mismatch")
    check(not g["enableConsole"] and not s["http"]["webConsole"]["enabled"] and not o["battlePassPaidForAll"] and not o["bannerRotation"]["enabled"] and o["bannerRotation"]["weaponBanners"] and not o["bannerRotation"]["chronicle"],"QA policy mismatch")
    check(not g["joinOptions"]["welcomeMail"]["items"] and not g["joinOptions"]["extraWelcomeMails"] and not o["birthdayMail"]["gifts"] and o["storyKeys"]==0,"QA gifts mismatch")
    check(s["http"]["bindAddress"]==s["http"]["accessAddress"]==g["bindAddress"]==g["accessAddress"]=="127.0.0.1" and s["http"]["bindPort"]==ports[1] and g["bindPort"]==ports[2],"QA server bindings mismatch")
    g["logPackets"]="NONE";g["isShowPacketPayload"]=False;g["isShowPacketRawFields"]=False
    # Console-only logback below; no persisted raw request/response logs.
    return c
def calendar_generate(jar,gen,run,anchor):
    check(sha(gen)==GENERATOR,"calendar generator pin mismatch")
    with zipfile.ZipFile(jar) as z:
        b=z.read("defaults/data/Banners.rotation.json")
    check(hashlib.sha256(b).hexdigest()==SOURCE,"shipped calendar source pin mismatch")
    src=run/"private-source.json";new_file(src,b)
    import datetime as dt
    anchor_iso=dt.datetime.fromtimestamp(anchor,dt.timezone.utc).isoformat().replace("+00:00","Z")
    p=subprocess.run([sys.executable,str(gen),str(src),str(run/"private-calendar"),"--anchor",anchor_iso],cwd=run,stdout=subprocess.PIPE,stderr=subprocess.DEVNULL,env=clean_env(False,run=run),timeout=60)
    check(p.returncode==0 and len(p.stdout)<16384,"private calendar generation failed")
    table=run/"private-calendar"/"Banners.private.json"
    data=table.read_bytes();pin=hashlib.sha256(data).hexdigest();rows=json.loads(data)
    check(len(rows)==40,"calendar row count mismatch")
    active=[x for x in rows if x.get("beginTime",0)<=anchor+120<=x.get("endTime",0) and x.get("bannerType") in ("CHARACTER","CHARACTER2","EVENT","WEAPON")]
    check(any(x["bannerType"]=="WEAPON" for x in active) and any(x["bannerType"]!="WEAPON" for x in active),"active categories absent")
    (run/"data").mkdir(mode=0o700);new_file(run/"data"/"Banners.private.json",data)
    return pin,[x["scheduleId"] for x in active],sum(x["bannerType"]!="WEAPON" for x in active),sum(x["bannerType"]=="WEAPON" for x in active)
def audit(java,cp,helper,port,alias,username,uid,run):
    p=subprocess.run([java,"-XX:ActiveProcessorCount=2","-Xmx128m","-Duser.home="+str(run),"-Dlogback.configurationFile="+str(run/"logback-qa.xml"),"-cp",str(helper)+os.pathsep+cp,"QaAccountDbAudit",str(port),alias,username,uid],cwd=run,env=clean_env(False,run=run),stdout=subprocess.PIPE,stderr=subprocess.DEVNULL,timeout=45)
    line=[x for x in p.stdout.splitlines() if x.startswith(b"QA_DB_AUDIT ")]
    check(len(line)==1,"DB readback marker absent");result=json.loads(line[0][len(b"QA_DB_AUDIT "):])
    check(p.returncode==0 and result.get("pass") is True,"QA DB readback guard failed")
    return result
def server_ok(stop):
    return stop.get("forced") is False and stop.get("exit") in (0,143,-15) and "shutdown_completed" in stop.get("markers",[]) and not({"fatal","save_failure"}&set(stop.get("markers",[])))
def main():
    p=argparse.ArgumentParser();p.add_argument("--official",type=pathlib.Path,required=True);p.add_argument("--overlay",type=pathlib.Path,required=True);p.add_argument("--overlay-sha",default=OVERLAY);p.add_argument("--resources",type=pathlib.Path,required=True);p.add_argument("--out",type=pathlib.Path,required=True);p.add_argument("--mongo-port",type=int,required=True);p.add_argument("--http-port",type=int,required=True);p.add_argument("--game-port",type=int,required=True);p.add_argument("--helper",type=pathlib.Path,default=pathlib.Path(__file__).with_name("QaAccountDbAudit.jar"));p.add_argument("--generator",type=pathlib.Path,default=pathlib.Path(__file__).with_name("calendar_generator.py"));p.add_argument("--execute-qa",action="store_true");a=p.parse_args()
    check(a.execute_qa,"explicit QA opt-in required")
    os.umask(0o077);run=a.out.absolute();check(not run.exists() and not run.is_symlink(),"QA output must not exist");run.mkdir(mode=0o700,parents=False,exist_ok=False);(run/"tmp").mkdir(mode=0o700)
    report={"schema":"teyvat-natural-account-qa/v1","status":"BLOCKED","scope":"isolated_auth_http_no_native_client","stages":{}}
    step="preflight";server=mongo=None
    monitor_stop=threading.Event();active={};monitor=None
    try:
        official=a.official.resolve(strict=True);overlay=a.overlay.resolve(strict=True);helper=a.helper.resolve(strict=True);generator=a.generator.resolve(strict=True)
        check(re.fullmatch(r"[a-f0-9]{64}",a.overlay_sha) and sha(official)==OFFICIAL and sha(overlay)==a.overlay_sha and sha(helper)==HELPER,"server/helper artifact pin mismatch")
        report["stages"]["artifact_pins"]={"official_sha256":OFFICIAL,"overlay_sha256":a.overlay_sha,"helper_sha256":HELPER}
        java=shutil.which("java");mongod=shutil.which("mongod")
        check(java and mongod,"Java or mongod unavailable; no download")
        ports=(a.mongo_port,a.http_port,a.game_port);preflight_ports(ports)
        source=a.resources.absolute();check(not run.resolve().is_relative_to(source.resolve()),"QA output inside original resources");n,size=tree_info(source)
        check(shutil.disk_usage(run).free>=size+512*MIB,"insufficient clone disk")
        mem={x.split(":")[0]:x.split(":")[1].strip() for x in pathlib.Path("/proc/meminfo").read_text().splitlines() if ":" in x}
        check(int(mem["MemAvailable"].split()[0])>=2800*1024,"insufficient available RAM")
        resource_check()
        cp=shutil.which("cp")
        if cp:
            copied=subprocess.run([cp,"-a","--reflink=auto","--",str(source),str(run/"resources")],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,timeout=240)
            check(copied.returncode==0,"local resource clone failed")
        else:shutil.copytree(source,run/"resources",symlinks=True)
        check(tree_info(run/"resources")==(n,size),"resource clone mismatch")
        report["stages"]["resource_clone"]={"files":n,"bytes":size}
        anchor=int(time.time())-120;pin,active_ids,chars,weapons=calendar_generate(official,generator,run,anchor)
        report["stages"]["calendar"]={"table_sha256":pin,"active_character_count":chars,"active_weapon_count":weapons,"anchor_kind":"QA_ONLY"}
        alias="teyvat_qa_natural_"+secrets.token_hex(8);check(ALIAS.fullmatch(alias),"QA alias guard")
        username="qa_"+secrets.token_hex(8);password=secrets.token_urlsafe(24)
        cp=str(overlay)+os.pathsep+str(official)
        dbpath=run/"mongo-db";dbpath.mkdir(mode=0o700)
        new_file(run/"logback-qa.xml",b'<configuration><appender name="C" class="ch.qos.logback.core.ConsoleAppender"><encoder><pattern>%level %msg%n</pattern></encoder></appender><root level="INFO"><appender-ref ref="C"/></root></configuration>\n')
        mongo=Owned([mongod,"--bind_ip","127.0.0.1","--port",str(ports[0]),"--dbpath",str(dbpath),"--nounixsocket","--wiredTigerCacheSizeGB","0.25"],run,clean_env(False,run=run))
        wait_ready(mongo,[(ports[0],"tcp")],30)
        monitor=threading.Thread(target=resource_monitor,args=(monitor_stop,active),daemon=True);monitor.start()
        uid=None
        for provisioning in (True,False):
            resource_check()
            step="config_generation"
            c=config_generate(java,cp,run,ports,alias,provisioning)
            cfg=run/"config.json"
            if cfg.exists():
                # Only our own new QA run config. Replace atomically after prior Java shutdown.
                tmp=run/"config.next.json";new_file(tmp,json_bytes(c));os.replace(tmp,cfg)
            else:new_file(cfg,json_bytes(c))
            server=Owned([java,"-XX:ActiveProcessorCount=2","-Xms256m","-Xmx2g","-Duser.home="+str(run),"-Djava.io.tmpdir="+str(run/"tmp"),"-Dlogback.configurationFile="+str(run/"logback-qa.xml"),"-cp",cp,"emu.grasscutter.Grasscutter"],run,clean_env(True,anchor,pin,provisioning,run=run))
            active["server"]=server
            step="server_readiness"
            wait_ready(server,[(ports[1],"tcp"),(ports[2],"udp")],300,game=True);OWNED_HTTP[ports[1]]=server.proc.pid
            phase="provisioned" if provisioning else "closed_restart"
            evidence=report["stages"].setdefault(phase,{})
            step="account_page"
            check(request(ports[1],"GET","/account",json_result=False)==200,"account page unavailable")
            step="registration"
            if provisioning:
                check(register(ports[1],username,password)=="OK","QA registration failed")
                check(register(ports[1],username,password)=="NAME_TAKEN","duplicate signup not rejected")
            else:
                check(register(ports[1],"qa_"+secrets.token_hex(8),secrets.token_urlsafe(24))=="DISABLED","closed-registration guard failed")
            evidence.update(registration="OK" if provisioning else "DISABLED",duplicate_signup_rejected=provisioning)
            step="authentication"
            uid,token=auth_round(ports[1],username,password,uid)
            # Actual server gacha detail lookup on active expected schedule IDs; no name/ID/token printed.
            evidence.update(wrong_password_rejected=True,bare_username_rejected=True,unknown_account_rejected=True,right_password_ok=True)
            step="active_banner_details"
            available=0
            for schedule in active_ids:
                query=urllib.parse.urlencode({"s":token,"scheduleId":schedule})
                if request(ports[1],"GET","/gacha/details?"+query,json_result=False)==200:available+=1
            check(available==len(active_ids),"active banner detail lookup incomplete")
            evidence["active_banner_detail_count"]=available
            token=None
            check(owned_port(mongo.proc.pid,ports[0],"tcp"),"Mongo ownership lost")
            step="database_audit"
            d=audit(java,cp,helper,ports[0],alias,username,uid,run)
            stage={"registration":"OK" if provisioning else "DISABLED","duplicate_signup_rejected":provisioning,"wrong_password_rejected":True,"bare_username_rejected":True,"unknown_account_rejected":True,"right_password_ok":True,"active_banner_detail_count":available,"database":d}
            evidence["database"]=d
            step="java_shutdown"
            stop=server.stop();active.pop("server",None);server=None;OWNED_HTTP.pop(ports[1],None);stage["shutdown"]=stop
            report["stages"]["provisioned" if provisioning else "closed_restart"]=stage
            check(server_ok(stop),"Java shutdown incomplete; do not trust save")
        password=None;uid=None;username=None
        resource_check()
        report["status"]="PASS"
    except Blocked as e:report["reason"]=str(e);report["failed_step"]=step
    except (OSError,ValueError,KeyError,subprocess.SubprocessError) as e:report["reason"]="bounded_operation_failed:"+type(e).__name__;report["failed_step"]=step
    finally:
        monitor_stop.set()
        if monitor:monitor.join(timeout=3)
        if RESOURCE_ALERT.is_set():report["status"]="BLOCKED";report["reason"]="host resource safety threshold"
        if server:
            stop=server.stop();report["stages"]["cleanup_java"]=stop
            if not server_ok(stop):report["status"]="BLOCKED"
        if mongo:
            stop=mongo.stop();report["stages"]["cleanup_mongo"]=stop
            if stop.get("forced") or stop.get("unexpected_exit") or stop.get("exit") not in (0,143,-15):report["status"]="BLOCKED"
        new_file(run/"QA_REPORT.json",json_bytes(report))
        print(json.dumps(report,ensure_ascii=True,indent=2))
    return 0 if report["status"]=="PASS" else 1
if __name__=="__main__":raise SystemExit(main())
