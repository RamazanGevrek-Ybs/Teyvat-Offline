"""End-to-end report tests, using exclusively synthetic quest and text fixtures."""
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest


SCRIPT = Path(os.environ.get("STORYWALK_MD_SCRIPT", Path(__file__).resolve().parents[1] / "storywalk-md.py"))


class StorywalkReportTest(unittest.TestCase):
    def generate(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            resources = root / "resources"
            (resources / "ExcelBinOutput").mkdir(parents=True)
            (resources / "TextMap").mkdir()
            output = root / "out"

            # Each main quest has the named outcome; this fixture is invented, not game data.
            # 01: true server-walk done plus an unused alternative branch.
            # 02/03/04: done, but forced/skipped/seeded respectively.
            # 05: unrecognized journal reason. 06: DB finished but journal absent.
            # 07: unreached; 08: blocked; 09: mid-walk waiting.
            main_ids = [9_810_001 + i for i in range(9)]
            kinds = ["done", "forced", "unplayable", "seeded", "other", None, None, None, None]
            steps = [m * 100 + 1 for m in main_ids]
            extra = main_ids[0] * 100 + 2
            mains = [{"id": m, "type": "AQ", "titleHash": m, "series": 1,
                      "unplayable": {str(s): "missing"} if i in (2, 7) else {},
                      "blocked": i == 7}
                     for i, (m, s) in enumerate(zip(main_ids, steps))]
            quest_data = [{"mainId": m, "subId": s, "order": 1}
                          for m, s in zip(main_ids, steps)]
            quest_data.append({"mainId": main_ids[0], "subId": extra, "order": 2})

            def write(path, value):
                path.write_text(json.dumps(value), encoding="utf-8")

            write(resources / "TextMap/TextMapEN.json",
                  {str(m): f"Synthetic {i}" for i, m in enumerate(main_ids)})
            write(resources / "ExcelBinOutput/QuestExcelConfigData.json", quest_data)
            write(resources / "ExcelBinOutput/MainQuestExcelConfigData.json",
                  [{"id": m, "chapterId": 1} for m in main_ids])
            write(resources / "ExcelBinOutput/ChapterExcelConfigData.json", [{"id": 1}])
            states = {str(m): {str(s): 3} for m, s in zip(main_ids[:6], steps[:6])}
            states[str(main_ids[0])][str(extra)] = 1
            states[str(main_ids[8])] = {str(steps[8]): 2}
            walk = {"savedAt": "2026-12-28", "startedFrom": "synthetic",
                    "rank": 1, "steps": [{"sub": s, "how": h} for s, h in zip(steps, kinds)
                                         if h is not None],
                    "states": states, "finishedMains": main_ids[:6],
                    "waiting": {str(steps[8]): "test"}, "unfinishable": {}}
            write(root / "walk.json", walk)
            write(root / "unplayable.json", {"mains": mains})
            subprocess.run([sys.executable, str(SCRIPT), str(resources),
                            str(root / "walk.json"), str(root / "unplayable.json"),
                            str(output)], check=True, capture_output=True, text=True)
            return main_ids, steps, extra, (output / "storywalk-archon.md").read_text()

    def test_completion_evidence(self):
        ids, steps, extra, report = self.generate()
        self.assertIn(f"| ✅ | {ids[0]} | Synthetic 0 | {steps[0]}, {extra}- |", report)
        for i, marker in enumerate(("!", "*", "^", "?", "?"), start=1):
            self.assertIn(f"| 🟡 | {ids[i]} | Synthetic {i} | {steps[i]}{marker} |", report)
        self.assertIn("| ✅ | 1 |", report)
        self.assertIn("| 🟡 | 5 |", report)
        self.assertIn("1 done, 1 forced, 1 skipped, 1 seeded, 1 unknown journal entries, "
                      "1 finished without a journal entry", report)

    def test_unreached_is_never_played(self):
        ids, steps, _, report = self.generate()
        self.assertIn(f"| ⬜ | {ids[6]} | Synthetic 6 | {steps[6]}- |", report)
        self.assertIn(f"| 🚫 | {ids[7]} | Synthetic 7 | {steps[7]}* |", report)
        self.assertIn(f"| ⏸ | {ids[8]} | Synthetic 8 | {steps[8]}⏸ |", report)
        self.assertNotIn("Every Archon Quest of the 7.2 data", report)


if __name__ == "__main__":
    unittest.main()
