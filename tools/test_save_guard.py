import datetime as dt,gzip,hashlib,json,os,subprocess,sys,tempfile,unittest
from pathlib import Path
import save_guard as g
class Tests(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory();self.p=Path(self.tmp.name)
        self.backup=self.p/"backup";self.backup.mkdir(mode=0o700)
        self.restore=self.p/"restores";self.restore.mkdir(mode=0o700)
        self.base=self.p/"base.jar";self.base.write_bytes(b"synthetic base")
        self.overlay=self.p/"overlay.jar";self.overlay.write_bytes(b"synthetic clean overlay")
        self.resource=self.p/"resource.sha";self.resource.write_bytes(b"synthetic resources")
        self.config=self.p/"config.json";self.write_config()
        self.profile="permanent"
        self.dbs={"server":"teyvat_permanent_f2p","game":"teyvat_permanent_f2p"}
        self.archives={}
        for name in set(self.dbs.values()):
            path=self.p/(name+".gz");path.write_bytes(gzip.compress(("not BSON; synthetic bytes "+name).encode(),mtime=0));self.archives[name]=path
        self.pins=g.pins(self.base,g.file_hash(self.base)["sha256"],self.overlay,g.file_hash(self.overlay)["sha256"],self.resource,g.file_hash(self.resource)["sha256"],"a"*40,"clean")
        self.shutdown=self.p/"shutdown.log";self.shutdown.write_text("synthetic stopped session; no known failure\n")
        self.now="2026-12-30T01:00:00+00:00"
        self.runtime={"server_version":"8.0.99","fcv":"8.0","tools_version":"100.99.0"} # synthetic assertions, not real installed versions
    def tearDown(self):self.tmp.cleanup()
    def write_config(self,host="127.0.0.1",port=27126,second_port=None,names=("teyvat_permanent_f2p","teyvat_permanent_f2p")):
        self.config.write_text(json.dumps({"databaseInfo":{"server":{"connectionUri":f"mongodb://{host}:{port}","collection":names[0]},"game":{"connectionUri":f"mongodb://{host}:{second_port or port}","collection":names[1]}}}))
    def snap(self,ident="snap1",trigger="update",closed=True,inventory=None,now=None,archives=None):
        return g.capture(self.backup,ident,self.profile,self.config,self.archives if archives is None else archives,self.pins,trigger,closed,self.runtime,self.shutdown,inventory,now or self.now)
    def plan(self,id="1234567890abcdef",port=27127,snapshot="snap1",pins=None):
        return g.plan_restore(self.backup/snapshot,self.restore,id,port,[27124,27125],pins or self.pins,self.runtime)
    def export(self,name,roles,port,modified=None,reverse=False):
        path=self.p/name;path.mkdir();spec={"schema":"teyvat-save-export/v1","profile":self.profile,"port":port,"roles":roles,
            "all_collections_asserted":True,"quiescent_asserted":True,"databases":{}}
        i=0
        for role,db in sorted(roles.items()):
            if db in spec["databases"]:continue
            rows=[];spec["databases"][db]=rows
            cols=["accounts","players","avatars","items","quests","group_instances","homes","gachas","dailytasks","friendships","mail","battlepass","guild_ledger_fixture"]
            for col in cols:
                file=f"collection-{i}.jsonl";i+=1
                docs=[{"_id":{"$numberInt":"1"},"value":{"$numberLong":"100"}},{"_id":{"$numberInt":"2"},"value":{"$numberLong":"200"}}]
                if col in ("accounts","players"):docs=docs[:1]
                if col=="players":
                    docs[0]["moonCard"]=True
                    docs[0]["moonCardDuration"]={"$numberInt":"30" if modified!="welkin" else "29"}
                if modified==col:docs[0]["value"]["$numberLong"]="999"
                if reverse:docs.reverse()
                (path/file).write_text("".join(json.dumps(v)+"\n" for v in docs))
                rows.append({"name":col,"file":file,"count":len(docs),"options":{},"indexes":[{"name":"_id_","key":{"_id":{"$numberInt":"1"}}}]})
        (path/"inventory.json").write_text(json.dumps(spec))
        return path
    def inv(self,path):
        result=g.fingerprint(path);p=self.p/(path.name+"-fingerprint.json");p.write_bytes(g.canonical(result));return p
    def test_complete_backup_and_restore_copy_are_distinct(self):
        x=self.snap();p=self.plan()["plan"]
        self.assertEqual(x["status"],"ARCHIVE_VERIFIED_NOT_DATABASE_RESTORED")
        self.assertNotEqual(p["destination_port"],p["source_port"])
        self.assertFalse(set(p["mapping"])&set(p["mapping"].values()))
        self.assertEqual(set(p["mapping"].values()),{"teyvat_qa_natural_1234567890abcdef_0"})
        self.assertEqual(p["natural_qa_environment_review_only"],{"TEYVAT_NATURAL_QA":"1"})
        self.assertEqual(len(p["argv_review_only"]),1)
        for argv in p["argv_review_only"]:
            self.assertNotIn("--drop",argv);self.assertIn("--stopOnError",argv);self.assertIn("--nsInclude="+next(k for k in p["mapping"] if "--nsFrom="+k+".*" in argv)+".*",argv)
        self.assertTrue(Path(p["dbpath"]).is_dir());self.assertEqual(list(Path(p["dbpath"]).iterdir()),[])
        self.assertEqual(g.verify_snapshot(self.backup/"snap1")["manifest_sha256"],x["manifest_sha256"])
    def test_existing_snapshot_and_restore_names_never_overwritten(self):
        x=self.snap();self.plan()
        with self.assertRaises(FileExistsError):self.snap()
        with self.assertRaises(g.GuardError):self.plan()
        self.assertEqual(g.verify_snapshot(self.backup/"snap1")["manifest_sha256"],x["manifest_sha256"])
    def test_closed_assertion_required(self):
        with self.assertRaises(g.GuardError):self.snap(closed=False)
        self.assertFalse((self.backup/"snap1").exists())
    def test_missing_account_archive_refused(self):
        with self.assertRaises(g.GuardError):self.snap(archives={})
    def test_one_shared_db_uses_one_archive(self):
        self.write_config()
        v=self.snap();self.assertEqual(len(v["manifest"]["archives"]),1)
        r=self.plan()["plan"];self.assertEqual(r["destination_roles"]["game"],r["destination_roles"]["server"])
    def test_external_or_credential_bearing_uri_refused(self):
        for host in ("example.test","user:password@127.0.0.1"):
            self.write_config(host=host)
            with self.assertRaises(g.GuardError) as e:self.snap()
            self.assertNotIn("password",str(e.exception))
    def test_two_source_processes_refused(self):
        self.write_config(second_port=27129)
        with self.assertRaises(g.GuardError):self.snap()
    def test_invalid_database_names_refused(self):
        self.write_config(names=("admin","teyvat_permanent_game"))
        with self.assertRaises(g.GuardError):self.snap()
    def test_invalid_gzip_no_snapshot(self):
        self.archives[self.dbs["game"]].write_bytes(b"invalid")
        with self.assertRaises(g.GuardError):self.snap()
        self.assertFalse((self.backup/"snap1").exists())
    def test_truncated_gzip_no_snapshot(self):
        p=self.archives[self.dbs["game"]];p.write_bytes(p.read_bytes()[:-5])
        with self.assertRaises(g.GuardError):self.snap()
    def test_tampered_archive_detected(self):
        self.snap();p=self.backup/"snap1"/"db-00.archive.gz";p.write_bytes(gzip.compress(b"different",mtime=0))
        with self.assertRaises(g.GuardError):g.verify_snapshot(self.backup/"snap1")
    def test_manifest_tamper_and_extra_files_refused(self):
        self.snap();p=self.backup/"snap1";(p/"extra").write_text("x")
        with self.assertRaises(g.GuardError):g.verify_snapshot(p)
        (p/"extra").unlink();(p/"manifest.json").write_text("{}")
        with self.assertRaises(g.GuardError):g.verify_snapshot(p)
    def test_partial_name_never_reused(self):
        p=self.backup/"snap1";p.mkdir(mode=0o700);(p/"db-00.archive.gz").write_bytes(b"partial")
        with self.assertRaises(FileExistsError):self.snap()
        self.assertEqual((p/"db-00.archive.gz").read_bytes(),b"partial")
    def test_symlink_and_hardlink_refused(self):
        original=self.archives[self.dbs["game"]];link=self.p/"link.gz";link.symlink_to(original)
        a=dict(self.archives);a[self.dbs["game"]]=link
        with self.assertRaises(g.GuardError):self.snap(archives=a)
        link.unlink();os.link(original,link)
        with self.assertRaises(g.GuardError):self.snap()
    def test_same_archive_for_two_distinct_db_names_refused(self):
        self.write_config(names=("teyvat_permanent_auth","teyvat_permanent_game"))
        a={k:self.archives[self.dbs["game"]] for k in ("teyvat_permanent_auth","teyvat_permanent_game")}
        with self.assertRaises(g.GuardError):self.snap(archives=a)
    def test_private_backup_root_required(self):
        self.backup.chmod(0o755)
        with self.assertRaises(g.GuardError):self.snap()
    def test_port_collision_and_same_root_refused(self):
        self.snap()
        for p in (27126,27124):
            with self.assertRaises(g.GuardError):self.plan(port=p)
        with self.assertRaises(g.GuardError):g.plan_restore(self.backup/"snap1",self.backup,"1234567890abcdef",27127,[],self.pins,self.runtime)
    def test_tampered_restore_copy_refused(self):
        self.snap();self.plan();p=self.restore/"1234567890abcdef";(p/"db-00.archive.gz").write_bytes(b"tampered")
        with self.assertRaises(g.GuardError):g.verify_plan(p,self.backup/"snap1")
    def test_pins_and_experimental_kind_refused(self):
        with self.assertRaises(g.GuardError):g.pins(self.base,"0"*64,self.overlay,g.file_hash(self.overlay)["sha256"],self.resource,g.file_hash(self.resource)["sha256"],"a"*40,"clean")
        with self.assertRaises(g.GuardError):g.pins(self.base,g.file_hash(self.base)["sha256"],self.overlay,g.file_hash(self.overlay)["sha256"],self.resource,g.file_hash(self.resource)["sha256"],"a"*40,"experimental")
        self.snap();different=dict(self.pins,commit="b"*40)
        with self.assertRaises(g.GuardError):self.plan(pins=different)
    def test_daily_and_graceful_stop_policy_no_prune(self):
        self.snap(trigger="daily");self.snap("snap2",trigger="manual",now="2026-12-30T02:00:00+00:00")
        (self.backup/"snap2"/"db-00.archive.gz").write_bytes(b"corrupt")
        current="2026-12-30T03:00:00+00:00"
        d=g.backup_due(self.backup,self.profile,"daily",current);self.assertFalse(d["due"]);self.assertEqual(d["latest_verified_snapshot"],"snap1")
        self.assertTrue(g.backup_due(self.backup,self.profile,"session-end",current)["due"])
        self.assertTrue(g.backup_due(self.backup,self.profile,"daily","2026-12-30T21:00:00+00:00")["due"])
        self.assertEqual({x.name for x in self.backup.iterdir()},{"snap1","snap2"})
    def test_source_inventory_scope_required(self):
        p=self.inv(self.export("orig",self.dbs,27129))
        with self.assertRaises(g.GuardError):self.snap(inventory=p)
    def test_full_inventory_match_after_alias_rename_and_order_change(self):
        p=self.inv(self.export("orig",self.dbs,27126));self.snap(inventory=p)
        plan=self.plan()["plan"];rest=self.inv(self.export("copy",plan["destination_roles"],27127,reverse=True))
        receipt=g.update_review(self.backup/"snap1",self.restore/"1234567890abcdef",rest,dict(self.pins,commit="b"*40))
        self.assertEqual(receipt["collection_count"],13);self.assertTrue(receipt["no_auto_deploy"])
        self.assertIn("REVIEW_REQUIRED",receipt["status"])
    def test_changed_coin_or_item_document_blocks_update(self):
        p=self.inv(self.export("orig",self.dbs,27126));self.snap(inventory=p)
        plan=self.plan()["plan"];rest=self.inv(self.export("copy",plan["destination_roles"],27127,modified="items"))
        with self.assertRaises(g.GuardError):g.update_review(self.backup/"snap1",self.restore/"1234567890abcdef",rest,self.pins)
    def test_missing_collection_blocks_update(self):
        p=self.inv(self.export("orig",self.dbs,27126));self.snap(inventory=p);plan=self.plan()["plan"]
        root=self.export("copy",plan["destination_roles"],27127)
        spec=json.loads((root/"inventory.json").read_text());row=spec["databases"][plan["destination_roles"]["game"]].pop()
        (root/row["file"]).unlink();(root/"inventory.json").write_text(json.dumps(spec));rest=self.inv(root)
        with self.assertRaises(g.GuardError):g.update_review(self.backup/"snap1",self.restore/"1234567890abcdef",rest,self.pins)
    def test_changed_index_metadata_blocks_update(self):
        p=self.inv(self.export("orig",self.dbs,27126));self.snap(inventory=p);plan=self.plan()["plan"]
        root=self.export("copy",plan["destination_roles"],27127)
        spec=json.loads((root/"inventory.json").read_text());spec["databases"][plan["destination_roles"]["game"]][0]["indexes"][0]["unique"]=True
        (root/"inventory.json").write_text(json.dumps(spec));rest=self.inv(root)
        with self.assertRaises(g.GuardError):g.update_review(self.backup/"snap1",self.restore/"1234567890abcdef",rest,self.pins)
    def test_duplicate_document_and_missing_count_refused(self):
        root=self.export("orig",self.dbs,27126)
        p=root/"collection-2.jsonl";doc=p.read_text().splitlines()[0]+"\n";p.write_text(doc+doc)
        with self.assertRaises(g.GuardError):g.fingerprint(root)
        p.write_text(doc)
        with self.assertRaises(g.GuardError):g.fingerprint(root)
    def test_noncanonical_number_refused(self):
        root=self.export("orig",self.dbs,27126);(root/"collection-2.jsonl").write_text('{"_id":1,"amount":1.23}\n{"_id":2}\n')
        with self.assertRaises(g.GuardError):g.fingerprint(root)
    def test_no_source_inventory_never_green(self):
        self.snap();plan=self.plan()["plan"];rest=self.inv(self.export("copy",plan["destination_roles"],27127))
        with self.assertRaises(g.GuardError):g.update_review(self.backup/"snap1",self.restore/"1234567890abcdef",rest,self.pins)
    def test_candidate_resource_change_blocks_update(self):
        p=self.inv(self.export("orig",self.dbs,27126));self.snap(inventory=p);plan=self.plan()["plan"];rest=self.inv(self.export("copy",plan["destination_roles"],27127))
        changed=dict(self.pins,resources={"sha256":"0"*64,"bytes":1})
        with self.assertRaises(g.GuardError):g.update_review(self.backup/"snap1",self.restore/"1234567890abcdef",rest,changed)
    def test_qa_alias_and_profile_never_masquerade_as_permanent(self):
        self.write_config(names=("teyvat_inazuma_qa","teyvat_inazuma_qa"))
        with self.assertRaises(g.GuardError):self.snap()
        self.write_config();self.profile="qa"
        with self.assertRaises(g.GuardError):self.snap()
    def test_welkin_daily_and_future_guild_state_all_compared(self):
        source=self.inv(self.export("orig",self.dbs,27126));self.snap(inventory=source);plan=self.plan()["plan"]
        for field in ("welkin","dailytasks","guild_ledger_fixture"):
            restored=self.inv(self.export("copy-"+field,plan["destination_roles"],27127,modified=field))
            with self.assertRaises(g.GuardError):g.update_review(self.backup/"snap1",self.restore/"1234567890abcdef",restored,self.pins)
    def test_prelogin_or_multiple_account_inventory_never_green(self):
        source_root=self.export("orig",self.dbs,27126)
        spec=json.loads((source_root/"inventory.json").read_text());rows=spec["databases"][self.dbs["game"]]
        player=next(x for x in rows if x["name"]=="players");(source_root/player["file"]).write_text("");player["count"]=0
        (source_root/"inventory.json").write_text(json.dumps(spec));source=self.inv(source_root);self.snap(inventory=source);plan=self.plan()["plan"]
        copy=self.export("copy",plan["destination_roles"],27127);s=json.loads((copy/"inventory.json").read_text());row=next(x for x in s["databases"][plan["destination_roles"]["game"]] if x["name"]=="players");(copy/row["file"]).write_text("");row["count"]=0;(copy/"inventory.json").write_text(json.dumps(s));rest=self.inv(copy)
        with self.assertRaises(g.GuardError):g.update_review(self.backup/"snap1",self.restore/"1234567890abcdef",rest,self.pins)
    def test_restore_mongo_version_change_blocks_before_reservation(self):
        self.snap()
        for field,value in (("server_version","8.0.98"),("fcv","7.0"),("tools_version","100.98.0")):
            with self.assertRaises(g.GuardError):g.plan_restore(self.backup/"snap1",self.restore,"1234567890abcdef",27127,[27124],self.pins,dict(self.runtime,**{field:value}))
        self.assertEqual(list(self.restore.iterdir()),[])
    def test_cli_actual_end_to_end(self):
        cmd=[sys.executable,str(Path(g.__file__))]
        pinargs=["--base",str(self.base),"--base-sha",self.pins["base"]["sha256"],"--overlay",str(self.overlay),"--overlay-sha",self.pins["overlay"]["sha256"],"--resource",str(self.resource),"--resource-sha",self.pins["resources"]["sha256"],"--commit","a"*40,"--kind","clean"]
        runtimeargs=["--mongo-version","8.0.99","--mongo-fcv","8.0","--mongo-tools-version","100.99.0"]
        def run(args):
            r=subprocess.run(cmd+args,capture_output=True,text=True,timeout=10)
            self.assertEqual(r.returncode,0,r.stderr);return json.loads(r.stdout)
        source=self.export("cli-original",self.dbs,27126);source_out=self.p/"cli-source.json"
        run(["fingerprint",str(source),"--output",str(source_out)])
        c=run(["capture","--root",str(self.backup),"--id","cli-snap","--profile",self.profile,"--config",str(self.config),"--archive",self.dbs["game"]+"="+str(self.archives[self.dbs["game"]]),"--trigger","daily","--confirm-closed","--shutdown-log",str(self.shutdown),"--source-inventory",str(source_out)]+pinargs+runtimeargs)
        self.assertEqual(c["status"],"ARCHIVE_VERIFIED_NOT_DATABASE_RESTORED")
        self.assertEqual(c,run(["verify",str(self.backup/"cli-snap")]))
        d=run(["due","--root",str(self.backup),"--profile",self.profile,"--trigger","daily"]);self.assertFalse(d["due"])
        self.assertTrue(run(["due","--root",str(self.backup),"--profile",self.profile,"--trigger","session-end"])["due"])
        run(["plan-restore",str(self.backup/"cli-snap"),"--root",str(self.restore),"--id","1234567890abcdef","--destination-port","27127","--protected-port","27125"]+pinargs+runtimeargs)
        plan=g.verify_plan(self.restore/"1234567890abcdef",self.backup/"cli-snap")["plan"]
        rest=self.export("cli-restored",plan["destination_roles"],27127,reverse=True);rest_out=self.p/"cli-restored.json"
        run(["fingerprint",str(rest),"--output",str(rest_out)])
        receipt=run(["update-review",str(self.backup/"cli-snap"),str(self.restore/"1234567890abcdef"),str(rest_out)]+pinargs)
        self.assertTrue(receipt["no_auto_deploy"])
    def test_shutdown_failures_block_new_good_snapshot_preserve_prior(self):
        old=self.snap()
        for marker in ("Database shutdown incomplete", "Not every player was logged out before shutdown", "Logic thread did not terminate", "Failed to save Player.", "Database writers are shutting down", "World save failed.", "Player (UID 1) logout save failed."):
            self.shutdown.write_text("synthetic log "+marker)
            with self.assertRaises(g.GuardError):self.snap("failed")
            self.assertFalse((self.backup/"failed").exists())
            self.assertEqual(g.verify_snapshot(self.backup/"snap1")["manifest_sha256"],old["manifest_sha256"])
    def test_missing_or_empty_shutdown_log_refused(self):
        self.shutdown.write_bytes(b"")
        with self.assertRaises(g.GuardError):self.snap()
        self.shutdown.unlink()
        with self.assertRaises(OSError):self.snap()
    def test_cli_never_exposes_uri_password(self):
        self.write_config(host="user:password@127.0.0.1")
        cmd=[sys.executable,str(Path(g.__file__)),"capture","--root",str(self.backup),"--id","x","--profile",self.profile,"--config",str(self.config),"--archive","foo=x","--trigger","daily","--confirm-closed","--shutdown-log",str(self.shutdown),"--base",str(self.base),"--base-sha",self.pins["base"]["sha256"],"--overlay",str(self.overlay),"--overlay-sha",self.pins["overlay"]["sha256"],"--resource",str(self.resource),"--resource-sha",self.pins["resources"]["sha256"],"--commit","a"*40,"--kind","clean","--mongo-version","8.0.99","--mongo-fcv","8.0","--mongo-tools-version","100.99.0"]
        r=subprocess.run(cmd,capture_output=True,text=True,timeout=10);self.assertEqual(r.returncode,2);self.assertNotIn("password",r.stderr)
if __name__=="__main__":unittest.main(verbosity=2)
