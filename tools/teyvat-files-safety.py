#!/usr/bin/env python3
"""Private offline server-file checkpoint and non-active restore candidate."""
import argparse
import datetime as dt
import hashlib
import importlib.util
import json
import os
from pathlib import Path, PurePosixPath
import re
import shutil
import stat
import sys

FORMAT = 1
TREES = {"data", "config", "rewards", "plugins", "keys", "lua", "webstatic",
         "language", "languages"}
ROOT_FILES = {"config.json", "ServerStart.sh", "ServerStart.cmd", "ServerUpdate.sh",
              "ServerUpdate.cmd", "start.sh", "README.md", "RELEASE-NOTES.md",
              "keystore.p12", ".update/release-tag", ".update/data.sha256"}
JAR = re.compile(r"grasscutter-[A-Za-z0-9_.-]+\.jar\Z")
RELEASE = re.compile(r"[A-Za-z0-9_.-]{1,80}\Z")
HEX = re.compile(r"[a-f0-9]{64}\Z")
DEFAULT_MAX = 4 * 1024**3
RESERVE = 32 * 1024**2


def require(condition, message):
    if not condition:
        raise ValueError(message)


def now():
    return dt.datetime.now(dt.timezone.utc).isoformat()


def safe_parts(rel):
    require(isinstance(rel, str) and rel and not rel.startswith("/") and
            "\\" not in rel and all(ord(c) >= 32 and ord(c) != 127 for c in rel),
            "invalid relative path")
    parts = rel.split("/")
    require(not any(p in ("", ".", "..", ".git", ".svn") for p in parts), "unsafe path component")
    require(PurePosixPath(rel).as_posix() == rel, "noncanonical relative path")
    return parts


def file_allowed(rel, jar):
    parts = safe_parts(rel)
    return rel == jar or rel in ROOT_FILES or (len(parts) >= 2 and parts[0] in TREES)


def dir_allowed(rel):
    parts = safe_parts(rel)
    return parts[0] in TREES or rel == ".update"


def root_directory(path):
    candidate = Path(path)
    require(candidate.is_dir() and not candidate.is_symlink(), "expected real directory")
    return candidate.resolve()


def git_marker(path):
    marker = path / ".git"
    # Actual Git worktrees use a gitdir file or populated Git directory.
    # Ignore empty protected placeholders used by some cloud sandbox mounts.
    return (marker.is_symlink() or marker.is_file() or
            (marker.is_dir() and any(marker.iterdir())))


def new_private_directory(path, forbidden):
    proposed = Path(path)
    require(proposed.parent.is_dir(), "output parent does not exist")
    parent = proposed.parent.resolve()
    dest = parent / proposed.name
    require(all(dest != p and p not in dest.parents and dest not in p.parents
                for p in forbidden), "output must be separate from source and backup")
    require(not any(git_marker(p) for p in (parent, *parent.parents)),
            "private backup cannot be inside a Git worktree")
    dest.mkdir(mode=0o700)  # exclusive; existing destinations are never overwritten
    dest.chmod(0o700)
    return dest


def actual_stat(path):
    info = path.lstat()
    require(not stat.S_ISLNK(info.st_mode), "symlink in selected files")
    return info


def optional_file(root, rel):
    path = root / rel
    try:
        parent = path.parent
        while parent != root:
            info = actual_stat(parent)
            require(stat.S_ISDIR(info.st_mode), "non-directory in selected file path")
            parent = parent.parent
        info = actual_stat(path)
    except FileNotFoundError:
        return False
    require(stat.S_ISREG(info.st_mode) and info.st_nlink == 1, "nonregular or hardlinked selected file")
    return True


def scan_all(root, prefix=""):
    """Enumerate an allowlisted directory tree or an entire disposable payload."""
    files, dirs = set(), set()
    start = root / prefix
    if prefix:
        info = actual_stat(start)
        require(stat.S_ISDIR(info.st_mode), "selected tree is not a directory")
        dirs.add(prefix)
    for entry in sorted(start.iterdir(), key=lambda p: p.name):
        rel = entry.relative_to(root).as_posix()
        safe_parts(rel)
        info = actual_stat(entry)
        if stat.S_ISDIR(info.st_mode):
            f, d = scan_all(root, rel)
            files.update(f)
            dirs.update(d)
        else:
            require(stat.S_ISREG(info.st_mode) and info.st_nlink == 1,
                    "nonregular or hardlinked selected file")
            files.add(rel)
    return files, dirs


def selected_paths(root, jar):
    require(isinstance(jar, str) and JAR.fullmatch(jar), "select the exact Grasscutter jar filename")
    files = {p for p in ROOT_FILES | {jar} if optional_file(root, p)}
    require({jar, "config.json"} <= files, "selected jar and config.json are required")
    dirs = {".update"} if any(p.startswith(".update/") for p in files) else set()
    for tree in sorted(TREES):
        path = root / tree
        if path.exists() or path.is_symlink():
            f, d = scan_all(root, tree)
            files.update(f)
            dirs.update(d)
    return files, dirs


def check_installed_release(root, release):
    if optional_file(root, ".update/release-tag"):
        source, _ = open_regular(root, ".update/release-tag")
        with source:
            recorded = source.read(1024).decode("utf-8").strip()
        require(recorded == release, "installed release tag differs from requested release")


def open_regular(root, rel):
    """No-follow directory traversal; do not follow file or parent symlinks."""
    parts = safe_parts(rel)
    fd = os.open(root, os.O_RDONLY | os.O_DIRECTORY | os.O_NOFOLLOW)
    try:
        for part in parts[:-1]:
            next_fd = os.open(part, os.O_RDONLY | os.O_DIRECTORY | os.O_NOFOLLOW, dir_fd=fd)
            os.close(fd)
            fd = next_fd
        file_fd = os.open(parts[-1], os.O_RDONLY | os.O_NOFOLLOW | os.O_NONBLOCK, dir_fd=fd)
        info = os.fstat(file_fd)
        if not stat.S_ISREG(info.st_mode) or info.st_nlink != 1:
            os.close(file_fd)
            raise ValueError("nonregular or hardlinked selected file")
        return os.fdopen(file_fd, "rb"), info
    finally:
        os.close(fd)


def file_proof(root, rel, destination=None, max_bytes=None):
    source, first = open_regular(root, rel)
    try:
        require(max_bytes is None or first.st_size <= max_bytes, "file exceeds remaining byte limit")
        digest = hashlib.sha256()
        total = 0
        if destination is not None:
            output = os.fdopen(os.open(destination, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600), "wb")
        else:
            output = None
        try:
            while chunk := source.read(1024 * 1024):
                total += len(chunk)
                require(max_bytes is None or total <= max_bytes, "file exceeded remaining byte limit")
                digest.update(chunk)
                if output is not None:
                    output.write(chunk)
            if output is not None:
                output.flush()
                os.fsync(output.fileno())
                destination.chmod(0o600)
        finally:
            if output is not None:
                output.close()
        last = os.fstat(source.fileno())
        require((first.st_dev, first.st_ino, first.st_size, first.st_mtime_ns, first.st_ctime_ns) ==
                (last.st_dev, last.st_ino, last.st_size, last.st_mtime_ns, last.st_ctime_ns) and
                total == first.st_size, "source changed during read")
        return {"bytes": total, "sha256": digest.hexdigest(),
                "owner_executable": bool(first.st_mode & stat.S_IXUSR)}
    finally:
        source.close()


def config_schema(root):
    source, _ = open_regular(root, "config.json")
    try:
        cfg = json.load(source)
        require(isinstance(cfg, dict) and type(cfg.get("version")) is int and cfg["version"] > 0,
                "missing config schema")
        structure = cfg.get("folderStructure", {})
        require(isinstance(structure, dict), "invalid folder structure")
        for key in ("data", "plugins"):
            value = structure.get(key, f"./{key}/")
            require(isinstance(value, str) and value in (key, f"{key}/", f"./{key}", f"./{key}/"),
                    "custom data/plugins path needs separate audited backup")
        require(structure.get("scripts", "resources:Scripts/") == "resources:Scripts/",
                "custom scripts path needs separate audited backup")
        http = cfg.get("server", {}).get("http", {})
        encryption = http.get("encryption", {})
        require(encryption.get("keystore", "./keystore.p12") in ("keystore.p12", "./keystore.p12"),
                "custom keystore path needs separate audited backup")
        if encryption.get("useEncryption"):
            require(optional_file(root, "keystore.p12"), "enabled TLS keystore missing")
        return cfg["version"]
    except (json.JSONDecodeError, AttributeError, TypeError, UnicodeDecodeError):
        raise ValueError("invalid config.json structure") from None
    finally:
        source.close()


def inventory(root, jar, limit):
    files, dirs = selected_paths(root, jar)
    result = {}
    remaining = limit
    for rel in sorted(files):
        proof = file_proof(root, rel, max_bytes=remaining)
        result[rel] = proof
        remaining -= proof["bytes"]
    return result, sorted(dirs)


def sync_dir(path):
    fd = os.open(path, os.O_DIRECTORY | os.O_RDONLY)
    try:
        os.fsync(fd)
    finally:
        os.close(fd)


def write_json_last(path, data):
    with os.fdopen(os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600),
                   "w", encoding="utf-8") as output:
        json.dump(data, output, ensure_ascii=False, sort_keys=True, indent=2)
        output.write("\n")
        output.flush()
        os.fsync(output.fileno())
    path.chmod(0o600)
    sync_dir(path.parent)


def manifest_hash(root):
    return file_proof(root, "manifest.json")["sha256"]


def checkpoint(source, output, jar, release, stopped, max_bytes=DEFAULT_MAX):
    require(stopped, "cleanly stop Grasscutter and all file writers; use --confirm-stopped")
    require(isinstance(release, str) and RELEASE.fullmatch(release), "invalid release")
    require(type(max_bytes) is int and max_bytes > 0, "invalid byte limit")
    src = root_directory(source)
    started = now()
    version = config_schema(src)
    check_installed_release(src, release)
    before, dirs = inventory(src, jar, max_bytes)
    total = sum(p["bytes"] for p in before.values())
    require(shutil.disk_usage(Path(output).parent).free >= total + RESERVE, "insufficient free disk")
    out = new_private_directory(output, [src])
    payload = out / "files"
    payload.mkdir(mode=0o700)
    for directory in dirs:
        (payload / directory).mkdir(mode=0o700, parents=True, exist_ok=True)
    for rel, proof in before.items():
        copied = file_proof(src, rel, payload / rel, max_bytes=proof["bytes"])
        require(copied == proof, "source changed during backup")
    require(inventory(src, jar, max_bytes) == (before, dirs) and config_schema(src) == version,
            "source changed during backup; incomplete backup is not usable")
    for directory in reversed(dirs):
        sync_dir(payload / directory)
    sync_dir(payload)
    manifest = {"format": FORMAT, "release": release, "config_version": version,
                "jar": jar, "started_utc": started, "completed_utc": now(),
                "files": before, "directories": dirs, "total_bytes": total}
    write_json_last(out / "manifest.json", manifest)
    sync_dir(out.parent)
    verify(out)
    return manifest_hash(out)


def verify(root, expected_sha=None):
    base = root_directory(root)
    require(not (base.stat().st_mode & 0o077) and
            not (actual_stat(base / "manifest.json").st_mode & 0o077),
            "backup directory/manifest must have private permissions")
    if expected_sha is not None:
        require(isinstance(expected_sha, str) and HEX.fullmatch(expected_sha) and
                manifest_hash(base) == expected_sha, "manifest SHA256 mismatch")
    source, _ = open_regular(base, "manifest.json")
    with source:
        data = json.load(source)
    require(type(data["format"]) is int and data["format"] == FORMAT and
            type(data["config_version"]) is int and data["config_version"] > 0,
            "unsupported file checkpoint")
    jar = data["jar"]
    require(isinstance(jar, str) and JAR.fullmatch(jar) and
            isinstance(data["release"], str) and RELEASE.fullmatch(data["release"]), "invalid release/jar")
    files, dirs = data["files"], data["directories"]
    require(isinstance(files, dict) and {jar, "config.json"} <= files.keys() and
            isinstance(dirs, list) and len(set(dirs)) == len(dirs), "invalid inventory")
    require(all(file_allowed(rel, jar) for rel in files) and all(dir_allowed(rel) for rel in dirs),
            "manifest contains path outside allowlist")
    payload = base / "files"
    require(payload.is_dir() and not payload.is_symlink(), "missing payload directory")
    actual_files, actual_dirs = scan_all(payload)
    require(not (payload.stat().st_mode & 0o077) and
            all(not ((payload / d).stat().st_mode & 0o077) for d in actual_dirs) and
            all(not ((payload / f).stat().st_mode & 0o077) for f in actual_files),
            "payload directories/files must have private permissions")
    require(actual_files == set(files) and actual_dirs == set(dirs), "payload inventory mismatch")
    expected_total = 0
    for rel, expected in files.items():
        require(type(expected["bytes"]) is int and expected["bytes"] >= 0 and
                isinstance(expected["sha256"], str) and HEX.fullmatch(expected["sha256"]) and
                type(expected["owner_executable"]) is bool, "invalid file proof")
        actual = file_proof(payload, rel, max_bytes=expected["bytes"])
        require(actual["bytes"] == expected["bytes"] and actual["sha256"] == expected["sha256"] and
                not actual["owner_executable"], "payload content or inactive mode mismatch")
        expected_total += expected["bytes"]
    require(type(data["total_bytes"]) is int and data["total_bytes"] == expected_total and
            config_schema(payload) == data["config_version"], "manifest totals/config mismatch")
    check_installed_release(payload, data["release"])
    return data


def restore_candidate(backup, candidate, expected_sha, expected_release):
    require(isinstance(expected_sha, str) and HEX.fullmatch(expected_sha), "recorded manifest SHA required")
    base = root_directory(backup)
    data = verify(base, expected_sha)
    require(data["release"] == expected_release, "release mismatch")
    source = base / "files"
    require(shutil.disk_usage(Path(candidate).parent).free >= data["total_bytes"] + RESERVE,
            "insufficient free disk")
    out = new_private_directory(candidate, [base])
    # Staging layout: no runnable install at candidate root, no executable permissions,
    # and unchanged private config is a review artifact, NOT safe to start as-is.
    payload = out / "files"
    payload.mkdir(mode=0o700)
    for directory in sorted(data["directories"]):
        (payload / directory).mkdir(mode=0o700, parents=True, exist_ok=True)
    for rel, proof in data["files"].items():
        actual = file_proof(source, rel, payload / rel, max_bytes=proof["bytes"])
        require(actual["bytes"] == proof["bytes"] and actual["sha256"] == proof["sha256"],
                "backup changed during candidate restore")
    require(scan_all(payload) == (set(data["files"]), set(data["directories"])),
            "candidate inventory mismatch")
    for rel, proof in data["files"].items():
        actual = file_proof(payload, rel, max_bytes=proof["bytes"])
        require(actual["bytes"] == proof["bytes"] and actual["sha256"] == proof["sha256"] and
                not actual["owner_executable"], "candidate verification failed")
    for directory in reversed(sorted(data["directories"])):
        sync_dir(payload / directory)
    sync_dir(payload)
    receipt = {"format": FORMAT, "release": expected_release, "manifest_sha256": expected_sha,
               "completed_utc": now(), "files": len(data["files"]),
               "total_bytes": data["total_bytes"], "status": "verified-not-activated"}
    write_json_last(out / "restore-receipt.json", receipt)
    sync_dir(out.parent)
    return receipt


def verify_pair(files_backup, files_sha, mongo_backup, mongo_sha, stopped):
    require(stopped, "confirm both checkpoints were taken in the same uninterrupted stopped window")
    require(isinstance(files_sha, str) and HEX.fullmatch(files_sha) and
            isinstance(mongo_sha, str) and HEX.fullmatch(mongo_sha), "both recorded manifest hashes required")
    files = verify(files_backup, files_sha)
    mongo_script = Path(__file__).with_name("teyvat-save-safety.py")
    spec = importlib.util.spec_from_file_location("mongo_save_safety", mongo_script)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    mongo = module.verify(mongo_backup, mongo_sha)
    mongo_root = root_directory(mongo_backup)
    require(not (mongo_root.stat().st_mode & 0o077) and
            all(not (actual_stat(mongo_root / rel).st_mode & 0o077)
                for rel in ["manifest.json", *[e["file"] for e in mongo["stores"]]]),
            "Mongo checkpoint directory and archives must have private permissions")
    config_version, stores = module.read_stores(Path(files_backup) / "files" / "config.json")
    def store_keys(entries):
        return {(e["port"], e["database"], tuple(sorted(e["roles"]))) for e in entries}
    require(files["release"] == mongo["release"] and files["config_version"] == mongo["config_version"] ==
            config_version and store_keys(stores) == store_keys(mongo["stores"]),
            "checkpoint pair release, schema or database roles mismatch")
    return {"release": files["release"], "config_version": config_version,
            "files_manifest_sha256": files_sha, "mongo_manifest_sha256": mongo_sha,
            "status": "pair-consistent-operator-confirmed-stop-not-activated"}


def main(argv=None):
    os.umask(0o077)
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="action", required=True)
    p = sub.add_parser("checkpoint")
    p.add_argument("--server-dir", required=True)
    p.add_argument("--output", required=True)
    p.add_argument("--jar", required=True)
    p.add_argument("--release", required=True)
    p.add_argument("--confirm-stopped", action="store_true")
    p.add_argument("--max-bytes", type=int, default=DEFAULT_MAX)
    p = sub.add_parser("verify")
    p.add_argument("backup")
    p.add_argument("--manifest-sha256")
    p = sub.add_parser("restore-candidate")
    p.add_argument("backup")
    p.add_argument("--output", required=True)
    p.add_argument("--manifest-sha256", required=True)
    p.add_argument("--expect-release", required=True)
    p = sub.add_parser("verify-pair")
    p.add_argument("--files-backup", required=True)
    p.add_argument("--files-manifest-sha256", required=True)
    p.add_argument("--mongo-backup", required=True)
    p.add_argument("--mongo-manifest-sha256", required=True)
    p.add_argument("--confirm-same-stop", action="store_true")
    args = parser.parse_args(argv)
    try:
        if args.action == "checkpoint":
            proof = checkpoint(args.server_dir, args.output, args.jar, args.release,
                               args.confirm_stopped, args.max_bytes)
            print(f"Private file checkpoint complete. Manifest SHA256: {proof}")
        elif args.action == "verify":
            verify(args.backup, args.manifest_sha256)
            print(f"File integrity verified. Manifest SHA256: {manifest_hash(root_directory(args.backup))}")
        elif args.action == "restore-candidate":
            print(json.dumps(restore_candidate(args.backup, args.output, args.manifest_sha256,
                                              args.expect_release), indent=2))
        else:
            print(json.dumps(verify_pair(args.files_backup, args.files_manifest_sha256,
                                        args.mongo_backup, args.mongo_manifest_sha256,
                                        args.confirm_same_stop), indent=2))
    except (OSError, KeyError, ValueError, TypeError, AttributeError) as exc:
        # Errors contain paths/type messages at most, never config contents.
        print(f"File checkpoint failed: {type(exc).__name__}: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
