#!/usr/bin/env python3
"""QA-only key bindings for the upstream server console's packaged speed command.
No client modification, new script, opcode probing, input injection, or GM account grants.
"""
import ctypes, ctypes.util, json, os, pathlib, re, stat, sys, time
from teyvat_qa_monitor import active_game_window, iso

KEYS={b'F7':1,b'F8':2,b'F9':5}
BUTTONS={8:2,9:5}
def ready(out):
    p=out/'events.jsonl'
    if not p.is_file():return False
    # Read at most 64 KiB; lack of recent positive evidence fails closed.
    with p.open('rb') as f:
        f.seek(max(0,p.stat().st_size-65536)); lines=f.readlines()
    for line in reversed(lines):
        try:k=json.loads(line).get('kind')
        except ValueError:continue
        if k in ('scene_ack','scene_native_post'):return True
        if k=='scene_begin':return False
    return False

def verified_for_5(profile):
    try:
        m=json.loads((profile/'manifest.json').read_text()); v=json.loads((profile/'speed2-native-verified.json').read_text())
        return (v.get('native_1x_2x_reset_confirmed') is True or (v.get('native_2x_confirmed') is True and v.get('reset_console_acknowledged') is True and v.get('user_authorized_5x_trial') is True)) and v.get('overlay_sha256')==m['overlay_sha256'] and v.get('base_sha256')==m['base_sha256']
    except (OSError,ValueError,KeyError):return False

def append_event(out,n,result):
    p=out/'speed-requests.jsonl'; row=json.dumps(dict(time=iso(),kind='speed_request',requested=f'{n}x',result=result))+'\n'
    fd=os.open(p,os.O_WRONLY|os.O_CREAT|os.O_APPEND|os.O_NOFOLLOW,0o600)
    try:
        if os.fstat(fd).st_size<65536:os.write(fd,row.encode())
    finally:os.close(fd)

def send_request(profile,session,n):
    if n not in (1,2,5) or not re.fullmatch('[0-9a-f]{32}',session):return 'invalid'
    run=profile/'sessions'/session;out=run/'diagnostics'
    if (profile/'current-session').read_text().strip()!=session:return 'inactive'
    if n!=1 and not ready(out):result='blocked_not_scene_ready'
    elif n==5 and not verified_for_5(profile):result='blocked_native_2x_not_verified'
    else:
        fifo=run/'console.fifo'; fst=fifo.lstat()
        if not stat.S_ISFIFO(fst.st_mode) or fst.st_uid!=os.getuid() or fst.st_mode&0o077:return 'unsafe_fifo'
        pid=int((run/'server.pid').read_text().strip())
        cmd=(pathlib.Path('/proc')/str(pid)/'cmdline').read_bytes()
        if str(profile/'qa-overlay.jar').encode() not in cmd or b'emu.grasscutter.Grasscutter' not in cmd:return 'not_qa_process'
        fd=os.open(fifo,os.O_WRONLY|os.O_NONBLOCK|os.O_NOFOLLOW)
        try:
            if (os.fstat(fd).st_ino,os.fstat(fd).st_dev)!=(fst.st_ino,fst.st_dev):return 'replaced_fifo'
            # Existing supported command with explicit UID target, no permission changes.
            os.write(fd,f'windy speed @{701} {n}x\n'.encode('ascii'));result='console_queued_not_native_confirmation'
        finally:os.close(fd)
    append_event(out,n,result);return result

def run(profile,session):
    x=ctypes.CDLL(ctypes.util.find_library('X11'))
    D=ctypes.c_void_p; W=ctypes.c_ulong; I=ctypes.c_int; U=ctypes.c_uint
    for n,a,t in [('XOpenDisplay',[ctypes.c_char_p],D),('XStringToKeysym',[ctypes.c_char_p],W),('XKeysymToKeycode',[D,W],ctypes.c_ubyte),('XGrabKey',[D,I,U,W,I,I,I],I),('XUngrabKey',[D,I,U,W],I),('XGrabButton',[D,U,U,W,I,U,I,I,W,W],I),('XUngrabButton',[D,U,U,W],I),('XSync',[D,I],I),('XPending',[D],I),('XNextEvent',[D,D],I),('XCloseDisplay',[D],I)]:
        f=getattr(x,n);f.argtypes=a;f.restype=t
    cbtype=ctypes.CFUNCTYPE(I,D,D); errors=[]
    @cbtype
    def onerror(a,b):errors.append(True);return 0
    x.XSetErrorHandler.argtypes=[cbtype];x.XSetErrorHandler(onerror)
    display=x.XOpenDisplay(None)
    if not display:return
    keycodes={x.XKeysymToKeycode(display,x.XStringToKeysym(k)):v for k,v in KEYS.items()}
    # Only grab focused known game window, never globally root or desktop.
    mods=(0,2,16,18); window=None; last=0.; nxt=0.; event=(ctypes.c_long*24)()
    def release(w):
        for key in keycodes:
            for m in mods:x.XUngrabKey(display,key,m,w)
        for button in BUTTONS:
            for m in mods:x.XUngrabButton(display,button,m,w)
    try:
        while (profile/'current-session').read_text().strip()==session:
            t=time.monotonic()
            if t>=nxt:
                nxt=t+0.75; focused=active_game_window()
                if focused!=window:
                    if window:release(window)
                    window=focused
                    if window:
                        errors.clear()
                        for key in keycodes:
                            for m in mods:x.XGrabKey(display,key,m,window,0,1,1)
                        x.XSync(display,0)
                        if errors:
                            for key in keycodes:
                                for m in mods:x.XUngrabKey(display,key,m,window)
                            x.XSync(display,0);window=None
                        if window:
                            errors.clear()
                            for button in BUTTONS:
                                for m in mods:x.XGrabButton(display,button,m,window,0,4,1,1,0,0)
                            x.XSync(display,0)
                            if errors:
                                # Keep working keyboard keys if the game already owns a side button.
                                for button in BUTTONS:
                                    for m in mods:x.XUngrabButton(display,button,m,window)
                                x.XSync(display,0)
            while x.XPending(display):
                x.XNextEvent(display,ctypes.byref(event))
                # XKeyEvent keycode follows state; use structure for native alignment.
                class KeyEvent(ctypes.Structure):
                    _fields_=[('type',I),('serial',W),('send_event',I),('display',D),('window',W),('root',W),('subwindow',W),('time',W),('x',I),('y',I),('x_root',I),('y_root',I),('state',U),('keycode',U),('same_screen',I)]
                e=ctypes.cast(event,ctypes.POINTER(KeyEvent)).contents
                speed=keycodes.get(e.keycode) if e.type==2 else BUTTONS.get(e.keycode) if e.type==4 else None
                if speed is not None and window and active_game_window()==window and time.monotonic()-last>=0.8:
                    last=time.monotonic()
                    try:send_request(profile,session,speed)
                    except (OSError,ValueError):pass
            time.sleep(0.08)
    except (OSError,ValueError):pass
    finally:
        if window:release(window)
        x.XSync(display,0);x.XCloseDisplay(display)

if __name__=='__main__':run(pathlib.Path(sys.argv[1]).resolve(),sys.argv[2])
