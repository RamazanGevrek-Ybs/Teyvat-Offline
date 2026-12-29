import json, tempfile, unittest, struct, zlib
from pathlib import Path
from dataclasses import replace
import synthetic_qa_bot as q

class BotTests(unittest.TestCase):
    def setup_episode(self, seed=11):
        self.tmp=tempfile.TemporaryDirectory();self.addCleanup(self.tmp.cleanup)
        return Path(self.tmp.name)
    def test_positive_parity_and_no_hidden_observer(self):
        w=q.SyntheticWorld(29)
        img=q.ImageObserver();structured=q.StructuredObserver()
        for _ in range(100):
            o=img.decode(w.observe_image())
            self.assertEqual(o,structured.decode(w.observe_structured()))
            if o.phase=="done": break
            a=q.ADAPTERS[o.phase].choose(o);self.assertIn(a,q.ACTIONS)
            w.step(a)
        self.assertEqual(w.phase,"done")
        root=self.setup_episode()
        # Only the image callback is supplied; deliberately sabotage unused structured source.
        w=q.SyntheticWorld(83)
        w.observe_structured=lambda: self.fail("image mode called structured source")
        report=q.Bot().run(w.observe_image,q.ImageObserver().decode,w.step,w.observe_image,root/"visual")
        self.assertEqual(report["status"],"PASS")
    def test_expected_negative_reasons(self):
        root=self.setup_episode()
        cases=[("move_stuck","image","stuck_retry_limit"),
               ("escort_stuck","structured","stuck_retry_limit"),
               ("unreachable","image","no_reachable_target"),
               ("missing_target","structured","observation_invalid"),
               ("corrupt_image","image","observation_invalid"),
               ("corrupt_structured","structured","observation_invalid"),
               ("unknown_phase","image","observation_invalid"),
               ("stale_frame","image","stale_observation")]
        for f,m,reason in cases:
            with self.subTest(f=f):
                r=q.run_episode(11,m,root/f,f)
                self.assertEqual((r["status"],r["reason"]),("FAIL",reason))
                self.assertLessEqual(r["steps"],100)
                self.assertLessEqual(r["retries"],2)
    def test_corruption_strict_schema_and_pixels(self):
        w=q.SyntheticWorld(11);raw=w.observe_structured()
        for corrupt in ({**raw,"seq":True},{**raw,"remaining":6},{**raw,"target":raw["player"]},
                        {**raw,"walls":[[99,0]]},{**raw,"untrusted_extra":5}):
            with self.assertRaises(q.ObservationError):q.StructuredObserver().decode(corrupt)
        frame=w.observe_image()
        for corrupt in (replace(frame,rgb=frame.rgb[:-1]),replace(frame,width=1),
                       replace(frame,rgb=b"\xff"+frame.rgb[1:])):
            with self.assertRaises(q.ObservationError):q.ImageObserver().decode(corrupt)
    def test_phase_jump_rejected_without_action(self):
        root=self.setup_episode()
        w=q.SyntheticWorld(11)
        raw=w.observe_structured();raw["phase"]="done";raw["target"]=None;raw["remaining"]=0
        r=q.Bot().run(lambda:raw,q.StructuredObserver().decode,
            lambda a:self.fail("invalid phase produced action"),w.observe_image,root/"jump")
        self.assertEqual((r["status"],r["reason"],r["steps"]),("FAIL","unexpected_initial_phase",0))
    def test_action_rejection_fail_closed(self):
        root=self.setup_episode();w=q.SyntheticWorld(11)
        before=w._visible()
        with self.assertRaises(ValueError):w.step("OS_SHELL")
        self.assertEqual(before,w._visible())
        r=q.Bot().run(w.observe_structured,q.StructuredObserver().decode,
            lambda a:{"accepted":False,"changed":False},w.observe_image,root/"rejected")
        self.assertEqual((r["status"],r["reason"]),("FAIL","action_rejected"))
        self.assertEqual(w.seq,0)
    def test_bad_adapter_response_and_exception(self):
        root=self.setup_episode(); w=q.SyntheticWorld(11)
        r=q.Bot().run(w.observe_structured,q.StructuredObserver().decode,lambda a:None,w.observe_image,root/"malformed")
        self.assertEqual(r["reason"],"action_response_invalid")
        def broken():raise RuntimeError("simulated unavailable frame")
        r=q.Bot().run(broken,q.StructuredObserver().decode, w.step,w.observe_image,root/"broken")
        self.assertEqual((r["status"],r["reason"],r["steps"]),("FAIL","observation_invalid",0))
    def test_watchdog_and_budget_bound(self):
        root=self.setup_episode()
        r=q.run_episode(11,"structured",root/"budget",limits=q.Limits(max_steps=1))
        self.assertEqual((r["status"],r["reason"],r["steps"]),("FAIL","step_budget",1))
        r=q.run_episode(11,"structured",root/"stuck","move_stuck",q.Limits(stuck_limit=2,max_retries=1))
        self.assertEqual(r["retries"],1);self.assertLessEqual(r["steps"],7)
        self.assertEqual(r["reason"],"stuck_retry_limit")
        with self.assertRaises(ValueError):q.Limits(max_steps=1001)
    def test_no_overwrite_and_deterministic_raw_log(self):
        root=self.setup_episode()
        for n in ("a","b"):
            self.assertEqual(q.run_episode(47,"image",root/n)["status"],"PASS")
        self.assertEqual((root/"a/events.jsonl").read_bytes(),(root/"b/events.jsonl").read_bytes())
        self.assertEqual((root/"a/terminal.png").read_bytes(),(root/"b/terminal.png").read_bytes())
        with self.assertRaises(FileExistsError):q.run_episode(47,"image",root/"a")
    def test_screenshot_crc_and_only_terminal(self):
        root=self.setup_episode();r=q.run_episode(11,"image",root/"a")
        self.assertEqual(len(r["screenshots"]),1)
        data=(root/"a/terminal.png").read_bytes();self.assertEqual(data[:8],b"\x89PNG\r\n\x1a\n")
        p=8;chunks=[]
        while p<len(data):
            n=struct.unpack(">I",data[p:p+4])[0];name=data[p+4:p+8];payload=data[p+8:p+8+n]
            crc=struct.unpack(">I",data[p+8+n:p+12+n])[0]
            self.assertEqual(crc,zlib.crc32(name+payload)&0xffffffff);chunks.append(name);p+=12+n
        self.assertEqual(chunks,[b"IHDR",b"IDAT",b"IEND"])
        self.assertEqual(r["screenshots"][0]["sha256"],q.sha(data))
        r=q.run_episode(11,"structured",root/"b",limits=q.Limits(screenshots=0))
        self.assertEqual(r["screenshots"],[])
        self.assertFalse(list((root/"b").glob("*.png")))

if __name__=="__main__":
    unittest.main()
