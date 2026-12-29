import tempfile
import unittest
import json
import os
from pathlib import Path
from unittest.mock import patch
from qa_java_mongo import *

class TestQa(unittest.TestCase):
    def test_guard_fails_closed(self):
        with patch.dict(os.environ, {"CUDA_VISIBLE_DEVICES":"0"}, clear=True):
            self.assertIn("CUDA_VISIBLE_DEVICES",cpu_guard())
        with patch.dict(os.environ, {}, clear=True):
            self.assertEqual(run_all()["status"],"BLOCKED")

    def test_hash_tamper(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/"fixture.json"
            value={"documents":[{"_id":1}],"indexes":[]}
            sha=checked_checkpoint(p,value)
            self.assertEqual(checked_load(p,sha),value)
            p.write_bytes(b"bad")
            with self.assertRaisesRegex(RuntimeError,"SHA_MISMATCH"): checked_load(p,sha)

    def test_owned_listener_requires_pid_inode_and_loopback(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d)/"999";(root/"fd").mkdir(parents=True);(root/"net").mkdir()
            (root/"fd"/"8").symlink_to("socket:[555]")
            f=root/"net"/"tcp"
            f.write_text("header\n0: 0100007F:4567 00000000:0000 0A 0:0 00:0 0 0 0 555\n")
            self.assertTrue(owns_loopback_listener(999,0x4567,Path(d)))
            f.write_text(f.read_text().replace("0100007F","00000000"))
            self.assertFalse(owns_loopback_listener(999,0x4567,Path(d)))
            f.write_text(f.read_text().replace("00000000:4567","0100007F:4567").replace("555","556"))
            self.assertFalse(owns_loopback_listener(999,0x4567,Path(d)))

    def test_missing_mongo_is_skip_not_pass(self):
        inv={"tools":{"mongod":{"available":False}},"pymongo_available":False}
        self.assertEqual(mongo_smoke(Path("/unused"),inv)["status"],"SKIPPED")

    def test_official_url_allowlist(self):
        for url in ("https://pgp.mongodb.com/server-8.0.asc","https://repo.mongodb.org/apt/ubuntu/","https://pypi.org/pypi/pymongo/4.17.0/json"):
            self.assertTrue(official_url(url))
        for url in ("http://repo.mongodb.org/a","https://repo.mongodb.org.evil.example/a","https://user@pypi.org/x","https://pypi.org:8080/"):
            self.assertFalse(official_url(url))

    def test_signed_release_parser(self):
        path="multiverse/binary-amd64/Packages.gz"
        h="a"*64
        self.assertEqual(release_index("SHA256:\n "+h+" 42 "+path+"\n",path),(h,42))
        with self.assertRaises(ValueError):release_index("SHA256:\n",path)

    def test_package_cap_and_pin(self):
        sample="Package: mongodb-org-server\nArchitecture: amd64\nVersion: 8.0.12\nSize: 123\nInstalled-Size: 450\nFilename: dists/jammy/mongodb-org/8.0/x_amd64.deb\nSHA256: "+"b"*64+"\n"
        self.assertEqual(choose_server_package(sample)["Version"],"8.0.12")
        with self.assertRaises(ValueError):choose_server_package(sample.replace("Size: 123","Size: 999999999"))
        with self.assertRaises(ValueError):choose_server_package(sample.replace("8.0.12","8.0.13"))

if __name__=="__main__":unittest.main()

