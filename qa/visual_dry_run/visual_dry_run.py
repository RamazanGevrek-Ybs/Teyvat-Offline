#!/usr/bin/env python3
"""Offline-only synthetic visual state recognition. No screen capture or input API."""
from __future__ import annotations

import argparse
import json
import random
import statistics
import time
from dataclasses import dataclass
from pathlib import Path
from typing import Iterable

WIDTH = 80
HEIGHT = 50
# Predeclared thresholds for this synthetic exercise; NOT calibrated on real game.
MAX_DISTANCE = 0.025
MIN_MARGIN = 0.060
MAX_FRAME_AGE_MS = 500
STATE_NAMES = ("BUTTON", "LOADING", "ERROR")


@dataclass(frozen=True)
class Frame:
    pixels: bytes
    width: int = WIDTH
    height: int = HEIGHT

    def __post_init__(self):
        if self.width != WIDTH or self.height != HEIGHT:
            raise ValueError("unsupported geometry: use 80x50 synthetic ROI")
        if len(self.pixels) != self.width * self.height:
            raise ValueError("invalid pixel count")


def template(name: str) -> Frame:
    # Shapes are original and abstract. No asset from any game.
    buf = bytearray(WIDTH * HEIGHT)

    def rect(x1, y1, x2, y2):
        for y in range(y1, y2):
            for x in range(x1, x2):
                buf[y * WIDTH + x] = 255

    if name == "BUTTON":
        rect(20, 18, 60, 32)
        # Dark center; frame resembles an abstract button, not a game button.
        for y in range(22, 28):
            for x in range(24, 56):
                buf[y * WIDTH + x] = 0
        rect(35, 23, 45, 27)
    elif name == "LOADING":
        rect(12, 22, 68, 28)
        for y in range(23, 27):
            for x in range(13, 67):
                buf[y * WIDTH + x] = 0
        rect(14, 23, 40, 27)
    elif name == "ERROR":
        for n in range(16):
            rect(30 + n, 16 + n, 34 + n, 20 + n)
            rect(46 - n, 16 + n, 50 - n, 20 + n)
    else:
        raise ValueError(f"unknown template: {name}")
    return Frame(bytes(buf))


TEMPLATES = {name: template(name) for name in STATE_NAMES}


def classify(frame: Frame, *, focus: bool = False, frame_age_ms: float = float("inf")) -> dict:
    # Context flags are caller assertions, not actual window/server validation.
    if not focus:
        return {"state": "UNKNOWN", "reason": "FOCUS_NOT_ASSERTED"}
    if not 0 <= frame_age_ms <= MAX_FRAME_AGE_MS:
        return {"state": "UNKNOWN", "reason": "STALE_OR_INVALID_FRAME"}
    # Mean absolute grayscale error, normalized to 0..1.
    distances = sorted(
        (sum(abs(a - b) for a, b in zip(frame.pixels, ref.pixels)) / (255 * len(frame.pixels)), state)
        for state, ref in TEMPLATES.items()
    )
    (best, label), (second, _) = distances[:2]
    if best > MAX_DISTANCE:
        return {"state": "UNKNOWN", "reason": "NO_MATCH", "distance": best, "margin": second-best}
    if second - best < MIN_MARGIN:
        return {"state": "UNKNOWN", "reason": "AMBIGUOUS", "distance": best, "margin": second-best}
    return {"state": label, "reason": "SYNTHETIC_MATCH", "distance": best, "margin": second-best}


def pgm_write(path: Path, frame: Frame) -> None:
    # Restricted P5 subset. No comments, exact geometry, 8 bit samples.
    path.write_bytes(f"P5\n{WIDTH} {HEIGHT}\n255\n".encode("ascii") + frame.pixels)


def pgm_read(path: Path) -> Frame:
    with path.open("rb") as handle:
        raw = handle.read(WIDTH * HEIGHT + 65)
    header = f"P5\n{WIDTH} {HEIGHT}\n255\n".encode("ascii")
    if not raw.startswith(header) or len(raw) != len(header) + WIDTH * HEIGHT:
        raise ValueError("invalid limited P5 grayscale input")
    return Frame(raw[len(header):])


def noisy(frame: Frame, rng: random.Random, amplitude: int) -> Frame:
    return Frame(bytes(max(0, min(255, val + rng.randint(-amplitude, amplitude))) for val in frame.pixels))


def blend(a: Frame, b: Frame) -> Frame:
    return Frame(bytes((x + y) // 2 for x, y in zip(a.pixels, b.pixels)))


def synthetic_cases(seed: int = 20261229) -> Iterable[tuple[str, str, Frame, bool, float]]:
    rng = random.Random(seed)
    for name, ref in TEMPLATES.items():
        yield name, "exact", ref, True, 0
        for i in range(12):
            yield name, f"small-noise-{i}", noisy(ref, rng, 5 + i), True, 20
        yield "UNKNOWN", f"focus-lost-{name}", ref, False, 20
        yield "UNKNOWN", f"stale-{name}", ref, True, 501
        yield "UNKNOWN", f"invalid-age-{name}", ref, True, -1
        yield "UNKNOWN", f"large-noise-{name}", noisy(ref, rng, 100), True, 20
    for i, name in enumerate(STATE_NAMES):
        for other in STATE_NAMES[:i]:
            yield "UNKNOWN", f"blend-{name}-{other}", blend(TEMPLATES[name], TEMPLATES[other]), True, 20
            if name == "ERROR":
                # Near one label but with conflicting evidence: explicitly exercise margin guard.
                near_mix = Frame(bytes((8*x + 2*y) // 10 for x, y in zip(TEMPLATES[name].pixels, TEMPLATES[other].pixels)))
                yield "UNKNOWN", f"near-blend-{name}-{other}", near_mix, True, 20
    yield "UNKNOWN", "black", Frame(bytes(WIDTH * HEIGHT)), True, 1
    yield "UNKNOWN", "white", Frame(bytes([255]) * WIDTH * HEIGHT), True, 1
    for i in range(6):
        yield "UNKNOWN", f"random-{i}", Frame(bytes(rng.randrange(256) for _ in range(WIDTH * HEIGHT))), True, 10
    # Extra overlaid rectangle: deliberately invalid.
    b = bytearray(TEMPLATES["BUTTON"].pixels)
    for y in range(10, 45):
        for x in range(15):
            b[y * WIDTH + x] = 255
    yield "UNKNOWN", "occluded-button", Frame(bytes(b)), True, 1


def evaluate(seed: int = 20261229, repeat: int = 1) -> dict:
    cases = list(synthetic_cases(seed))
    timing = []
    rows = []
    confusion = {}
    for iteration in range(repeat):
        for expected, case, frame, focus, age in cases:
            start = time.perf_counter_ns()
            result = classify(frame, focus=focus, frame_age_ms=age)
            timing.append((time.perf_counter_ns() - start) / 1e6)
            if iteration == 0:
                rows.append({"case": case, "expected": expected, **result})
                key = f"{expected}->{result['state']}"
                confusion[key] = confusion.get(key, 0) + 1
    timing.sort()
    misses = [row for row in rows if row["expected"] != row["state"]]
    return {
        "scope": "SYNTHETIC_ONLY",
        "seed": seed,
        "cases": len(cases),
        "correct": len(cases) - len(misses),
        "unsafe_non_unknown_on_unknown": sum(row["expected"] == "UNKNOWN" and row["state"] != "UNKNOWN" for row in rows),
        "confusion": confusion,
        "calls": len(timing),
        "decision_median_ms": statistics.median(timing),
        "decision_p95_ms": timing[max(0, ((95 * len(timing) + 99) // 100) - 1)],
        "failures": misses,
        "rows": rows,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="mode", required=True)
    bench = sub.add_parser("evaluate", help="score synthetic fixtures only")
    bench.add_argument("--seed", type=int, default=20261229)
    bench.add_argument("--repeat", type=int, default=10, choices=range(1, 101), metavar="1..100")
    fixture = sub.add_parser("fixture", help="create original synthetic PGM")
    fixture.add_argument("state", choices=STATE_NAMES)
    fixture.add_argument("output", type=Path)
    infer = sub.add_parser("classify", help="classify supplied synthetic PGM, never capture screen")
    infer.add_argument("path", type=Path)
    infer.add_argument("--synthetic-focus-asserted", action="store_true")
    infer.add_argument("--synthetic-age-ms", type=float, default=float("inf"))
    args = parser.parse_args()
    if args.mode == "fixture":
        pgm_write(args.output, TEMPLATES[args.state])
        return 0
    if args.mode == "classify":
        try:
            result = classify(pgm_read(args.path), focus=args.synthetic_focus_asserted, frame_age_ms=args.synthetic_age_ms)
        except (OSError, ValueError):
            result = {"state": "UNKNOWN", "reason": "BAD_INPUT"}
        print(json.dumps({"scope": "SYNTHETIC_ONLY", **result}, sort_keys=True))
        return 0 if result["state"] != "UNKNOWN" else 2
    report = evaluate(args.seed, repeat=args.repeat)
    print(json.dumps(report, indent=2, sort_keys=True))
    return 0 if not report["failures"] else 1


if __name__ == "__main__":
    raise SystemExit(main())

