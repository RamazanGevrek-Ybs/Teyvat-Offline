import configparser, hashlib, json, os, tempfile, unittest
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import patch
import permanent_launcher as l

class FakeProc:
    def __init__(self,pid,code=None):self.pid=pid;self.returncode=code
    def poll(self):return self.returncode

class FakeHost:
    def __init__(self,root,scans=None,ready=True,backup=True,launch_error=False):
        self.root=root;self.calls=[];self.t=0;self.server=FakeProc(100)
        self.launcher=FakeProc(200);self.ready=ready;self.backup=backup;self.launch_error=launch_error
        self.scans=list(scans or [(False,False,False)]*15);self.session=None;self.launched=False
    def now(self):return self.t
    def sleep(self,n):self.t+=n
    def popen(self,args,**kwargs):
        assert kwargs["start_new_session"]
        if "run" in args:
            self.calls.append("run");self.session=args[-1]
            s=self.root/"sessions"/self.session;s.mkdir(parents=True)
            (s/"START.json").write_text("{}")
            if self.ready:(s/"READY.json").write_text(json.dumps({"status":l.READY}))
            return self.server
        self.calls.append("launch");self.launched=True
        if self.launch_error:raise OSError("fake launcher failed")
        assert kwargs["env"]["UMU_RUNTIME_UPDATE"]=="0"
        return self.launcher
    def call(self,args,**kwargs):
        assert "stop" in args and args[-1]==self.session
        self.calls.append("stop")
        s=self.root/"sessions"/self.session;(s/"STOP").write_text("{}")
        (s/"RESULT.json").write_text(json.dumps({"status":l.VERIFIED,"snapshot_id":self.session,"trigger":"session-end","snapshot_manifest_sha256":"a"*64}))
        self.server.returncode=0
        return SimpleNamespace(returncode=0)
    def scan(self,pid,p,session):
        result=self.scans.pop(0) if self.scans else (False,False,False)
        if self.launched:self.launcher.returncode=0
        return result
    def verify_backup(self,root,session,sha):
        self.calls.append("verify");return self.backup and sha=="a"*64

class TestLauncher(unittest.TestCase):
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory();self.addCleanup(self.temp.cleanup)
        runtime=Path(self.temp.name)/"Teyvat-Runtime";runtime.mkdir()
        self.root=runtime/l.PROFILE;self.root.mkdir(mode=0o700)
        self.normal=runtime/"launcher";self.normal.mkdir()
        self.p=l.paths(self.root);self.p["umu"]=runtime/"umu";self.p["umu"].mkdir()
        self.paths=patch.object(l,"paths",return_value=self.p);self.paths.start();self.addCleanup(self.paths.stop)
        game=runtime/"game";game.mkdir();self.game=game
        self.exe=game/"GenshinImpact.exe";self.exe.write_bytes(b"ORIGINAL CLIENT")
        dll=game/"original.dll";dll.write_bytes(b"STOCK DLL");self.dll=dll
        self.p["client_guard"].write_text(hashlib.sha256(dll.read_bytes()).hexdigest()+"  "+str(dll)+"\n")
        self.p["app"].parent.mkdir();self.p["app"].write_text("fake launcher");self.p["app"].chmod(0o700)
        proton=runtime/"proton";proton.mkdir();self.proton=proton
        java=runtime/"java";java.write_text("fake Java");java.chmod(0o700);self.java=java
        self.patchfile=self.normal/"stock.dat";self.patchfile.write_bytes(b"existing local config artifact")
        self.p["normal_config"].parent.mkdir(parents=True)
        self.normal_text=f"""[launcher]
game_dir={game}
proton={proton}
patch_file={self.patchfile}
patch_source=file
java={java}
prefix={runtime}/shared-prefix
active_server=Teyvat Offline
mods_enabled=0
background_online=0
password=DO_NOT_COPY
[server.Teyvat Offline]
host=127.1
port=8088
https=0
[server.Unrelated]
host=example.invalid
password=DO_NOT_COPY
"""
        self.p["normal_config"].write_text(self.normal_text)
        self.p["manifest"].write_text(json.dumps({"schema":"teyvat-permanent-runtime/v1","profile":"permanent","kind":"clean","version":"7.3.0","ports":{"http":18081}}))
        self.p["supervisor"].parent.mkdir()
        for x in (self.p["supervisor"],self.p["save_guard"],self.root/"tools/permanent_launcher.py"):x.write_text("# synthetic")
    def test_prepare_only_dedicated_files_and_no_secret_copy(self):
        r=l.prepare(self.root);self.assertEqual(r["status"],"PREPARED_NOT_NATIVE_VERIFIED")
        c=l.read_ini(self.p["profile"]/"config/gclauncher/config.ini")
        self.assertEqual(c.sections(),["launcher","server."+l.SERVER])
        self.assertEqual(c["launcher"]["prefix"],str(self.p["profile"]/"data/prefix"))
        self.assertEqual(c["launcher"]["active_server"],l.SERVER)
        self.assertEqual(c["server."+l.SERVER]["port"],"18081")
        self.assertNotIn("password",c["launcher"])
        self.assertEqual(c["launcher"]["mods_enabled"],"0")
        self.assertEqual(c["launcher"]["background_online"],"0")
        self.assertEqual(self.p["normal_config"].read_text(),self.normal_text)
        self.assertTrue((self.p["profile"]/"Teyvat Permanent F2P.desktop").is_file())
        self.assertEqual(self.exe.read_bytes(),b"ORIGINAL CLIENT")
        l.check_prepared(self.root)
    def test_no_overwrite(self):
        l.prepare(self.root);before=(self.p["profile"]/"launcher-pins.json").read_bytes()
        with self.assertRaises(l.Blocked):l.prepare(self.root)
        self.assertEqual(before,(self.p["profile"]/"launcher-pins.json").read_bytes())
    def test_refuse_original_guard_change(self):
        self.dll.write_bytes(b"tampered")
        with self.assertRaises(l.Blocked):l.prepare(self.root)
        self.assertFalse(self.p["profile"].exists())
    def test_refuse_wrong_guard_path(self):
        self.p["client_guard"].write_text(hashlib.sha256(b"existing local config artifact").hexdigest()+"  "+str(self.patchfile)+"\n")
        with self.assertRaises(l.Blocked):l.prepare(self.root)
    def test_binary_change_refused_before_launch(self):
        l.prepare(self.root);self.exe.write_bytes(b"changed")
        with self.assertRaises(l.Blocked):l.check_prepared(self.root)
    def test_tampered_permanent_server_refused(self):
        l.prepare(self.root);f=self.p["profile"]/"config/gclauncher/config.ini"
        f.write_text(f.read_text().replace("host=127.1","host=example.invalid"))
        with self.assertRaises(l.Blocked):l.check_prepared(self.root)
    def test_semantic_config_reformat_allowed(self):
        l.prepare(self.root);f=self.p["profile"]/"config/gclauncher/config.ini"
        f.write_text(f.read_text().replace("="," = "))
        l.check_prepared(self.root)
    def test_no_shared_port(self):
        m=json.loads(self.p["manifest"].read_text());m["ports"]["http"]=8088;self.p["manifest"].write_text(json.dumps(m))
        with self.assertRaises(l.Blocked):l.prepare(self.root)
    def test_config_no_mods(self):
        self.p["normal_config"].write_text(self.normal_text.replace("mods_enabled=0","mods_enabled=1"))
        with self.assertRaises(l.Blocked):l.prepare(self.root)
    def test_env_scoped(self):
        l.prepare(self.root)
        with patch.dict(os.environ,{"WINEPREFIX":"/shared","TEYVAT_FAKE":"1","LD_PRELOAD":"/bad.so"}):
            env=l.launch_env(self.p,"session-X")
        self.assertNotIn("WINEPREFIX",env);self.assertNotIn("TEYVAT_FAKE",env);self.assertNotIn("LD_PRELOAD",env)
        self.assertEqual(env["UMU_RUNTIME_UPDATE"],"0")
        self.assertEqual(env["XDG_CONFIG_HOME"],str(self.p["profile"]/"config"))
        self.assertEqual(env["TEYVAT_PERMANENT_LAUNCH_SESSION"],"session-X")
    def test_ready_then_game_exit_backup(self):
        l.prepare(self.root);p,pin=l.check_prepared(self.root)
        h=FakeHost(self.root,[(False,False,False),(False,False,False),(True,False,False),(False,True,False),(False,False,True)])
        r=l.supervise(self.root,p,pin,h,ready_timeout=1,close_grace=1)
        self.assertEqual(r["status"],"SESSION_BACKUP_VERIFIED_NOT_NATIVE_RESTORE")
        self.assertEqual(h.calls,["run","launch","stop","verify"])
        self.assertFalse(h.scans)
        self.assertGreaterEqual(h.t,4)
    def test_never_launch_without_ready(self):
        l.prepare(self.root);p,pin=l.check_prepared(self.root);h=FakeHost(self.root,ready=False)
        with self.assertRaises(l.Blocked):l.supervise(self.root,p,pin,h,ready_timeout=1,close_grace=0)
        self.assertEqual(h.calls,["run","stop","verify"])
    def test_refuse_existing_or_ambiguous_game(self):
        l.prepare(self.root);p,pin=l.check_prepared(self.root);h=FakeHost(self.root,scans=[(False,False,True)])
        with self.assertRaises(l.Blocked):l.supervise(self.root,p,pin,h)
        self.assertEqual(h.calls,[])
    def test_launch_failure_safe_stop(self):
        l.prepare(self.root);p,pin=l.check_prepared(self.root);h=FakeHost(self.root,launch_error=True)
        with self.assertRaises(OSError):l.supervise(self.root,p,pin,h)
        self.assertEqual(h.calls,["run","launch","stop","verify"])
    def test_backup_failure_never_success(self):
        l.prepare(self.root);p,pin=l.check_prepared(self.root);h=FakeHost(self.root,backup=False)
        with self.assertRaises(l.Blocked):l.supervise(self.root,p,pin,h,close_grace=0)
    def test_game_mutated_during_session_keeps_backup_but_blocks_acceptance(self):
        l.prepare(self.root);p,pin=l.check_prepared(self.root);h=FakeHost(self.root)
        original=h.verify_backup
        def mutate(*args):
            self.exe.write_bytes(b"changed during session");return original(*args)
        h.verify_backup=mutate
        with self.assertRaises(l.Blocked):l.supervise(self.root,p,pin,h,close_grace=0)
        self.assertIn("verify",h.calls)
    def proc(self,root,pid,comm,sid,argv,env=b"",state="S"):
        d=root/str(pid);d.mkdir();(d/"stat").write_text(f"{pid} ({comm}) {state} 1 {sid} {sid} 0")
        (d/"cmdline").write_bytes(argv);(d/"environ").write_bytes(env)
    def test_process_monitor_owned_detached_and_ambiguous(self):
        p=self.root/"fakeproc";p.mkdir();prefix=self.p["profile"]/"data/prefix";app=self.p["app"].parent
        self.proc(p,200,"gclauncher",200,b"/existing/gclauncher\0")
        self.proc(p,201,"GenshinImpact.e",300,b"GenshinImpact.exe\0",b"WINEPREFIX="+os.fsencode(prefix)+b"\0")
        self.proc(p,202,"GenshinImpact.e",500,b"GenshinImpact.exe\0",b"WINEPREFIX=/other\0")
        self.assertEqual(l.process_snapshot(200,prefix,app,"session",p),(True,True,True))
    def test_existing_normal_launcher_is_ambiguous(self):
        p=self.root/"fakeproc";p.mkdir();self.proc(p,401,"gclauncher",400,b"gclauncher\0")
        self.assertEqual(l.process_snapshot(None,self.p["profile"]/"data/prefix",self.p["app"].parent,"",p),(False,False,True))
    def test_process_monitor_ignores_unrelated_and_zombies(self):
        p=self.root/"fakeproc";p.mkdir();prefix=self.p["profile"]/"data/prefix";app=self.p["app"].parent
        self.proc(p,200,"browser",200,b"browser\0")
        self.proc(p,201,"GenshinImpact.e",200,b"GenshinImpact.exe\0",state="Z")
        self.proc(p,202,"wine64",500,b"not-a-game.exe\0")
        self.assertEqual(l.process_snapshot(200,prefix,app,"session",p),(False,False,False))

if __name__=="__main__":unittest.main()
