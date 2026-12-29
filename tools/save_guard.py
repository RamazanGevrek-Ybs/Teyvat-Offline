#!/usr/bin/env python3
"""Local-only, immutable Teyvat 7.3.0 backup/restore preparation.

Never runs Mongo/Java/client, logs credentials, overwrites, deletes, deploys or approves gameplay.
A verified archive is NOT a verified Mongo restoration. See SAVE_SAFETY_TR_EN.md.
"""
from __future__ import annotations
import argparse, datetime as dt, gzip, hashlib, json, os, re, stat, sys
from pathlib import Path
from urllib.parse import urlparse
from zoneinfo import ZoneInfo
CHUNK=1024*1024
MAX_ARCHIVE=64*1024**3
MAX_INVENTORY_DOCS=500_000
MAX_JSON=32*1024**2
HEX=re.compile(r"[0-9a-f]{64}")
COMMIT=re.compile(r"[0-9a-f]{40}")
NAME=re.compile(r"[A-Za-z][A-Za-z0-9_-]{0,53}")
SID=re.compile(r"[A-Za-z0-9][A-Za-z0-9_-]{0,79}")
RID=re.compile(r"[a-f0-9]{16}")
COLL=re.compile(r"[A-Za-z0-9_][A-Za-z0-9_.-]{0,119}")
VERSION="7.3.0"
PERMANENT_PROFILE="permanent"
PERMANENT_DB="teyvat_permanent_f2p"
class GuardError(ValueError):pass
def require(ok,why):
    if not ok:raise GuardError(why)
def digest(raw):return hashlib.sha256(raw).hexdigest()
def canonical(value,sort=True):
    return json.dumps(value,ensure_ascii=False,sort_keys=sort,separators=(",",":"),allow_nan=False).encode("utf-8")
def pairs(items):
    out={}
    for k,v in items:
        require(k not in out,"duplicate JSON key")
        out[k]=v
    return out
def loads(raw,strict=False):
    def reject_float(_):raise GuardError("noncanonical numeric value; use canonical Extended JSON")
    try:return json.loads(raw,object_pairs_hook=pairs,parse_constant=lambda _:(_ for _ in ()).throw(GuardError("non-finite JSON")),
                          parse_float=reject_float if strict else float)
    except (ValueError,UnicodeError) as e:raise GuardError("invalid JSON") from e
def utc_now():return dt.datetime.now(dt.timezone.utc).isoformat()
def stamp(raw):
    try:
        t=dt.datetime.fromisoformat(raw)
        require(t.tzinfo is not None and t.utcoffset()==dt.timedelta(0),"UTC timestamp required")
        return t
    except (ValueError,TypeError,AttributeError) as e:raise GuardError("invalid timestamp") from e
def abs_path(p):
    p=Path(os.path.abspath(p))
    # Reject symlink components, not merely the leaf. Local trusted operator, not adversarial concurrent FS.
    for ancestor in reversed(p.parents):
        if ancestor.exists() or ancestor.is_symlink():
            require(not ancestor.is_symlink(),"symlink path refused")
    require(not p.is_symlink(),"symlink path refused")
    return p
def file_fd(p):
    p=abs_path(p);fd=os.open(p,os.O_RDONLY|os.O_NOFOLLOW|os.O_NONBLOCK)
    try:
        s=os.fstat(fd);require(stat.S_ISREG(s.st_mode) and s.st_nlink==1,"not an independent regular file")
        return fd,s
    except BaseException:os.close(fd);raise
def stable(a,b):
    return (a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(b.st_dev,b.st_ino,b.st_size,b.st_mtime_ns,b.st_ctime_ns)
def read_small(path):
    fd,s=file_fd(path)
    with os.fdopen(fd,"rb") as f:
        require(s.st_size<=MAX_JSON,"metadata too large")
        raw=f.read(MAX_JSON+1);require(len(raw)==s.st_size and stable(s,os.fstat(f.fileno())),"metadata changed during read")
        return raw
def js(path):return loads(read_small(path))
def file_hash(path):
    fd,s=file_fd(path);h=hashlib.sha256()
    with os.fdopen(fd,"rb") as f:
        require(0<s.st_size<=MAX_ARCHIVE,"empty/oversized file")
        for block in iter(lambda:f.read(CHUNK),b""):h.update(block)
        require(stable(s,os.fstat(f.fileno())),"file changed during hash")
    return {"sha256":h.hexdigest(),"bytes":s.st_size}
def fsync_dir(p):
    fd=os.open(p,os.O_RDONLY|os.O_DIRECTORY|os.O_NOFOLLOW)
    try:os.fsync(fd)
    finally:os.close(fd)
def write_new(path,data):
    fd=os.open(path,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
    with os.fdopen(fd,"wb") as f:f.write(data);f.flush();os.fsync(f.fileno())
def copy_new(src,dst):
    fd,s=file_fd(src);h=hashlib.sha256()
    with os.fdopen(fd,"rb") as f:
        require(0<s.st_size<=MAX_ARCHIVE,"empty/oversized source")
        out=os.open(dst,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
        with os.fdopen(out,"wb") as g:
            size=0
            for b in iter(lambda:f.read(CHUNK),b""):g.write(b);h.update(b);size+=len(b)
            g.flush();os.fsync(g.fileno())
        require(size==s.st_size and stable(s,os.fstat(f.fileno())),"source changed during copy")
    expected={"sha256":h.hexdigest(),"bytes":size}
    require(file_hash(dst)==expected,"copied bytes mismatch")
    return expected
def gzip_integrity(path):
    fd,s=file_fd(path);total=0
    try:
        with os.fdopen(fd,"rb") as f:
            require(f.read(2)==b"\x1f\x8b","archive is not gzip");f.seek(0)
            with gzip.GzipFile(fileobj=f) as z:
                for b in iter(lambda:z.read(CHUNK),b""):
                    total+=len(b);require(total<=MAX_ARCHIVE,"archive expansion limit")
            require(total>0 and stable(s,os.fstat(f.fileno())),"empty/changed gzip archive")
    except (OSError,EOFError) as e:raise GuardError("gzip integrity failed") from e
    return total
def valid_db(v):
    require(isinstance(v,str) and NAME.fullmatch(v) and v.lower() not in {"admin","local","config"},"invalid database name")
    return v
def valid_id(v):
    require(isinstance(v,str) and SID.fullmatch(v),"invalid snapshot/profile identifier");return v
def permanent_profile(v):
    require(v==PERMANENT_PROFILE,"only the dedicated permanent profile is eligible");return v
def permanent_roles(v):
    require(validate_db_roles(v)=={"server":PERMANENT_DB,"game":PERMANENT_DB},"permanent DB aliases must be exact HYBRID name")
    return v
def valid_hash(v):
    require(isinstance(v,str) and HEX.fullmatch(v),"invalid SHA256");return v
def valid_commit(v):
    require(isinstance(v,str) and COMMIT.fullmatch(v),"invalid pinned commit");return v
def validate_runtime(v):
    require(isinstance(v,dict) and set(v)=={"server_version","fcv","tools_version"},"Mongo runtime versions required")
    require(isinstance(v["server_version"],str) and re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+",v["server_version"])
            and isinstance(v["fcv"],str) and re.fullmatch(r"[0-9]+\.[0-9]+",v["fcv"])
            and isinstance(v["tools_version"],str) and re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+",v["tools_version"]),"invalid Mongo/FCV/tools version")
    return v
def valid_port(v):
    require(type(v) is int and 1024<=v<=65535,"invalid port");return v
def inspect_config(path):
    # Never copy or emit config contents/URI/password. Only loopback, exact single standalone endpoint.
    raw=read_small(path);data=loads(raw)
    try:
        info=data["databaseInfo"];dbs={};ports=set()
        for role in ("server","game"):
            d=info[role];uri=d["connectionUri"]
            require(isinstance(uri,str) and re.fullmatch(r"mongodb://(?:127\.0\.0\.1|localhost):[0-9]{1,5}/?",uri),"non-dedicated or credential-bearing Mongo URI refused")
            ports.add(valid_port(urlparse(uri).port));dbs[role]=valid_db(d["collection"])
    except (KeyError,TypeError,AttributeError,ValueError) as e:
        if isinstance(e,GuardError):raise
        raise GuardError("invalid database configuration") from e
    require(len(ports)==1,"two Mongo processes require manual review")
    return {"databases":dbs,"port":ports.pop(),"config_sha256":digest(raw)}
def pin(path,expected):
    valid_hash(expected);actual=file_hash(path);require(actual["sha256"]==expected,"pinned artifact SHA mismatch");return actual
def pins(base,base_sha,overlay,overlay_sha,resource,resource_sha,commit,candidate_kind):
    require(candidate_kind=="clean","permanent save refuses experimental artifact")
    return {"game_version":VERSION,"kind":"clean","commit":valid_commit(commit),
            "base":pin(base,base_sha),"overlay":pin(overlay,overlay_sha),"resources":pin(resource,resource_sha)}
def reserve(root,name):
    root=abs_path(root);require(root.is_dir(),"existing dedicated root required")
    require(root.stat().st_mode&0o077==0,"private root permissions (0700) required")
    target=root/valid_id(name);target.mkdir(mode=0o700,exist_ok=False);fsync_dir(root)
    return target
def verify_record(d):
    require(isinstance(d,dict) and set(d)=={"sha256","bytes"},"invalid file record")
    valid_hash(d["sha256"]);require(type(d["bytes"]) is int and 0<d["bytes"]<=MAX_ARCHIVE,"invalid file size")
    return d
def validate_pins(p):
    require(isinstance(p,dict) and set(p)=={"game_version","kind","commit","base","overlay","resources"} and p["game_version"]==VERSION and p["kind"]=="clean","invalid profile pins")
    valid_commit(p["commit"])
    for k in ("base","overlay","resources"):verify_record(p[k])
    return p
def validate_db_roles(r):
    require(isinstance(r,dict) and set(r)=={"server","game"},"missing account/game database roles")
    return {k:valid_db(v) for k,v in r.items()}
def publish(folder,manifest_name,record):
    raw=canonical(record)+b"\n";write_new(folder/manifest_name,raw);fsync_dir(folder)
    write_new(folder/"READY",(digest(raw)+"\n").encode());fsync_dir(folder)
    return digest(raw)
def validate_ready(folder,name):
    folder=abs_path(folder);require(folder.is_dir() and folder.stat().st_mode&0o077==0,"private sealed directory required")
    raw=read_small(folder/name);ready=read_small(folder/"READY")
    require(ready==(digest(raw)+"\n").encode(),"manifest/READY digest mismatch")
    return folder,loads(raw),digest(raw)
def source_inventory_match(inv,profile,port,roles):
    require(isinstance(inv,dict) and inv.get("schema")=="teyvat-save-fingerprint/v1" and inv.get("profile")==profile and inv.get("port")==port and inv.get("roles")==roles,"source inventory scope mismatch")
    require(inv.get("all_collections_asserted") is True and inv.get("quiescent_asserted") is True,"full quiescent inventory assertion missing")
    validate_inventory(inv)
def validate_inventory(inv):
    require(set(inv)=={"schema","profile","port","roles","all_collections_asserted","quiescent_asserted","collections"},"bad inventory schema")
    permanent_profile(inv["profile"]);valid_port(inv["port"]);roles=validate_db_roles(inv["roles"])
    cols=inv["collections"];require(isinstance(cols,dict) and set(cols)==set(roles.values()),"inventory database set mismatch")
    for db,entries in cols.items():
        require(isinstance(entries,dict) and entries,"empty database inventory")
        for name,row in entries.items():
            require(COLL.fullmatch(name) and isinstance(row,dict) and set(row)=={"count","documents_sha256","metadata_sha256"},"bad collection fingerprint")
            require(type(row["count"]) is int and 0<=row["count"]<=MAX_INVENTORY_DOCS,"invalid collection count")
            valid_hash(row["documents_sha256"]);valid_hash(row["metadata_sha256"])
    return inv
def shutdown_scan(path):
    # Operator supplies the exact closed session log. This can reject known failures, not prove
    # the process exited or that a writer did not fail silently. Never emit log contents.
    fd,s=file_fd(path);h=hashlib.sha256()
    markers=(b"database shutdown incomplete",b"not every player was logged out before shutdown",
             b"logic thread did not terminate",b"failed to save ",b"database writer is unavailable",
             b"ordered database write capacity is full",b"database writers are shutting down",
             b"database writers were forcibly stopped",b"database write maintenance barrier is active",
             b"save failure",b"logout save failed.",b"world save failed.",b"logout failed.",b"game server shutdown failed.")
    with os.fdopen(fd,"rb") as f:
        require(0<s.st_size<=256*1024**2,"missing or oversized scoped shutdown log")
        while (line:=f.readline(1024*1024+1)):
            require(len(line)<=1024*1024,"oversized shutdown log line")
            h.update(line);low=line.lower()
            require(not any(m in low for m in markers),"shutdown log reports save/queue/logout failure")
        require(stable(s,os.fstat(f.fileno())),"shutdown log changed during scan")
    return {"sha256":h.hexdigest(),"bytes":s.st_size,"status":"NO_KNOWN_FAILURE_MARKERS_NOT_DURABILITY_PROOF"}
def capture(root,snapshot_id,profile,config,archives,profile_pins,trigger,closed,mongo_runtime,shutdown_log,source_inventory=None,now=None):
    require(closed is True,"operator must confirm graceful server shutdown, drained writes and quiescent DB")
    require(trigger in {"daily","session-end","update","manual"},"invalid trigger")
    shutdown=shutdown_scan(shutdown_log)
    profile=permanent_profile(profile);validate_pins(profile_pins);validate_runtime(mongo_runtime);info=inspect_config(config);permanent_roles(info["databases"])
    dbs=set(info["databases"].values());require(set(archives)==dbs,"whole account and game database archives required")
    root=abs_path(root)
    paths=[abs_path(v) for v in archives.values()];require(len(set(paths))==len(paths),"same input archive for two distinct database names")
    for p in paths:require(not p.is_relative_to(root),"archive must come from fresh external staging, not prior backup")
    inv=None
    if source_inventory is not None:
        inv=js(source_inventory);source_inventory_match(inv,profile,info["port"],info["databases"])
    # Fail if source files are malformed before reserving name, then validate copied bytes too.
    for p in paths:gzip_integrity(p)
    folder=reserve(root,snapshot_id);rows={}
    for i,db in enumerate(sorted(dbs)):
        name=f"db-{i:02d}.archive.gz";dst=folder/name
        meta=copy_new(archives[db],dst);meta["gzip_uncompressed_bytes"]=gzip_integrity(dst)
        rows[db]={"filename":name,**meta}
    require(inspect_config(config)==info,"source config changed during capture")
    require(shutdown_scan(shutdown_log)==shutdown,"shutdown log changed during capture")
    timestamp=now or utc_now();stamp(timestamp)
    record={"schema":"teyvat-save-snapshot/v1","snapshot_id":snapshot_id,"profile":profile,"role":"permanent","created_utc":timestamp,"trigger":trigger,"closed_asserted":True,"shutdown_scan":shutdown,
            "backup_scope_asserted":"complete_database_archives","source":{**info,"mongo_runtime":mongo_runtime},"pins":profile_pins,"archives":rows,"source_inventory":inv,
            "evidence":"immutable_archive_bytes_and_gzip_only_not_database_restore"}
    publish(folder,"manifest.json",record)
    return verify_snapshot(folder)
def verify_snapshot(folder):
    folder,m,sha=validate_ready(folder,"manifest.json")
    require(isinstance(m,dict) and set(m)=={"schema","snapshot_id","profile","role","created_utc","trigger","closed_asserted","shutdown_scan","backup_scope_asserted","source","pins","archives","source_inventory","evidence"},"invalid snapshot schema")
    require(m["schema"]=="teyvat-save-snapshot/v1" and m["snapshot_id"]==folder.name and m["role"]=="permanent" and m["closed_asserted"] is True and m["backup_scope_asserted"]=="complete_database_archives","snapshot not permanent/full/closed")
    scan=m["shutdown_scan"];require(set(scan)=={"sha256","bytes","status"} and scan["status"]=="NO_KNOWN_FAILURE_MARKERS_NOT_DURABILITY_PROOF","invalid shutdown scan evidence")
    verify_record({k:scan[k] for k in ("sha256","bytes")})
    permanent_profile(m["profile"]);stamp(m["created_utc"]);require(m["trigger"] in {"daily","session-end","update","manual"},"invalid trigger")
    source=m["source"];require(set(source)=={"databases","port","config_sha256","mongo_runtime"},"invalid source descriptor")
    roles=permanent_roles(source["databases"]);valid_port(source["port"]);valid_hash(source["config_sha256"]);validate_runtime(source["mongo_runtime"]);validate_pins(m["pins"])
    rows=m["archives"];require(isinstance(rows,dict) and set(rows)==set(roles.values()),"archive namespace mismatch")
    expected={"manifest.json","READY"}
    for i,db in enumerate(sorted(rows)):
        row=rows[db];name=f"db-{i:02d}.archive.gz"
        require(set(row)=={"filename","bytes","sha256","gzip_uncompressed_bytes"} and row["filename"]==name,"unexpected archive filename")
        expected.add(name);meta=verify_record({k:row[k] for k in ("sha256","bytes")})
        require(file_hash(folder/name)==meta and gzip_integrity(folder/name)==row["gzip_uncompressed_bytes"],"archive byte/gzip mismatch")
    require({p.name for p in folder.iterdir()}==expected,"snapshot contains unexpected files")
    if m["source_inventory"] is not None:source_inventory_match(m["source_inventory"],m["profile"],source["port"],roles)
    return {"manifest_sha256":sha,"manifest":m,"status":"ARCHIVE_VERIFIED_NOT_DATABASE_RESTORED"}
def backup_due(root,profile,trigger,now=None):
    require(trigger in {"daily","session-end"},"invalid backup trigger")
    current=stamp(now or utc_now());profile=permanent_profile(profile);root=abs_path(root)
    require(root.is_dir(),"backup root absent");good=[];invalid=[]
    # Read only small manifest/READY first, then hash newest candidate until one verifies.
    candidates=[]
    for p in root.iterdir():
        if not p.is_dir() or p.is_symlink():continue
        try:
            _,m,_=validate_ready(p,"manifest.json")
            if m.get("profile")==profile:
                created=stamp(m["created_utc"]);require(created<=current,"future snapshot")
                candidates.append((created,p))
        except (OSError,GuardError,KeyError,TypeError):invalid.append(p.name)
    for created,p in sorted(candidates,reverse=True):
        try:
            verify_snapshot(p);good.append((created,p.name));break
        except (OSError,GuardError,KeyError,TypeError):invalid.append(p.name)
    latest=max(good,default=None);same_day=latest is not None and latest[0].astimezone(ZoneInfo("Europe/Istanbul")).date()==current.astimezone(ZoneInfo("Europe/Istanbul")).date()
    due=trigger=="session-end" or not same_day
    return {"due":due,"status":"DUE_AT_SAFE_STOP" if due else "DAILY_ALREADY_VERIFIED","latest_verified_snapshot":latest[1] if latest else None,"invalid_or_incomplete_count_checked":len(invalid),"retention":"NO_PRUNE"}
def plan_restore(snapshot,root,restore_id,destination_port,forbidden_ports,source_pins,mongo_runtime):
    verified=verify_snapshot(snapshot);m=verified["manifest"];source=m["source"];snapshot=abs_path(snapshot);root=abs_path(root)
    require(not root.is_relative_to(snapshot.parent) and not snapshot.parent.is_relative_to(root),"restore staging must be separate from backup root")
    require(RID.fullmatch(restore_id) is not None,"restore id must be 16 lowercase hex")
    require(source_pins==m["pins"],"old rollback artifacts must be independently hash verified")
    require(validate_runtime(mongo_runtime)==source["mongo_runtime"],"Mongo server/FCV/tools version mismatch")
    dest=valid_port(destination_port);require(dest!=source["port"] and all(dest!=valid_port(x) for x in forbidden_ports),"restore port aliases a protected process")
    dbpath=root/(restore_id+"-mongo-data");require(not dbpath.exists() and not dbpath.is_symlink(),"restore database path already exists")
    folder=reserve(root,restore_id);dbpath.mkdir(mode=0o700,exist_ok=False);fsync_dir(root);mapping={db:f"teyvat_qa_natural_{restore_id}_{i}" for i,db in enumerate(sorted(m["archives"]))}
    require(not (set(mapping.values())&set(mapping)) and len(set(mapping.values()))==len(mapping),"restore namespace collision")
    rows={};commands=[]
    for db,row in m["archives"].items():
        name=row["filename"];meta=copy_new(snapshot/name,folder/name)
        require(meta=={k:row[k] for k in ("sha256","bytes")},"restore copy differs")
        rows[db]=row
        commands.append(["mongorestore","--host","127.0.0.1","--port",str(dest),"--gzip",f"--archive={folder/name}",f"--nsInclude={db}.*",f"--nsFrom={db}.*",f"--nsTo={mapping[db]}.*","--stopOnError"])
    require(verify_snapshot(snapshot)["manifest_sha256"]==verified["manifest_sha256"],"source changed during restore preparation")
    plan={"schema":"teyvat-save-restore-plan/v1","restore_id":restore_id,"profile":m["profile"],"snapshot_id":m["snapshot_id"],"snapshot_manifest_sha256":verified["manifest_sha256"],"source_port":source["port"],"destination_port":dest,
          "destination_roles":{role:mapping[db] for role,db in source["databases"].items()},"mapping":mapping,"archives":rows,"dbpath":str(dbpath),"argv_review_only":commands,"pins":source_pins,"mongo_runtime":mongo_runtime,"natural_qa_environment_review_only":{"TEYVAT_NATURAL_QA":"1"},"status":"BYTE_COPY_VERIFIED_MONGO_NOT_RUN"}
    publish(folder,"plan.json",plan);return verify_plan(folder,snapshot)
def verify_plan(folder,snapshot):
    folder,p,sha=validate_ready(folder,"plan.json");v=verify_snapshot(snapshot);m=v["manifest"]
    require(set(p)=={"schema","restore_id","profile","snapshot_id","snapshot_manifest_sha256","source_port","destination_port","destination_roles","mapping","archives","dbpath","argv_review_only","pins","mongo_runtime","natural_qa_environment_review_only","status"} and p["status"]=="BYTE_COPY_VERIFIED_MONGO_NOT_RUN" and p["natural_qa_environment_review_only"]=={"TEYVAT_NATURAL_QA":"1"},"invalid restore plan schema")
    require(p["schema"]=="teyvat-save-restore-plan/v1" and p["restore_id"]==folder.name and RID.fullmatch(folder.name) and p["snapshot_manifest_sha256"]==v["manifest_sha256"] and p["snapshot_id"]==m["snapshot_id"] and p["profile"]==m["profile"] and p["pins"]==m["pins"] and p["mongo_runtime"]==m["source"]["mongo_runtime"],"restore plan provenance mismatch")
    require(p["source_port"]==m["source"]["port"] and valid_port(p["destination_port"])!=p["source_port"],"restore port alias")
    mapping={db:f"teyvat_qa_natural_{p['restore_id']}_{i}" for i,db in enumerate(sorted(m["archives"]))}
    require(p["mapping"]==mapping and p["destination_roles"]=={r:mapping[d] for r,d in m["source"]["databases"].items()} and not set(mapping)&set(mapping.values()),"restore namespace alias")
    require(p["dbpath"]==str(folder.parent/(folder.name+"-mongo-data")),"restore dbpath mismatch")
    dbpath=abs_path(p["dbpath"]);require(dbpath.is_dir() and dbpath.stat().st_mode&0o077==0,"isolated restore database directory missing or not private")
    require(p["archives"]==m["archives"],"restore archive map changed")
    expected={"READY","plan.json"};commands=[]
    for db,row in p["archives"].items():
        name=row["filename"];expected.add(name)
        require(file_hash(folder/name)=={k:row[k] for k in ("sha256","bytes")},"restore copy SHA mismatch")
        commands.append(["mongorestore","--host","127.0.0.1","--port",str(p["destination_port"]),"--gzip",f"--archive={folder/name}",f"--nsInclude={db}.*",f"--nsFrom={db}.*",f"--nsTo={mapping[db]}.*","--stopOnError"])
    require(p["argv_review_only"]==commands and {x.name for x in folder.iterdir()}==expected,"restore plan commands or files changed")
    return {"manifest_sha256":sha,"plan":p,"status":"BYTE_COPY_VERIFIED_MONGO_NOT_RUN"}
def fingerprint(export_root):
    root=abs_path(export_root);spec=loads(read_small(root/"inventory.json"),strict=True)
    require(set(spec)=={"schema","profile","port","roles","all_collections_asserted","quiescent_asserted","databases"} and spec["schema"]=="teyvat-save-export/v1" and spec["all_collections_asserted"] is True and spec["quiescent_asserted"] is True,"full export declaration required")
    profile=permanent_profile(spec["profile"]);port=valid_port(spec["port"]);roles=validate_db_roles(spec["roles"])
    require(set(spec["databases"])==set(roles.values()),"export database names mismatch")
    files={"inventory.json"};result={}
    for db,entries in spec["databases"].items():
        require(isinstance(entries,list) and entries,"empty export database")
        rows={};result[db]=rows
        for e in entries:
            require(set(e)=={"name","file","count","options","indexes"},"bad export entry")
            name=e["name"];fn=e["file"]
            require(isinstance(name,str) and COLL.fullmatch(name) and name not in rows,"bad/duplicate collection")
            require(isinstance(fn,str) and re.fullmatch(r"collection-[0-9]{1,8}\.jsonl",fn) and fn not in files,"unsafe/duplicate export filename")
            files.add(fn);require(type(e["count"]) is int and 0<=e["count"]<=MAX_INVENTORY_DOCS,"invalid declared count")
            require(isinstance(e["options"],dict) and isinstance(e["indexes"],list) and all(isinstance(i,dict) and isinstance(i.get("name"),str) and isinstance(i.get("key"),dict) for i in e["indexes"]),"missing database metadata")
            require(len({i["name"] for i in e["indexes"]})==len(e["indexes"]),"duplicate index names")
            fd,s=file_fd(root/fn);seen={};require(s.st_size<=MAX_ARCHIVE,"export too large")
            with os.fdopen(fd,"rb") as f:
                while (line:=f.readline(MAX_JSON+1)):
                    require(len(line)<=MAX_JSON and len(seen)<MAX_INVENTORY_DOCS,"document/count limit")
                    doc=loads(line,strict=True);require(isinstance(doc,dict) and "_id" in doc,"document _id missing")
                    # Canonical Extended JSON should wrap numeric types. Preserve field order and
                    # array order; sorted _id-hash order makes cursor ordering irrelevant.
                    identity=digest(canonical(doc["_id"],sort=False))
                    require(identity not in seen,"duplicate document identity")
                    seen[identity]=digest(canonical(doc,sort=False))
                require(stable(s,os.fstat(f.fileno())),"export changed during read")
            require(len(seen)==e["count"],"export count mismatch")
            h=hashlib.sha256()
            for ident,val in sorted(seen.items()):h.update(bytes.fromhex(ident));h.update(bytes.fromhex(val))
            # Preserve index key order, normalize only order among index documents.
            indexes=sorted([canonical(i,sort=False).decode("utf-8") for i in e["indexes"]])
            metadata=digest(canonical({"options":e["options"],"indexes":indexes},sort=False))
            rows[name]={"count":len(seen),"documents_sha256":h.hexdigest(),"metadata_sha256":metadata}
    require({p.name for p in root.iterdir()}==files,"export contains unknown files")
    inv={"schema":"teyvat-save-fingerprint/v1","profile":profile,"port":port,"roles":roles,"all_collections_asserted":True,"quiescent_asserted":True,"collections":result}
    return validate_inventory(inv)
def update_review(snapshot,restore_plan,restored_inventory,target_pins):
    v=verify_snapshot(snapshot);m=v["manifest"];p=verify_plan(restore_plan,snapshot)["plan"]
    require(m["source_inventory"] is not None,"update requires source semantic inventory from same quiescent backup")
    inv=js(restored_inventory);source_inventory_match(inv,m["profile"],p["destination_port"],p["destination_roles"])
    expected=m["source_inventory"]["collections"]
    natural=expected[PERMANENT_DB]
    require(natural.get("accounts",{}).get("count")==1 and natural.get("players",{}).get("count")==1,"permanent update requires exact single account/player inventory")
    require({old:inv["collections"][new] for old,new in p["mapping"].items()}==expected,"restored document/collection/index/options mismatch")
    validate_pins(target_pins);require(target_pins["resources"]==m["pins"]["resources"],"resource version changed; separate review required")
    return {"status":"FILE_EVIDENCE_MATCH_ONLY_NATIVE_AND_DB_PROVENANCE_REVIEW_REQUIRED","snapshot_manifest_sha256":v["manifest_sha256"],"restore_plan_sha256":verify_plan(restore_plan,snapshot)["manifest_sha256"],"source_commit":m["pins"]["commit"],"candidate_commit":target_pins["commit"],"collection_count":sum(len(x) for x in expected.values()),"no_auto_deploy":True,"original_backup_preserved":True}
def args_pins(a):
    return pins(a.base,a.base_sha,a.overlay,a.overlay_sha,a.resource,a.resource_sha,a.commit,a.kind)
def add_pins(p):
    for f in ("base","overlay","resource"):p.add_argument("--"+f,type=Path,required=True);p.add_argument("--"+f+"-sha",required=True)
    p.add_argument("--commit",required=True);p.add_argument("--kind",choices=("clean","experimental"),required=True)
def add_runtime(p):
    p.add_argument("--mongo-version",required=True)
    p.add_argument("--mongo-fcv",required=True)
    p.add_argument("--mongo-tools-version",required=True)
def args_runtime(a):
    return validate_runtime({"server_version":a.mongo_version,"fcv":a.mongo_fcv,"tools_version":a.mongo_tools_version})
def main():
    ap=argparse.ArgumentParser(description=__doc__);sp=ap.add_subparsers(dest="cmd",required=True)
    c=sp.add_parser("capture");c.add_argument("--root",type=Path,required=True);c.add_argument("--id",required=True);c.add_argument("--profile",required=True);c.add_argument("--config",type=Path,required=True);c.add_argument("--archive",action="append",required=True,help="DB=PATH; one whole archive per unique source DB");c.add_argument("--trigger",choices=("daily","session-end","update","manual"),required=True);c.add_argument("--confirm-closed",action="store_true");c.add_argument("--shutdown-log",type=Path,required=True);c.add_argument("--source-inventory",type=Path);add_pins(c);add_runtime(c)
    v=sp.add_parser("verify");v.add_argument("snapshot",type=Path)
    d=sp.add_parser("due");d.add_argument("--root",type=Path,required=True);d.add_argument("--profile",required=True);d.add_argument("--trigger",choices=("daily","session-end"),required=True)
    r=sp.add_parser("plan-restore");r.add_argument("snapshot",type=Path);r.add_argument("--root",type=Path,required=True);r.add_argument("--id",required=True);r.add_argument("--destination-port",type=int,required=True);r.add_argument("--protected-port",type=int,action="append",default=[]);add_pins(r);add_runtime(r)
    f=sp.add_parser("fingerprint");f.add_argument("export_root",type=Path);f.add_argument("--output",type=Path,required=True)
    u=sp.add_parser("update-review");u.add_argument("snapshot",type=Path);u.add_argument("restore_plan",type=Path);u.add_argument("restored_inventory",type=Path);add_pins(u)
    a=ap.parse_args()
    try:
        if a.cmd=="capture":
            arcs={}
            for v in a.archive:
                db,sep,path=v.partition("=");require(sep and db not in arcs,"invalid/repeated archive input");arcs[db]=Path(path)
            result=capture(a.root,a.id,a.profile,a.config,arcs,args_pins(a),a.trigger,a.confirm_closed,args_runtime(a),a.shutdown_log,a.source_inventory)
            result={"status":result["status"],"manifest_sha256":result["manifest_sha256"]}
        elif a.cmd=="verify":
            x=verify_snapshot(a.snapshot);result={"status":x["status"],"manifest_sha256":x["manifest_sha256"]}
        elif a.cmd=="due":result=backup_due(a.root,a.profile,a.trigger)
        elif a.cmd=="plan-restore":
            x=plan_restore(a.snapshot,a.root,a.id,a.destination_port,a.protected_port,args_pins(a),args_runtime(a));result={"status":x["status"],"manifest_sha256":x["manifest_sha256"],"review_plan":str(abs_path(a.root)/a.id/"plan.json")}
        elif a.cmd=="fingerprint":
            result=fingerprint(a.export_root);write_new(abs_path(a.output),canonical(result)+b"\n");result={"status":"FINGERPRINT_WRITTEN_PROVENANCE_UNVERIFIED","output_sha256":file_hash(a.output)["sha256"]}
        else:result=update_review(a.snapshot,a.restore_plan,a.restored_inventory,args_pins(a))
        print(json.dumps(result,indent=2));return 0
    except (GuardError,OSError,KeyError,TypeError,ValueError) as ex:
        # Don't print paths, config values, URIs or raw document data.
        print(json.dumps({"status":"BLOCKED","reason":str(ex) if isinstance(ex,GuardError) else type(ex).__name__}),file=sys.stderr)
        return 2
if __name__=="__main__":raise SystemExit(main())
