import unittest
from story_native_crosswalk import compare


class CrosswalkTest(unittest.TestCase):
    def test_disjoint_statuses_and_repeated_ids(self):
        n = {"sessions": [{"finish_ids": [10, 10, 11, 12, 13, 14], "speed_context": "mixed", "assisted": True}]}
        w = {"steps": [{"sub":10,"how":"done"},{"sub":11,"how":"forced"},
                       {"sub":12,"how":"seeded"},{"sub":13,"how":"done"},
                       {"sub":13,"how":"forced"},{"sub":15,"how":"unplayable"}]}
        r = compare(n,w)
        self.assertEqual(r["native_finish_observations_in_input"],6)
        self.assertEqual(r["native_unique_finish_ids"],5)
        self.assertEqual(r["intersection_ids_by_walk_status"]["done"],[10])
        self.assertEqual(r["intersection_ids_by_walk_status"]["forced"],[11])
        self.assertEqual(r["intersection_ids_by_walk_status"]["seeded"],[12])
        self.assertEqual(r["intersection_ids_by_walk_status"]["conflicting"],[13])
        self.assertEqual(r["native_ids_not_in_walk_journal"],[14])
        self.assertEqual(r["walk_ids_not_observed_native"],[15])

    def test_no_journal_means_unknown_not_failure(self):
        r = compare({"sessions":[{"finish_ids":[123]}]})
        self.assertFalse(r["walk_available"])
        self.assertIsNone(r["native_ids_not_in_walk_journal"])
        self.assertEqual(r["native_by_provenance"],{"unknown:unknown":[123]})

    def test_speed_provenance_not_promoted(self):
        r = compare({"sessions":[{"finish_ids":[1],"speed_context":"1x","assisted":False},
                                 {"finish_ids":[1,2],"speed_context":"accelerated","assisted":True}]})
        self.assertEqual(r["native_by_provenance"],{"1x:unassisted":[1],"accelerated:assisted":[1,2]})
        self.assertEqual(r["native_unique_finish_ids"],2)

    def test_unknown_journal_mode(self):
        r = compare({"sessions":[{"finish_ids":[1]}]}, {"steps":[{"sub":1,"how":"other"}]})
        self.assertEqual(r["intersection_ids_by_walk_status"]["unknown"],[1])

    def test_reject_invalid_ids_and_speed(self):
        for x in [False, 0, -1, "1", 1.5]:
            with self.subTest(x=x), self.assertRaises(ValueError):
                compare({"sessions":[{"finish_ids":[x]}]})
        with self.assertRaises(ValueError):
            compare({"sessions":[{"finish_ids":[],"speed_context":"guessed"}]})

    def test_native_aggregate_provenance(self):
        r = compare({"schema":"teyvat-human-qa-aggregate/v1","sessions":[
            {"quest_ids":{"finish":[3]},"speed_provenance":"mixed_requested_native_unverified","artificial_grant_observed":True},
            {"quest_ids":{"finish":[4]},"speed_provenance":"summary_absent","artificial_grant_observed":False}]})
        self.assertEqual(r["native_input_mode"],"unique_ids_per_session")
        self.assertEqual(r["native_by_provenance"],{"mixed:assisted":[3],"unknown:unknown":[4]})

    def test_empty_observed_and_walk_available(self):
        r = compare({"sessions":[]},{"steps":[]})
        self.assertTrue(r["walk_available"])
        self.assertEqual(r["native_ids_not_in_walk_journal"],[])


if __name__ == "__main__":
    unittest.main()
