#!/usr/bin/env python3
"""One-click permanent 7.3.0 launcher. Existing ordinary GCLauncher only; no client modifications."""
import argparse, configparser, fcntl, hashlib, io, json, os, re, signal, stat, subprocess, sys, time, uuid
from pathlib import Path

PROFILE="permanent-f2p-v16"
SERVER="Teyvat Permanent F2P"
HTTP_PORT=18081
READY="OWNED_SOCKETS_READY_NOT_NATIVE_CLIENT_VERIFIED"
VERIFIED="VERIFIED_ARCHIVE_NOT_CLIENT_RESTORE"
LAUNCH_KEYS=("game_dir","proton","patch_file","patch_source","java")
SAFE_SETTINGS={"setup_done":"1","active_profile":"","minimize_while_playing":"0",
               "browser_redirect":"0","mods_enabled":"0","background_online":"0"}

class Blocked(RuntimeError): pass
def require(ok,why):
    if not ok: raise Blocked(why)

def regular(path):
    p=Path(path)
    require(p.is_absolute() and p.is_file() and not p.is_symlink(),"expected absolute regular file")
    require(p.resolve(strict=True)==p,"noncanonical file path")
    return p

def private_dir(path):
    p=Path(path)
    require(p.is_absolute() and p.is_dir() and p.resolve(strict=True)==p,"expected canonical directory")
    require(p.stat().st_mode&0o077==0,"permanent directory must be private")
    return p

def rootpath(path):
    p=private_dir(path)
    require(p.name==PROFILE,"dedicated permanent profile required")
    return p

def file_sha(path):
    p=regular(path); fd=os.open(p,os.O_RDONLY|os.O_NOFOLLOW)
    with os.fdopen(fd,"rb") as f:
        s=os.fstat(f.fileno());require(stat.S_ISREG(s.st_mode),"not a regular file")
        h=hashlib.sha256()
        for chunk in iter(lambda:f.read(1024*1024),b""):h.update(chunk)
        t=os.fstat(f.fileno())
        require((s.st_dev,s.st_ino,s.st_size,s.st_mtime_ns)==(t.st_dev,t.st_ino,t.st_size,t.st_mtime_ns),"file changed while hashing")
        return h.hexdigest()

def json_file(path):
    p=regular(path); require(p.stat().st_size<1024*1024,"oversize JSON")
    return json.loads(p.read_text(encoding="utf-8"))

def expand_path(value):
    p=Path(os.path.expanduser(value));require(p.is_absolute(),"nonabsolute stock path")
    return p

def paths(root):
    runtime=root.parent
    normal=runtime/"launcher"
    return dict(normal_config=normal/"isolated-config/gclauncher/config.ini",
                app=normal/"squashfs-root/AppRun",
                client_guard=normal/"original-client-dll.sha256",
                umu=Path.home()/".var/app/com.heroicgameslauncher.hgl/config/heroic/tools/runtimes/umu",
                supervisor=root/"tools/permanent_supervisor.py",
                save_guard=root/"tools/save_guard.py",
                manifest=root/"runtime-manifest.json",
                profile=root/"launcher")

def read_ini(path):
    p=regular(path); parser=configparser.RawConfigParser(strict=True,interpolation=None)
    parser.optionxform=str
    with p.open(encoding="utf-8") as f:parser.read_file(f)
    return parser

def build_config(normal_config,profile,http):
    require(type(http) is int and http==HTTP_PORT,"dedicated permanent HTTP port 18081 required")
    source=read_ini(normal_config)
    require(source.has_section("launcher") and source.has_section("server.Teyvat Offline"),"wrong existing launcher configuration")
    server=source["server.Teyvat Offline"]
    require(server.get("host") in ("127.1","127.0.0.1") and server.get("https")=="0","existing launch is not loopback HTTP")
    stock=source["launcher"]
    for k in LAUNCH_KEYS:
        require(stock.get(k),"missing required existing launcher key: "+k)
        require("\n" not in stock.get(k) and "\r" not in stock.get(k),"multiline stock value refused")
    require(stock["patch_source"]=="file","unexpected stock launch option")
    require(stock.get("mods_enabled","0")=="0" and stock.get("background_online","0")=="0","existing launch not normal/local")
    candidate=configparser.RawConfigParser(interpolation=None);candidate.optionxform=str
    candidate["launcher"]={**{k:stock[k] for k in LAUNCH_KEYS},**SAFE_SETTINGS,
             "prefix":str(profile/"data/prefix"),"active_server":SERVER}
    candidate["server."+SERVER]={"host":"127.1","https":"0","port":str(http)}
    out=io.StringIO();candidate.write(out,space_around_delimiters=False)
    return out.getvalue(),stock

def guarded_client_file(path,game):
    lines=[x for x in regular(path).read_text(encoding="utf-8").splitlines() if x.strip()]
    require(len(lines)==1,"existing original-client guard must contain one SHA256 record")
    m=re.fullmatch(r"([a-fA-F0-9]{64}) [ *](.+)",lines[0]);require(m is not None,"invalid existing SHA256 guard")
    target=Path(m[2]);target=target if target.is_absolute() else game/target
    target=regular(target)
    require(target.is_relative_to(game),"original-client guard path escapes installed game")
    require(file_sha(target)==m[1].lower(),"existing original-client guard failed")
    return target,m[1].lower()

def inspect_inputs(root):
    p=paths(root);manifest=json_file(p["manifest"])
    require(manifest.get("schema")=="teyvat-permanent-runtime/v1" and manifest.get("profile")=="permanent"
            and manifest.get("kind")=="clean" and manifest.get("version")=="7.3.0","wrong permanent runtime manifest")
    require(manifest.get("ports",{}).get("http")!=8088,"normal/QA port collision")
    generated,stock=build_config(p["normal_config"],p["profile"],manifest["ports"]["http"])
    game=expand_path(stock["game_dir"]);require(game.is_dir() and game.resolve(strict=True)==game,"invalid installed game directory")
    exe=regular(game/"GenshinImpact.exe")
    guard,guard_hash=guarded_client_file(p["client_guard"],game)
    proton=expand_path(stock["proton"]);require(proton.is_dir(),"existing Proton runner unavailable")
    for x in (expand_path(stock["java"]),p["app"]):
        require(x.is_file() and os.access(x,os.X_OK),"existing launcher/Java unavailable")
    require(p["umu"].is_dir(),"existing UMU runtime unavailable")
    patch=regular(expand_path(stock["patch_file"]))
    require(patch.is_relative_to(root.parent/"launcher"),"unexpected existing launch file outside launcher")
    pins={k:{"path":str(v),"sha256":file_sha(v)} for k,v in {
        "normal_config":p["normal_config"],"manifest":p["manifest"],"game_exe":exe,
        "client_guard":p["client_guard"],"stock_launch_file":patch,
        "guarded_original_client":guard,"supervisor":p["supervisor"],"save_guard":p["save_guard"]}.items()}
    require(pins["guarded_original_client"]["sha256"]==guard_hash,"guard file changed")
    # AppRun can be an AppImage symlink; preserve resolved ordinary path and hash target.
    app=Path(p["app"]).resolve(strict=True);require(app.is_relative_to(root.parent/"launcher/squashfs-root"),"AppRun escapes extracted launcher")
    pins["launcher_app"]={"path":str(app),"sha256":file_sha(app)}
    return p,generated,{"schema":"teyvat-permanent-launcher/v1","pins":pins,
        "game_dir":str(game),"http":manifest["ports"]["http"]}

def write_new(path,data,mode=0o600):
    fd=os.open(path,os.O_CREAT|os.O_EXCL|os.O_WRONLY|os.O_NOFOLLOW,mode)
    with os.fdopen(fd,"w",encoding="utf-8",newline="\n") as f:f.write(data);f.flush();os.fsync(f.fileno())

def desktop_entry(root,script,python):
    def q(value):
        s=str(value);require("\n" not in s and "\r" not in s,"invalid desktop path")
        return '"'+s.replace("\\","\\\\\\\\").replace('"','\\\\"').replace("$","\\\\$").replace("`","\\\\`").replace("%","%%")+'"'
    return "[Desktop Entry]\nType=Application\nName=Teyvat Offline - Kalıcı Hesap\nComment=Yerel 7.3.0, güvenli oturum sonu yedeği\nTerminal=true\nExec="+ " ".join(q(x) for x in (python,script,"--root",root,"run"))+"\nCategories=Game;\n"

def prepare(root):
    p,ini,pin=inspect_inputs(root);profile=p["profile"]
    require(not profile.exists(),"permanent launcher profile already exists; no overwrite")
    profile.mkdir(mode=0o700)
    # A partial preparation is retained for inspection; never delete/replace existing data.
    for name in ("config","config/gclauncher","data","data/prefix","cache","state","logs"):
        (profile/name).mkdir(mode=0o700)
    write_new(profile/"config/gclauncher/config.ini",ini)
    write_new(profile/"launcher-pins.json",json.dumps(pin,sort_keys=True,indent=2)+"\n")
    script=regular(root/"tools/permanent_launcher.py")
    write_new(profile/"Teyvat Permanent F2P.desktop",desktop_entry(root,script,Path(sys.executable).resolve()),0o700)
    return {"status":"PREPARED_NOT_NATIVE_VERIFIED","desktop":str(profile/"Teyvat Permanent F2P.desktop")}

def check_prepared(root):
    p=paths(root);profile=private_dir(p["profile"]);pin=json_file(profile/"launcher-pins.json")
    p,expected,new=inspect_inputs(root)
    require(pin==new,"pinned original client/normal config/runtime changed; review required")
    actual=read_ini(profile/"config/gclauncher/config.ini")
    intended=configparser.RawConfigParser(interpolation=None);intended.optionxform=str;intended.read_string(expected)
    require(not actual.defaults() and {k:dict(actual[k]) for k in actual.sections()}=={k:dict(intended[k]) for k in intended.sections()},"permanent launcher configuration changed")
    for name in ("config","config/gclauncher","data","data/prefix","cache","state","logs"):private_dir(profile/name)
    return p,pin

def launch_env(p,session):
    profile=p["profile"]
    env={k:v for k,v in os.environ.items() if not k.startswith("TEYVAT_") and k not in (
        "WINEPREFIX","STEAM_COMPAT_DATA_PATH","WINELOADER","WINESERVER","WINEDLLOVERRIDES","PROTONPATH",
        "LD_PRELOAD","LD_AUDIT","LD_LIBRARY_PATH","PYTHONPATH","WINEDEBUG",
        "JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH")}
    env.update(XDG_CONFIG_HOME=str(profile/"config"),XDG_DATA_HOME=str(profile/"data"),
               XDG_CACHE_HOME=str(profile/"cache"),XDG_STATE_HOME=str(profile/"state"),
               UMU_RUNTIME_UPDATE="0",TEYVAT_PERMANENT_LAUNCH_SESSION=session)
    env["PATH"]=str(p["umu"])+os.pathsep+env.get("PATH","/usr/bin:/bin")
    return env

def process_snapshot(launcher_pid,prefix,app_dir,session,procroot=Path("/proc")):
    """Read limited process metadata; never log argv/environ. Ambiguous game activity blocks shutdown."""
    game=False;launcher=False;ambiguous=False
    for item in procroot.iterdir():
        if not item.name.isdigit():continue
        possible_game=False;is_game=False;possible_launcher=False
        try:
            if item.stat().st_uid!=os.getuid():continue
            raw=(item/"stat").read_text();end=raw.rfind(")");fields=raw[end+2:].split();comm=raw[raw.find("(")+1:end].lower()
            if fields[0]=="Z":continue
            group_session=int(fields[3]);owned=launcher_pid is not None and group_session==launcher_pid
            possible_game=comm.startswith("genshinimpact")
            possible_launcher="gclauncher" in comm or "apprun" in comm
            if not owned and not possible_game and not possible_launcher and not (comm.startswith("wine") or comm.startswith("umu")):continue
            with (item/"cmdline").open("rb") as f:args=f.read(16384).split(b"\0")
            names=[arg.decode(errors="replace").replace("\\","/").split("/")[-1].lower() for arg in args]
            is_game=possible_game or "genshinimpact.exe" in names
            if is_game:
                trusted=owned
                if not trusted:
                    with (item/"environ").open("rb") as f:data=f.read(65536).split(b"\0")
                    env={}
                    for row in data:
                        key,sep,val=row.partition(b"=")
                        if sep and key in (b"WINEPREFIX",b"STEAM_COMPAT_DATA_PATH",b"TEYVAT_PERMANENT_LAUNCH_SESSION"):env[key]=val
                    trusted=env.get(b"TEYVAT_PERMANENT_LAUNCH_SESSION")==session.encode() if session else False
                    for key in (b"WINEPREFIX",b"STEAM_COMPAT_DATA_PATH"):
                        val=env.get(key)
                        if val:
                            path=Path(os.fsdecode(val))
                            trusted=trusted or (path.is_absolute() and path.is_relative_to(prefix))
                game=game or trusted;ambiguous=ambiguous or not trusted
            elif possible_launcher or (owned and any(arg.startswith(os.fsencode(app_dir)+b"/") for arg in args)):
                if owned:launcher=True
                else:ambiguous=True
        except (OSError,ValueError,IndexError):
            # A disappearing PID is normal; unreadable suspected game process remains ambiguous.
            if (possible_game or is_game or possible_launcher) and item.exists():ambiguous=True
            continue
        finally:
            possible_game=False
    return game,launcher,ambiguous

class Host:
    def popen(self,argv,**kwargs):return subprocess.Popen(argv,**kwargs)
    def call(self,argv,**kwargs):return subprocess.run(argv,**kwargs)
    def now(self):return time.monotonic()
    def sleep(self,n):time.sleep(n)
    def scan(self,launcher_pid,p,session):
        return process_snapshot(launcher_pid,p["profile"]/"data/prefix",p["app"].parent,session)
    def verify_backup(self,root,session,sha):
        import save_guard
        return save_guard.verify_snapshot(root/"backups"/session)["manifest_sha256"]==sha

def stop_and_verify(root,session,server,host,p,timeout=600):
    deadline=host.now()+timeout
    s=root/"sessions"/session
    while not (s/"START.json").is_file():
        require(server.poll() is None,"supervisor exited before creating session")
        require(host.now()<deadline,"supervisor start marker unavailable")
        host.sleep(0.25)
    if server.poll() is None:
        if not (s/"STOP").exists():
            reply=host.call([sys.executable,str(p["supervisor"]),"--root",str(root),"stop","--session",session],
                            cwd=root,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,timeout=30)
            require(reply.returncode==0,"owned supervisor refused session stop")
    while server.poll() is None:
        require(host.now()<deadline,"backup still pending; supervisor not killed")
        host.sleep(0.5)
    require(server.returncode==0,"supervisor failed; preserve session")
    r=json_file(s/"RESULT.json")
    require(r.get("status")==VERIFIED and r.get("snapshot_id")==session and r.get("trigger")=="session-end","no verified session-end result")
    require(host.verify_backup(root,session,r["snapshot_manifest_sha256"]),"backup manifest mismatch")
    return r

def supervise(root,p,pin,host=None,ready_timeout=180,close_grace=12):
    host=host or Host();session="session-"+time.strftime("%Y%m%dT%H%M%SZ",time.gmtime())+"-"+uuid.uuid4().hex[:12]
    require(not any(host.scan(None,p,"")),"another game/launcher process is active or uncertain")
    s=root/"sessions"/session;require(not s.exists(),"session already exists")
    logs=p["profile"]/"logs";log=logs/(session+".supervisor.log")
    with log.open("xb") as f:
        server=host.popen([sys.executable,str(p["supervisor"]),"--root",str(root),"run","--session",session],
                          cwd=root,stdout=f,stderr=subprocess.STDOUT,stdin=subprocess.DEVNULL,start_new_session=True)
    launcher=None
    try:
        deadline=host.now()+ready_timeout
        while True:
            require(server.poll() is None,"supervisor stopped before ready")
            if (s/"READY.json").is_file():
                require(json_file(s/"READY.json")=={"status":READY},"invalid supervisor ready marker")
                break
            require(host.now()<deadline,"supervisor readiness timeout")
            host.sleep(0.25)
        require(not any(host.scan(None,p,"")),"another game became active; refusing launch")
        notice("Yerel sunucu hazır. Normal launcher açılıyor; oyunu kendin başlat.")
        launcher=host.popen([str(p["app"])],cwd=p["app"].parent,env=launch_env(p,session),
                           stdin=subprocess.DEVNULL,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,start_new_session=True)
        clear_since=None
        while True:
            require(server.poll() is None,"supervisor exited unexpectedly; game not killed")
            game,window,ambiguous=host.scan(launcher.pid,p,session)
            active=launcher.poll() is None or game or window or ambiguous
            if active:clear_since=None
            else:
                if clear_since is None:clear_since=host.now()
                if host.now()-clear_since>=close_grace:break
            host.sleep(1.0)
    except BaseException:
        # Never stop a server when a game is alive/ambiguous; refuse and leave owned supervisor running.
        game,window,ambiguous=host.scan(launcher.pid if launcher else None,p,session)
        if launcher is None or not (game or window or ambiguous or launcher.poll() is None):
            if server.poll() is None:stop_and_verify(root,session,server,host,p,timeout=60)
        raise
    notice("Oyun ve launcher kapalı. Güvenli yedek tamamlanana kadar bekleniyor.")
    result=stop_and_verify(root,session,server,host,p)
    # Supervisor backup is verified independently before confirming immutable client/input pins.
    for desc in pin["pins"].values():require(file_sha(Path(desc["path"]))==desc["sha256"],"client/runtime pin changed; preserve backup for review")
    return {"status":"SESSION_BACKUP_VERIFIED_NOT_NATIVE_RESTORE","snapshot_manifest_sha256":result["snapshot_manifest_sha256"],"session":session}

def notice(message):
    try: print(message,flush=True)
    except OSError: pass

def signal_wait(*_):
    notice("Önce oyun ve launcher penceresini kapat; otomatik oturum yedeği bekleniyor.")

def main():
    os.umask(0o077);ap=argparse.ArgumentParser(description=__doc__);ap.add_argument("--root",type=Path,required=True);ap.add_argument("action",choices=("prepare","run"));a=ap.parse_args()
    try:
        root=rootpath(a.root);fd=os.open(root/"desktop-launcher.lock",os.O_RDWR|os.O_CREAT|os.O_NOFOLLOW,0o600)
        try:
            require(os.fstat(fd).st_nlink==1,"lock alias");fcntl.flock(fd,fcntl.LOCK_EX|fcntl.LOCK_NB)
            if a.action=="prepare":result=prepare(root)
            else:
                p,pin=check_prepared(root)
                for signum in (signal.SIGINT,signal.SIGTERM,signal.SIGHUP):signal.signal(signum,signal_wait)
                result=supervise(root,p,pin)
            print(json.dumps(result,ensure_ascii=False));return 0
        finally:os.close(fd)
    except (Blocked,OSError,ValueError,KeyError,TypeError,subprocess.TimeoutExpired) as ex:
        print(json.dumps({"status":"BLOCKED_PRESERVE_PROFILE","reason":str(ex) if isinstance(ex,Blocked) else type(ex).__name__}),file=sys.stderr);return 2

if __name__=="__main__":raise SystemExit(main())
