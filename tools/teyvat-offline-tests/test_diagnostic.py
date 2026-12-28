import importlib.util
import json
import os
from pathlib import Path
import stat
import subprocess
import sys
import tempfile
import unittest


SCRIPT = Path(__file__).resolve().parents[1] / "teyvat-diagnostic.py"
spec = importlib.util.spec_from_file_location("teyvat_diagnostic", SCRIPT)
diag = importlib.util.module_from_spec(spec)
spec.loader.exec_module(diag)
BASE_ARGS = [
    "--event", "quest", "--outcome", "missing",
    "--server-release", "v7.3.0-15", "--server-commit", diag.BASELINE_COMMIT,
]
VALID = b"time=2026-12-28T13:00:00+03:00 event=quest outcome=missing scene_id=3 quest_id=1234\n"


class DiagnosticTests(unittest.TestCase):
    def call(self, *args):
        return subprocess.run([sys.executable, str(SCRIPT), *BASE_ARGS, *map(str, args)],
                              capture_output=True, text=True, check=False)

    def test_cli_minimal_report(self):
        result = self.call("--scene-id", "3", "--quest-id", "1234",
                           "--observed-at", "2026-12-28T13:00:00+03:00")
        self.assertEqual(0, result.returncode, result.stderr)
        report = json.loads(result.stdout)
        self.assertEqual("7.3.0", report["baseline"]["client_version"])
        self.assertEqual(diag.BASELINE_COMMIT, report["reported_build"]["server_commit"])
        self.assertEqual("user_supplied_not_verified", report["reported_build"]["verification"])
        self.assertEqual("2026-12-28T10:00:00Z", report["observation"]["observed_at_utc"])
        self.assertEqual(3, report["observation"]["scene_id"])
        self.assertEqual(1234, report["observation"]["quest_id"])
        self.assertNotIn("sanitized_excerpt", report)

    def test_malformed_ids_and_time_rejected(self):
        for args in (("--scene-id", "4294967296"), ("--quest-id", "-1"),
                     ("--quest-id", "SECRET-token"), ("--observed-at", "2026-12-28T13:00:00"),
                     ("--observed-at", "2026-13-28T13:00:00Z"),
                     ("--observed-at", "2026-12-28T13:00:00+00:60"),
                     ("--server-commit", "short"), ("--server-release", "v7.4.0-15")):
            with self.subTest(args=args):
                result = self.call(*args)
                self.assertNotEqual(0, result.returncode)
                self.assertEqual("", result.stdout)
                self.assertNotIn("SECRET", result.stderr)

    def test_invalid_cli_never_echoes_supplied_text(self):
        for args in (("--event", "SECRET-email@example.com"), ("--secret-argument", "PRIVATE")):
            result = self.call(*args)
            self.assertNotEqual(0, result.returncode)
            self.assertEqual("", result.stdout)
            self.assertNotIn("SECRET", result.stderr)
            self.assertNotIn("PRIVATE", result.stderr)

    def test_boundary_ids(self):
        result = self.call("--scene-id", "0", "--quest-id", "4294967295")
        report = json.loads(result.stdout)
        self.assertEqual(0, report["observation"]["scene_id"])
        self.assertEqual(4294967295, report["observation"]["quest_id"])

    def test_exact_grammar_rejects_extra_fields_and_raw_data(self):
        for line in (b"user=Ramon password=SECRET", VALID.rstrip()+b" token=SECRET",
                     VALID.rstrip().replace(b"quest", b"unsupported", 1),
                     VALID.rstrip().replace(b"missing", b"email"),
                     VALID.rstrip().replace(b"1234", b"4294967296"),
                     VALID.rstrip().replace(b"+03:00", b""),
                     b"\xff" + VALID.rstrip()):
            with self.subTest(line=line):
                self.assertIsNone(diag.parse_record(line))
        self.assertEqual(3, diag.parse_record(VALID.rstrip()+b"\r")["scene_id"])

    def test_sanitized_excerpt_drops_all_arbitrary_content(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "private-name.txt"
            path.write_bytes(b"mail@example.com password=TOPSECRET mongo://host/token\n"
                             + VALID + VALID.rstrip()+b" extra=LEAK\n")
            result = self.call("--diagnostic-file", path)
            self.assertEqual(0, result.returncode, result.stderr)
            excerpt = json.loads(result.stdout)["sanitized_excerpt"]
            self.assertEqual(1, len(excerpt["records"]))
            self.assertEqual(2, excerpt["rejected_lines_in_window"])
            for forbidden in ("TOPSECRET","mail@example.com","mongo","LEAK","private-name.txt",folder):
                self.assertNotIn(forbidden,result.stdout)

    def test_bounded_tail_and_output(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "diag.txt"
            # The old record and arbitrary private text are outside the final bounded tail.
            path.write_bytes(VALID.replace(b"1234", b"9876") + b"PRIVATE\n" * 5000 + VALID * 100)
            excerpt = diag.read_excerpt(path)
            self.assertTrue(excerpt["tail_window_truncated"])
            self.assertEqual(diag.MAX_INPUT_BYTES,excerpt["input_bytes_limit"])
            self.assertEqual(12,len(excerpt["records"]))
            self.assertEqual(28,excerpt["omitted_valid_records"])
            dumped = json.dumps(excerpt)
            self.assertNotIn("9876",dumped)
            self.assertNotIn("PRIVATE",dumped)

    def test_input_symlink_and_nontext_and_directory_rejected(self):
        with tempfile.TemporaryDirectory() as folder:
            folder = Path(folder)
            valid = folder / "valid.txt"
            valid.write_bytes(VALID)
            (folder / "link.txt").symlink_to(valid)
            (folder / "server.log").write_bytes(VALID)
            (folder / "directory.txt").mkdir()
            for path in (folder/"link.txt",folder/"server.log",folder/"directory.txt"):
                result = self.call("--diagnostic-file",path)
                self.assertNotEqual(0,result.returncode)
                self.assertEqual("",result.stdout)
                self.assertNotIn(str(path),result.stderr)

    @unittest.skipUnless(hasattr(os, "mkfifo"), "FIFO available on Linux")
    def test_fifo_rejected_without_blocking(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "pipe.txt"
            os.mkfifo(path)
            with self.assertRaises(ValueError):
                diag.read_excerpt(path)

    def test_output_private_no_overwrite(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "report.json"
            first = self.call("--output", path)
            self.assertEqual(0,first.returncode,first.stderr)
            self.assertEqual("",first.stdout)
            saved = path.read_bytes()
            self.assertEqual(0o600,stat.S_IMODE(path.stat().st_mode))
            second = self.call("--output",path)
            self.assertNotEqual(0,second.returncode)
            self.assertEqual(saved,path.read_bytes())

    def test_output_nonjson_rejected(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "data.bin"
            self.assertNotEqual(0, self.call("--output",path).returncode)
            self.assertFalse(path.exists())

    def test_existing_symlink_output_does_not_touch_target(self):
        with tempfile.TemporaryDirectory() as folder:
            original = Path(folder) / "original"
            original.write_bytes(b"preserved")
            link = Path(folder) / "report.json"
            link.symlink_to(original)
            self.assertNotEqual(0,self.call("--output",link).returncode)
            self.assertEqual(b"preserved",original.read_bytes())


if __name__ == "__main__":
    unittest.main()
