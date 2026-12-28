"""Standard-library safety regression tests, no MongoDB needed."""
import hashlib
import importlib.util
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import MagicMock, patch

SCRIPT = Path(__file__).resolve().parents[1] / "tools/teyvat-save-safety.py"
spec = importlib.util.spec_from_file_location("save_safety", SCRIPT)
mod = importlib.util.module_from_spec(spec)
spec.loader.exec_module(mod)


def fixture(root):
    archive = root / "store-00.archive.gz"
    archive.write_bytes(b"synthetic archive")
    manifest = {"format": 1, "release": "v7.3.0-15", "config_version": 20,
                "stores": [{"roles": ["game", "server"], "port": 27017,
                            "database": "grasscutter", "file": archive.name,
                            "size": archive.stat().st_size, "sha256": mod.sha256(archive),
                            "mongo_version": "7.0.24",
                            "collections": {"players": {"documents": 1,
                                           "bson_sha256": "1"*64,
                                           "indexes_sha256": "2"*64,
                                           "options_sha256": "3"*64}}}]}
    (root / "manifest.json").write_text(json.dumps(manifest))
    return manifest


class SaveSafetyTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)

    def tearDown(self):
        self.tmp.cleanup()

    def test_loopback_uri(self):
        self.assertEqual(mod.parse_local_uri("mongodb://localhost"), 27017)
        self.assertEqual(mod.parse_local_uri("mongodb://127.0.0.1:37017/"), 37017)

    def test_reject_remote_auth_and_uri_options(self):
        for uri in ("mongodb://192.168.0.1:27017", "mongodb+srv://localhost",
                    "mongodb://a:b@localhost", "mongodb://localhost/db",
                    "mongodb://localhost?replicaSet=x", "mongodb://localhost:0"):
            with self.subTest(uri=uri), self.assertRaises(ValueError):
                mod.parse_local_uri(uri)

    def test_config_dedup(self):
        config = self.root / "config.json"
        config.write_text(json.dumps({"version": 20, "databaseInfo": {
            "game": {"collection": "grasscutter", "connectionUri": "mongodb://localhost:27017"},
            "server": {"collection": "grasscutter", "connectionUri": "mongodb://127.0.0.1"}}}))
        _, stores = mod.read_stores(config)
        self.assertEqual(stores, [{"port": 27017, "database": "grasscutter",
                                  "roles": ["game", "server"]}])

    def test_two_distinct_stores(self):
        config = self.root / "config.json"
        config.write_text(json.dumps({"version": 20, "databaseInfo": {
            "game": {"collection": "game", "connectionUri": "mongodb://localhost:27017"},
            "server": {"collection": "dispatch", "connectionUri": "mongodb://localhost:27018"}}}))
        _, stores = mod.read_stores(config)
        self.assertEqual(len(stores), 2)

    def test_reserved_and_unsafe_database_names(self):
        for name in ("admin", "ADMIN", "local", "a.b", "a*", "a/b", "", "a b"):
            with self.subTest(name=name), self.assertRaises(ValueError):
                mod.valid_db(name)

    def test_verify_exact_digest(self):
        manifest = fixture(self.root)
        self.assertEqual(mod.verify(self.root, mod.manifest_sha(self.root)), manifest)

    def test_verify_bad_archive_no_restore(self):
        fixture(self.root)
        path = self.root / "store-00.archive.gz"
        path.write_bytes(b"synthetic archivE")  # same size; content mismatch
        with patch.object(mod, "local_client") as client, self.assertRaises(ValueError):
            mod.restore_test(self.root, 28017, "v7.3.0-15", mod.manifest_sha(self.root))
        client.assert_not_called()

    def test_missing_manifest(self):
        with self.assertRaises(ValueError):
            mod.verify(self.root)

    def test_verify_manifest_tamper(self):
        manifest = fixture(self.root)
        digest = mod.manifest_sha(self.root)
        manifest["release"] = "v7.3.0-16"
        (self.root / "manifest.json").write_text(json.dumps(manifest))
        with self.assertRaises(ValueError):
            mod.verify(self.root, digest)

    def test_archive_path_traversal(self):
        manifest = fixture(self.root)
        manifest["stores"][0]["file"] = "../outside.archive.gz"
        (self.root / "manifest.json").write_text(json.dumps(manifest))
        with self.assertRaises(ValueError):
            mod.verify(self.root)

    def test_archive_symlink_rejected(self):
        fixture(self.root)
        archive = self.root / "store-00.archive.gz"
        replacement = archive.rename(self.root / "replace")
        archive.symlink_to(replacement)
        with self.assertRaises(ValueError):
            mod.verify(self.root)

    def test_source_and_default_ports_refused(self):
        manifest = fixture(self.root)
        manifest["stores"][0]["port"] = 28017
        (self.root / "manifest.json").write_text(json.dumps(manifest))
        for port in (27017, 28017, 1023):
            with self.subTest(port=port), patch.object(mod, "local_client") as client, self.assertRaises(ValueError):
                mod.restore_test(self.root, port, "v7.3.0-15", mod.manifest_sha(self.root))
            client.assert_not_called()

    def test_release_mismatch_refused(self):
        fixture(self.root)
        with patch.object(mod, "local_client") as client, self.assertRaises(ValueError):
            mod.restore_test(self.root, 28017, "other", mod.manifest_sha(self.root))
        client.assert_not_called()

    def test_cli_requires_stopped_confirmation(self):
        output = self.root / "backup"
        result = subprocess.run([sys.executable, str(SCRIPT), "backup", "--config", "not-needed",
                   "--output", str(output), "--release", "v7.3.0-15"],
                   capture_output=True, text=True)
        self.assertNotEqual(result.returncode, 0)
        self.assertFalse(output.exists())

    def test_cli_verify(self):
        fixture(self.root)
        result = subprocess.run([sys.executable, str(SCRIPT), "verify", str(self.root),
                   "--manifest-sha256", mod.manifest_sha(self.root)], capture_output=True, text=True)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("verification passed", result.stdout)

    def test_backup_existing_dir_never_overwritten(self):
        config = self.root / "config.json"
        config.write_text(json.dumps({"version": 20, "databaseInfo": {
            k: {"collection": "grasscutter", "connectionUri": "mongodb://localhost:27017"}
            for k in ("game", "server")}}))
        sentinel = self.root / "keep"
        sentinel.write_text("old")
        with patch.object(mod, "local_client") as client, self.assertRaises(FileExistsError):
            mod.backup(config, self.root, "v7.3.0-15", True)
        client.assert_not_called()
        self.assertEqual(sentinel.read_text(), "old")


    def test_restore_requires_manifest_proof(self):
        fixture(self.root)
        with patch.object(mod, "local_client") as client, self.assertRaises(ValueError):
            mod.restore_test(self.root, 28017, "v7.3.0-15", None)
        client.assert_not_called()

    def test_changed_source_leaves_incomplete_backup(self):
        config = self.root / "config.json"
        config.write_text(json.dumps({"version": 20, "databaseInfo": {
            k: {"collection": "grasscutter", "connectionUri": "mongodb://localhost:27017"}
            for k in ("game", "server")}}))
        output = self.root / "new-backup"
        client = MagicMock()
        client.server_info.return_value = {"version": "7.0.24"}
        with patch.object(mod, "local_client") as open_db, patch.object(mod, "snapshot", side_effect=[{"before": 1}, {"after": 2}]), patch.object(mod, "run_tool"):
            open_db.return_value.__enter__.return_value = client
            with self.assertRaisesRegex(ValueError, "source changed"):
                mod.backup(config, output, "v7.3.0-15", True)
        self.assertTrue(output.is_dir())
        self.assertFalse((output / "manifest.json").exists())


if __name__ == "__main__":
    unittest.main()
