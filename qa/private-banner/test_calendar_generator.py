import copy, json, os, pathlib, tempfile, unittest
import calendar_generator as g
SOURCE=pathlib.Path(os.environ.get("TEYVAT_PINNED_BANNER_SOURCE",str(pathlib.Path(__file__).resolve().parents[2]/"src/main/resources/defaults/data/Banners.rotation.json")))
class CalendarTests(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.bytes=SOURCE.read_bytes();cls.source=json.loads(cls.bytes);cls.anchor=g.parse_anchor("2026-12-30T04:00:00Z")
  cls.rows,cls.windows,cls.stats=g.build(cls.bytes,cls.anchor)
 def test_real_source_exact(self):
  self.assertEqual(g.digest(self.bytes),g.EXPECTED_SOURCE_SHA);self.assertEqual(self.stats["periods"],18);self.assertEqual(self.stats["days"],378)
  self.assertEqual(self.stats["max_featured_character5_repeats"],1);self.assertEqual(self.stats["max_featured_weapon5_repeats"],1)
 def test_deterministic_and_only_dates_change(self):
  b,w,s=g.build(self.bytes,self.anchor+17);self.assertEqual(self.stats,s)
  for a,x in zip(self.rows,b):
   self.assertEqual({k:v for k,v in a.items() if k not in ("beginTime","endTime")},{k:v for k,v in x.items() if k not in ("beginTime","endTime")})
  self.assertEqual(w[0]["begin"],self.anchor+17)
 def test_missing_row_reject(self):
  with self.assertRaises(ValueError):g.verify(self.source,self.rows[:-1],self.anchor)
 def test_changed_odds_or_cost_reject(self):
  bad=copy.deepcopy(self.rows);bad[-1]["costItemId"]=999
  with self.assertRaises(ValueError):g.verify(self.source,bad,self.anchor)
 def test_drift_and_tamper_reject(self):
  bad=copy.deepcopy(self.rows);bad[-1]["endTime"]+=1
  with self.assertRaises(ValueError):g.verify(self.source,bad,self.anchor)
  with self.assertRaises(ValueError):g.build(self.bytes+b" ",self.anchor)
 def test_no_overwrite(self):
  with tempfile.TemporaryDirectory() as t:
   p=pathlib.Path(t)/"private";g.write_new(p,b"one")
   with self.assertRaises(FileExistsError):g.write_new(p,b"two")
   self.assertEqual(p.read_bytes(),b"one")
if __name__=="__main__":unittest.main()
