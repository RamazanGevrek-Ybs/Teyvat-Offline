import json
import tempfile
import unittest
from pathlib import Path
from scene_presence_resource_audit import inventory

class InventoryTest(unittest.TestCase):
    def test_categories_duplicates_and_scope(self):
        with tempfile.TemporaryDirectory() as tmp:
            r=Path(tmp); q=r/"BinOutput"/"Quest"; q.mkdir(parents=True)
            s=r/"Scripts"/"Scene"; s.mkdir(parents=True)
            for sid in range(1,6):
                p=s/str(sid); p.mkdir()
                if sid in (1,2): (p/f"scene{sid}.lua").touch()
                if sid in (1,3): (p/f"scene{sid}_block123.lua").touch()
                if sid==4: (p/f"scene{sid}_group456.lua").touch()
            cond=lambda n:dict(type="QUEST_CONTENT_PRESENT_AT_SPECIFIC_SCENE",param=[n])
            data=dict(subQuests=[dict(subId=100,finishCond=[cond(1),cond(1),cond(2)]),
                                 dict(subId=200,finishCond=[cond(3),cond(4),cond(5)])])
            (q/"1.json").write_text(json.dumps(data))
            (q/"bad.json").write_text("{broken")
            out=inventory(r)
            self.assertEqual(out["scope"],"static-file-coverage-only")
            self.assertEqual(out["parse_errors"],1)
            self.assertEqual(out["unique_quest_count"],2)
            expected={c:1 for c in ("root+block","root-only","block-no-root","group-only","absent")}
            self.assertEqual(out["scene_counts"],expected)
            self.assertEqual(out["reference_counts"],expected)
            self.assertEqual(out["scenes"][0]["quest_ids"],[100])

if __name__=="__main__": unittest.main()
