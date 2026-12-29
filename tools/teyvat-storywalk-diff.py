#!/usr/bin/env python3
"""Compare completed, discovery-only Story Walk journals without narrative text."""
from __future__ import annotations
import argparse
import collections
import hashlib
import json
import os
from pathlib import Path
import re
import stat
import sys

MAX_BYTES = 32 * 1024 * 1024
HOW = {"done", "forced", "unplayable", "seeded"}
STATE = {0, 1, 2, 3, 4}


def uid(value):
    if isinstance(value, bool):
        raise ValueError("invalid numeric identifier")
    if isinstance(value, str) and re.fullmatch(r"[1-9][0-9]{0,9}", value):
        value = int(value)
    if not isinstance(value, int) or not (0 < value <= 0xFFFFFFFF):
        raise ValueError("invalid numeric identifier")
    return value


def reject_duplicate_json(pairs):
    out = {}
    for key, value in pairs:
        if key in out:
            raise ValueError("duplicate JSON property")
        out[key] = value
    return out


def load(path):
    if path.name != "story-walk-from.json":
        raise ValueError("expected exact story-walk-from.json filename")
    try:
        fd = os.open(path, os.O_RDONLY | os.O_NOFOLLOW | os.O_NONBLOCK)
        with os.fdopen(fd, "rb") as f:
            st = os.fstat(f.fileno())
            if not stat.S_ISREG(st.st_mode) or st.st_size > MAX_BYTES:
                raise ValueError("journal must be a bounded regular file")
            data = f.read(MAX_BYTES + 1)
    except OSError as exc:
        raise ValueError("cannot safely read journal") from exc
    if len(data) > MAX_BYTES:
        raise ValueError("journal exceeds limit")
    try:
        doc = json.loads(data, object_pairs_hook=reject_duplicate_json)
    except (UnicodeError, json.JSONDecodeError) as exc:
        raise ValueError("invalid journal JSON") from exc
    return validate(doc), hashlib.sha256(data).hexdigest()


def validate(doc):
    if not isinstance(doc, dict) or doc.get("startedFrom") != "the prologue":
        raise ValueError("comparison requires identical unseeded prologue discovery journals")
    steps = doc.get("steps")
    mains = doc.get("states")
    finished = doc.get("finishedMains")
    waiting = doc.get("waiting")
    unfinishable = doc.get("unfinishable")
    if not isinstance(steps, list) or not isinstance(mains, dict) or not isinstance(finished, list) or not isinstance(waiting, dict) or not isinstance(unfinishable, dict):
        raise ValueError("invalid journal structure")
    journal = {}
    for row in steps:
        if not isinstance(row, dict) or row.get("how") not in HOW:
            raise ValueError("unknown step provenance")
        i = uid(row.get("sub"))
        if i in journal:
            raise ValueError("duplicate step in journal")
        if row["how"] == "seeded":
            raise ValueError("seeded steps are not comparable to fresh prologue")
        journal[i] = row["how"]
    states = {}
    main_ids = set()
    for raw_main, children in mains.items():
        main = uid(raw_main)
        if main in main_ids or not isinstance(children, dict):
            raise ValueError("invalid or duplicate main map")
        main_ids.add(main)
        for raw_sub, state in children.items():
            sub = uid(raw_sub)
            if sub in states or type(state) is not int or state not in STATE:
                raise ValueError("invalid or duplicate child state")
            states[sub] = state
    final = {i for i, state in states.items() if state == 3}
    if final != set(journal):
        raise ValueError("journal and final finished states differ")
    finished_ids = {uid(x) for x in finished}
    if len(finished_ids) != len(finished) or not finished_ids <= main_ids:
        raise ValueError("invalid finished main map")
    waiting_ids = {uid(x) for x in waiting}
    unfinishable_ids = {uid(x) for x in unfinishable}
    if (len(waiting_ids) != len(waiting) or len(unfinishable_ids) != len(unfinishable)
            or not unfinishable_ids <= waiting_ids or not waiting_ids <= set(states)
            or waiting_ids & final):
        raise ValueError("invalid waiting/unfinishable set")
    rank = doc.get("rank")
    if type(rank) is not int or rank < 0:
        raise ValueError("invalid rank")
    return dict(journal=journal, states=states, mains=main_ids, finished=finished_ids,
                waiting=waiting_ids, unfinishable=unfinishable_ids, rank=rank)


def summary(x):
    how = collections.Counter(x["journal"].values())
    return {"journal_steps": len(x["journal"]),
            "simulated_done": how["done"], "forced": how["forced"],
            "unplayable": how["unplayable"], "seeded": how["seeded"],
            "main_maps": len(x["mains"]), "reported_finished_main": len(x["finished"]),
            "waiting": len(x["waiting"]), "unfinishable_subset": len(x["unfinishable"]),
            "rank": x["rank"]}


def label(x, i):
    if i in x["journal"]:
        return x["journal"][i]
    if i in x["unfinishable"]:
        return "unfinishable"
    if i in x["waiting"]:
        return "waiting"
    if i in x["states"]:
        return "state_" + str(x["states"][i])
    return "absent"


def compare(a, b, sha_a, sha_b):
    transitions = collections.defaultdict(list)
    for i in sorted(set(a["states"]) | set(b["states"])):
        before, after = label(a, i), label(b, i)
        transitions[(before, after)].append(i)
    matrix = [{"before": x, "after": y, "count": len(ids)}
              for (x, y), ids in sorted(transitions.items())]
    changes = [{"before": x, "after": y, "sub_ids": ids}
               for (x, y), ids in sorted(transitions.items()) if x != y]
    base, cand = summary(a), summary(b)
    return {"scope": "discovery_simulation_comparison_not_native_playability",
            "baseline_sha256": sha_a, "candidate_sha256": sha_b,
            "baseline": base, "candidate": cand,
            "delta": {k: cand[k] - base[k] for k in base},
            "transition_counts": matrix, "changed_sub_ids": changes,
            "waiting_added": sorted(b["waiting"] - a["waiting"]),
            "waiting_removed": sorted(a["waiting"] - b["waiting"]),
            "unfinishable_added": sorted(b["unfinishable"] - a["unfinishable"]),
            "unfinishable_removed": sorted(a["unfinishable"] - b["unfinishable"]),
            "notes": ["done means simulated completion, not real client or natural play",
                      "differences may reflect route/order/resources and are not proof of individual bug fixes",
                      "caller must separately verify runner, build, resource and isolation manifests"]}


def main(argv=None):
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("baseline", type=Path)
    p.add_argument("candidate", type=Path)
    a = p.parse_args(argv)
    try:
        base, sha_a = load(a.baseline)
        candidate, sha_b = load(a.candidate)
        print(json.dumps(compare(base, candidate, sha_a, sha_b), sort_keys=True, indent=2))
    except ValueError as exc:
        print(f"Comparison refused: {exc}", file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
