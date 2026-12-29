import argparse, datetime as dt, json, os, pathlib, tempfile, unittest
from unittest.mock import patch
import teyvat_qa_monitor as m

S="a"*32
def q(uid=1234,kind="start"):return f"2026-12-29T17:30:01Z uid={uid} {kind} main=101 sub=10101".encode()
def ev(kind="scene_ack",session=S):return f"2026-12-29T17:30:01.123456789Z session={session} seq=1 kind={kind} scene=3 load=3 a=1 b=2 c=3".encode()
class Tests(unittest.TestCase):
    def test_quest_selected_no_uid(self):
        r=m.parse_quest(q(),1234);self.assertEqual(r["sub"],10101);self.assertNotIn("uid",r)
        self.assertIsNone(m.parse_quest(q(999),1234));self.assertIsNone(m.parse_quest(q()+b" name=private",1234))
    def test_event_allowlist(self):
        self.assertEqual(m.parse_event(ev(),S)["kind"],"scene_ack")
        self.assertIsNone(m.parse_event(ev(session="b"*32),S))
        self.assertIsNone(m.parse_event(ev("private"),S))
        self.assertIsNone(m.parse_event(ev()+b" payload=secret",S))
        self.assertEqual(m.parse_event(ev("trace_dropped"),S)["kind"],"trace_dropped")
    def test_partial_and_new_file(self):
        with tempfile.TemporaryDirectory() as d:
            p=pathlib.Path(d)/"quest-trace.log";t=m.Tail(p)
            self.assertEqual(t.read(),[]);p.write_bytes(q()[:30]);self.assertEqual(t.read(),[])
            with p.open("ab") as f:f.write(q()[30:]+b"\n")
            self.assertEqual(t.read(),[q()]);self.assertEqual(t.read(),[])
    def test_no_old_records_and_rotation(self):
        with tempfile.TemporaryDirectory() as d:
            p=pathlib.Path(d)/"quest-trace.log";p.write_bytes(q()+b"\n")
            t=m.Tail(p);self.assertEqual(t.read(),[])
            p.rename(p.with_suffix(".old"));p.write_bytes(q(kind="finish")+b"\n")
            self.assertEqual(t.read(),[q(kind="finish")])
    def test_symlink_rejected(self):
        with tempfile.TemporaryDirectory() as d:
            p=pathlib.Path(d)/"real";p.write_bytes(q()+b"\n");link=p.with_suffix(".log");link.symlink_to(p)
            self.assertEqual(m.Tail(link,True).read(),[])
    def test_manual_60s_and_no_account(self):
        with tempfile.TemporaryDirectory() as d:
            out=pathlib.Path(d);mon=m.Monitor(S,out);t=dt.datetime(2026,12,29,17,30,1,tzinfo=m.UTC)
            mon.add(dict(time=m.iso(t-dt.timedelta(seconds=61)),kind="quest_start",main=1,sub=11))
            mon.add(dict(time=m.iso(t-dt.timedelta(seconds=59)),kind="quest_start",main=2,sub=22))
            n=mon.incident("manual_marker",t);o=json.loads((out/n).read_text())
            self.assertEqual(len(o["recent_events"]),1);self.assertEqual(o["recent_events"][0]["sub"],22)
            self.assertNotIn("uid",(out/n).read_text());self.assertEqual((out/n).stat().st_mode&0o777,0o600)
            self.assertIn("not an authoritative",o["note"])
    def test_timeout_is_suspicion_once(self):
        with tempfile.TemporaryDirectory() as d:
            mon=m.Monitor(S,pathlib.Path(d));t=dt.datetime(2026,12,29,17,30,1,tzinfo=m.UTC)
            mon.add(dict(time=m.iso(t),kind="scene_begin",scene=3,a=1))
            self.assertIsNone(mon.check(t+dt.timedelta(seconds=59)))
            self.assertIsNotNone(mon.check(t+dt.timedelta(seconds=60)))
            self.assertIsNone(mon.check(t+dt.timedelta(seconds=61)))
            mon.add(dict(time=m.iso(t+dt.timedelta(seconds=62)),kind="scene_ack",scene=3))
            self.assertIsNone(mon.check(t+dt.timedelta(seconds=123)))
    def test_screenshot_only_explicit_active(self):
        with tempfile.TemporaryDirectory() as d:
            with patch("subprocess.run") as run:
                run.return_value.stdout="_NET_ACTIVE_WINDOW(WINDOW): window id # 0x123"
                self.assertEqual(m.capture_window(pathlib.Path(d),"a.png",0x456),"skipped_window_not_active")
                self.assertEqual(run.call_count,1)
    def test_active_game_window_filters_class(self):
        with patch("subprocess.run") as run:
            run.side_effect=[type("R",(),{"stdout":"window id # 0x123"})(),type("R",(),{"stdout":'WM_CLASS = "terminal", "Terminal"'})()]
            self.assertIsNone(m.active_game_window())
            run.side_effect=[type("R",(),{"stdout":"window id # 0x123"})(),type("R",(),{"stdout":'WM_CLASS = "genshinimpact.exe", "GenshinImpact.exe"'})()]
            self.assertEqual(m.active_game_window(),0x123)
    def test_marker_idempotent(self):
        with tempfile.TemporaryDirectory() as d:
            out=pathlib.Path(d);(out/"session.json").write_text("{}")
            m.mark(out);m.mark(out);self.assertTrue((out/"marker").is_file())
    def test_run_once_filters_and_telemetry(self):
        with tempfile.TemporaryDirectory() as d:
            p=pathlib.Path(d);qt=p/"quest-trace.log";et=p/"qa-event-trace.log";qt.write_bytes(q()+b"\n"+q(9876)+b"\n");et.write_bytes(ev()+b"\n")
            out=p/"output";m.run(argparse.Namespace(out=out,session=S,quest_trace=qt,event_trace=et,uid=1234,from_start=True,once=True,speed="1x",window_id=None))
            log=(out/"events.jsonl").read_text()
            self.assertEqual(log.count("quest_start"),1);self.assertIn("scene_ack",log);self.assertIn("telemetry",log);self.assertNotIn("9876",log);self.assertNotIn('"uid"',log)
            self.assertEqual(out.stat().st_mode&0o777,0o700)
            summary=json.loads((out/"session-summary.json").read_text());self.assertEqual(summary["event_counts"]["quest_start"],1);self.assertEqual(summary["speed"],"1x")
if __name__=="__main__":unittest.main()
