import gzip,json,tempfile,time,unittest
from pathlib import Path
from unittest.mock import patch
import permanent_bootstrap as b
import permanent_supervisor as s
import save_guard as g
class Proc:
    def __init__(self):self.returncode=None;self.pid=42
    def poll(self):return self.returncode
class Fake:
    def __init__(self,fail=None):self.calls=[];self.fail=fail
    def check(self,p):self.calls.append("check")
    def mongo(self,p,path,log):self.calls.append("mongo");self.m=Proc();return self.m
    def mongo_ready(self,p,m,stage):self.calls.append("mongo_ready")
    def audit(self,p,m,stage,user=None,uid=None):
        self.calls.append("audit_empty" if user is None else "audit_account")
        if self.fail=="audit":raise s.Blocked("audit")
    def server(self,p,phase,provision):self.calls.append("server_open" if provision else "server_closed");self.phase=provision;self.j=Proc();return self.j
    def ready(self,p,j):
        self.calls.append("ready")
        if self.fail=="ready":raise s.Blocked("startup")
    def account_page(self,p,j):return True
    def register(self,p,j,user,pw):
        self.calls.append("register_real" if user else "register_invalid")
        if self.fail=="register":return "UNKNOWN"
        if user:return "OK"
        return "OK" if self.fail=="closed" else "DISABLED"
    def login(self,p,j,user,pw):self.calls.append("login");return ("42" if self.phase or self.fail!="identity" else "43","synthetic-token")
    def banners(self,p,j,t):self.calls.append("banner");return 3
    def stop_server(self,j,log):
        self.calls.append("stop_java")
        if self.fail=="drain":raise s.Blocked("drain")
        j.returncode=0;log.write_text(s.MARK+"\n")
    def dump(self,p,m,stage):
        assert self.j.poll() is not None and self.m.poll() is None
        self.calls.append("dump")
        arc=stage/"archive.gz";arc.write_bytes(gzip.compress(b"synthetic explicitly not BSON"));return arc
    def mongo_stop(self,m):self.calls.append("stop_mongo");m.returncode=0
class Test(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory();self.addCleanup(self.tmp.cleanup)
        root=Path(self.tmp.name)/"permanent-f2p-v16";root.mkdir(mode=0o700);self.r=root
        boot=root/"bootstrap";boot.mkdir(mode=0o700);self.boot=boot
        (root/"config.json").write_text(json.dumps({"databaseInfo":{k:{"collection":g.PERMANENT_DB,"connectionUri":"mongodb://127.0.0.1:27041"} for k in ("server","game")}}))
        for n in ("base","overlay","resource","banner"):(root/n).write_text("synthetic-"+n)
        qa=boot/"native-account-qa.json";qa.write_text("synthetic QA evidence")
        self.qa=g.file_hash(qa)["sha256"];self.ov=g.file_hash(root/"overlay")["sha256"]
        p={"root":root,"m":{"commit":b.COMMIT,"mongo_runtime":{"server_version":"8.0.40","fcv":"8.0","tools_version":"100.20.1"},"anchor":int(time.time())-20},"manifest_sha":"a"*64,"files":{"config":root/"config.json","base":root/"base","overlay":root/"overlay","banner":root/"banner"},"hashes":{"overlay":{"sha256":self.ov}},"ports":{"mongo":27041,"http":18081,"game":22121},"pins":{"game_version":"7.3.0","kind":"clean","commit":b.COMMIT,"base":g.file_hash(root/"base"),"overlay":g.file_hash(root/"overlay"),"resources":g.file_hash(root/"resource")}}
        self.p=p
        for obj,key,val in ((b,"QA_EVIDENCE",self.qa),(b,"OVERLAY",self.ov),(s,"unchanged",lambda _:None),(b,"cfg_validate",lambda *_:None)):
            patcher=patch.object(obj,key,val);patcher.start();self.addCleanup(patcher.stop)
        s.write(boot/"PREPARED.json",{"status":"LAYOUT_ONLY_NOT_AUTHORIZED_TO_REGISTER","manifest_sha256":p["manifest_sha"],"native_account_qa_sha256":self.qa})
        gates={}
        for k in b.RELEASE_GATES:
            src=root/(k+"-source.json");src.write_text("synthetic separate reported evidence "+k)
            f=root/(k+".json");f.write_text(json.dumps({"schema":"teyvat-permanent-native-gate/v1","gate":k,"overlay_sha256":self.ov,"status":"DISABLED" if k=="welkin_guild_disabled_or_native_pass" else "PASS","source_report":src.name,"source_sha256":g.file_hash(src)["sha256"]}))
            gates[k]={"status":"PASS_OR_DISABLED" if k=="welkin_guild_disabled_or_native_pass" else "PASS","path":f.name,"sha256":g.file_hash(f)["sha256"]}
        self.approval={"schema":"teyvat-permanent-bootstrap-approval/v1","owner_approved":True,"commit":b.COMMIT,"overlay_sha256":self.ov,"runtime_manifest_sha256":p["manifest_sha"],"native_account_qa_sha256":self.qa,"gates":gates}
        self.ap=root/"approval.json";self.ap.write_text(json.dumps(self.approval))
    def runfake(self,h):return b.provision(self.p,self.ap,"TestUser","synthetic_Passphrase12",h)
    def test_success(self):
        h=Fake();r=self.runfake(h);self.assertEqual(r["status"],"BOOTSTRAP_ACCOUNT_ONLY_ARCHIVE_VERIFIED");self.assertEqual(h.calls.count("register_real"),1);self.assertEqual(h.calls.count("register_invalid"),1);self.assertEqual(h.calls.count("audit_account"),2);self.assertEqual(h.calls.count("stop_java"),2)
        self.assertTrue((self.r/"backups/bootstrap-initial/READY").exists());self.assertEqual(g.verify_snapshot(self.r/"backups/bootstrap-initial")["manifest_sha256"],r["snapshot_manifest_sha256"])
        self.assertEqual(g.js(self.boot/"RESULT.json")["players"],0)
        for f in self.r.rglob("*"):
            if f.is_file():self.assertNotIn(b"synthetic_Passphrase12",f.read_bytes())
    def test_no_second_attempt(self):
        self.runfake(Fake());h=Fake()
        with self.assertRaises(s.Blocked):self.runfake(h)
        self.assertEqual(h.calls,[])
    def test_preexisting_mongo_refused(self):
        (self.r/"mongo").mkdir();h=Fake()
        with self.assertRaises(s.Blocked):self.runfake(h)
        self.assertEqual(h.calls,[])
    def test_approval_false(self):
        self.approval["owner_approved"]=False;self.ap.write_text(json.dumps(self.approval));h=Fake()
        with self.assertRaises(s.Blocked):self.runfake(h)
        self.assertEqual(h.calls,[])
    def test_gate_missing(self):
        self.approval["gates"].pop("native_battle_pass");self.ap.write_text(json.dumps(self.approval));h=Fake()
        with self.assertRaises(s.Blocked):self.runfake(h)
        self.assertEqual(h.calls,[])
    def test_gate_tamper(self):
        (self.r/"native_first_player_relog.json").write_text("changed")
        with self.assertRaises(g.GuardError):self.runfake(Fake())
    def test_source_report_tamper(self):
        (self.r/"native_first_player_relog-source.json").write_text("changed")
        with self.assertRaises(g.GuardError):self.runfake(Fake())
    def test_anchor_stale(self):
        self.p["m"]["anchor"]=100
        with self.assertRaises(s.Blocked):self.runfake(Fake())
    def test_ambiguous_registration_never_retries(self):
        h=Fake("register")
        with self.assertRaises(s.Blocked):self.runfake(h)
        self.assertEqual(h.calls.count("register_real"),1);self.assertNotIn("dump",h.calls)
        self.assertEqual(g.js(self.boot/"RESULT.json")["status"],"BLOCKED_PRESERVE_STATE_NO_RETRY")
        h2=Fake()
        with self.assertRaises(s.Blocked):self.runfake(h2)
        self.assertEqual(h2.calls,[])
    def test_closed_registration_reject(self):
        h=Fake("closed")
        with self.assertRaises(s.Blocked):self.runfake(h)
        self.assertEqual(h.calls.count("register_real"),1);self.assertNotIn("dump",h.calls)
    def test_identity_changed(self):
        h=Fake("identity")
        with self.assertRaises(s.Blocked):self.runfake(h)
        self.assertNotIn("dump",h.calls)
    def test_drain_failure_preserves_running_mongo(self):
        h=Fake("drain")
        with self.assertRaises(s.Blocked):self.runfake(h)
        self.assertNotIn("dump",h.calls);self.assertNotIn("stop_mongo",h.calls)
    def test_ready_failure_no_registration(self):
        h=Fake("ready")
        with self.assertRaises(s.Blocked):self.runfake(h)
        self.assertNotIn("register_real",h.calls)
    def test_pre_audit_failure_no_java(self):
        h=Fake("audit")
        with self.assertRaises(s.Blocked):self.runfake(h)
        self.assertNotIn("server_open",h.calls)
    def test_invalid_credential_no_action(self):
        h=Fake()
        with self.assertRaises(s.Blocked):b.provision(self.p,self.ap,"invalid&&name","short",h)
        self.assertEqual(h.calls,[])
    def test_http_register_payload_and_close(self):
        class Resp:
            status=200
            def read(self,n):return b'{"result":"OK"}'
        class Conn:
            def __init__(self,host,port,timeout):self.host=host;self.port=port;self.closed=False
            def request(self,method,path,body,headers):self.body=body;self.path=path
            def getresponse(self):return Resp()
            def close(self):self.closed=True
        connections=[]
        def factory(*a,**kw):c=Conn(*a,**kw);connections.append(c);return c
        with patch.object(b.http.client,"HTTPConnection",factory),patch.object(b,"runtime_safe"):
            result=b.register(Proc(),18081,"TestUser","synthetic_Passphrase12",request_fn=lambda *a,**k:b.request(*a,**k,ownership=lambda *_:True))
        self.assertEqual(result,"OK");c=connections[0];self.assertEqual(c.host,"127.0.0.1");self.assertTrue(c.closed);self.assertEqual(c.path,"/account/register");self.assertIn(b"repeat=",c.body)
    def test_http_unowned_rejected_before_connection(self):
        with patch.object(b,"runtime_safe"),patch.object(b.http.client,"HTTPConnection") as conn:
            with self.assertRaises(s.Blocked):b.request(Proc(),18081,"GET","/account",ownership=lambda *_:False)
            conn.assert_not_called()
    def test_marker_redacts(self):
        self.assertEqual(b.marker("INFO Permanent save shutdown drain completed"),"shutdown_completed")
        self.assertEqual(b.marker("ERROR Database shutdown incomplete: private data"),"fatal")
        self.assertIsNone(b.marker("private password token unknown line"))
if __name__=="__main__":unittest.main()
