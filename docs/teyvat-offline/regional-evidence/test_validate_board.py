import copy
import json
from pathlib import Path
import unittest
from validate_board import validate

BOARD=json.loads(Path(__file__).with_name("REGIONAL_PROGRESS.json").read_text(encoding="utf8"))

class ValidateBoardTests(unittest.TestCase):
    def test_written_board(self):
        r=validate(BOARD)
        self.assertEqual(r["regions"],8)
        self.assertEqual(r["categories"],24)
        self.assertEqual(r["evidence_items"],71)
        self.assertEqual(r["scope_kind_counts"]["world_system_context_not_quest_completion"],17)
    def test_missing_region(self):
        b=copy.deepcopy(BOARD); b["regions"].pop()
        with self.assertRaises(ValueError): validate(b)
    def test_synthetic_client_claim(self):
        b=copy.deepcopy(BOARD)
        e=b["regions"][0]["categories"]["archon"][0]
        e["origin"]="FORK_SYNTHETIC"
        with self.assertRaises(ValueError): validate(b)
    def test_unknown_status(self):
        b=copy.deepcopy(BOARD)
        b["regions"][0]["categories"]["archon"][0]["status"]="SUCCESS"
        with self.assertRaises(ValueError): validate(b)
    def test_unknown_id_reference(self):
        b=copy.deepcopy(BOARD)
        e=next(e for r in b["regions"] for l in r["categories"].values() for e in l if "known_ids" in e)
        e["known_ids"][0]["reference"]="invented"
        with self.assertRaises(ValueError): validate(b)
    def test_regional_all_complete_claim(self):
        b=copy.deepcopy(BOARD); b["regions"][0]["regional_completion_proven"]=True
        with self.assertRaises(ValueError): validate(b)
    def test_no_own_full_walk(self):
        b=copy.deepcopy(BOARD); b["our_execution"]["full_story_walk"]=True
        with self.assertRaises(ValueError): validate(b)

if __name__=="__main__": unittest.main()
