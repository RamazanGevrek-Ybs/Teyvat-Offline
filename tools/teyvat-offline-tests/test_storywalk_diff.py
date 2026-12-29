import copy
import importlib.util
import json
from pathlib import Path
import tempfile
import unittest

p = Path(__file__).resolve().parents[1] / "teyvat-storywalk-diff.py"
spec = importlib.util.spec_from_file_location("diff", p)
d = importlib.util.module_from_spec(spec)
spec.loader.exec_module(d)


def journal():
    return {"startedFrom": "the prologue", "rank": 1,
            "steps": [{"sub": 11, "how": "done"}, {"sub": 12, "how": "forced"}],
            "states": {"1": {"11": 3,"12": 3,"13": 2,"14": 2}},
            "finishedMains": [], "waiting": {"13":"PRIVATE-TITLE","14":"SECRET"},
            "unfinishable": {"14":"secret details"}}


class DiffTests(unittest.TestCase):
    def test_self_comparison_and_no_narrative(self):
        a = d.validate(journal())
        r = d.compare(a,a,"a","a")
        self.assertTrue(all(v == 0 for v in r["delta"].values()))
        self.assertEqual([],r["changed_sub_ids"])
        self.assertNotIn("SECRET",json.dumps(r))
        self.assertNotIn("PRIVATE",json.dumps(r))

    def test_changed_provenance_and_waiting(self):
        a=d.validate(journal())
        b=journal()
        b["steps"][1]["how"]="done"
        b["steps"].append({"sub":13,"how":"unplayable"})
        b["states"]["1"]["13"]=3
        del b["waiting"]["13"]
        r=d.compare(a,d.validate(b),"a","b")
        self.assertEqual(1,r["delta"]["simulated_done"])
        self.assertEqual(-1,r["delta"]["forced"])
        self.assertEqual(1,r["delta"]["unplayable"])
        self.assertEqual([13],r["waiting_removed"])
        self.assertIn({"before":"forced","after":"done","sub_ids":[12]},r["changed_sub_ids"])

    def test_invalid_journal_provenance_and_state_mismatch(self):
        for update in (
            lambda x: x["steps"].append({"sub":11,"how":"done"}),
            lambda x: x["steps"][0].update(how="unknown"),
            lambda x: x["steps"][0].update(how="seeded"),
            lambda x: x["states"]["1"].update({"11":2}),
            lambda x: x["unfinishable"].update({"15":"x"}),
            lambda x: x.update(startedFrom="snapshot:other"),
        ):
            with self.subTest(update=update):
                x=journal();update(x)
                with self.assertRaises(ValueError): d.validate(x)

    def test_file_identity_and_duplicate_json(self):
        with tempfile.TemporaryDirectory() as folder:
            p=Path(folder)/"story-walk-from.json"
            p.write_text(json.dumps(journal()))
            val,sha=d.load(p)
            self.assertEqual(64,len(sha))
            self.assertEqual(2,len(val["journal"]))
            link=Path(folder)/"sub";link.mkdir()
            path=link/"story-walk-from.json";path.symlink_to(p)
            with self.assertRaises(ValueError):d.load(path)
            p.write_text('{"startedFrom":"the prologue","startedFrom":"other"}')
            with self.assertRaises(ValueError):d.load(p)

    def test_missing_and_failed_states_not_success(self):
        a=d.validate(journal())
        b=journal()
        b["states"]["1"]["15"]=4
        r=d.compare(a,d.validate(b),"a","b")
        self.assertIn({"before":"absent","after":"state_4","sub_ids":[15]},r["changed_sub_ids"])
        self.assertEqual(0,r["delta"]["simulated_done"])


if __name__=="__main__":
    unittest.main()
