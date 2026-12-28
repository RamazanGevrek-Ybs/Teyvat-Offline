#!/usr/bin/env python3
"""Opt-in offline MongoDB save backup and isolated restore verification."""
import argparse
import datetime as dt
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import uuid
from urllib.parse import urlsplit

FORMAT = 1
SYSTEM_DBS = {"admin", "config", "local"}
NAME = re.compile(r"^[A-Za-z0-9_-]{1,40}$")
HEX = re.compile(r"^[a-f0-9]{64}$")


def require(condition, message):
    if not condition:
        raise ValueError(message)


def valid_port(port):
    require(type(port) is int and 1 <= port <= 65535, "invalid port")
    return port


def valid_db(name):
    require(isinstance(name, str) and NAME.fullmatch(name) and name.lower() not in SYSTEM_DBS,
            "unsupported database name")
    return name


def parse_local_uri(uri):
    require(isinstance(uri, str), "missing database URI")
    fields = urlsplit(uri)
    require(fields.scheme == "mongodb" and fields.hostname in ("127.0.0.1", "localhost") and
            fields.username is None and fields.password is None and fields.path in ("", "/") and
            not fields.query and not fields.fragment, "only unauthenticated loopback MongoDB is supported")
    return valid_port(fields.port if fields.port is not None else 27017)


def read_stores(config_file):
    cfg = json.loads(Path(config_file).read_text(encoding="utf-8"))
    version = cfg.get("version")
    require(type(version) is int and version > 0, "config schema version is missing")
    stores = {}
    for role in ("game", "server"):
        store = cfg["databaseInfo"][role]
        key = (parse_local_uri(store["connectionUri"]), valid_db(store["collection"]))
        stores.setdefault(key, []).append(role)
    return version, [{"port": port, "database": name, "roles": roles}
                     for (port, name), roles in stores.items()]


def sha256(path):
    with Path(path).open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()


def digest_bytes(data):
    return hashlib.sha256(data).hexdigest()


def sync_file(path):
    with path.open("rb") as f:
        os.fsync(f.fileno())


def sync_dir(path):
    fd = os.open(path, os.O_RDONLY | os.O_DIRECTORY)
    try:
        os.fsync(fd)
    finally:
        os.close(fd)


def local_client(port):
    try:
        from pymongo import MongoClient
    except ImportError as exc:
        raise ValueError("PyMongo is required for database content verification") from exc
    return MongoClient("127.0.0.1", valid_port(port), directConnection=True,
                       serverSelectionTimeoutMS=5000)


def json_digest(obj):
    from bson import json_util
    return digest_bytes(json_util.dumps(obj, json_options=json_util.CANONICAL_JSON_OPTIONS,
                                        sort_keys=True, separators=(",", ":")).encode("utf-8"))


def snapshot(client, db_name):
    """Hash each collection's raw BSON in _id order and index/options metadata."""
    from bson.codec_options import CodecOptions
    from bson.raw_bson import RawBSONDocument
    require(db_name in client.list_database_names(), "source/test database does not exist")
    db = client[db_name]
    contents = {}
    for info in sorted(db.list_collections(), key=lambda item: item["name"]):
        name = info["name"]
        require(info["type"] == "collection" and not name.startswith("system."),
                "non-standard collection/view requires a separate backup procedure")
        metadata = []
        for index in sorted(db[name].list_indexes(), key=lambda item: item["name"]):
            index = dict(index)
            index.pop("ns", None)
            # Preserve compound index key order despite canonical JSON key sorting.
            index["key"] = list(index["key"].items())
            metadata.append(index)
        raw = db.get_collection(name, codec_options=CodecOptions(document_class=RawBSONDocument))
        h = hashlib.sha256()
        count = 0
        for doc in raw.find({}).sort("_id", 1):
            h.update(doc.raw)
            count += 1
        contents[name] = {"documents": count, "bson_sha256": h.hexdigest(),
                          "indexes_sha256": json_digest(metadata),
                          "options_sha256": json_digest(info.get("options", {}))}
    require(contents, "database has no collections")
    return contents


def run_tool(name, *args):
    executable = shutil.which(name)
    require(executable, f"required tool not found: {name}")
    subprocess.run([executable, *map(str, args)], check=True)


def archive_name(index):
    return f"store-{index:02d}.archive.gz"


def manifest_sha(directory):
    return sha256(Path(directory) / "manifest.json")


def backup(config, output, release, confirmed_stopped):
    require(confirmed_stopped, "stop Grasscutter cleanly and use --confirm-stopped")
    require(isinstance(release, str) and re.fullmatch(r"[A-Za-z0-9_.-]{1,80}", release),
            "invalid release identifier")
    config_version, entries = read_stores(config)
    root = Path(output)
    # An existing output, even incomplete, is never overwritten.
    root.mkdir(mode=0o700)
    manifest = {"format": FORMAT, "release": release, "config_version": config_version,
                "created_utc": dt.datetime.now(dt.timezone.utc).isoformat(), "stores": []}
    for index, source in enumerate(entries):
        with local_client(source["port"]) as client:
            mongo_version = client.server_info()["version"]
            before = snapshot(client, source["database"])
            archive = root / archive_name(index)
            run_tool("mongodump", "--host=127.0.0.1", f"--port={source['port']}",
                     f"--db={source['database']}", f"--archive={archive}", "--gzip")
            after = snapshot(client, source["database"])
            require(before == after, "source changed during backup; do not use this incomplete backup")
            require(archive.is_file() and archive.stat().st_size > 0, "archive missing or empty")
            sync_file(archive)
            manifest["stores"].append({**source, "file": archive.name,
                                       "size": archive.stat().st_size, "sha256": sha256(archive),
                                       "mongo_version": mongo_version, "collections": before})
    # The manifest is written last, and its absence means the backup is incomplete.
    with (root / "manifest.json").open("x", encoding="utf-8") as f:
        json.dump(manifest, f, ensure_ascii=False, sort_keys=True, indent=2)
        f.write("\n")
        f.flush()
        os.fsync(f.fileno())
    sync_dir(root)
    sync_dir(root.parent)
    verify(root)
    return manifest_sha(root)


def verify(directory, expected_manifest=None):
    root = Path(directory)
    path = root / "manifest.json"
    require(root.is_dir() and not root.is_symlink() and path.is_file() and not path.is_symlink(),
            "completed backup manifest not found")
    if expected_manifest is not None:
        require(HEX.fullmatch(expected_manifest) and sha256(path) == expected_manifest,
                "manifest SHA256 mismatch")
    data = json.loads(path.read_text(encoding="utf-8"))
    require(type(data["format"]) is int and data["format"] == FORMAT and
            type(data["config_version"]) is int and data["config_version"] > 0,
            "unsupported backup format")
    require(isinstance(data["release"], str) and
            re.fullmatch(r"[A-Za-z0-9_.-]{1,80}", data["release"]), "invalid recorded release")
    entries = data["stores"]
    require(isinstance(entries, list) and 1 <= len(entries) <= 2, "invalid store list")
    keys, roles = set(), []
    for index, entry in enumerate(entries):
        key = (valid_port(entry["port"]), valid_db(entry["database"]))
        require(key not in keys, "duplicate source store")
        keys.add(key)
        require(isinstance(entry["roles"], list) and entry["roles"] and
                all(r in ("game", "server") for r in entry["roles"]), "invalid source store roles")
        roles.extend(entry["roles"])
        require(entry["file"] == archive_name(index), "unexpected archive filename")
        archive = root / entry["file"]
        require(archive.is_file() and not archive.is_symlink(), "archive missing or symbolic link")
        require(type(entry["size"]) is int and entry["size"] > 0 and
                archive.stat().st_size == entry["size"], "archive size mismatch")
        require(isinstance(entry["sha256"], str) and HEX.fullmatch(entry["sha256"]) and
                sha256(archive) == entry["sha256"], "archive SHA256 mismatch")
        require(isinstance(entry["mongo_version"], str) and entry["mongo_version"],
                "missing MongoDB version")
        require(isinstance(entry["collections"], dict) and entry["collections"],
                "collection manifest empty")
        for name, proof in entry["collections"].items():
            require(isinstance(name, str) and name and isinstance(proof, dict),
                    "invalid collection manifest")
            require(type(proof["documents"]) is int and proof["documents"] >= 0,
                    "invalid document count")
            for field in ("bson_sha256", "indexes_sha256", "options_sha256"):
                require(isinstance(proof[field], str) and HEX.fullmatch(proof[field]),
                        "invalid collection hash")
    require(sorted(roles) == ["game", "server"], "source roles missing or duplicated")
    return data


def restore_test(directory, test_port, expected_release, expected_manifest):
    """Never restore into live source namespaces or use --drop."""
    require(isinstance(expected_manifest, str) and HEX.fullmatch(expected_manifest),
            "restore-test requires an independently recorded manifest SHA256")
    data = verify(directory, expected_manifest)
    require(data["release"] == expected_release, "release mismatch; test the recorded release first")
    valid_port(test_port)
    require(test_port >= 1024 and test_port != 27017 and
            test_port not in {s["port"] for s in data["stores"]},
            "test port must differ from default and all source ports")
    with local_client(test_port) as client:
        # A fresh isolated mongod only: refuse any existing user database.
        require(set(client.list_database_names()) <= SYSTEM_DBS, "test MongoDB is not empty")
        version = client.server_info()["version"]
        require(all(s["mongo_version"] == version for s in data["stores"]),
                "MongoDB version differs; exact-version restore verification required")
        nonce = uuid.uuid4().hex[:12]
        results = []
        for index, entry in enumerate(data["stores"]):
            target = f"teyvat_restore_test_{nonce}_{index}"
            require(target not in client.list_database_names(), "test namespace already exists")
            source = entry["database"]
            archive = Path(directory) / entry["file"]
            run_tool("mongorestore", "--host=127.0.0.1", f"--port={test_port}",
                     f"--archive={archive}", "--gzip", f"--nsInclude={source}.*",
                     f"--nsFrom={source}.*", f"--nsTo={target}.*", "--stopOnError")
            require(snapshot(client, target) == entry["collections"],
                    "restored collection content/index/options mismatch")
            results.append({"source_roles": entry["roles"], "target": target,
                            "collections": len(entry["collections"]),
                            "documents": sum(c["documents"] for c in entry["collections"].values())})
    return results


def main(argv=None):
    os.umask(0o077)
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="action", required=True)
    p = sub.add_parser("backup")
    p.add_argument("--config", required=True)
    p.add_argument("--output", required=True)
    p.add_argument("--release", required=True)
    p.add_argument("--confirm-stopped", action="store_true")
    p = sub.add_parser("verify")
    p.add_argument("backup")
    p.add_argument("--manifest-sha256")
    p = sub.add_parser("restore-test")
    p.add_argument("backup")
    p.add_argument("--test-port", type=int, required=True)
    p.add_argument("--expect-release", required=True)
    p.add_argument("--manifest-sha256", required=True)
    args = parser.parse_args(argv)
    try:
        if args.action == "backup":
            proof = backup(args.config, args.output, args.release, args.confirm_stopped)
            print(f"Backup complete. Manifest SHA256: {proof}")
        elif args.action == "verify":
            verify(args.backup, args.manifest_sha256)
            print(f"Archive verification passed. Manifest SHA256: {manifest_sha(args.backup)}")
        else:
            outcome = restore_test(args.backup, args.test_port, args.expect_release,
                                   args.manifest_sha256)
            print(json.dumps({"isolated_restore_verified": outcome}, indent=2))
    except (OSError, ValueError, KeyError, TypeError, subprocess.SubprocessError) as exc:
        print(f"Save safety check failed: {exc}", file=sys.stderr)
        return 1
    except Exception as exc:
        # Driver errors remain failures, never a success exit status.
        print(f"Save safety check failed ({type(exc).__name__}): {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
