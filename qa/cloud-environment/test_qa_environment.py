import os, pathlib, tempfile, unittest, sys, json, subprocess
from unittest.mock import patch
import qa_environment as q
class Guards(unittest.TestCase):
    def test_gpu_env(self):
        with patch.dict(os.environ,{"COLAB_GPU":"1"}):
            self.assertIn("COLAB_GPU",q.accelerator_signals())
    def test_preflight_blocks(self):
        with patch.object(q,"accelerator_signals",return_value=["test"]):
            self.assertEqual(q.preflight()["status"],"BLOCKED")
            with self.assertRaises(RuntimeError):q.require_safe()
    def test_existing_directory_untouched(self):
        with tempfile.TemporaryDirectory() as t:
            d=pathlib.Path(t);p=d/"existing";p.write_text("immutable")
            with self.assertRaises(FileExistsError):q.io_bench(d)
            self.assertEqual(p.read_text(),"immutable")
    def test_real_synthetic_io(self):
        with tempfile.TemporaryDirectory() as t:
            d=pathlib.Path(t)/"fresh";res=q.io_bench(d)
            self.assertEqual([r["bytes"] for r in res["results"]],[2**20,10*2**20,32*2**20,16*4096])
            self.assertTrue(all(r["verified"] for r in res["results"]))
            self.assertFalse(d.exists())
    def test_sha_corruption(self):
        with tempfile.TemporaryDirectory() as t:
            d=pathlib.Path(t)/"fresh"
            with patch.object(q,"sha",return_value="wrong"):
                with self.assertRaises(RuntimeError):q.io_bench(d)
            self.assertFalse(d.exists())
    def test_wine_plan_unknown_disk_blocks(self):
        with patch.object(q,"require_safe"),patch.object(q.os,"geteuid",return_value=0),patch.object(q,"run",side_effect=[{"status":"FAIL"},{"status":"FAIL"},{"status":"PASS","output":"\'https://example.invalid/wine.deb\' wine.deb 100 SHA256:abc"}]):
            self.assertEqual(q.install_graphics(wine=True)["status"],"BLOCKED")
    def test_timeout(self):
        self.assertEqual(q.run([sys.executable,"-c","import time;time.sleep(5)"],.1)["status"],"TIMEOUT")
    def test_cli_drive_path_rejected(self):
        p=subprocess.run([sys.executable,str(pathlib.Path(q.__file__)),"drive","--drive-run","/tmp/other/run-123"],capture_output=True)
        self.assertNotEqual(p.returncode,0)
if __name__=="__main__":unittest.main()
