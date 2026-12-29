"""Executable QA-01 synthetic negative/positive controls; no MongoDB."""
import gzip
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

from fixture_guard import Denied, plan

FIXTURE = "0123456789abcdef0123456789abcdef"
RUN = "abcdef0123456789abcdef0123456789"
TARGET = f"teyvat_qa_run_{RUN}"


class GuardTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        # Deliberately synthetic bytes: not an actual mongodump archive.
        self.payload = gzip.compress(b"synthetic fixture only", mtime=0)
        (self.root / "fixture.archive.gz").write_bytes(self.payload)
        self.doc = {
            "schema": 1, "origin": "synthetic-test-only",
            "client_version": "7.3.0", "fixture_id": FIXTURE,
            "source_namespace": f"teyvat_qa_fixture_{FIXTURE}",
            "payload": "fixture.archive.gz", "bytes": len(self.payload),
            "sha256": hashlib.sha256(self.payload).hexdigest(),
        }
        self.save()

    def save(self):
        (self.root / "manifest.json").write_text(json.dumps(self.doc), encoding="utf-8")

    def check(self, **kwargs):
        args = dict(fixture_dir=self.root, run_id=RUN,
                    target_namespace=TARGET, host="127.0.0.1", port=37001)
        args.update(kwargs)
        return plan(**args)

    def reject(self, **kwargs):
        with self.assertRaises((Denied, OSError, json.JSONDecodeError)):
            self.check(**kwargs)

    def test_valid_plan_is_not_restore(self):
        before = {p.name: p.read_bytes() for p in self.root.iterdir()}
        result = self.check()
        self.assertEqual("PREFLIGHT_ONLY", result["status"])
        self.assertFalse(result["mongo_verified"])
        self.assertFalse(result["restore_executed"])
        self.assertEqual(self.doc["sha256"], result["verified_payload_sha256"])
        self.assertEqual(before, {p.name: p.read_bytes() for p in self.root.iterdir()})

    def test_production_destination_never_allowed(self):
        for name in ("grasscutter", "teyvat_candidate", "teyvat_live_qa",
                     "admin", "local", "config", self.doc["source_namespace"],
                     "teyvat_qa_run_" + "0" * 32):
            with self.subTest(name=name):
                self.reject(target_namespace=name)

    def test_shared_ports_rejected(self):
        for port in (27017, 27028, 27029, 37000.0, 38000):
            with self.subTest(port=port):
                self.reject(port=port)

    def test_nonloopback_host_rejected(self):
        for host in ("localhost", "::1", "127.0.0.1.evil", "0.0.0.0", "192.0.2.1",
                     "mongodb://127.0.0.1"):
            with self.subTest(host=host):
                self.reject(host=host)

    def test_same_run_and_fixture_id_rejected(self):
        self.reject(run_id=FIXTURE, target_namespace=f"teyvat_qa_run_{FIXTURE}")

    def test_real_origin_rejected(self):
        self.doc["origin"] = "live-player-save"
        self.save()
        self.reject()

    def test_source_production_denied(self):
        self.doc["source_namespace"] = "teyvat_candidate"
        self.save()
        self.reject()

    def test_wrong_version_denied(self):
        self.doc["client_version"] = "7.3.1"
        self.save()
        self.reject()

    def test_extra_fields_denied(self):
        self.doc["overwrite"] = True
        self.save()
        self.reject()

    def test_duplicate_json_key_denied(self):
        raw = json.dumps(self.doc)
        (self.root / "manifest.json").write_text(raw[:-1] + ', "origin":"synthetic-test-only"}')
        self.reject()

    def test_relative_traversal_rejected(self):
        self.doc["payload"] = "../fixture.archive.gz"
        self.save()
        self.reject()

    def test_payload_symlink_rejected(self):
        p = self.root / "fixture.archive.gz"
        p.rename(self.root / "real.gz")
        p.symlink_to(self.root / "real.gz")
        self.reject()

    def test_manifest_symlink_rejected(self):
        p = self.root / "manifest.json"
        p.rename(self.root / "real.json")
        p.symlink_to(self.root / "real.json")
        self.reject()

    def test_fifo_rejected_without_hang(self):
        p = self.root / "fixture.archive.gz"
        p.unlink()
        os.mkfifo(p)
        self.reject()

    def test_payload_wrong_size_denied(self):
        (self.root / "fixture.archive.gz").write_bytes(self.payload + b"x")
        self.reject()

    def test_payload_same_size_tamper_denied(self):
        (self.root / "fixture.archive.gz").write_bytes(b"x" + self.payload[1:])
        self.reject()

    def test_grossly_oversized_payload_declaration(self):
        self.doc["bytes"] = 99999999999
        self.save()
        self.reject()

    def test_cli_denied_exit_and_no_output(self):
        p = subprocess.run(
            [sys.executable, str(Path(__file__).with_name("fixture_guard.py")),
             str(self.root), "--run-id", RUN, "--target-namespace", "grasscutter",
             "--host", "127.0.0.1", "--port", "37001"],
            capture_output=True, text=True, timeout=5, check=False,
        )
        self.assertEqual(2, p.returncode)
        self.assertEqual("", p.stdout)
        self.assertEqual("DENIED", json.loads(p.stderr)["status"])

    def test_cli_success_still_no_restore(self):
        p = subprocess.run(
            [sys.executable, str(Path(__file__).with_name("fixture_guard.py")),
             str(self.root), "--run-id", RUN, "--target-namespace", TARGET,
             "--host", "127.0.0.1", "--port", "37001"],
            capture_output=True, text=True, timeout=5, check=False,
        )
        self.assertEqual(0, p.returncode, p.stderr)
        result = json.loads(p.stdout)
        self.assertFalse(result["restore_executed"])
        self.assertFalse(result["mongo_verified"])


if __name__ == "__main__":
    unittest.main()
