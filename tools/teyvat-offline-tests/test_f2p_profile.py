import copy
import importlib.util
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

SCRIPT = Path(__file__).resolve().parents[1] / "teyvat-f2p-profile.py"
spec = importlib.util.spec_from_file_location("profile", SCRIPT)
profile = importlib.util.module_from_spec(spec)
spec.loader.exec_module(profile)


def fixture():
    result = {"version": 20, "databaseInfo": {"uri": "synthetic-secret-not-for-output"}}
    for path, value in profile.SETTINGS.items():
        node = result
        parts = path.split(".")
        for part in parts[:-1]:
            node = node.setdefault(part, {})
        node[parts[-1]] = (
            not value if type(value) is bool else 42 if type(value) is int
            else 2.0 if type(value) is float else ["old"] if type(value) is list
            else "old"
        )
    result["server"]["game"]["gameOptions"]["bannerRotation"]["start"] = "2026-12-28T00:00:00Z"
    return result


class ProfileTests(unittest.TestCase):
    def test_all_settings_and_unrelated_keys(self):
        source = fixture()
        before = copy.deepcopy(source)
        result, changed = profile.apply_profile(source)
        self.assertEqual(source, before)
        self.assertEqual(len(changed), len(profile.SETTINGS))
        self.assertEqual(result["databaseInfo"], before["databaseInfo"])
        self.assertEqual(result["server"]["game"]["gameOptions"]["bannerRotation"]["start"],
                         before["server"]["game"]["gameOptions"]["bannerRotation"]["start"])
        for key, expected in profile.SETTINGS.items():
            node = result
            for part in key.split("."):
                node = node[part]
            self.assertEqual(node, expected)

    def test_idempotent(self):
        once, _ = profile.apply_profile(fixture())
        twice, changes = profile.apply_profile(once)
        self.assertEqual(once, twice)
        self.assertEqual(changes, [])

    def test_missing_path(self):
        source = fixture()
        del source["server"]["game"]["gameOptions"]["questing"]
        with self.assertRaises(ValueError):
            profile.apply_profile(source)

    def test_wrong_version(self):
        source = fixture()
        source["version"] = 19
        with self.assertRaises(ValueError):
            profile.apply_profile(source)

    def test_wrong_type(self):
        source = fixture()
        source["server"]["game"]["gameOptions"]["storyKeys"] = True
        with self.assertRaises(ValueError):
            profile.apply_profile(source)

    def test_dry_run_and_no_overwrite(self):
        with tempfile.TemporaryDirectory() as tmp:
            source = Path(tmp) / "config.json"
            target = Path(tmp) / "new.json"
            source.write_text(json.dumps(fixture()), encoding="utf-8")
            before = source.read_bytes()
            cmd = [sys.executable, str(SCRIPT), str(source)]
            dry = subprocess.run(cmd, capture_output=True, text=True, check=True)
            self.assertNotIn("synthetic-secret", dry.stdout)
            self.assertFalse(target.exists())
            self.assertEqual(source.read_bytes(), before)
            subprocess.run(cmd + ["--output", str(target)], capture_output=True, check=True)
            self.assertEqual(json.loads(target.read_text()), profile.apply_profile(fixture())[0])
            self.assertEqual(target.stat().st_mode & 0o777, 0o600)
            first = target.read_bytes()
            self.assertNotEqual(subprocess.run(cmd + ["--output", str(target)], capture_output=True).returncode, 0)
            self.assertEqual(target.read_bytes(), first)
            self.assertNotEqual(subprocess.run(cmd + ["--output", str(source)], capture_output=True).returncode, 0)
            self.assertEqual(source.read_bytes(), before)

    def test_invalid_schema_writes_nothing(self):
        with tempfile.TemporaryDirectory() as tmp:
            source = Path(tmp) / "config.json"
            target = Path(tmp) / "new.json"
            source.write_text("{}")
            result = subprocess.run([sys.executable, str(SCRIPT), str(source), "--output", str(target)],
                                    capture_output=True)
            self.assertNotEqual(result.returncode, 0)
            self.assertFalse(target.exists())


if __name__ == "__main__":
    unittest.main()
