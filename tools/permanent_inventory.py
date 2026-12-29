"""Read-only standalone Mongo driver helper; raw EJSON lives only in a private temp directory."""
import os, subprocess, tempfile
from pathlib import Path
import save_guard as g
HELPER=Path(__file__).with_name("PermanentSaveInventory.java")
def invoke(p,mongo,stage,owned_socket,mode,output=None):
    assert HELPER.is_file()
    g.require(mongo.poll() is None and owned_socket(mongo.pid,p["ports"]["mongo"],"tcp"),"owned Mongo lost before native inventory")
    with tempfile.TemporaryDirectory(prefix="native-inspector-",dir=stage) as tmp:
        logger=Path(tmp)/"logback.xml";g.write_new(logger,b'<configuration><root level="OFF"/></configuration>\n')
        v=p["m"]["mongo_runtime"]
        args=[p["m"]["java"],"-Xmx256m","-XX:ActiveProcessorCount=2","-Dlogback.configurationFile="+str(logger),"-cp",str(p["files"]["base"]),str(HELPER),str(p["ports"]["mongo"]),str(mongo.pid),v["server_version"],v["fcv"],mode]
        if output is not None:args.append(str(output))
        env={k:v for k,v in os.environ.items() if not k.startswith("TEYVAT_") and k not in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH")}
        r=subprocess.run(args,cwd=tmp,stdout=subprocess.PIPE,stderr=subprocess.PIPE,text=True,timeout=120,env=env)
        # Never print untrusted driver logs, EJSON records or credentials.
        g.require(r.returncode==0 and r.stdout.strip()==("OWNER_VERSION_FCV_OK" if mode=="check" else "READ_ONLY_EXPORT_OK") and mongo.poll() is None and owned_socket(mongo.pid,p["ports"]["mongo"],"tcp"),"native owner/version/FCV or read-only inventory failed")
def capture_inventory(p,mongo,stage,owned_socket):
    with tempfile.TemporaryDirectory(prefix="private-export-",dir=stage) as temp:
        out=Path(temp)/"data";invoke(p,mongo,stage,owned_socket,g.PERMANENT_DB,out)
        entries=g.js(out/"meta.tmp")["entries"];(out/"meta.tmp").unlink()
        for e in entries:e["count"]=int(e["count"]["$numberLong"])
        roles={"server":g.PERMANENT_DB,"game":g.PERMANENT_DB}
        g.write_new(out/"inventory.json",g.canonical({"schema":"teyvat-save-export/v1","profile":"permanent","port":p["ports"]["mongo"],"roles":roles,"all_collections_asserted":True,"quiescent_asserted":True,"databases":{g.PERMANENT_DB:entries}})+b"\n")
        receipt=stage/"inventory.json";g.write_new(receipt,g.canonical(g.fingerprint(out))+b"\n");g.fsync_dir(stage)
        return receipt
