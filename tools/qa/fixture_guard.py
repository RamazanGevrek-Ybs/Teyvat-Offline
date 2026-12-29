#!/usr/bin/env python3
"""QA-01: read-only synthetic fixture verification; never connects to MongoDB."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import stat
import sys

MAX_MANIFEST = 16 * 1024
MAX_PAYLOAD = 64 * 1024 * 1024
MANIFEST_KEYS = {
    "schema", "origin", "client_version", "fixture_id",
    "source_namespace", "payload", "bytes", "sha256",
}
HEX32 = re.compile(r"[0-9a-f]{32}")
HEX64 = re.compile(r"[0-9a-f]{64}")


class Denied(ValueError):
    """A preflight check failed; do not continue to any restore."""


def fail(condition, message):
    if not condition:
        raise Denied(message)


def strict_json(pairs):
    values = {}
    for k, v in pairs:
        fail(k not in values, f"duplicate manifest key: {k}")
        values[k] = v
    return values


def token(value, regex):
    return isinstance(value, str) and regex.fullmatch(value) is not None


def open_regular_at(dir_fd, name):
    # Linux/POSIX only. Reject links, FIFOs and non-regular files, including
    # replacement between lstat/open. O_NONBLOCK avoids opening a FIFO blocking.
    fd = os.open(name, os.O_RDONLY | os.O_NOFOLLOW | os.O_NONBLOCK, dir_fd=dir_fd)
    try:
        fail(stat.S_ISREG(os.fstat(fd).st_mode), "fixture entry is not a regular file")
        return os.fdopen(fd, "rb")
    except BaseException:
        os.close(fd)
        raise


def plan(fixture_dir, run_id, target_namespace, host, port):
    """Verifies manifest/bytes and returns a read-only plan, not restore approval."""
    fail(token(run_id, HEX32), "invalid run ID (expected 32 lowercase hex)")
    fail(target_namespace == f"teyvat_qa_run_{run_id}", "target namespace denied")
    fail(host == "127.0.0.1", "only literal IPv4 loopback is accepted")
    fail(type(port) is int and 37000 <= port <= 37999,
         "dedicated disposable QA port required (37000-37999)")
    # Do not automatically create or follow a final fixture-directory symlink.
    dir_fd = os.open(Path(fixture_dir), os.O_RDONLY | os.O_DIRECTORY | os.O_NOFOLLOW)
    try:
        with open_regular_at(dir_fd, "manifest.json") as f:
            raw = f.read(MAX_MANIFEST + 1)
        fail(len(raw) <= MAX_MANIFEST, "manifest too large")
        doc = json.loads(raw, object_pairs_hook=strict_json)
        fail(isinstance(doc, dict) and set(doc) == MANIFEST_KEYS,
             "unexpected or missing manifest fields")
        fail(type(doc["schema"]) is int and doc["schema"] == 1, "unknown manifest schema")
        fail(doc["origin"] == "synthetic-test-only", "non-synthetic fixture denied")
        fail(doc["client_version"] == "7.3.0", "client version mismatch")
        fixture_id = doc["fixture_id"]
        fail(token(fixture_id, HEX32), "invalid fixture ID")
        fail(run_id != fixture_id, "run ID must differ from fixture ID")
        fail(doc["source_namespace"] == f"teyvat_qa_fixture_{fixture_id}", "source namespace denied")
        fail(doc["payload"] == "fixture.archive.gz", "unexpected payload path")
        fail(type(doc["bytes"]) is int and 0 < doc["bytes"] <= MAX_PAYLOAD, "invalid payload size")
        fail(token(doc["sha256"], HEX64), "invalid SHA-256")

        with open_regular_at(dir_fd, doc["payload"]) as f:
            before = os.fstat(f.fileno())
            fail(before.st_size == doc["bytes"], "payload size mismatch")
            digest = hashlib.sha256()
            count = 0
            for chunk in iter(lambda: f.read(65536), b""):
                count += len(chunk)
                fail(count <= doc["bytes"], "payload grew during validation")
                digest.update(chunk)
            after = os.fstat(f.fileno())
            fail((before.st_size, before.st_mtime_ns, before.st_ctime_ns) ==
                 (after.st_size, after.st_mtime_ns, after.st_ctime_ns),
                 "payload changed during validation")
            fail(count == doc["bytes"] and digest.hexdigest() == doc["sha256"],
                 "payload SHA-256 mismatch")
    finally:
        os.close(dir_fd)

    return {
        "schema": 1,
        "status": "PREFLIGHT_ONLY",
        "fixture_id": fixture_id,
        "run_id": run_id,
        "verified_payload_sha256": doc["sha256"],
        "verified_payload_bytes": count,
        "source_namespace": doc["source_namespace"],
        "requested_target": {"namespace": target_namespace, "host": host, "port": port},
        "mongo_verified": False,
        "restore_executed": False,
        "required_before_any_restore": [
            "independently establish fixture provenance and archive format",
            "start a new dedicated disposable MongoDB process with a new private dbpath",
            "verify the process identity and empty destination against the run token",
            "recheck the exact payload digest and destination immediately before restore",
            "restore without --drop; verify expected collection counts and content hashes",
        ],
    }


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("fixture_dir")
    parser.add_argument("--run-id", required=True)
    parser.add_argument("--target-namespace", required=True)
    parser.add_argument("--host", required=True)
    parser.add_argument("--port", required=True, type=int)
    args = parser.parse_args(argv)
    try:
        result = plan(args.fixture_dir, args.run_id, args.target_namespace, args.host, args.port)
    except (Denied, OSError, UnicodeError, json.JSONDecodeError) as exc:
        print(json.dumps({"status": "DENIED", "reason": str(exc)}), file=sys.stderr)
        return 2
    print(json.dumps(result, sort_keys=True, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
