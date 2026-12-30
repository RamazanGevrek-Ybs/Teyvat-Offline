#!/usr/bin/env python3
"""Owned synthetic MongoDB daily calendar verification; never connect an existing listener."""
import argparse
import hashlib
from pathlib import Path
import socket
import subprocess
import time

MONGO_SHA = "c8d5b1e6bb8401f33e00e13c782f3e9c024a75e3ea9db742d89f843caed2e37d"
PORT = 29019
FIXTURE = "emu.grasscutter.game.dailytask.DailyCalendarNativeRoundtripTest"

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mongod", type=Path, required=True)
    parser.add_argument("--classpath", required=True, help="Absolute QA overlay+fixture+JUnit classpath")
    parser.add_argument("--run-dir", type=Path, required=True, help="Isolated synthetic fixture directory")
    parser.add_argument("--outdir", type=Path, required=True, help="Must not already exist")
    args = parser.parse_args()
    mongod = args.mongod.resolve()
    with mongod.open("rb") as source:
        if hashlib.file_digest(source, "sha256").hexdigest() != MONGO_SHA:
            raise RuntimeError("MongoDB binary is not the verified 7.0.50 fixture dependency")
    out = args.outdir.resolve()
    out.mkdir(parents=True, exist_ok=False)
    data = out / "db"
    data.mkdir()
    run_dir = args.run_dir.resolve()
    if not run_dir.is_dir():
        raise RuntimeError("Missing fixture run directory")

    def run(phase):
        with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as listener:
            listener.bind(("127.0.0.1", PORT))
        child = subprocess.Popen(
            [str(mongod), "--dbpath", str(data), "--bind_ip", "127.0.0.1",
             "--port", str(PORT), "--nounixsocket", "--wiredTigerCacheSizeGB", "0.25",
             "--setParameter", "diagnosticDataCollectionEnabled=false",
             "--logpath", str(out / (phase + ".mongo.log"))],
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        try:
            for _ in range(150):
                if child.poll() is not None:
                    raise RuntimeError(f"Owned mongod exited {child.returncode}")
                try:
                    with socket.create_connection(("127.0.0.1", PORT), timeout=.2):
                        break
                except OSError:
                    time.sleep(.15)
            else:
                raise RuntimeError("Owned mongod startup timeout")
            with (out / (phase + ".java.log")).open("w") as log:
                result = subprocess.run(
                    ["java", "--add-opens", "java.base/java.lang=ALL-UNNAMED",
                     "-Xmx768m", "-XX:ActiveProcessorCount=2", f"-Dqa.daily.phase={phase}",
                     "-cp", args.classpath, "org.junit.platform.console.ConsoleLauncher",
                     "execute", "--details=summary", "--select-class", FIXTURE],
                    cwd=run_dir, stdout=log, stderr=subprocess.STDOUT, timeout=50)
            print(phase, "test_exit", result.returncode, flush=True)
            if result.returncode:
                raise RuntimeError(f"Fixture {phase} failed")
        finally:
            if child.poll() is None:
                child.terminate()
            try:
                child.wait(timeout=20)
            except subprocess.TimeoutExpired:
                child.kill()
                child.wait()
            print(phase, "owned_mongod_exit", child.returncode, flush=True)
            if child.returncode:
                raise RuntimeError("Owned Mongo did not stop cleanly")
    run("write")
    run("read")
    print("DAILY_NATIVE_MONGO_RESTART_PASS")
if __name__ == "__main__":
    main()
