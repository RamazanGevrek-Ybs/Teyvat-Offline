import copy
import json
import pathlib
import tempfile
import unittest
from story_journal_audit import audit, audit_files, InvalidJournal

BASE = {"savedAt":"2000-01-01T00:00:00","startedFrom":"fixture","rank":1,
        "steps":[{"sub":101,"how":"done"}], "states":{"10":{"101":3}},
        "waiting":{}, "unfinishable":{}, "finishedMains":[10]}
CLEAR = "Errors: 0\n"
def case():
    return copy.deepcopy(BASE)

class AuditTests(unittest.TestCase):
    def test_done_is_simulation_only(self):
        result = audit(case(), CLEAR)
        self.assertEqual(result["verdict"], "SIMULATION_ONLY")
        self.assertEqual(result["actual_client_verified"], 0)
        self.assertFalse(result["full_story_verified"])
    def test_forced_never_pass(self):
        x=case(); x["steps"][0]["how"]="forced"
        r=audit(x,CLEAR); self.assertEqual(r["verdict"],"BLOCKED_OR_SKIPPED"); self.assertEqual(r["forced"],1)
    def test_unplayable_never_pass(self):
        x=case(); x["steps"][0]["how"]="unplayable"
        self.assertEqual(audit(x,CLEAR)["verdict"],"BLOCKED_OR_SKIPPED")
    def test_seeded_partial(self):
        x=case(); x["steps"][0]["how"]="seeded"
        self.assertEqual(audit(x,CLEAR)["verdict"],"PARTIAL_SIMULATION")
    def test_waiting_blocks_and_redacts(self):
        x=case(); x["waiting"]={"102":"PRIVATE_TEXT"}; x["states"]["10"]["102"]=2
        r=audit(x,CLEAR)
        self.assertEqual(r["verdict"],"BLOCKED_OR_SKIPPED")
        self.assertEqual(r["waiting_ids"],[102]); self.assertNotIn("PRIVATE_TEXT",json.dumps(r))
    def test_error_summary_absent(self):
        self.assertEqual(audit(case())["verdict"],"NOT_VERIFIED_ERROR_COUNT")
    def test_reported_errors(self):
        self.assertEqual(audit(case(),"Errors: 2\nPRIVATE_TEXT\n")["verdict"],"REPORTED_ERRORS")
    def test_empty(self):
        x=case(); x["steps"]=[]; x["states"]={}; x["finishedMains"]=[]
        self.assertEqual(audit(x,CLEAR)["verdict"],"NO_STEPS")
    def test_state_not_finished(self):
        x=case(); x["states"]["10"]["101"]=2
        self.assertEqual(audit(x,CLEAR)["journal_state_mismatch_ids"],[101])
    def test_missing_state(self):
        x=case(); x["states"]["10"]={}
        self.assertEqual(audit(x,CLEAR)["missing_state_ids"],[101])
    def test_unjournaled_finished(self):
        x=case(); x["states"]["10"]["102"]=3
        self.assertEqual(audit(x,CLEAR)["finished_without_journal_ids"],[102])
    def test_bad_provenance(self):
        x=case(); x["steps"][0]["how"]="live"
        with self.assertRaises(InvalidJournal): audit(x,CLEAR)
    def test_duplicate_step(self):
        x=case(); x["steps"].append(x["steps"][0])
        with self.assertRaises(InvalidJournal): audit(x,CLEAR)
    def test_duplicate_json_key(self):
        with tempfile.TemporaryDirectory() as tmp:
            f=pathlib.Path(tmp)/"fixture.json"; f.write_text('{"steps":[],"steps":[]}')
            self.assertEqual(audit_files(f)["error_code"],"duplicate_json_key")
    def test_invalid_state_and_bool(self):
        for value in [True,5,-1]:
            x=case(); x["states"]["10"]["101"]=value
            with self.assertRaises(InvalidJournal): audit(x,CLEAR)
    def test_report_error_duplicates(self):
        with self.assertRaises(InvalidJournal): audit(case(),"Errors: 0\nErrors: 0\n")
    def test_unfinishable(self):
        x=case(); x["unfinishable"]={"102":"PRIVATE_TEXT"}
        r=audit(x,CLEAR); self.assertEqual(r["verdict"],"BLOCKED_OR_SKIPPED")
        self.assertEqual(r["unfinishable_ids"],[102])
    def test_extra_main(self):
        x=case(); x["finishedMains"].append(11)
        self.assertEqual(audit(x,CLEAR)["finished_main_without_state_ids"],[11])
    def test_full_file_roundtrip_no_story(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=pathlib.Path(tmp)
            j=root/"test.json"; t=root/"test.txt"
            x=case(); x["startedFrom"]="PRIVATE_NARRATIVE"
            j.write_text(json.dumps(x)); t.write_text("PRIVATE_NARRATIVE\n"+CLEAR)
            result=audit_files(j,t)
            self.assertEqual(result["verdict"],"SIMULATION_ONLY")
            self.assertEqual(result["companion_report_binding"],"UNVERIFIED")
            self.assertNotIn("PRIVATE_NARRATIVE",json.dumps(result))

if __name__ == "__main__":
    unittest.main()
