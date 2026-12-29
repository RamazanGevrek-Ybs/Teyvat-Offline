#!/usr/bin/env python3
"""Opt-in local QA monitor: bounded numeric event traces, telemetry, manual incident snapshots."""
from __future__ import annotations
import argparse, collections, ctypes, ctypes.util, datetime as dt, json, os, pathlib, re, shutil, signal, stat, subprocess, time, uuid
MAX_READ=65536
MAX_LINE=512
MAX_EVENTS=4096
MAX_LOG=16*1024*1024
MAX_INCIDENTS=128
MAX_INCIDENT_EVENTS=512
UTC=dt.timezone.utc
QUEST=re.compile(rb"(\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}Z) uid=(\d{1,10}) (start|finish|fail) main=(\d{1,10}) sub=(\d{1,10})")
EVENT=re.compile(rb"(\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d{1,9})?Z) session=([a-f0-9]{32}) seq=(\d{1,12}) kind=([a-z_]{1,32}) scene=(-?\d{1,10}) load=(-?\d{1,3}) a=(-?\d{1,10}) b=(-?\d{1,10}) c=(-?\d{1,10})")
KINDS=frozenset(("packet_in","packet_out","scene_begin","quest_queued","global_var","local_var","scene_ack","dungeon_result","npc_talk","cutscene_finish","quest_event_error","scene_token_reject","scene_native_wire","scene_native_post","trace_dropped"))
def now(): return dt.datetime.now(UTC)
def iso(t=None): return (t or now()).isoformat(timespec="milliseconds").replace("+00:00","Z")
def parse_time(token):
    return dt.datetime.fromisoformat(token.decode("ascii").replace("Z","+00:00"))
def parse_quest(line,uid):
    m=QUEST.fullmatch(line)
    if not m or int(m[2])!=uid: return None
    try:return dict(time=iso(parse_time(m[1])),kind="quest_"+m[3].decode(),main=int(m[4]),sub=int(m[5]))
    except ValueError:return None
def parse_event(line,session):
    m=EVENT.fullmatch(line)
    if not m or m[2].decode()!=session or m[4].decode() not in KINDS:return None
    try:return dict(time=iso(parse_time(m[1])),seq=int(m[3]),kind=m[4].decode(),scene=int(m[5]),load=int(m[6]),a=int(m[7]),b=int(m[8]),c=int(m[9]))
    except ValueError:return None
class Tail:
    def __init__(self,path,from_start=False):
        self.path=path;self.from_start=from_start;self.identity=None;self.offset=0;self.partial=b"";self.dropped=0;self.seen_missing=False
    def read(self):
        try:
            with os.fdopen(os.open(self.path,os.O_RDONLY|os.O_NONBLOCK|os.O_NOFOLLOW),"rb") as f:
                st=os.fstat(f.fileno())
                if not stat.S_ISREG(st.st_mode):return []
                ident=(st.st_dev,st.st_ino)
                if self.identity!=ident:
                    self.offset=0 if self.from_start or self.identity is not None or self.seen_missing else st.st_size
                    self.identity=ident;self.partial=b""
                if st.st_size<self.offset:self.offset=0;self.partial=b""
                if st.st_size-self.offset>MAX_READ:
                    self.offset=st.st_size-MAX_READ;f.seek(self.offset)
                    f.readline(MAX_LINE+1);self.offset=f.tell();self.partial=b"";self.dropped+=1
                f.seek(self.offset);data=f.read(MAX_READ);self.offset=f.tell()
        except OSError:
            self.seen_missing=True;return []
        raw=self.partial+data;lines=raw.split(b"\n");self.partial=lines.pop()
        if len(self.partial)>MAX_LINE:self.partial=b"";self.dropped+=1
        return [x.rstrip(b"\r") for x in lines if len(x)<=MAX_LINE]
def safe_new(path,data):
    fd=os.open(path,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
    with os.fdopen(fd,"w") as f:json.dump(data,f,ensure_ascii=True,indent=2);f.write("\n")
def append(path,record):
    try:
        fd=os.open(path,os.O_WRONLY|os.O_CREAT|os.O_APPEND|os.O_NOFOLLOW,0o600)
        with os.fdopen(fd,"a") as f:
            if os.fstat(f.fileno()).st_size<MAX_LOG:
                f.write(json.dumps(record,separators=(",",":"),ensure_ascii=True)+"\n")
    except OSError:pass
def telemetry(previous):
    data={}
    try:
        a=pathlib.Path("/proc/stat").read_text().splitlines()[0].split()[1:]
        vals=list(map(int,a));total=sum(vals[:8]);idle=sum(vals[3:5])
        if previous:
            delta=total-previous[0]
            if delta>0:data["cpu_pct"]=round(100*(1-(idle-previous[1])/delta),1)
        previous=(total,idle)
        for l in pathlib.Path("/proc/meminfo").read_text().splitlines():
            if l.startswith(("MemTotal:","MemAvailable:","SwapFree:")):
                k,v=l.split(":");data[k+"_MiB"]=int(v.split()[0])//1024
    except (OSError,ValueError,IndexError):pass
    temps=[]
    for hw in pathlib.Path("/sys/class/hwmon").glob("hwmon*"):
        try:
            if (hw/"name").read_text().strip() not in ("k10temp","coretemp"):continue
            for p in hw.glob("temp*_input"):
                t=int(p.read_text())/1000
                if 0<=t<=125:temps.append(t)
        except (OSError,ValueError):pass
    if temps:data["cpu_temp_c"]=max(temps)
    return data,previous
class Monitor:
    def __init__(self,session,out):
        self.session=session;self.out=out;self.ring=collections.deque(maxlen=MAX_EVENTS);self.last={};self.pending=None;self.suspect_emitted=False;self.incidents=0;self.counts=collections.Counter();self.max_temp=None;self.min_ram=None;self.suspects=[];self.dropped=0;self.last_errors=collections.deque(maxlen=32)
    def add(self,x):
        x=dict(x,session=self.session);self.ring.append(x);append(self.out/"events.jsonl",x)
        self.counts[x["kind"]]+=1
        if x["kind"]=="trace_dropped":self.dropped+=max(0,x.get("a",0))
        if x["kind"] in ("quest_event_error","quest_fail","scene_token_reject") or x["kind"]=="dungeon_result" and x.get("c")==0:self.last_errors.append(x)
        if x["kind"]=="telemetry":
            if "cpu_temp_c" in x:self.max_temp=max(self.max_temp or x["cpu_temp_c"],x["cpu_temp_c"])
            if "MemAvailable_MiB" in x:self.min_ram=min(self.min_ram or x["MemAvailable_MiB"],x["MemAvailable_MiB"])
        if x["kind"].startswith("quest_") and x["kind"] in ("quest_start","quest_finish","quest_fail"):
            self.last[(x["main"],x["sub"])]=x
            if len(self.last)>MAX_EVENTS:self.last.pop(next(iter(self.last)))
        if x["kind"]=="scene_begin":
            self.pending=x;self.suspect_emitted=False
        elif x["kind"] in ("scene_ack","scene_native_post"):self.pending=None;self.suspect_emitted=False
    def window(self,t):
        cutoff=t-dt.timedelta(seconds=60)
        return sorted((x for x in self.ring if cutoff<=parse_time(x["time"].encode())<=t),key=lambda x:x["time"])
    def incident(self,reason,t=None,window_id=None,capture_game=False):
        if self.incidents>=MAX_INCIDENTS:return None
        self.incidents+=1
        t=t or now(); name="incident-"+t.strftime("%Y%m%dT%H%M%S")+"-"+uuid.uuid4().hex[:8]+".json"
        window=self.window(t)
        result=dict(schema="teyvat-qa-incident/v1",session=self.session,time=iso(t),reason=reason,
            scope="observation_not_confirmed_gameplay_defect",
            recent_events=window[-MAX_INCIDENT_EVENTS:],omitted_earlier_events=max(0,len(window)-MAX_INCIDENT_EVENTS),recent_start_candidates=[v for v in self.last.values() if v["kind"]=="quest_start"][-32:],
            note="recent starts are not an authoritative active-quest snapshot")
        if reason=="manual_marker" and (window_id is not None or capture_game):
            selected=window_id if window_id is not None else active_game_window()
            result["screenshot"]=capture_window(self.out, name.removesuffix(".json")+".png",selected) if selected else "skipped_unverified_game_window"
        safe_new(self.out/name,result);return name
    def check(self,t):
        if self.pending and not self.suspect_emitted and (t-parse_time(self.pending["time"].encode())).total_seconds()>=60:
            self.suspect_emitted=True;name=self.incident("scene_entry_no_ack_observed_60s",t)
            if name:self.suspects.append(name)
            return name
    def finish(self,quest,event,speed):
        report=dict(schema="teyvat-qa-session-summary/v1",session=self.session,ended_at=iso(),speed=speed,
          scope="server_observations_not_native_completion_or_confirmed_defects",event_counts=dict(self.counts),
          observed_quest_last_states=list(self.last.values())[-128:],automatic_suspect_reports=self.suspects,
          recent_failure_or_denial_observations=list(self.last_errors),max_observed_cpu_temp_c=self.max_temp,
          min_observed_available_ram_mib=self.min_ram,server_trace_dropped=self.dropped,
          reader_truncation_events=quest.dropped+event.dropped,fps="unavailable")
        requests=[]
        try:
            with (self.out/"speed-requests.jsonl").open() as src:
                for line in src:
                    try: requests.append(json.loads(line))
                    except ValueError: pass
        except OSError:pass
        if requests:
            report["speed_requests"]=requests
            if any(q.get("result")=="console_queued_not_native_confirmation" for q in requests):
                report["speed"]="mixed_requested_native_unverified"
        safe_new(self.out/"session-summary.json",report)

def run(args):
    out=args.out
    out.mkdir(mode=0o700,parents=True,exist_ok=False)
    monitor=Monitor(args.session,out);quest=Tail(args.quest_trace,args.from_start);event=Tail(args.event_trace,args.from_start)
    safe_new(out/"session.json",dict(schema="teyvat-qa-session/v1",session=args.session,speed=args.speed,
              started_at=iso(),scope="local_qa_observation",fps="unavailable",trace_source_scope="server_only",
              server_commit=getattr(args,"server_commit",None),overlay_sha256=getattr(args,"overlay_sha256",None)))
    old=None;next_sample=0;marker=out/"marker";stopping=False
    def request_stop(*_): 
        nonlocal stopping
        stopping=True
    signal.signal(signal.SIGTERM,request_stop);signal.signal(signal.SIGINT,request_stop)
    def drain():
        for line in quest.read():
            x=parse_quest(line,args.uid)
            if x:monitor.add(x)
        for line in event.read():
            x=parse_event(line,args.session)
            if x:monitor.add(x)
    try:
        while not stopping:
            drain()
            t=now()
            if time.monotonic()>=next_sample:
                sample,old=telemetry(old);monitor.add(dict(time=iso(t),kind="telemetry",**sample))
                next_sample=time.monotonic()+5
            try:
                if marker.is_file() and not marker.is_symlink():
                    marker.unlink();monitor.incident("manual_marker",t,args.window_id,getattr(args,"capture_game_window",False))
            except OSError:pass
            monitor.check(t)
            if args.once:break
            time.sleep(0.5)
    finally:
        drain();monitor.finish(quest,event,args.speed)
def mark(path):
    if not (path/"session.json").is_file():raise ValueError("not an active QA output folder")
    try:
        fd=os.open(path/"marker",os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600);os.close(fd)
    except FileExistsError:pass
def active_game_window():
    """Only a matching known game WM_CLASS, never a generic active window."""
    try:
        x=subprocess.run(["xprop","-root","_NET_ACTIVE_WINDOW"],capture_output=True,text=True,timeout=2,check=True)
        m=re.search(r"0x[0-9a-fA-F]+",x.stdout)
        if not m or int(m.group(),16)==0:return None
        wid=int(m.group(),16)
        info=subprocess.run(["xprop","-id",hex(wid),"WM_CLASS"],capture_output=True,text=True,timeout=2,check=True)
        names=[v.casefold() for v in re.findall(r'"([^"]+)"',info.stdout)]
        if any(v in ("genshinimpact.exe","genshin impact","yuanshen.exe") for v in names):return wid
        # Proton/UMU may use a Steam-style class. Confirm exact game process as well.
        if "steam_app_genshin" in names:
            pi=subprocess.run(["xprop","-id",hex(wid),"_NET_WM_PID"],capture_output=True,text=True,timeout=2,check=True)
            match=re.search(r"=\s+(\d+)",pi.stdout)
            if match:
                comm=(pathlib.Path("/proc")/match.group(1)/"comm").read_text().strip().casefold()
                if comm.startswith(("genshinimpact","yuanshen.exe")):return wid
    except (OSError,subprocess.SubprocessError,ValueError):pass
    return None

def capture_window(out,name,window_id):
    """Manual mark only; never capture the desktop or another active window."""
    if not isinstance(window_id,int) or window_id<=0:return "unavailable"
    target=out/name
    try:
        x=subprocess.run(["xprop","-root","_NET_ACTIVE_WINDOW"],capture_output=True,text=True,timeout=2,check=True)
        m=re.search(r"0x[0-9a-fA-F]+",x.stdout)
        if not m or int(m.group(),16)!=window_id:return "skipped_window_not_active"
        # Only an explicitly provided game-window XID, never root.
        if target.exists() or target.is_symlink():return "skipped_existing"
        if shutil.which("import"):
            result=subprocess.run(["import","-window",hex(window_id),"-resize","1280x720>",str(target)],
                                  stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,timeout=4)
        elif shutil.which("xwd") and shutil.which("ffmpeg"):
            # Exact window only; no intermediate image written, no network or screen recording.
            xwd=subprocess.run(["xwd","-silent","-id",hex(window_id)],capture_output=True,timeout=3)
            if xwd.returncode or len(xwd.stdout)>32*1024*1024:return "unavailable"
            result=subprocess.run(["ffmpeg","-loglevel","error","-n","-f","xwd_pipe","-i","pipe:0",
                                   "-vf","scale=1280:720:force_original_aspect_ratio=decrease",
                                   "-frames:v","1",str(target)],input=xwd.stdout,
                                  stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,timeout=5)
        else:return "unavailable"
        if result.returncode==0 and target.is_file() and not target.is_symlink():
            target.chmod(0o600);return name
    except (OSError,subprocess.SubprocessError,ValueError):pass
    return "unavailable"

def hotkey(out,ctrl=False):
    """X11 passive grab of only F10 (or Ctrl+F10), no input injection or broad key capture."""
    lib=ctypes.util.find_library("X11")
    if not lib:raise RuntimeError("X11 unavailable; use manual mark")
    x=ctypes.CDLL(lib)
    x.XOpenDisplay.argtypes=[ctypes.c_char_p];x.XOpenDisplay.restype=ctypes.c_void_p
    x.XDefaultRootWindow.argtypes=[ctypes.c_void_p];x.XDefaultRootWindow.restype=ctypes.c_ulong
    x.XStringToKeysym.argtypes=[ctypes.c_char_p];x.XStringToKeysym.restype=ctypes.c_ulong
    x.XKeysymToKeycode.argtypes=[ctypes.c_void_p,ctypes.c_ulong];x.XKeysymToKeycode.restype=ctypes.c_ubyte
    x.XGrabKey.argtypes=[ctypes.c_void_p,ctypes.c_int,ctypes.c_uint,ctypes.c_ulong,ctypes.c_int,ctypes.c_int,ctypes.c_int]
    x.XUngrabKey.argtypes=[ctypes.c_void_p,ctypes.c_int,ctypes.c_uint,ctypes.c_ulong]
    x.XSync.argtypes=[ctypes.c_void_p,ctypes.c_int]
    x.XNextEvent.argtypes=[ctypes.c_void_p,ctypes.c_void_p]
    x.XCloseDisplay.argtypes=[ctypes.c_void_p]
    error_cb=ctypes.CFUNCTYPE(ctypes.c_int,ctypes.c_void_p,ctypes.c_void_p)
    errors=[]
    @error_cb
    def onerror(_d,_e):errors.append(True);return 0
    x.XSetErrorHandler.argtypes=[error_cb];x.XSetErrorHandler(onerror)
    display=x.XOpenDisplay(None)
    if not display:raise RuntimeError("X11 display unavailable; use manual mark")
    root=x.XDefaultRootWindow(display);key=x.XKeysymToKeycode(display,x.XStringToKeysym(b"F10"))
    mods=[(4 if ctrl else 0)|m for m in (0,2,16,18)] # common Caps/Num Lock masks
    try:
        if not key:raise RuntimeError("F10 key unavailable")
        for mod in mods:x.XGrabKey(display,key,mod,root,0,1,1)
        x.XSync(display,0)
        if errors:raise RuntimeError("F10 already in use; use manual mark or another shortcut")
        event=(ctypes.c_long*24)()
        last=0.0
        while True:
            x.XNextEvent(display,ctypes.byref(event))
            if ctypes.cast(event,ctypes.POINTER(ctypes.c_int))[0]==2 and time.monotonic()-last>=1:
                mark(out);last=time.monotonic()
    finally:
        for mod in mods:x.XUngrabKey(display,key,mod,root)
        x.XSync(display,0);x.XCloseDisplay(display)

def main():
    p=argparse.ArgumentParser(description=__doc__); sub=p.add_subparsers(dest="cmd",required=True)
    q=sub.add_parser("run");q.add_argument("--quest-trace",type=pathlib.Path,required=True);q.add_argument("--event-trace",type=pathlib.Path,required=True)
    q.add_argument("--uid",type=int,required=True);q.add_argument("--session",required=True);q.add_argument("--out",type=pathlib.Path,required=True)
    q.add_argument("--server-commit");q.add_argument("--overlay-sha256");q.add_argument("--capture-game-window",action="store_true",help="manual marker only, verified known game WM_CLASS");q.add_argument("--window-id",type=lambda v:int(v,0),help="explicit local QA game window for manual-only screenshot");q.add_argument("--speed",choices=["1x","2x","3x","5x","10x"],default="1x");q.add_argument("--from-start",action="store_true");q.add_argument("--once",action="store_true")
    m=sub.add_parser("mark");m.add_argument("--out",type=pathlib.Path,required=True)
    h=sub.add_parser("hotkey");h.add_argument("--out",type=pathlib.Path,required=True);h.add_argument("--ctrl",action="store_true")
    a=p.parse_args()
    if a.cmd=="mark":mark(a.out);return
    if a.cmd=="hotkey":hotkey(a.out,a.ctrl);return
    if not re.fullmatch("[a-f0-9]{32}",a.session) or a.uid<=0 or a.uid>2147483647:p.error("invalid local QA identity")
    if a.server_commit and not re.fullmatch("[a-f0-9]{40}",a.server_commit):p.error("invalid commit")
    if a.overlay_sha256 and not re.fullmatch("[a-f0-9]{64}",a.overlay_sha256):p.error("invalid overlay SHA256")
    if a.quest_trace.name!="quest-trace.log" or a.event_trace.name!="qa-event-trace.log":p.error("expected QA trace filenames")
    run(a)
if __name__=="__main__":main()

