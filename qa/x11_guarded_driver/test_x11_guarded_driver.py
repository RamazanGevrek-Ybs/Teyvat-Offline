import math
import os
import struct
import json
import tempfile
import subprocess
import sys
import textwrap
import unittest
from unittest.mock import patch
from x11_guarded_driver import *

WINDOW = Window(123, 999, 456, "Synthetic QA", 320, 200)


class Stub:
    def __init__(self):
        self.window = WINDOW
        self.events = []
        self.down_failed = False
        self.up_failures = 0
        self.focus_failed = False
        self.png = b"\x89PNG\r\n\x1a\n" + struct.pack(">I",13) + b"IHDR" + struct.pack(">II",320,200) + bytes(9)

    def discover(self, pid, title):
        self.events.append(("inspect", pid, title))
        if self.focus_failed:
            raise Blocked("WINDOW_NOT_ACTIVE")
        return self.window

    def key_down(self,key):
        self.events.append(("down",key))
        if self.down_failed:
            raise Blocked("DOWN_FAIL")

    def key_up(self,key):
        self.events.append(("up",key))
        if self.up_failures:
            self.up_failures -= 1
            raise Blocked("UP_FAIL")

    def capture(self,window):
        self.events.append(("capture",window.xid))
        return self.png


class DiscoveryStub(X11Backend):
    def __init__(self):
        self.ids = "456"
        self.active = "456"
        self.title = "Synthetic QA"
        self.pid = "123"
        self.geometry = "WINDOW=456\nX=0\nY=0\nWIDTH=320\nHEIGHT=200\nSCREEN=0"
        self.start_ticks = 999
        self.calls = []

    def require_x11(self): pass

    def process_start(self, pid):
        return self.start_ticks

    def command(self, *args, **kw):
        self.calls.append(args)
        return {"search":self.ids,"getwindowname":self.title,"getwindowpid":self.pid,
                "getactivewindow":self.active,"getwindowgeometry":self.geometry}[args[1]]


class DriverTests(unittest.TestCase):
    def test_discovery_contract(self):
        s = DiscoveryStub()
        self.assertEqual(s.discover(123,"Synthetic QA"), WINDOW)
        self.assertIn(("xdotool","search","--onlyvisible","--pid","123"), s.calls)

    def test_ambiguous_exact_match(self):
        s=DiscoveryStub();s.ids="456\n789"
        with self.assertRaisesRegex(Blocked,"FOUND_2"):
            s.discover(123,"Synthetic QA")

    def test_wrong_title(self):
        s=DiscoveryStub();s.title="Other app"
        with self.assertRaisesRegex(Blocked,"FOUND_0"):
            s.discover(123,"Synthetic QA")

    def test_wrong_pid(self):
        s=DiscoveryStub();s.pid="456"
        with self.assertRaisesRegex(Blocked,"PID_CHANGED"):
            s.discover(123,"Synthetic QA")

    def test_unfocused(self):
        s=DiscoveryStub();s.active="789"
        with self.assertRaisesRegex(Blocked,"NOT_ACTIVE"):
            s.discover(123,"Synthetic QA")

    def test_oversized(self):
        s=DiscoveryStub();s.geometry=s.geometry.replace("WIDTH=320","WIDTH=5000")
        with self.assertRaisesRegex(Blocked,"BUDGET"):
            s.discover(123,"Synthetic QA")

    def test_dry_run_has_no_input(self):
        s=Stub()
        self.assertFalse(tap(s,WINDOW,"w",0.05)["input_sent"])
        self.assertEqual([x[0] for x in s.events],["inspect"])

    def test_ordinary_bounded_tap_stub(self):
        s=Stub()
        self.assertTrue(tap(s,WINDOW,"w",0.05,True,sleep=lambda _: None)["input_sent"])
        self.assertEqual([x[0] for x in s.events],["inspect","down","up","inspect"])

    def test_focus_loss_release(self):
        s=Stub()
        def lose(_): s.focus_failed=True
        with self.assertRaisesRegex(Blocked,"NOT_ACTIVE"):
            tap(s,WINDOW,"w",0.05,True,sleep=lose)
        self.assertEqual([x[0] for x in s.events],["inspect","down","up","inspect"])

    def test_down_failure_release(self):
        s=Stub();s.down_failed=True
        with self.assertRaisesRegex(Blocked,"DOWN_FAIL"):
            tap(s,WINDOW,"w",0.05,True,sleep=lambda _:None)
        self.assertEqual([x[0] for x in s.events],["inspect","down","up"])

    def test_up_failure_release_only_retry(self):
        s=Stub();s.up_failures=1
        tap(s,WINDOW,"w",0.05,True,sleep=lambda _:None)
        self.assertEqual([x[0] for x in s.events],["inspect","down","up","up","inspect"])

    def test_keyboard_interrupt_release(self):
        s=Stub()
        def interrupted(_): raise KeyboardInterrupt
        with self.assertRaises(KeyboardInterrupt):
            tap(s,WINDOW,"w",0.05,True,sleep=interrupted)
        self.assertEqual([x[0] for x in s.events],["inspect","down","up"])

    def test_no_press_before_focus_identity(self):
        s=Stub();s.window=Window(123,998,456,"Synthetic QA",320,200)
        with self.assertRaisesRegex(Blocked,"IDENTITY"):
            tap(s,WINDOW,"w",0.05,True,sleep=lambda _:None)
        self.assertEqual([x[0] for x in s.events],["inspect"])

    def test_key_and_hold_limits(self):
        for key,hold in [("not-a-key",0.05),("w",0),("w",0.61),("w",math.nan),("w",math.inf)]:
            s=Stub()
            with self.assertRaises(Blocked):
                tap(s,WINDOW,key,hold,True,sleep=lambda _:None)
            self.assertEqual(s.events,[])

    def test_capture_stub_not_classified(self):
        s=Stub()
        obs,data=observe(s,WINDOW)
        self.assertEqual(obs["state"],"UNCLASSIFIED")
        self.assertEqual(obs["visibility"],"NOT_INDEPENDENTLY_VERIFIED")
        self.assertEqual([x[0] for x in s.events],["inspect","capture","inspect"])
        self.assertEqual(data,s.png)

    def test_capture_wrong_geometry_blocked(self):
        s=Stub();s.png=s.png[:16]+struct.pack(">II",80,50)+s.png[24:]
        with self.assertRaisesRegex(Blocked,"GEOMETRY_MISMATCH"):
            observe(s,WINDOW)
    
    def test_no_display(self):
        with patch.dict(os.environ,{"DISPLAY":""},clear=True):
            with self.assertRaisesRegex(Blocked,"NO_X11_DISPLAY"):
                X11Backend().require_x11()

    def test_cli_subprocess_stubs(self):
        # Actual subprocess/CLI boundary. Never opens a real X display.
        with tempfile.TemporaryDirectory() as tmp:
            d=Path(tmp)
            event_log=d/"events"
            script=d/"xdotool"
            script.write_text(f"""#!{sys.executable}
import os,sys
a=sys.argv[1:]
event=os.environ['QA_FAKE_EVENT_LOG']
pid=os.environ['QA_FAKE_PID']
if a[0]=='search': print(456)
elif a[0]=='getwindowname': print('Synthetic QA')
elif a[0]=='getwindowpid': print(pid)
elif a[0]=='getactivewindow': print(os.environ.get('QA_FAKE_ACTIVE','456'))
elif a[0]=='getwindowgeometry': print('WINDOW=456\\nWIDTH=320\\nHEIGHT=200')
elif a[0] in ('keydown','keyup'):
 with open(event,'a') as f:f.write(' '.join(a)+'\\n')
else:sys.exit(2)
""")
            script.chmod(0o700)
            env={**os.environ,"PATH":str(d)+":"+os.environ.get("PATH",""),"DISPLAY":":QA_STUB",
                 "XDG_SESSION_TYPE":"x11","QA_FAKE_EVENT_LOG":str(event_log),"QA_FAKE_PID":str(os.getpid())}
            command=[sys.executable,str(Path(__file__).with_name("x11_guarded_driver.py")),
                     "--pid",str(os.getpid()),"--title","Synthetic QA"]
            def run(*args):
                return subprocess.run(command+list(args),env=env,capture_output=True,text=True,timeout=10)
            inspected=run("inspect")
            self.assertEqual(inspected.returncode,0,inspected.stdout)
            obj=json.loads(inspected.stdout)
            pin=["--window-id",str(obj["xid"]),"--start-ticks",str(obj["start_ticks"])]
            dry=run(*pin,"tap","--key","w")
            self.assertEqual(dry.returncode,0)
            self.assertFalse(event_log.exists())
            actuated=run(*pin,"tap","--key","w","--execute")
            self.assertEqual(actuated.returncode,0,actuated.stdout)
            self.assertEqual(event_log.read_text().splitlines(),["keydown w","keyup w"])
            env["QA_FAKE_ACTIVE"]="789"
            rejected=run(*pin,"tap","--key","w","--execute")
            self.assertEqual(rejected.returncode,3)
            self.assertEqual(event_log.read_text().splitlines(),["keydown w","keyup w"])
            env["QA_FAKE_ACTIVE"]="456"
            wrong_pin=run("--window-id","777","--start-ticks",str(obj["start_ticks"]),"tap","--key","w","--execute")
            self.assertEqual(wrong_pin.returncode,3)
            self.assertEqual(event_log.read_text().splitlines(),["keydown w","keyup w"])

    def test_real_proc_identity_only(self):
        value=X11Backend().process_start(os.getpid())
        self.assertGreaterEqual(value,0)


if __name__=="__main__":
    unittest.main()

