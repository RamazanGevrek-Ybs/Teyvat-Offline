import math
import tempfile
import unittest
from pathlib import Path

from visual_dry_run import (
    Frame, WIDTH, HEIGHT, TEMPLATES, classify, blend, evaluate, pgm_read, pgm_write, synthetic_cases
)


class VisualDryRunTests(unittest.TestCase):
    def test_template_labels(self):
        for label, frame in TEMPLATES.items():
            self.assertEqual(classify(frame, focus=True, frame_age_ms=0)["state"], label)

    def test_default_is_fail_closed(self):
        self.assertEqual(classify(TEMPLATES["BUTTON"])["reason"], "FOCUS_NOT_ASSERTED")

    def test_focus_and_age(self):
        for age in (-1, 501, math.inf, -math.inf, math.nan):
            self.assertEqual(classify(TEMPLATES["BUTTON"], focus=True, frame_age_ms=age)["state"], "UNKNOWN")
        self.assertEqual(classify(TEMPLATES["BUTTON"], focus=False, frame_age_ms=0)["state"], "UNKNOWN")

    def test_black_white_random_unknown(self):
        for expected, case, frame, focus, age in synthetic_cases(seed=98137):
            with self.subTest(case=case):
                self.assertEqual(classify(frame, focus=focus, frame_age_ms=age)["state"], expected)

    def test_ambiguity_blends(self):
        for pair in (("ERROR", "BUTTON"), ("LOADING", "BUTTON"), ("ERROR", "LOADING")):
            result = classify(blend(*[TEMPLATES[x] for x in pair]), focus=True, frame_age_ms=0)
            self.assertEqual(result["state"], "UNKNOWN")

    def test_conflicting_near_match_margin(self):
        a = TEMPLATES['ERROR'].pixels
        b = TEMPLATES['BUTTON'].pixels
        near = Frame(bytes((8*x + 2*y) // 10 for x,y in zip(a,b)))
        self.assertEqual(classify(near, focus=True, frame_age_ms=1)['reason'], 'AMBIGUOUS')

    def test_geometry(self):
        with self.assertRaises(ValueError):
            Frame(bytes(16), 4, 4)
        with self.assertRaises(ValueError):
            Frame(bytes(WIDTH * HEIGHT - 1))

    def test_limited_pgm(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "fixture.pgm"
            pgm_write(path, TEMPLATES["ERROR"])
            self.assertEqual(pgm_read(path), TEMPLATES["ERROR"])
            path.write_bytes(path.read_bytes() + b"extra")
            with self.assertRaises(ValueError):
                pgm_read(path)

    def test_report_is_synthetic(self):
        report = evaluate(seed=851675, repeat=2)
        self.assertEqual(report["scope"], "SYNTHETIC_ONLY")
        self.assertEqual(report["unsafe_non_unknown_on_unknown"], 0)
        self.assertFalse(report["failures"])
        self.assertEqual(report["calls"], report["cases"] * 2)


if __name__ == "__main__":
    unittest.main()

