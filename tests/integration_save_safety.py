"""Run against two disposable local mongod instances; no existing database used."""
import importlib.util
import json
import os
from pathlib import Path
import shutil
import socket
import subprocess
import sys
import tempfile
import time
from pymongo import MongoClient

ROOT = Path(__file__).resolve().parents[1]
SCRIPT = ROOT / "tools/teyvat-save-safety.py"
spec = importlib.util.spec_from_file_location("save_safety", SCRIPT)
mod = importlib.util.module_from_spec(spec)
spec.loader.exec_module(mod)


def free_port():
    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        return sock.getsockname()[1]


def start_mongo(directory, port, processes):
    directory.mkdir()
    process = subprocess.Popen(["mongod", "--dbpath", str(directory), "--bind_ip", "127.0.0.1",
                                "--port", str(port), "--nounixsocket", "--setParameter", "diagnosticDataCollectionEnabled=false", "--wiredTigerCacheSizeGB", "0.25",
                                "--logpath", str(directory / "mongod.log")],
                               stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    processes.append(process)
    client = MongoClient("127.0.0.1", port, serverSelectionTimeoutMS=500)
    for _ in range(60):
        if process.poll() is not None:
            log = directory / "mongod.log"
            raise RuntimeError("\n".join(line for line in log.read_text().splitlines() if '"s":"E"' in line or '"s":"F"' in line or '"s":"W"' in line or '"ctx":"initandlisten"' in line)[-6000:] if log.exists() else "mongod exited")
        try:
            client.admin.command("ping")
            return client
        except Exception:
            time.sleep(0.25)
    raise RuntimeError("mongod did not become ready")


def cli(*args, success=True):
    result = subprocess.run([sys.executable, str(SCRIPT), *map(str, args)],
                            capture_output=True, text=True)
    if (result.returncode == 0) != success:
        raise AssertionError(result.stdout + result.stderr)
    return result


def main():
    processes = []
    with tempfile.TemporaryDirectory(prefix="teyvat-save-test-") as tmp:
        directory = Path(tmp)
        try:
            source_port, test_port = free_port(), free_port()
            while test_port == source_port or test_port == 27017:
                test_port = free_port()
            with start_mongo(directory / "src", source_port, processes) as source:
                with start_mongo(directory / "dst", test_port, processes) as target:
                    game, dispatch = source["test_game"], source["test_dispatch"]
                    game.players.insert_many([{"_id": i, "rank": 10+i, "items": [i, i+1]}
                                               for i in range(3)])
                    game.players.create_index([("rank", -1), ("_id", 1)], unique=True)
                    game.create_collection("empty")
                    game.quest.insert_one({"_id": 500, "finished": False, "step": 7})
                    dispatch.accounts.insert_one({"_id": 9, "username": "synthetic",
                                                   "uid": 1})
                    dispatch.accounts.create_index("username", unique=True)
                    expected = [mod.snapshot(source, "test_game"), mod.snapshot(source, "test_dispatch")]
                    config = directory / "config.json"
                    config.write_text(json.dumps({"version": 20, "databaseInfo": {
                        role: {"collection": name, "connectionUri": f"mongodb://127.0.0.1:{source_port}"}
                        for role, name in (("game", "test_game"), ("server", "test_dispatch"))}}))
                    output = directory / "backup"
                    cli("backup", "--config", config, "--output", output,
                        "--release", "v7.3.0-15", "--confirm-stopped")
                    manifest = mod.manifest_sha(output)
                    cli("verify", output, "--manifest-sha256", manifest)
                    result = cli("restore-test", output, "--test-port", test_port,
                                 "--expect-release", "v7.3.0-15", "--manifest-sha256", manifest)
                    restored = json.loads(result.stdout)["isolated_restore_verified"]
                    assert len(restored) == 2
                    for i, r in enumerate(restored):
                        assert mod.snapshot(target, r["target"]) == expected[i]
                    assert mod.snapshot(source, "test_game") == expected[0]
                    assert mod.snapshot(source, "test_dispatch") == expected[1]
                    assert not ({"test_game", "test_dispatch"} & set(target.list_database_names()))
                    cli("restore-test", output, "--test-port", test_port,
                        "--expect-release", "v7.3.0-15", "--manifest-sha256", manifest, success=False)
                    damaged = directory / "damaged"
                    shutil.copytree(output, damaged)
                    with (damaged / "store-00.archive.gz").open("ab") as f:
                        f.write(b"x")
                    cli("verify", damaged, "--manifest-sha256", manifest, success=False)
                    print(json.dumps({"real_mongod": source.server_info()["version"],
                                      "stores": len(restored), "collections": sum(r["collections"] for r in restored),
                                      "documents": sum(r["documents"] for r in restored),
                                      "source_unchanged": True, "occupied_target_refused": True,
                                      "corrupt_archive_refused": True, "result": "PASS"}, indent=2))
        finally:
            for process in reversed(processes):
                if process.poll() is None:
                    process.terminate()
            for process in reversed(processes):
                try:
                    process.wait(timeout=20)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait()
    return 0


if __name__ == "__main__":
    sys.exit(main())
