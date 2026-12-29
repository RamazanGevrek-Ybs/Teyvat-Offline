import gzip, json, os, tempfile, unittest
from pathlib import Path
from unittest.mock import patch
import permanent_supervisor as s
import save_guard as g
class Proc:
    def __init__(self,pid):self.pid=pid;self.returncode=None
    def poll(self):return self.returncode
class Fake:
    def __init__(self,reason="session-end",log=s.MARK,fail=None):self.reason=reason;self.log=log;self.fail=fail;self.calls=[]
    def check(self,p):self.calls.append("check")
    def mongo(self,p,data,log):self.calls.append("mongo");log.write_text("fake Mongo\n");self.m=Proc(1);return self.m
    def ready(self,p,ports,seconds):self.calls.append("ready")
    def verify_mongo(self,p,m,stage):self.calls.append("verify_mongo")
    def java(self,p,log):self.calls.append("java");log.write_text(self.log+"\n");self.j=Proc(2);return self.j
    def wait_stop(self,j,session):
        if self.fail=="wait":raise s.Blocked("unexpected exit")
        return self.reason
    def stop(self,proc,java):
        self.calls.append("stop_java" if java else "stop_mongo")
        if java and self.fail=="stop":raise s.Blocked("timeout")
        proc.returncode=0
    def dump(self,p,m,stage):
        self.calls.append("dump")
        assert self.j.poll() is not None and self.m.poll() is None
        if self.fail=="dump":raise s.Blocked("bad dump")
        arc=stage/"archive.gz";arc.write_bytes(gzip.compress(b"synthetic archive bytes explicitly not BSON"));return arc
    def inventory(self,p,m,stage):
        self.calls.append("inventory")
        assert self.j.poll() is not None and self.m.poll() is None
        exp=stage/"export";exp.mkdir()
        roles={"server":g.PERMANENT_DB,"game":g.PERMANENT_DB};entries=[]
        for i,name in enumerate(("accounts","players")):
            fn="collection-"+str(i)+".jsonl";(exp/fn).write_text('{"_id":{"$numberInt":"1"},"status":"synthetic"}\n')
            entries.append({"name":name,"file":fn,"count":1,"options":{},"indexes":[{"name":"_id_","key":{"_id":{"$numberInt":"1"}}}]})
        (exp/"inventory.json").write_text(json.dumps({"schema":"teyvat-save-export/v1","profile":"permanent","port":p["ports"]["mongo"],"roles":roles,"all_collections_asserted":True,"quiescent_asserted":True,"databases":{g.PERMANENT_DB:entries}}))
        out=stage/"inventory.json";out.write_text(json.dumps(g.fingerprint(exp)));return out
class Test(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory();self.addCleanup(self.tmp.cleanup);base=Path(self.tmp.name)
        self.r=base/"permanent-f2p-v16";self.r.mkdir(mode=0o700)
        resources=base/"resource-pack-6adf030/resources";resources.mkdir(parents=True);(self.r/"resources").symlink_to(resources)
        for d in ("data","package","tools"): (self.r/d).mkdir()
        for name in ("java","mongod","tools/mongodump","tools/mongorestore"):
            f=self.r/name;f.write_text("fake executable");f.chmod(0o700)
        cfg={"databaseInfo":{k:{"collection":g.PERMANENT_DB,"connectionUri":"mongodb://127.0.0.1:27041"} for k in ("server","game")},"server":{"runMode":"HYBRID","http":{"bindAddress":"127.0.0.1","bindPort":18081,"accessAddress":"127.0.0.1","accessPort":0,"webConsole":{"enabled":False}},"game":{"bindAddress":"127.0.0.1","bindPort":22121,"accessAddress":"127.0.0.1","accessPort":0,"enableConsole":False,"logPackets":"NONE","isShowPacketPayload":False,"isShowPacketRawFields":False,"isShowLoopPackets":False}}}
        (self.r/"config.json").write_text(json.dumps(cfg));paths={"config":"config.json","base":"package/upstream-7.3.0-16.jar","overlay":"package/Teyvat-v16-natural-release-qa-overlay.jar","resource_manifest":"resources.json","banner":"data/Banners.private.json"}
        for k,path in paths.items():
            if k not in ("config","resource_manifest"):(self.r/path).write_text("synthetic "+k)
        crit={}
        for name in s.CRITICAL:
            x=resources/name;x.parent.mkdir(exist_ok=True);x.write_text("synthetic "+name);crit[name]=g.file_hash(x)["sha256"]
        (self.r/"resources.json").write_text(json.dumps({"schema":"teyvat-resource-proof/v1","resource_pack_commit":s.PACK_COMMIT,"setup":{"kind":"tree_manifest_sha256","sha256":g.digest(g.canonical(crit))},"critical":crit,"files":crit}))
        m={"schema":"teyvat-permanent-runtime/v1","profile":"permanent","kind":"clean","version":"7.3.0","commit":"a"*40,"resource_root":str(resources),"anchor":1798502400,"ports":{"mongo":27041,"http":18081,"game":22121},"mongo_runtime":{"server_version":"8.0.40","fcv":"8.0","tools_version":"100.20.1"},"java":str(self.r/"java"),"mongod":str(self.r/"mongod"),"tools_dir":str(self.r/"tools")}
        for k,path in paths.items():m[k]={"path":path,"sha256":g.file_hash(self.r/path)["sha256"]}
        self.m=m;self.mf=self.r/"runtime-manifest.json";self.mf.write_text(json.dumps(m))
        self.patch=patch.object(s,"BASE_SHA",m["base"]["sha256"]);self.patch.start();self.addCleanup(self.patch.stop)
        self.p=s.preflight(self.r)
        # Synthetic positive bootstrap receipt/archive; actual child processes never launched.
        boot=s.directory(self.r,"bootstrap");back=s.directory(self.r,"backups");stage=s.directory(self.r,"bootstrap-stage")
        arc=stage/"archive.gz";arc.write_bytes(gzip.compress(b"synthetic initial account-only archive"))
        log=stage/"drain.log";log.write_text(s.MARK+"\n")
        v=g.capture(back,"bootstrap-initial","permanent",self.p["files"]["config"],{g.PERMANENT_DB:arc},self.p["pins"],"manual",True,self.p["m"]["mongo_runtime"],log)
        s.write(boot/"RESULT.json",{"status":"BOOTSTRAP_ACCOUNT_ONLY_ARCHIVE_VERIFIED","manifest_sha256":self.p["manifest_sha"],"approval_sha256":"b"*64,"snapshot_id":"bootstrap-initial","snapshot_manifest_sha256":v["manifest_sha256"],"players":0,"registration_closed":True,"active_banner_details":3})
    def rebind_synthetic_bootstrap(self,p):
        boot=self.r/"bootstrap/RESULT.json";boot.unlink()
        # Fixture only: previous archive removed to create fresh synthetic setup. Never used by production.
        import shutil
        shutil.rmtree(self.r/"backups/bootstrap-initial")
        v=g.capture(self.r/"backups","bootstrap-initial","permanent",p["files"]["config"],{g.PERMANENT_DB:self.r/"bootstrap-stage/archive.gz"},p["pins"],"manual",True,p["m"]["mongo_runtime"],self.r/"bootstrap-stage/drain.log")
        s.write(boot,{"status":"BOOTSTRAP_ACCOUNT_ONLY_ARCHIVE_VERIFIED","manifest_sha256":p["manifest_sha"],"approval_sha256":"b"*64,"snapshot_id":"bootstrap-initial","snapshot_manifest_sha256":v["manifest_sha256"],"players":0,"registration_closed":True,"active_banner_details":3})
    def change(self,k,v):
        self.m[k]=v;self.mf.write_text(json.dumps(self.m))
    def test_end_capture(self):
        h=Fake();r=s.run(self.p,"one",h);self.assertEqual(r["status"],"VERIFIED_ARCHIVE_NOT_CLIENT_RESTORE")
        self.assertEqual(h.calls,["check","mongo","ready","verify_mongo","java","ready","stop_java","verify_mongo","dump","stop_mongo"])
        self.assertEqual(g.verify_snapshot(self.r/"backups/one")["manifest_sha256"],r["snapshot_manifest_sha256"])
        self.assertFalse(g.backup_due(self.r/"backups","permanent","daily")["due"])
    def test_every_session_end_even_same_day(self):
        s.run(self.p,"one",Fake());s.run(self.p,"two",Fake());self.assertTrue((self.r/"backups/one/READY").is_file());self.assertTrue((self.r/"backups/two/READY").is_file())
    def test_missing_marker(self):
        h=Fake(log="no marker")
        with self.assertRaises(s.Blocked):s.run(self.p,"one",h)
        self.assertNotIn("dump",h.calls);self.assertNotIn("inventory",h.calls);self.assertIn("stop_mongo",h.calls)
    def test_negative_marker(self):
        h=Fake(log=s.MARK+"\n"+s.FAIL)
        with self.assertRaises(s.Blocked):s.run(self.p,"one",h)
        self.assertNotIn("dump",h.calls)
    def test_known_error_even_positive(self):
        h=Fake(log=s.MARK+"\nDatabase shutdown incomplete")
        with self.assertRaises(g.GuardError):s.run(self.p,"one",h)
        self.assertNotIn("dump",h.calls)
    def test_duplicate_marker(self):
        h=Fake(log=s.MARK+"\n"+s.MARK)
        with self.assertRaises(s.Blocked):s.run(self.p,"one",h)
        self.assertNotIn("dump",h.calls)
    def test_timeout_preserve_live_mongo(self):
        h=Fake(fail="stop")
        with self.assertRaises(s.Blocked):s.run(self.p,"one",h)
        self.assertNotIn("stop_mongo",h.calls);self.assertNotIn("dump",h.calls)
    def test_no_requested_stop(self):
        h=Fake(fail="wait")
        with self.assertRaises(s.Blocked):s.run(self.p,"one",h)
        self.assertNotIn("dump",h.calls)
    def test_failed_dump_no_seal(self):
        h=Fake(fail="dump")
        with self.assertRaises(s.Blocked):s.run(self.p,"one",h)
        self.assertFalse((self.r/"backups/one/READY").exists());self.assertTrue((self.r/"staging/one").is_dir())
    def test_pre_update_restore_plan(self):
        h=Fake(reason="pre-update");r=s.run(self.p,"one",h)
        self.assertIn("inventory",h.calls)
        with patch.object(s,"free"):
            plan=s.restore_review(self.p,"one","123456abcdef7890",27042)["plan"]
        self.assertEqual(plan["destination_roles"]["server"],"teyvat_qa_natural_123456abcdef7890_0")
        self.assertFalse(any("--drop" in a for a in plan["argv_review_only"]))
    def test_no_update_on_routine_backup(self):
        s.run(self.p,"one",Fake())
        with self.assertRaises(s.Blocked):s.restore_review(self.p,"one","123456abcdef7890",27042)
    def test_banner_tamper(self):
        (self.r/"data/Banners.private.json").write_text("changed")
        with self.assertRaises(g.GuardError):s.run(self.p,"one",Fake())
    def test_manifest_anchor_tamper(self):
        self.change("anchor",1798512400)
        with self.assertRaises(s.Blocked):s.run(self.p,"one",Fake())
    def test_wrong_profile(self):
        self.change("profile","qa")
        with self.assertRaises(s.Blocked):s.preflight(self.r)
    def test_lock_refuse(self):
        fd=s.lock(self.r)
        try:
            with self.assertRaises(OSError):s.run(self.p,"one",Fake())
        finally:os.close(fd)
    def test_stop_once(self):
        d=s.directory(self.r,"sessions");x=g.reserve(d,"one");s.write(x/"START.json",{"test":1})
        s.request(self.r,"one","pre-update");self.assertEqual(s.stop_reason(x),"pre-update")
        with self.assertRaises(OSError):s.request(self.r,"one","session-end")
    def test_unresolved_prior_session_refuses_new_launch(self):
        with self.assertRaises(s.Blocked):s.run(self.p,"one",Fake(log="missing marker"))
        h=Fake()
        with self.assertRaises(s.Blocked):s.run(self.p,"two",h)
        self.assertNotIn("mongo",h.calls)
    def test_changed_release_refuses_relaunch(self):
        s.run(self.p,"one",Fake());self.change("anchor",1798512400);p=s.preflight(self.r);h=Fake()
        with self.assertRaises(s.Blocked):s.run(p,"two",h)
        self.assertNotIn("mongo",h.calls)
    def test_corrupt_prior_archive_refuses_relaunch(self):
        s.run(self.p,"one",Fake());(self.r/"backups/one/db-00.archive.gz").write_bytes(b"corrupt")
        with self.assertRaises(g.GuardError):s.run(self.p,"two",Fake())
    def test_critical_resource_tamper(self):
        x=Path(self.m["resource_root"])/next(iter(s.CRITICAL));x.write_text("tampered")
        with self.assertRaises(g.GuardError):s.run(self.p,"one",Fake())
    def test_full_resource_membership_update_guard(self):
        s.run(self.p,"one",Fake(reason="pre-update"));(Path(self.m["resource_root"])/"extra.txt").write_text("unexpected")
        with self.assertRaises(s.Blocked):s.restore_review(self.p,"one","123456abcdef7890",27042)
    def test_make_full_tree_including_empty(self):
        from make_resource_proof import build
        root=Path(self.m["resource_root"]);(root/"empty.txt").touch();m=build(root);self.assertIn("empty.txt",m["files"]);p=self.r/"extra-proof.json";p.write_text(json.dumps(m));self.assertTrue(s.resource_proof(root,p,full=True))
    def test_archive_catalog_supplement(self):
        import tarfile
        from make_resource_proof import archive_tree
        base=Path(self.m["resource_root"]);archive=self.r/"fixture.tar.xz"
        with tarfile.open(archive,"w:xz") as f:f.add(base,arcname="resources")
        sha=g.file_hash(archive)["sha256"];proof=self.r/"resources.json";p=json.loads(proof.read_text());p["setup"]={"kind":"verified_archive_sha256","sha256":sha};p["files"]={};proof.write_text(json.dumps(p));self.m["resource_manifest"]["sha256"]=g.file_hash(proof)["sha256"];self.mf.write_text(json.dumps(self.m));v=s.preflight(self.r);self.rebind_synthetic_bootstrap(v)
        s.run(v,"one",Fake(reason="pre-update"));full=archive_tree(base,archive,sha,"resources");(self.r/"supplement.json").write_text(json.dumps(full))
        with patch.object(s,"free"):result=s.restore_review(v,"one","123456abcdef7890",27042,"supplement.json")
        self.assertEqual(result["status"],"BYTE_COPY_VERIFIED_MONGO_NOT_RUN");self.assertTrue((self.r/"restore-review/123456abcdef7890-resource-proof.json").is_file())
    def test_archive_only_no_update(self):
        r=self.r/"resources.json";m=json.loads(r.read_text());m["setup"]={"kind":"verified_archive_sha256","sha256":"f"*64};m["files"]={};r.write_text(json.dumps(m));self.m["resource_manifest"]["sha256"]=g.file_hash(r)["sha256"];self.mf.write_text(json.dumps(self.m));p=s.preflight(self.r);self.rebind_synthetic_bootstrap(p)
        s.run(p,"one",Fake(reason="pre-update"))
        with self.assertRaises(s.Blocked):s.restore_review(p,"one","123456abcdef7890",27042)
    def test_bootstrap_receipt_required(self):
        (self.r/"bootstrap/RESULT.json").unlink();h=Fake()
        with self.assertRaises(OSError):s.run(self.p,"one",h)
        self.assertNotIn("mongo",h.calls)
    def test_bootstrap_archive_hash_required(self):
        (self.r/"backups/bootstrap-initial/db-00.archive.gz").write_bytes(b"tampered");h=Fake()
        with self.assertRaises(g.GuardError):s.run(self.p,"one",h)
        self.assertNotIn("mongo",h.calls)
    def test_plugin_refused(self):
        (self.r/"plugins").mkdir();(self.r/"plugins/x.jar").write_text("not allowed")
        with self.assertRaises(s.Blocked):s.preflight(self.r)
    def test_no_provision_or_inherited_qa_flags(self):
        with patch.dict(os.environ,{"TEYVAT_NATURAL_QA":"1","TEYVAT_PROVISION":"1","JAVA_TOOL_OPTIONS":"-Xmx999G"}):
            e=s.env(self.p);self.assertEqual(e["TEYVAT_PERMANENT_F2P"],"1")
            self.assertNotIn("TEYVAT_NATURAL_QA",e);self.assertNotIn("TEYVAT_PROVISION",e);self.assertNotIn("JAVA_TOOL_OPTIONS",e)
if __name__=="__main__":unittest.main()
