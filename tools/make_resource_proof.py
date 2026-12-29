#!/usr/bin/env python3
"""One-off read-only resource inventory; writes only a new explicitly requested manifest."""
import argparse, hashlib, os, tarfile
from pathlib import PurePosixPath
from pathlib import Path
import save_guard as g
from permanent_supervisor import CRITICAL,PACK_COMMIT,inside,resource_hash
def build(resources,archive_sha=None):
    root=g.abs_path(resources);g.require(root.is_dir(),"resource root required")
    critical={name:resource_hash(inside(root,name)) for name in sorted(CRITICAL)}
    if archive_sha is not None:
        g.valid_hash(archive_sha)
        setup={"kind":"verified_archive_sha256","sha256":archive_sha};files={}
    else:
        files={}
        for d,dirs,names in os.walk(root,followlinks=False):
            for name in dirs:g.require(not (Path(d)/name).is_symlink(),"symlink in resource tree")
            for name in names:
                p=Path(d)/name;g.require(not p.is_symlink() and p.is_file(),"nonregular resource file")
                files[p.relative_to(root).as_posix()]=resource_hash(p)
        g.require(all(files.get(k)==v for k,v in critical.items()),"resource tree changed while reading")
        setup={"kind":"tree_manifest_sha256","sha256":g.digest(g.canonical(files))}
    return {"schema":"teyvat-resource-proof/v1","resource_pack_commit":PACK_COMMIT,"setup":setup,"critical":critical,"files":files}
def archive_tree(resources,archive,expected_sha,prefix):
    root=g.abs_path(resources);archive=g.abs_path(archive)
    g.pin(archive,expected_sha)
    stem=PurePosixPath(prefix)
    g.require(not stem.is_absolute() and ".." not in stem.parts and stem.parts,"relative archive prefix required")
    files={}
    with tarfile.open(archive,mode="r|*") as tar:
        for member in tar:
            name=PurePosixPath(member.name)
            g.require(not name.is_absolute() and ".." not in name.parts,"unsafe archive member")
            if not name.is_relative_to(stem):continue
            rel=name.relative_to(stem).as_posix()
            if member.isdir():continue
            g.require(member.isfile() and rel!="." and rel not in files and 0<=member.size<=g.MAX_ARCHIVE,"unsupported/duplicate archive member")
            f=tar.extractfile(member);g.require(f is not None,"archive member unreadable")
            h=hashlib.sha256();size=0
            for chunk in iter(lambda:f.read(g.CHUNK),b""):size+=len(chunk);h.update(chunk)
            g.require(size==member.size,"archive member length mismatch");files[rel]=h.hexdigest()
    g.pin(archive,expected_sha)
    critical={key:resource_hash(inside(root,key)) for key in sorted(CRITICAL)}
    g.require(all(files.get(k)==v for k,v in critical.items()),"archive critical inputs differ from installed files")
    return {"schema":"teyvat-resource-proof/v1","resource_pack_commit":PACK_COMMIT,"setup":{"kind":"tree_manifest_sha256","sha256":g.digest(g.canonical(files))},"source_archive_sha256":expected_sha,"critical":critical,"files":files}
def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("resources",type=Path);p.add_argument("--output",type=Path,required=True)
    group=p.add_mutually_exclusive_group(required=True);group.add_argument("--verified-archive-sha");group.add_argument("--full-tree",action="store_true");group.add_argument("--archive-tree",type=Path);p.add_argument("--expected-archive-sha");p.add_argument("--archive-prefix")
    a=p.parse_args();m=archive_tree(a.resources,a.archive_tree,a.expected_archive_sha,a.archive_prefix) if a.archive_tree is not None else build(a.resources,a.verified_archive_sha);out=g.abs_path(a.output);g.require(not out.is_relative_to(g.abs_path(a.resources)),"never write into resource tree");g.write_new(out,g.canonical(m)+b"\n");g.fsync_dir(out.parent)
    print("Resource proof created; setup provenance is operator verified, files:",len(m["files"]))
if __name__=="__main__":main()
