import json, pathlib, tempfile, unittest, threading, http.server, os, socket, time, subprocess
from unittest.mock import patch
import native_account_qa as q
class Tests(unittest.TestCase):
 def test_owned_listeners(self):
  for kind,proto in [(socket.SOCK_STREAM,"tcp"),(socket.SOCK_DGRAM,"udp")]:
   with socket.socket(socket.AF_INET,kind) as s:
    s.bind(("127.0.0.1",0))
    if kind==socket.SOCK_STREAM:s.listen()
    self.assertTrue(q.owned_port(os.getpid(),s.getsockname()[1],proto))
    self.assertFalse(q.owned_port(os.getpid(),s.getsockname()[1]+1,proto))
 def test_duplicate_port_block(self):
  with self.assertRaises(q.Blocked):q.preflight_ports((12345,12345,12346))
 def test_resource_reject_symlink_and_size(self):
  with tempfile.TemporaryDirectory() as t:
   p=pathlib.Path(t)
   for n in ("ExcelBinOutput","BinOutput"):(p/n).mkdir()
   (p/"BinOutput"/"x").write_bytes(b"123")
   self.assertEqual(q.tree_info(p),(1,3))
   (p/"link").symlink_to(p/"BinOutput"/"x")
   with self.assertRaises(q.Blocked):q.tree_info(p)
 def test_new_file_refuses_overwrite(self):
  with tempfile.TemporaryDirectory() as t:
   p=pathlib.Path(t)/"x";q.new_file(p,b"one")
   with self.assertRaises(FileExistsError):q.new_file(p,b"two")
   self.assertEqual(p.read_bytes(),b"one")
 def test_env_no_inherited_permanent_or_provision(self):
  with patch.dict(os.environ,{"TEYVAT_PERMANENT_F2P":"1","TEYVAT_PERMANENT_PROVISION":"1","TEYVAT_QA_SESSION":"private"}):
   e=q.clean_env(True,100,"a"*64,False)
   self.assertNotIn("TEYVAT_PERMANENT_F2P",e);self.assertNotIn("TEYVAT_PERMANENT_PROVISION",e);self.assertNotIn("TEYVAT_QA_SESSION",e);self.assertEqual(e["TEYVAT_NATURAL_QA"],"1")
 def test_overlay_pin_cannot_override_verified_candidate(self):
  with tempfile.TemporaryDirectory() as t:
   p=pathlib.Path(t)/"fake.jar";p.write_bytes(b"wrong")
   self.assertFalse(q.overlay_pin_matches(p,q.sha(p)))
   self.assertFalse(q.overlay_pin_matches(p,q.OVERLAY))
  p=pathlib.Path(__file__).with_name("Teyvat-v16-natural-clean-story-qa-candidate10-fidelity-overlay.jar")
  self.assertTrue(q.overlay_pin_matches(p,q.OVERLAY))
  self.assertFalse(q.overlay_pin_matches(p,"0"*64))
 def test_shutdown_gate(self):
  x={"exit":-15,"forced":False,"markers":["shutdown_completed"]}
  self.assertTrue(q.server_ok(x));self.assertFalse(q.server_ok({**x,"markers":["shutdown_completed","save_failure"]}));self.assertFalse(q.server_ok({**x,"forced":True}))
 def test_actual_loopback_http_contract_with_synthetic_server(self):
  name="qa_example";secret="synthetic-private";seen=[]
  class Handler(http.server.BaseHTTPRequestHandler):
   def log_message(self,*a):pass
   def do_POST(self):
    n=int(self.headers["Content-Length"]);body=self.rfile.read(n);seen.append(self.path)
    if self.path=="/account/register":
     import urllib.parse
     fields=urllib.parse.parse_qs(body.decode())
     answer={"result":"OK" if fields["username"][0]==name and fields["password"][0]==secret else "DISABLED"}
    else:
     fields=json.loads(body)
     answer={"retcode":0,"data":{"account":{"uid":"123","token":"x"*40}}} if fields["account"]==name+"&&"+secret else {"retcode":-3201}
    b=json.dumps(answer).encode();self.send_response(200);self.end_headers();self.wfile.write(b)
  server=http.server.HTTPServer(("127.0.0.1",0),Handler);th=threading.Thread(target=server.serve_forever,daemon=True);th.start()
  try:
   self.assertEqual(q.register(server.server_port,name,secret),"OK")
   uid,token=q.auth_round(server.server_port,name,secret)
   self.assertEqual(uid,"123");self.assertEqual(len(token),40);self.assertEqual(len(seen),5)
  finally:server.shutdown();server.server_close();th.join()
if __name__=="__main__":unittest.main()
