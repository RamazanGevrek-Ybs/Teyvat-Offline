#!/usr/bin/env python3
"""Same-version logical archive/restore from owned synthetic databases only."""
import argparse,contextlib,hashlib,pathlib,socket,subprocess,time,json,re
ALIAS=re.compile(r"(?:teyvat_qa_cloud_(native|benefits|bp|quest)_fixture|teyvat_qa_guild_prior_fixture|teyvat_qa_daily_calendar_fixture)\Z")
def sha(p):
    h=hashlib.sha256()
    with p.open("rb") as f:
        for block in iter(lambda:f.read(1<<20),b""):h.update(block)
    return h.hexdigest()
def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--mongod",required=True,type=pathlib.Path);p.add_argument("--tools",required=True,type=pathlib.Path)
    p.add_argument("--classpath",required=True);p.add_argument("--output",required=True,type=pathlib.Path)
    p.add_argument("--source",nargs=2,action="append",metavar=("ALIAS","OWNED_DBPATH"),required=True)
    a=p.parse_args(); out=a.output.resolve();out.mkdir(parents=True,exist_ok=False)
    expected={
        "teyvat_qa_cloud_native_fixture":"recovered-native-tests/qa11-mongo/db",
        "teyvat_qa_cloud_benefits_fixture":"recovered-native-tests/qa11-benefits/db",
        "teyvat_qa_cloud_bp_fixture":"recovered-native-tests/qa11-bp/db",
        "teyvat_qa_cloud_quest_fixture":"recovered-native-tests/qa11-quest/db",
        "teyvat_qa_guild_prior_fixture":"v16-natural-clean-story-candidate11-20261230/native-guild/db",
        "teyvat_qa_daily_calendar_fixture":"recovered-mongo7/daily-fixture/mongo-restart-portable/db",
    }
    root=pathlib.Path.cwd().resolve()
    aliases=[]
    for alias,raw in a.source:
        assert ALIAS.fullmatch(alias) and alias not in aliases
        aliases.append(alias); original=pathlib.Path(raw).absolute();db=original.resolve()
        assert db==root/expected[alias] and original==db
        assert all(not x.is_symlink() for x in [db,*db.parents] if x==root or x.is_relative_to(root))
        if alias=="teyvat_qa_guild_prior_fixture":
            assert (db.parent/"read.java.log").is_file() and (db.parent/"verify.java.log").is_file()
        elif alias=="teyvat_qa_daily_calendar_fixture":
            assert (db.parent/"write.java.log").is_file() and (db.parent/"read.java.log").is_file()
        else:
            assert (db.parent/"java-write.log").is_file() and (db.parent/"java-read.log").is_file()
        assert db.is_dir() and not db.is_symlink() and (db/"mongod.lock").is_file() and (db/"mongod.lock").stat().st_size==0
    uri="mongodb://127.0.0.1:29018/?serverSelectionTimeoutMS=3000"
    @contextlib.contextmanager
    def owned(db,name):
        with socket.socket() as s:s.bind(("127.0.0.1",29018))
        child=subprocess.Popen([str(a.mongod.resolve()),"--dbpath",str(db),"--bind_ip","127.0.0.1","--port","29018","--nounixsocket","--wiredTigerCacheSizeGB","0.25","--setParameter","diagnosticDataCollectionEnabled=false","--logpath",str(out/(name+".mongo.log"))],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
        try:
            for _ in range(150):
                assert child.poll() is None
                try:
                    with socket.create_connection(("127.0.0.1",29018),timeout=.2):break
                except OSError:time.sleep(.15)
            else:raise RuntimeError("startup timeout")
            yield
        finally:
            if child.poll() is None:
                child.terminate()
                try:child.wait(timeout=20)
                except subprocess.TimeoutExpired:child.kill();child.wait()
            if child.returncode!=0:raise RuntimeError("owned Mongo shutdown not clean")
    def fingerprint(alias):
        r=subprocess.run(["java","-Xmx256m","-XX:ActiveProcessorCount=2","-Dlogback.configurationFile="+str(pathlib.Path(__file__).resolve().parent/"logback-quiet.xml"),"-cp",a.classpath,"NativeDumpDigest",alias],check=True,text=True,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=30)
        lines=[x for x in r.stdout.splitlines() if re.fullmatch(r"[^\t]+\t\d+\t[0-9a-f]{64}\t\d+\t[0-9a-f]{64}",x)]
        if not lines:raise RuntimeError("no collections fingerprinted")
        return lines
    evidence={}
    for alias,raw in a.source:
        archive=out/(alias+".archive.gz")
        with owned(pathlib.Path(raw).resolve(),alias):
            before=fingerprint(alias)
            with (out/(alias+".dump.log")).open("w") as log:
                subprocess.run([str(a.tools.resolve()/"mongodump"),"--uri",uri,"--db",alias,"--archive="+str(archive),"--gzip","--numParallelCollections=1"],stdout=log,stderr=subprocess.STDOUT,check=True,timeout=60)
            assert fingerprint(alias)==before
        evidence[alias]={"archive":archive.name,"sha256":sha(archive),"bytes":archive.stat().st_size,"source":before}
    dest=out/"restored-db";dest.mkdir()
    with owned(dest,"restored"):
        for alias,_ in a.source:
            entry=evidence[alias];archive=out/entry["archive"];assert sha(archive)==entry["sha256"]
            with (out/(alias+".restore.log")).open("w") as log:
                subprocess.run([str(a.tools.resolve()/"mongorestore"),"--uri",uri,"--archive="+str(archive),"--gzip","--nsInclude",alias+".*","--stopOnError","--numParallelCollections=1"],stdout=log,stderr=subprocess.STDOUT,check=True,timeout=60)
            after=fingerprint(alias);assert after==entry["source"],(alias,entry["source"],after)
            entry["restored"]=after;entry["verified"]=True
    (out/"manifest.json").write_text(json.dumps(evidence,indent=2)+"\n")
    print("PASS",len(evidence),"archives",sum(len(x["source"]) for x in evidence.values()),"collections",sum(sum(int(z.split("\t")[1]) for z in x["source"]) for x in evidence.values()),"documents")
if __name__=="__main__":main()
