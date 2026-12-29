#!/usr/bin/env python3
"""Bounded, synthetic-only Java and MongoDB QA. No downloads, game, Drive or remote endpoints."""
import argparse
import glob
import hashlib
import importlib.util
import json
import os
import platform
from pathlib import Path
import shutil
import socket
import subprocess
import tempfile
import time
import uuid

LIMIT_SECONDS = 20
START_SECONDS = 15
MIN_FREE_BYTES = 800 * 1024 * 1024
JAVA_SOURCE = r'''
class QaSynthetic {
    public static void main(String[] args) {
        var events = java.util.List.of(5, 10, -3, 7);
        int sum = events.stream().mapToInt(Integer::intValue).sum();
        if (sum != 19) throw new AssertionError("sum");
        var ids = new java.util.HashSet<>(java.util.List.of(1, 1, 2, 3));
        if (ids.size() != 3) throw new AssertionError("dedup");
        System.out.println("JAVA_SYNTHETIC_OK");
    }
}
'''


def canonical(value):
    return json.dumps(value, ensure_ascii=False, sort_keys=True, separators=(",", ":")).encode("utf-8")


def sha256(data):
    return hashlib.sha256(data).hexdigest()


def cpu_guard():
    reasons = []
    for name in ("COLAB_GPU", "COLAB_TPU_ADDR", "TPU_NAME", "TPU_WORKER_ID", "CUDA_VISIBLE_DEVICES"):
        value = os.environ.get(name, "").strip().lower()
        if value not in ("", "0", "-1", "none", "void", "false"):
            reasons.append(name)
        # CUDA device ID 0 is a visible accelerator, not the boolean COLAB_GPU=0.
        if name == "CUDA_VISIBLE_DEVICES" and value == "0":
            reasons.append(name)
    if glob.glob("/dev/nvidia[0-9]*") or glob.glob("/dev/accel[0-9]*"):
        reasons.append("ACCELERATOR_DEVICE")
    return sorted(set(reasons))


def run_command(command, *, cwd=None, timeout=LIMIT_SECONDS):
    if not all(isinstance(s, str) for s in command):
        raise TypeError("command must be string argv")
    p = subprocess.run(command, cwd=cwd, timeout=timeout, capture_output=True, text=True)
    return {"returncode": p.returncode, "stdout": p.stdout[-3000:], "stderr": p.stderr[-3000:]}


def inventory():
    data = {"cpu_arch": platform.machine(), "python": platform.python_version(), "tools": {},
            "pymongo_available": importlib.util.find_spec("pymongo") is not None}
    for name in ("java", "javac", "mongod", "mongosh", "mongodump", "mongorestore"):
        path = shutil.which(name)
        if not path:
            data["tools"][name] = {"available": False}
            continue
        try:
            flag = "-version" if name in ("java", "javac") else "--version"
            res = run_command([path, flag], timeout=5)
            data["tools"][name] = {"available": True, "version": (res["stdout"]+res["stderr"]).strip()[:800],
                                  "version_exit": res["returncode"]}
        except (OSError, subprocess.TimeoutExpired) as ex:
            data["tools"][name] = {"available": True, "version_error": type(ex).__name__}
    return data


def java_smoke(work, inv):
    if not inv["tools"]["java"]["available"]:
        return {"status": "SKIPPED", "reason": "JAVA_MISSING"}
    source = work / "QaSynthetic.java"
    source.write_text(JAVA_SOURCE, encoding="utf-8")
    java = shutil.which("java")
    javac = shutil.which("javac")
    if javac:
        compile_result = run_command([javac, "-J-Xmx128m", "-d", str(work), str(source)], cwd=work)
        if compile_result["returncode"]:
            return {"status": "FAIL", "phase": "javac", "compile": compile_result}
        execute = run_command([java, "-Xmx128m", "-cp", str(work), "QaSynthetic"], cwd=work)
        mode = "javac_and_java"
    else:
        # JRE distributions may still include the source launcher and compiler module.
        execute = run_command([java, "-Xmx128m", str(source)], cwd=work)
        mode = "java_source_file_compile_and_run"
        if execute["returncode"] != 0 and ("jdk.compiler" in execute["stderr"] or "compiler not found" in execute["stderr"].lower()):
            return {"status": "SKIPPED", "reason": "JAVAC_AND_SOURCE_COMPILER_MISSING", "execution": execute}
    return {"status": "PASS" if execute["returncode"] == 0 and execute["stdout"].strip() == "JAVA_SYNTHETIC_OK" else "FAIL",
            "mode": mode, "execution": execute, "source_sha256": sha256(source.read_bytes())}


def choose_port():
    # Release immediately before owned process startup; verify actual socket inode before connecting.
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


def owns_loopback_listener(pid, port, proc_root=Path("/proc")):
    """Only accept LISTEN at exactly 127.0.0.1:port, owned by child process."""
    root = proc_root / str(pid)
    target = f"0100007F:{port:04X}"
    try:
        sockets = set()
        for fd in (root / "fd").iterdir():
            try:
                link = os.readlink(fd)
            except FileNotFoundError:
                continue
            if link.startswith("socket:[") and link.endswith("]"):
                sockets.add(link[8:-1])
        for line in (root / "net" / "tcp").read_text().splitlines()[1:]:
            fields = line.split()
            if len(fields) >= 10 and fields[1] == target and fields[3] == "0A" and fields[9] in sockets:
                return True
    except (OSError, ValueError):
        return False
    return False


class MongoProcess:
    def __init__(self, executable, path):
        self.path = path
        self.path.mkdir()
        self.port = choose_port()
        self.executable = executable
        self.process = None
        self.stop_status = "NOT_STARTED"

    def start(self):
        # No Mongo system service, external configuration, UNIX socket or external bind.
        if self.process is not None:
            raise RuntimeError("process already running")
        self.port = choose_port()
        cmd = [self.executable, "--bind_ip", "127.0.0.1", "--port", str(self.port),
               "--dbpath", str(self.path), "--nounixsocket", "--wiredTigerCacheSizeGB", "0.25",
               "--setParameter", "diagnosticDataCollectionEnabled=false", "--logpath", str(self.path/"mongod.log")]
        self.process = subprocess.Popen(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, cwd=self.path)
        self.stop_status = "RUNNING"
        deadline = time.monotonic() + START_SECONDS
        while time.monotonic() < deadline:
            if self.process.poll() is not None:
                raise RuntimeError("MONGOD_EXIT_" + str(self.process.returncode))
            if owns_loopback_listener(self.process.pid, self.port):
                return
            time.sleep(0.1)
        raise RuntimeError("MONGOD_OWNED_LISTENER_TIMEOUT")

    def end(self):
        if self.process is None:
            return self.stop_status
        p = self.process
        try:
            if p.poll() is None:
                p.terminate()
                try:
                    p.wait(timeout=8)
                except subprocess.TimeoutExpired:
                    p.kill()
                    p.wait(timeout=3)
                    self.stop_status = "FORCED_KILL"
                    return self.stop_status
            self.stop_status = "CLEAN_EXIT" if p.returncode == 0 else "EXIT_NONZERO_" + str(p.returncode)
            return self.stop_status
        finally:
            if p.poll() is not None:
                self.process = None

    def create_client(self, pymongo):
        if self.process is None or self.process.poll() is not None or not owns_loopback_listener(self.process.pid, self.port):
            raise RuntimeError("REFUSE_CONNECTION_WITHOUT_OWNED_LOOPBACK_LISTENER")
        return pymongo.MongoClient(f"mongodb://127.0.0.1:{self.port}", directConnection=True,
                                   serverSelectionTimeoutMS=1500, connectTimeoutMS=1000,
                                   socketTimeoutMS=2000, retryWrites=False, retryReads=False)

    def error_excerpt(self):
        filename = self.path / "mongod.log"
        if not filename.exists():
            return ""
        with filename.open("rb") as fh:
            fh.seek(max(0, filename.stat().st_size - 2500))
            return fh.read(2500).decode("utf-8", errors="replace")


def snapshot(collection):
    docs = list(collection.find({}).sort("_id", 1))
    indexes = sorted(
        [{"name": i["name"], "key": list(i["key"].items()), "unique": bool(i.get("unique", False))}
         for i in collection.list_indexes()],
        key=lambda i: i["name"],
    )
    # Normalize tuples so JSON round-trip is exact.
    return json.loads(canonical({"documents": docs, "indexes": indexes}))


def restore_logical(collection, value):
    if set(value) != {"documents", "indexes"} or not isinstance(value["documents"], list):
        raise ValueError("invalid synthetic checkpoint")
    collection.insert_many(value["documents"])
    for index in value["indexes"]:
        if index["name"] != "_id_":
            collection.create_index(index["key"], name=index["name"], unique=index["unique"])


def checked_checkpoint(path, snapshot_value):
    payload = canonical(snapshot_value)
    path.write_bytes(payload)
    digest = sha256(payload)
    if digest != sha256(path.read_bytes()):
        raise RuntimeError("CHECKPOINT_READBACK_HASH_MISMATCH")
    return digest


def checked_load(path, digest):
    payload = path.read_bytes()
    if sha256(payload) != digest:
        raise RuntimeError("CHECKPOINT_SHA_MISMATCH")
    return json.loads(payload)


def mongo_smoke(work, inv):
    absent = []
    if not inv["tools"]["mongod"]["available"]:
        absent.append("mongod")
    if not inv["pymongo_available"]:
        absent.append("pymongo")
    if absent:
        return {"status": "SKIPPED", "reason": "MISSING_EXISTING_DEPENDENCIES", "missing": absent,
                "note": "No default download; optional official bootstrap may fail closed under caps."}
    if inv["cpu_arch"] not in ("x86_64", "amd64", "aarch64", "arm64"):
        return {"status": "SKIPPED", "reason": "UNSUPPORTED_ARCHITECTURE"}
    if shutil.disk_usage(work).free < MIN_FREE_BYTES:
        return {"status": "SKIPPED", "reason": "INSUFFICIENT_TEMP_DISK"}
    import pymongo
    db_name = "qa_synthetic_" + uuid.uuid4().hex
    src = MongoProcess(shutil.which("mongod"), work/"source")
    dst = MongoProcess(shutil.which("mongod"), work/"restored")
    tests = {}
    result = {"status": "FAIL", "tests": tests, "pymongo_version": pymongo.version,
              "backup_type": "CANONICAL_LOGICAL_JSON", "source_namespace": "SYNTHETIC_ONLY"}
    try:
        src.start()
        with src.create_client(pymongo) as client:
            assert client.admin.command("ping")["ok"] == 1
            tests["owned_loopback_ping"] = True
            c = client[db_name]["items"]
            c.insert_many([{"_id": 1, "tag": "alpha", "n": 10}, {"_id": 2, "tag": "beta", "n": 20},
                           {"_id": 3, "tag": "gamma", "n": 30}])
            assert c.count_documents({}) == 3 and c.find_one({"_id": 2})["n"] == 20
            c.update_one({"_id": 2}, {"$inc": {"n": 2}})
            assert c.find_one({"_id": 2})["n"] == 22
            assert c.delete_one({"_id": 3}).deleted_count == 1 and c.count_documents({}) == 2
            tests["crud"] = True
            c.create_index([("tag", 1)], name="unique_tag", unique=True)
            try:
                c.insert_one({"_id": 4, "tag": "alpha", "n": 0})
                raise AssertionError("duplicate accepted")
            except pymongo.errors.DuplicateKeyError:
                tests["unique_index_rejects_duplicate"] = True
            before = snapshot(c)
            checkpoint = work/"checkpoint.json"
            digest = checked_checkpoint(checkpoint, before)
            tests["checkpoint_sha256_readback"] = True
            result["checkpoint_sha256"] = digest
            result["checkpoint_bytes"] = checkpoint.stat().st_size
            result["source_snapshot_sha256"] = sha256(canonical(before))
            # Optional native archive only when both official binaries are already installed.
            archive = work/"native.archive.gz"
            native = bool(shutil.which("mongodump") and shutil.which("mongorestore"))
            if native:
                if not owns_loopback_listener(src.process.pid, src.port):
                    raise RuntimeError("SOURCE_LISTENER_LOST")
                dump = run_command([shutil.which("mongodump"), "--uri", f"mongodb://127.0.0.1:{src.port}",
                                    "--db", db_name, "--gzip", "--archive="+str(archive)], timeout=25)
                if dump["returncode"] != 0 or not archive.exists() or not 0 < archive.stat().st_size <= 2*1024*1024:
                    raise RuntimeError("NATIVE_DUMP_FAILED")
                archive_sha = sha256(archive.read_bytes())
                result["native_archive_sha256"] = archive_sha
                result["native_archive_bytes"] = archive.stat().st_size
        assert src.end() == "CLEAN_EXIT", "source restart shutdown not clean"
        src.start()
        with src.create_client(pymongo) as client:
            after_restart = snapshot(client[db_name]["items"])
            assert after_restart == before
            tests["clean_restart_persistence"] = True
        assert src.end() == "CLEAN_EXIT"
        dst.start()
        with dst.create_client(pymongo) as client:
            restored_name = db_name + "_restored"
            c = client[restored_name]["items"]
            if native:
                assert archive_sha == sha256(archive.read_bytes()), "archive hash mismatch before restore"
                if not owns_loopback_listener(dst.process.pid, dst.port):
                    raise RuntimeError("DEST_LISTENER_LOST")
                restore = run_command([shutil.which("mongorestore"), "--uri", f"mongodb://127.0.0.1:{dst.port}",
                                       "--gzip", "--archive="+str(archive), "--nsFrom", db_name+".*",
                                       "--nsTo", restored_name+".*", "--stopOnError"], timeout=25)
                if restore["returncode"] != 0:
                    raise RuntimeError("NATIVE_RESTORE_FAILED")
                result["backup_type"] = "NATIVE_MONGODUMP_ARCHIVE_AND_LOGICAL_HASH"
                tests["native_archive_sha256_restore"] = True
            else:
                restore_logical(c, checked_load(checkpoint, digest))
            restored = snapshot(c)
            assert restored == before
            result["restored_snapshot_sha256"] = sha256(canonical(restored))
            assert result["restored_snapshot_sha256"] == result["source_snapshot_sha256"]
            tests["restore_data_and_index_hash"] = True
        result["status"] = "PASS"
    except Exception as ex:
        result["error_type"] = type(ex).__name__
        result["error"] = str(ex)[:500]
        result["source_log_tail"] = src.error_excerpt()
        result["restored_log_tail"] = dst.error_excerpt()
    finally:
        cleanup = {}
        for name, process in (("source", src), ("restored", dst)):
            try:
                cleanup[name] = process.end()
            except Exception as ex:
                cleanup[name] = "TEARDOWN_ERROR:" + type(ex).__name__
            if cleanup[name] not in ("CLEAN_EXIT", "NOT_STARTED"):
                result["status"] = "FAIL"
        result["teardown"] = cleanup
    return result


# Explicit opt-in only; strictly capped official metadata/package retrieval.
# No sudo, system install, daemon service or arbitrary URLs.
import gzip
import email.utils
import datetime
import io
import sys
import urllib.request
import urllib.parse

DOWNLOAD_CAP = 48 * 1024 * 1024
PACKAGE_CAP = 40 * 1024 * 1024
METADATA_CAP = 2 * 1024 * 1024
DOWNLOAD_SECONDS = 100
MONGO_KEY_URL = "https://pgp.mongodb.com/server-8.0.asc"
MONGO_REPO = "https://repo.mongodb.org/apt/ubuntu/"
ALLOWED_HOSTS = {"pgp.mongodb.com", "repo.mongodb.org", "pypi.org", "files.pythonhosted.org"}


def official_url(url):
    u = urllib.parse.urlsplit(url)
    return u.scheme == "https" and u.hostname in ALLOWED_HOSTS and not u.username and not u.password and u.port in (None,443)


class RestrictedRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        if not official_url(newurl):
            raise ValueError("UNAPPROVED_REDIRECT")
        return super().redirect_request(req, fp, code, msg, headers, newurl)


class Budget:
    def __init__(self):
        self.bytes = 0
        self.deadline = time.monotonic() + DOWNLOAD_SECONDS
        self.opener = urllib.request.build_opener(RestrictedRedirect())

    def fetch(self, url, limit):
        if not official_url(url):
            raise ValueError("UNAPPROVED_SOURCE")
        if time.monotonic() >= self.deadline:
            raise TimeoutError("TOTAL_DOWNLOAD_TIME")
        limit = min(limit, DOWNLOAD_CAP-self.bytes)
        if limit <= 0:
            raise ValueError("TOTAL_DOWNLOAD_CAP")
        with self.opener.open(url, timeout=min(10, self.deadline-time.monotonic())) as response:
            if not official_url(response.geturl()):
                raise ValueError("UNAPPROVED_FINAL_SOURCE")
            length = response.headers.get("Content-Length")
            if length is not None and int(length) > limit:
                raise ValueError("DECLARED_SIZE_EXCEEDS_CAP")
            result = bytearray()
            while True:
                if time.monotonic() >= self.deadline:
                    raise TimeoutError("TOTAL_DOWNLOAD_TIME")
                # Never read more than remaining approved cap.
                remaining = limit - len(result)
                if remaining <= 0:
                    if length is not None and int(length) == len(result):
                        break
                    raise ValueError("STREAM_REACHED_CAP_WITHOUT_DECLARED_END")
                piece = response.read(min(65536, remaining))
                if not piece:
                    break
                result.extend(piece)
                self.bytes += len(piece)
            if length is not None and int(length) != len(result):
                raise ValueError("TRUNCATED_DOWNLOAD")
            return bytes(result)


def release_index(release_text, index_path):
    fields = {}
    in_sha = False
    for line in release_text.splitlines():
        if line == "SHA256:":
            in_sha = True
            continue
        if not line.startswith((" ","\t")):
            in_sha = False
        if in_sha:
            parts = line.split()
            if len(parts) == 3 and parts[2] == index_path:
                fields[parts[2]] = (parts[0], int(parts[1]))
    if index_path not in fields or len(fields[index_path][0]) != 64:
        raise ValueError("SIGNED_INDEX_HASH_MISSING")
    for line in release_text.splitlines():
        if line.startswith("Valid-Until:"):
            expiry = email.utils.parsedate_to_datetime(line.split(":",1)[1].strip())
            if datetime.datetime.now(datetime.timezone.utc) > expiry:
                raise ValueError("SIGNED_METADATA_EXPIRED")
    return fields[index_path]


def package_stanzas(text):
    for paragraph in text.split("\n\n"):
        fields = dict(line.split(": ",1) for line in paragraph.splitlines() if not line.startswith(" ") and ": " in line)
        if fields:
            yield fields


def choose_server_package(text):
    # Pin one known release from official Ubuntu 8.0 repository. If removed, fail closed.
    matches = [v for v in package_stanzas(text) if v.get("Package") == "mongodb-org-server" and
               v.get("Architecture") == "amd64" and v.get("Version") == "8.0.12"]
    if len(matches) != 1:
        raise ValueError("PINNED_SERVER_PACKAGE_NOT_IN_SIGNED_INDEX")
    row = matches[0]
    if int(row["Size"]) > PACKAGE_CAP or int(row["Installed-Size"])*1024 > 220*1024*1024:
        raise ValueError("SERVER_PACKAGE_EXCEEDS_CAP")
    filename = row["Filename"]
    if not filename.startswith("dists/") or ".." in filename.split("/") or not filename.endswith("_amd64.deb"):
        raise ValueError("UNEXPECTED_SERVER_PACKAGE_PATH")
    if len(row.get("SHA256","")) != 64:
        raise ValueError("PACKAGE_HASH_MISSING")
    return row


def ensure_server(work, budget, evidence):
    if shutil.which("mongod"):
        return
    # Support only specifically documented 64-bit Ubuntu LTS releases.
    os_data = dict(line.split("=",1) for line in Path("/etc/os-release").read_text().splitlines() if "=" in line)
    codename = os_data.get("VERSION_CODENAME", "").strip('"')
    if (os_data.get("ID","").strip('"') != "ubuntu" or codename not in ("jammy","noble") or
        platform.machine() != "x86_64"):
        raise ValueError("BOOTSTRAP_REQUIRES_UBUNTU_JAMMY_OR_NOBLE_AMD64")
    if not all(shutil.which(t) for t in ("gpg", "gpgv", "dpkg-deb")):
        raise ValueError("VERIFICATION_TOOLS_MISSING")
    if shutil.disk_usage(work).free < MIN_FREE_BYTES:
        raise ValueError("INSUFFICIENT_TEMP_DISK")
    home = work/"gnupg"; home.mkdir(mode=0o700)
    key = work/"server-8.0.asc"
    key.write_bytes(budget.fetch(MONGO_KEY_URL, 65536))
    ring = work/"mongodb-keyring.gpg"
    gpg = run_command(["gpg","--batch","--no-options","--homedir",str(home),"--dearmor","--output",str(ring),str(key)],cwd=work,timeout=10)
    if gpg["returncode"]:
        raise ValueError("KEY_CONVERSION_FAILED")
    # Trust official TLS key endpoint from MongoDB's documented installation page.
    # All package content is independently checked against signed Release metadata.
    root = MONGO_REPO + "dists/" + codename + "/mongodb-org/8.0/"
    signed = work/"InRelease"
    signed.write_bytes(budget.fetch(root+"InRelease", METADATA_CAP))
    release = work/"Release.txt"
    verify = run_command(["gpgv","--homedir",str(home),"--keyring",str(ring),"--output",str(release),str(signed)],cwd=work,timeout=10)
    if verify["returncode"] or not release.exists():
        raise ValueError("RELEASE_SIGNATURE_VERIFICATION_FAILED")
    path = "multiverse/binary-amd64/Packages.gz"
    idx_hash,idx_size = release_index(release.read_text(),path)
    if not 0 < idx_size <= METADATA_CAP:
        raise ValueError("INDEX_SIZE_EXCEEDS_CAP")
    index = budget.fetch(root+path,idx_size+1)
    if len(index) != idx_size or sha256(index) != idx_hash:
        raise ValueError("SIGNED_PACKAGE_INDEX_MISMATCH")
    with gzip.GzipFile(fileobj=io.BytesIO(index)) as z:
        plain = z.read(16*1024*1024+1)
    if len(plain) > 16*1024*1024:
        raise ValueError("EXPANDED_INDEX_EXCEEDS_CAP")
    row = choose_server_package(plain.decode("utf-8"))
    size = int(row["Size"])
    package = budget.fetch(MONGO_REPO+row["Filename"],size+1)
    if len(package) != size or sha256(package) != row["SHA256"]:
        raise ValueError("SERVER_PACKAGE_HASH_MISMATCH")
    deb = work/"mongodb-server.deb"
    deb.write_bytes(package)
    extracted = work/"server_extracted"
    extract = run_command(["dpkg-deb","-x",str(deb),str(extracted)],cwd=work,timeout=25)
    if extract["returncode"] or not (extracted/"usr/bin/mongod").is_file():
        raise ValueError("SERVER_EXTRACT_FAILED")
    os.environ["PATH"] = str(extracted/"usr/bin") + os.pathsep + os.environ.get("PATH","")
    evidence["mongo_server"] = {"version":row["Version"],"package_bytes":size,"sha256":row["SHA256"],
                                "release_signature_verified":True,"key_sha256":sha256(key.read_bytes()),
                                "index_sha256":idx_hash,"install":"EXTRACT_ONLY_NO_SERVICE"}


def get_wheel(work, budget, package, version, pure=False):
    # PyPI project's version-specific official JSON supplies the wheel's SHA256.
    meta = json.loads(budget.fetch(f"https://pypi.org/pypi/{package}/{version}/json", METADATA_CAP))
    if meta.get("info",{}).get("version") != version:
        raise ValueError("PYPI_VERSION_MISMATCH")
    abi = f"cp{sys.version_info.major}{sys.version_info.minor}"
    found = []
    for row in meta.get("urls",[]):
        name = row.get("filename","")
        if "/" in name or not name.endswith(".whl") or row.get("yanked"):
            continue
        if pure and name.endswith("-py3-none-any.whl"):
            found.append(row)
        elif not pure and f"-{abi}-{abi}-" in name and "manylinux" in name and "x86_64" in name:
            found.append(row)
    if len(found) != 1:
        raise ValueError("NO_UNIQUE_COMPATIBLE_WHEEL")
    row=found[0]
    size=int(row["size"])
    if not 0 < size <= 4*1024*1024:
        raise ValueError("WHEEL_EXCEEDS_CAP")
    body=budget.fetch(row["url"],size+1)
    digest=row["digests"]["sha256"]
    if len(body) != size or sha256(body) != digest:
        raise ValueError("WHEEL_SHA_MISMATCH")
    filename=work/row["filename"]
    filename.write_bytes(body)
    return filename, {"filename":filename.name,"bytes":size,"sha256":digest}


def ensure_pymongo(work,budget,evidence):
    if importlib.util.find_spec("pymongo") is not None:
        return
    if platform.machine()!="x86_64":
        raise ValueError("PYMONGO_BOOTSTRAP_REQUIRES_X86_64")
    wheel,meta=get_wheel(work,budget,"pymongo","4.17.0")
    wheels=[str(wheel)]
    records=[meta]
    if importlib.util.find_spec("dns") is None:
        wheel,meta=get_wheel(work,budget,"dnspython","2.7.0",pure=True)
        wheels.append(str(wheel));records.append(meta)
    target=work/"pydeps"
    install=run_command([sys.executable,"-m","pip","--disable-pip-version-check","install","--no-index","--no-deps",
                         "--no-compile","--target",str(target),*wheels],cwd=work,timeout=25)
    if install["returncode"]:
        raise ValueError("OFFLINE_WHEEL_INSTALL_FAILED")
    sys.path.insert(0,str(target))
    importlib.invalidate_caches()
    evidence["python_wheels"]=records


def run_all(*, confirmed_free_cpu=False, allow_official_bootstrap=False):
    started = time.monotonic()
    report = {"scope": "SYNTHETIC_QA_ONLY", "downloads": 0, "game_data": False,
              "runtime_indicators": {"colab_release_tag_present": bool(os.environ.get("COLAB_RELEASE_TAG"))}, "billing_verified": False}
    reasons = cpu_guard()
    if not confirmed_free_cpu or reasons or not __debug__:
        report.update({"status": "BLOCKED", "reason": "CPU_CONFIRMATION_REQUIRED_OR_ACCELERATOR_PRESENT",
                       "accelerator_indicators": reasons})
        return report
    report["inventory"] = inventory()
    try:
        with tempfile.TemporaryDirectory(prefix="teyvat_cloud_synthetic_qa_") as path:
            work = Path(path)
            try:
                report["java"] = java_smoke(work, report["inventory"])
            except (OSError, subprocess.TimeoutExpired) as ex:
                report["java"] = {"status":"FAIL", "error": type(ex).__name__}
            if allow_official_bootstrap:
                budget = Budget()
                report["official_bootstrap"] = {"status":"REQUESTED","download_cap_bytes":DOWNLOAD_CAP,"download_timeout_seconds":DOWNLOAD_SECONDS}
                try:
                    bootstrap_work=work/"bootstrap";bootstrap_work.mkdir()
                    ensure_server(bootstrap_work,budget,report["official_bootstrap"])
                    ensure_pymongo(bootstrap_work,budget,report["official_bootstrap"])
                    report["official_bootstrap"]["status"]="READY"
                except Exception as ex:
                    report["official_bootstrap"]["status"]="BLOCKED"
                    report["official_bootstrap"]["reason"]=str(ex)[:400] or type(ex).__name__
                finally:
                    report["official_bootstrap"]["downloaded_bytes"]=budget.bytes
                    report["downloads"]=budget.bytes
                    report["inventory_after_bootstrap"]=inventory()
            try:
                report["mongo"] = mongo_smoke(work, report.get("inventory_after_bootstrap",report["inventory"]))
            except Exception as ex:
                report["mongo"] = {"status":"FAIL", "error":type(ex).__name__, "detail":str(ex)[:400]}
        report["temporary_directory_removed"] = not work.exists()
    except (OSError, RuntimeError) as ex:
        report["status"] = "FAIL"
        report["error"] = type(ex).__name__
    else:
        statuses = [report[x]["status"] for x in ("java","mongo")]
        report["status"] = "FAIL" if "FAIL" in statuses or not report["temporary_directory_removed"] else (
            "PASS" if all(x == "PASS" for x in statuses) else "PARTIAL")
    report["elapsed_seconds"] = round(time.monotonic()-started, 3)
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--confirm-free-cpu", action="store_true")
    parser.add_argument("--allow-official-bootstrap", action="store_true", help="Explicit official package opt-in, 48 MiB total limit")
    parser.add_argument("--out", required=True, type=Path)
    args = parser.parse_args()
    # Reserve a fresh report file; never overwrite existing data.
    with args.out.open("x", encoding="utf-8") as fh:
        report = run_all(confirmed_free_cpu=args.confirm_free_cpu, allow_official_bootstrap=args.allow_official_bootstrap)
        json.dump(report, fh, indent=2, ensure_ascii=False)
        fh.write("\n")
    print(json.dumps(report, indent=2, ensure_ascii=False))
    return 0 if report["status"] == "PASS" else 2 if report["status"] in ("PARTIAL","BLOCKED") else 1


if __name__ == "__main__":
    raise SystemExit(main())

