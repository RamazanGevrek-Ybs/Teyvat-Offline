"""Synthetic checkpoint, integrity and private-candidate regression tests."""
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch

SCRIPT = Path(__file__).resolve().parents[1] / "tools/teyvat-files-safety.py"
spec = importlib.util.spec_from_file_location("files_safety", SCRIPT)
mod = importlib.util.module_from_spec(spec)
spec.loader.exec_module(mod)
JAR = "grasscutter-7.3.0.jar"
RELEASE = "v7.3.0-15"


class FilesSafetyTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)
        self.src = self.root / "server"
        self.src.mkdir()
        self.cfg = {"version": 20, "databaseInfo": {
            k: {"connectionUri": "mongodb://localhost:27017", "collection": "grasscutter"}
            for k in ("game", "server")}, "secret": "SYNTHETIC_TOKEN_DO_NOT_LOG"}
        (self.src / "config.json").write_text(json.dumps(self.cfg))
        (self.src / JAR).write_bytes(b"synthetic server binary, not a real jar")
        (self.src / "ServerStart.sh").write_text("#!/bin/sh\n# synthetic only\n")
        (self.src / "ServerStart.sh").chmod(0o700)
        for directory in ("data", "plugins/empty", "config/local", "keys", ".update",
                          "resources", "cache", "logs", "packets"):
            (self.src / directory).mkdir(parents=True)
        for rel, text in {
            "data/investigation_elite_respawn.json": '{"123":999999}',
            "data/offering_levels.json": '{"1":3}',
            "data/escoffier_skill_cook.json": '{"1":{"week":10}}',
            "data/explore_claimed.json": '{"1":[3,4]}',
            "data/artifact_transmuter_state.json": '{"1":{"progress":5}}',
            "data/nodkrai_explore_claimed.json": '{"13":true}',
            "config/local/rules.json": '{"offline":true}',
            "keys/test.der": "SYNTHETIC_PRIVATE_KEY",
            ".update/release-tag": RELEASE + "\n",
            ".update/data.sha256": "synthetic\n",
            "resources/excluded.dat": "never-copy",
            "cache/excluded.dat": "never-copy",
            "logs/excluded.dat": "never-copy",
            "packets/excluded.dat": "never-copy",
            "another.jar": "not the chosen jar"
        }.items():
            (self.src / rel).write_text(text)
        self.backup = self.root / "backup"
        self.candidate = self.root / "candidate"

    def tearDown(self):
        self.tmp.cleanup()

    def checkpoint(self):
        return mod.checkpoint(self.src, self.backup, JAR, RELEASE, True)

    def config(self):
        (self.src / "config.json").write_text(json.dumps(self.cfg))

    def test_roundtrip(self):
        original = (self.src / "config.json").read_bytes()
        proof = self.checkpoint()
        manifest = mod.verify(self.backup, proof)
        self.assertIn("data/investigation_elite_respawn.json", manifest["files"])
        self.assertIn("data/offering_levels.json", manifest["files"])
        self.assertIn("data/escoffier_skill_cook.json", manifest["files"])
        self.assertIn("data/artifact_transmuter_state.json", manifest["files"])
        self.assertIn("plugins/empty", manifest["directories"])
        self.assertTrue(manifest["files"]["ServerStart.sh"]["owner_executable"])
        self.assertNotIn("SYNTHETIC_TOKEN_DO_NOT_LOG", (self.backup / "manifest.json").read_text())
        receipt = mod.restore_candidate(self.backup, self.candidate, proof, RELEASE)
        self.assertEqual(receipt["status"], "verified-not-activated")
        self.assertFalse((self.candidate / "ServerStart.sh").exists())
        self.assertFalse((self.candidate / "config.json").exists())
        self.assertEqual((self.candidate / "files/config.json").read_bytes(), original)
        self.assertEqual((self.src / "config.json").read_bytes(), original)
        for file, item in manifest["files"].items():
            copy = self.candidate / "files" / file
            self.assertEqual(hashlib.sha256(copy.read_bytes()).hexdigest(), item["sha256"])
            self.assertEqual(copy.stat().st_mode & 0o777, 0o600)
        self.assertEqual(self.candidate.stat().st_mode & 0o777, 0o700)

    def test_excluded_files(self):
        proof = self.checkpoint()
        data = mod.verify(self.backup, proof)
        for name in ("resources", "cache", "logs", "packets"):
            self.assertFalse((self.backup / "files" / name).exists())
            self.assertFalse(any(rel.startswith(name + "/") for rel in data["files"]))
        self.assertNotIn("another.jar", data["files"])

    def test_missing_confirmation(self):
        with self.assertRaises(ValueError):
            mod.checkpoint(self.src, self.backup, JAR, RELEASE, False)
        self.assertFalse(self.backup.exists())

    def test_existing_backup_no_overwrite(self):
        self.backup.mkdir()
        sentinel = self.backup / "keep"
        sentinel.write_text("OLD")
        with self.assertRaises(FileExistsError):
            self.checkpoint()
        self.assertEqual(sentinel.read_text(), "OLD")

    def test_existing_candidate_no_overwrite(self):
        proof = self.checkpoint()
        self.candidate.mkdir()
        sentinel = self.candidate / "keep"
        sentinel.write_text("OLD")
        with self.assertRaises(FileExistsError):
            mod.restore_candidate(self.backup, self.candidate, proof, RELEASE)
        self.assertEqual(sentinel.read_text(), "OLD")

    def test_candidate_requires_exact_sha_and_release(self):
        proof = self.checkpoint()
        for digest, release in ((None, RELEASE), ("a"*64, RELEASE), (proof, "other")):
            with self.subTest(digest=digest, release=release), self.assertRaises(ValueError):
                mod.restore_candidate(self.backup, self.candidate, digest, release)
        self.assertFalse(self.candidate.exists())

    def test_same_size_payload_change(self):
        proof = self.checkpoint()
        (self.backup / "files/data/investigation_elite_respawn.json").write_text('{"123":888888}')
        with self.assertRaises(ValueError):
            mod.restore_candidate(self.backup, self.candidate, proof, RELEASE)
        self.assertFalse(self.candidate.exists())

    def test_unexpected_file_rejected(self):
        self.checkpoint()
        (self.backup / "files/data/extra").write_text("bad")
        with self.assertRaises(ValueError):
            mod.verify(self.backup)

    def test_manifest_path_traversal_rejected(self):
        self.checkpoint()
        path = self.backup / "manifest.json"
        data = json.loads(path.read_text())
        data["files"]["data/../escape"] = data["files"]["config.json"]
        path.write_text(json.dumps(data))
        with self.assertRaises(ValueError):
            mod.verify(self.backup)

    def test_symlink_source_file_refused(self):
        outside = self.root / "outside"
        outside.write_text("SHOULD_NOT_READ")
        (self.src / "data/link").symlink_to(outside)
        with self.assertRaises(ValueError):
            self.checkpoint()
        self.assertFalse(self.backup.exists())

    def test_symlink_source_directory_refused(self):
        outside = self.root / "outside"
        outside.mkdir()
        (self.src / "data/my_link").symlink_to(outside, target_is_directory=True)
        with self.assertRaises(ValueError):
            self.checkpoint()
        self.assertFalse(self.backup.exists())

    def test_hardlinked_source_refused(self):
        outside = self.root / "outside"
        outside.write_text("unknown")
        os.link(outside, self.src / "data/my_link")
        with self.assertRaises(ValueError):
            self.checkpoint()
        self.assertFalse(self.backup.exists())

    def test_symlink_payload_refused(self):
        self.checkpoint()
        path = self.backup / "files/data/offering_levels.json"
        path.unlink()
        path.symlink_to(self.src / "data/offering_levels.json")
        with self.assertRaises(ValueError):
            mod.verify(self.backup)

    def test_git_destination_refused(self):
        git = self.root / "repo/.git"
        git.mkdir(parents=True)
        (git / "HEAD").write_text("ref: refs/heads/main\n")
        with self.assertRaises(ValueError):
            mod.checkpoint(self.src, git.parent / "backup", JAR, RELEASE, True)

    def test_output_inside_server_refused(self):
        with self.assertRaises(ValueError):
            mod.checkpoint(self.src, self.src / "unsafe", JAR, RELEASE, True)

    def test_byte_limit(self):
        with self.assertRaises(ValueError):
            mod.checkpoint(self.src, self.backup, JAR, RELEASE, True, 2)
        self.assertFalse(self.backup.exists())

    def test_custom_data_path_refused(self):
        self.cfg["folderStructure"] = {"data": "../other"}
        self.config()
        with self.assertRaises(ValueError):
            self.checkpoint()

    def test_custom_keystore_refused(self):
        self.cfg["server"] = {"http": {"encryption": {"keystore": "../other.p12"}}}
        self.config()
        with self.assertRaises(ValueError):
            self.checkpoint()

    def test_release_tag_mismatch_refused(self):
        with self.assertRaises(ValueError):
            mod.checkpoint(self.src, self.backup, JAR, "wrong", True)

    def test_incomplete_snapshot(self):
        self.backup.mkdir(mode=0o700)
        with self.assertRaises(OSError):
            mod.verify(self.backup)

    def test_snapshot_detects_source_change(self):
        original = mod.inventory
        count = 0
        def changed(*args):
            nonlocal count
            count += 1
            if count == 2:
                (self.src / "data/offering_levels.json").write_text('{"2":5}')
            return original(*args)
        with patch.object(mod, "inventory", side_effect=changed), self.assertRaises(ValueError):
            self.checkpoint()
        self.assertFalse((self.backup / "manifest.json").exists())

    def test_private_mode_change_rejected(self):
        self.checkpoint()
        (self.backup / "files/config.json").chmod(0o644)
        with self.assertRaises(ValueError):
            mod.verify(self.backup)

    def test_cli_does_not_print_config_secrets(self):
        result = subprocess.run([sys.executable, str(SCRIPT), "checkpoint",
                    "--server-dir", str(self.src), "--output", str(self.backup),
                    "--jar", JAR, "--release", RELEASE, "--confirm-stopped"], capture_output=True, text=True)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertNotIn("SYNTHETIC_TOKEN_DO_NOT_LOG", result.stdout + result.stderr)
        self.assertNotIn("SYNTHETIC_PRIVATE_KEY", result.stdout + result.stderr)

    def mongo_manifest(self, release=RELEASE, database="grasscutter"):
        mongo = self.root / "mongo"
        mongo.mkdir(mode=0o700)
        archive = mongo / "store-00.archive.gz"
        archive.write_bytes(b"synthetic archive for manifest-pair test only")
        archive.chmod(0o600)
        data = {"format": 1, "release": release, "config_version": 20,
                "stores": [{"roles": ["game", "server"], "port": 27017,
                            "database": database, "file": archive.name,
                            "size": archive.stat().st_size,
                            "sha256": hashlib.sha256(archive.read_bytes()).hexdigest(),
                            "mongo_version": "7.0.24",
                            "collections": {"players": {"documents": 1, "bson_sha256": "1"*64,
                                "indexes_sha256": "2"*64, "options_sha256": "3"*64}}}]}
        manifest = mongo / "manifest.json"
        manifest.write_text(json.dumps(data))
        manifest.chmod(0o600)
        return mongo, hashlib.sha256(manifest.read_bytes()).hexdigest()

    def test_pair_matches_previous_utility(self):
        proof = self.checkpoint()
        mongo, digest = self.mongo_manifest()
        result = mod.verify_pair(self.backup, proof, mongo, digest, True)
        self.assertEqual(result["status"], "pair-consistent-operator-confirmed-stop-not-activated")
        self.assertEqual(result["files_manifest_sha256"], proof)
        self.assertEqual(result["mongo_manifest_sha256"], digest)

    def test_pair_database_mismatch(self):
        proof = self.checkpoint()
        mongo, digest = self.mongo_manifest(database="different")
        with self.assertRaises(ValueError):
            mod.verify_pair(self.backup, proof, mongo, digest, True)

    def test_pair_release_mismatch(self):
        proof = self.checkpoint()
        mongo, digest = self.mongo_manifest(release="other")
        with self.assertRaises(ValueError):
            mod.verify_pair(self.backup, proof, mongo, digest, True)

    def test_pair_insecure_mongo_permissions_refused(self):
        proof = self.checkpoint()
        mongo, digest = self.mongo_manifest()
        (mongo / "manifest.json").chmod(0o644)
        with self.assertRaises(ValueError):
            mod.verify_pair(self.backup, proof, mongo, digest, True)

    def test_pair_requires_same_stop_confirmation(self):
        proof = self.checkpoint()
        mongo, digest = self.mongo_manifest()
        with self.assertRaises(ValueError):
            mod.verify_pair(self.backup, proof, mongo, digest, False)


if __name__ == "__main__":
    unittest.main()
