import unittest, os
from unittest.mock import patch
import qa_environment as q
class Tests(unittest.TestCase):
    def plan(self,download=107000000,disk="688 MB",summary="0 upgraded, 12 newly installed, 0 to remove",host="archive.ubuntu.com"):
        return {"status":"PASS","output":f"{summary}\nAfter this operation, {disk} of additional disk space will be used.\n'https://{host}/wine.deb' wine.deb {download} SHA256:abc"}
    def runplan(self,plan,compile=False):
        with patch.object(q,"require_safe"),patch.object(q.os,"geteuid",return_value=0),patch.object(q.shutil,"disk_usage",return_value=type("D",(),{"free":10*2**30})()),patch.object(q,"run",side_effect=[{"status":"FAIL"}]*(1 if compile else 2)+[plan,{"status":"PASS"}]) as runner:
            result=q.install_graphics(wine=not compile,compiler=compile)
            return result,runner.call_count
    def test_wine_prior_report_plan(self):
        r,n=self.runplan(self.plan());self.assertEqual(r["status"],"ATTEMPTED");self.assertEqual(r["planned_disk_bytes"],688000000);self.assertEqual(n,4)
    def test_wine_disk_reject(self):
        r,n=self.runplan(self.plan(disk="1.2 GB"));self.assertEqual(r["status"],"BLOCKED");self.assertEqual(n,3)
    def test_wine_download_reject(self):
        r,n=self.runplan(self.plan(download=135000000));self.assertEqual(r["status"],"BLOCKED");self.assertEqual(n,3)
    def test_upgrade_reject(self):
        r,n=self.runplan(self.plan(summary="1 upgraded, 12 newly installed, 0 to remove"));self.assertEqual(r["status"],"BLOCKED");self.assertEqual(n,3)
    def test_host_reject(self):
        r,n=self.runplan(self.plan(host="example.com"));self.assertEqual(r["status"],"BLOCKED");self.assertEqual(n,3)
    def test_compiler_independent_bound(self):
        r,n=self.runplan(self.plan(download=95*2**20,disk="500 MB"),True);self.assertEqual(r["status"],"ATTEMPTED");self.assertEqual(n,3)
    def test_compiler_over_disk(self):
        r,n=self.runplan(self.plan(download=90*2**20,disk="600 MB"),True);self.assertEqual(r["status"],"BLOCKED");self.assertEqual(n,2)
if __name__=="__main__":unittest.main()
