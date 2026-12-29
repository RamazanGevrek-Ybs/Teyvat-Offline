#!/usr/bin/env python3
"""Compare sanitized native quest finish IDs with a StoryWalk journal; no gameplay claims.

Native input: {"sessions": [{"finish_ids": [positive integer], "speed_context":
"1x"|"accelerated"|"mixed"|"unknown", "assisted": true|false|null}]}
StoryWalk input: {"steps": [{"sub": positive integer, "how": "done"|"forced"|
"unplayable"|"seeded"}]}. Optional: use an empty walk only if no journal available;
then explicitly mark coverage unavailable. IDs are evidence counters, not proof of
complete quest or unassisted player progression. No raw logs or resources required.
"""
import argparse
import json
from collections import defaultdict
from pathlib import Path

WALK_KINDS = {"done", "forced", "unplayable", "seeded"}
SPEEDS = {"1x", "accelerated", "mixed", "unknown"}


def positive_id(value):
    if type(value) is not int or value <= 0:
        raise ValueError(f"invalid quest ID: {value!r}")
    return value


def compare(native, walk=None):
    if not isinstance(native.get("sessions"), list):
        raise ValueError("native sessions required")
    aggregate = native.get("schema") == "teyvat-human-qa-aggregate/v1"
    source_mode = "unique_ids_per_session" if aggregate else "input_observations"
    native_by_id = defaultdict(set)
    finish_observations = 0
    for session in native["sessions"]:
        if aggregate:
            # Requested speed is session provenance, not per-event measured speed.
            speed = {"1x": "1x", "mixed_requested_native_unverified": "mixed"}.get(
                session.get("speed_provenance"), "unknown")
            # A missing grant observation cannot prove unassisted play.
            assisted = True if session.get("artificial_grant_observed") is True else None
            ids = session["quest_ids"]["finish"]
        else:
            speed = session.get("speed_context", "unknown")
            assisted = session.get("assisted")
            ids = session["finish_ids"]
        if speed not in SPEEDS or (assisted is not None and type(assisted) is not bool):
            raise ValueError("invalid speed/assistance provenance")
        if not isinstance(ids, list):
            raise ValueError("finish_ids must be a list")
        assistance = "assisted" if assisted is True else "unassisted" if assisted is False else "unknown"
        for item in ids:
            native_by_id[positive_id(item)].add((speed, assistance))
            finish_observations += 1
    walk_by_id = defaultdict(set)
    if walk is not None:
        if not isinstance(walk.get("steps"), list):
            raise ValueError("walk steps required")
        for event in walk["steps"]:
            kind = event.get("how")
            if not isinstance(kind, str) or kind not in WALK_KINDS:
                kind = "unknown"
            walk_by_id[positive_id(event["sub"])].add(kind)
    native_ids, walk_ids = set(native_by_id), set(walk_by_id)
    common = native_ids & walk_ids
    # An ID with multiple incompatible walk records is ambiguous, not promoted to done.
    intersections = {kind: sorted(x for x in common if walk_by_id[x] == {kind})
                     for kind in sorted(WALK_KINDS | {"unknown"})}
    intersections["conflicting"] = sorted(x for x in common if len(walk_by_id[x]) > 1)
    return {
        "interpretation": "native finish events and simulated journal evidence, not natural story completion",
        "walk_available": walk is not None,
        "native_sessions": len(native["sessions"]),
        "native_input_mode": source_mode,
        "native_finish_observations_in_input": finish_observations,
        "native_unique_finish_ids": len(native_ids),
        "walk_unique_journal_ids": len(walk_ids) if walk is not None else None,
        "native_by_provenance": {f"{s}:{a}": sorted(i for i, p in native_by_id.items() if (s,a) in p)
                                 for s,a in sorted({p for ps in native_by_id.values() for p in ps})},
        "intersection_ids_by_walk_status": intersections if walk is not None else None,
        "native_ids_not_in_walk_journal": sorted(native_ids - walk_ids) if walk is not None else None,
        "walk_ids_not_observed_native": sorted(walk_ids - native_ids) if walk is not None else None,
        "missing_walk_journal_is_not_failure": walk is None,
    }


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("native", type=Path)
    p.add_argument("--walk", type=Path)
    p.add_argument("--out", type=Path)
    args = p.parse_args()
    def read(path):
        return json.loads(path.read_text(encoding="utf-8"))
    result = compare(read(args.native), read(args.walk) if args.walk else None)
    data = json.dumps(result, ensure_ascii=False, indent=2) + "\n"
    if args.out:
        args.out.write_text(data, encoding="utf-8")
    else:
        print(data, end="")


if __name__ == "__main__":
    main()
