import copy,json,unittest
from pathlib import Path
from validate_native_replay_evidence import validate

MANIFEST=json.loads((Path(__file__).resolve().parents[3]/"docs/teyvat-offline/native-replay-evidence/native_replay_evidence.json").read_text())
class Ledger(unittest.TestCase):
    def test_actual_summary(self):
        result=validate(MANIFEST);self.assertEqual(result["status"],"PASS_EVIDENCE_LEDGER")
        self.assertEqual(MANIFEST["sessions"][1]["unique_finish"],91)
        self.assertEqual(MANIFEST["sessions"][1]["scene_posts"],10)
    def reject(self,mutator):
        d=copy.deepcopy(MANIFEST);mutator(d)
        with self.assertRaises(ValueError):validate(d)
    def test_no_count_promotion(self):
        self.reject(lambda d:d["sessions"][1].update(unique_finish=99))
        self.reject(lambda d:d.update(cross_session_unique_union=258))
        self.reject(lambda d:d["sessions"][1].update(full_ordered_scene_epochs=10))
    def test_no_fabricated_payload_or_plot_token(self):
        self.reject(lambda d:d["cases"][2].update(raw_plot_token=201207))
        self.reject(lambda d:d["cases"][0].update(raw_request_payload={}))
    def test_no_grant_or_fixture_promotion(self):
        self.reject(lambda d:d["cases"][0].update(natural_acquisition_proven=True))
        self.reject(lambda d:d["cases"][3].update(production_bug_proven=True))
    def test_no_speed_multiplier_inference(self):
        self.reject(lambda d:d["cases"][4].update(measured_speed_factor=5))
    def test_no_filtered_revive_or_full_quest_promotion(self):
        self.reject(lambda d:d["cases"][5].update(full_handshake_proven_from_excerpt=True))
        self.reject(lambda d:d["cases"][6].update(whole_quest_completion=True))
if __name__=="__main__":unittest.main()
