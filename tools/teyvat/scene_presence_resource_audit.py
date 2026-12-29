#!/usr/bin/env python3
"""Spoiler-free inventory of authored scene-presence references and local script file coverage.
File existence is not sufficient evidence of playable content; no source strings are emitted.
"""
import argparse
import collections
import json
from pathlib import Path

def inventory(root: Path):
    refs = collections.defaultdict(set)
    errors = 0
    for f in (root / "BinOutput" / "Quest").glob("*.json"):
        try:
            data = json.loads(f.read_text(encoding="utf-8"))
            for q in data.get("subQuests", []):
                for c in q.get("finishCond", []):
                    if c.get("type") == "QUEST_CONTENT_PRESENT_AT_SPECIFIC_SCENE" and c.get("param"):
                        refs[int(c["param"][0])].add(int(q["subId"]))
        except (OSError, UnicodeError, ValueError, TypeError, KeyError, AttributeError):
            errors += 1
    rows = []
    for sid, ids in sorted(refs.items()):
        p = root / "Scripts" / "Scene" / str(sid)
        root_exists = (p / f"scene{sid}.lua").is_file()
        blocks = sum(f.is_file() for f in p.glob(f"scene{sid}_block*.lua"))
        groups = sum(f.is_file() for f in p.glob(f"scene{sid}_group*.lua"))
        cat = ("root+block" if root_exists and blocks else "root-only" if root_exists
               else "block-no-root" if blocks else "group-only" if groups else "absent")
        rows.append(dict(scene_id=sid, file_coverage=cat, block_files=blocks, group_files=groups,
                         quest_ids=sorted(ids)))
    return dict(scope="static-file-coverage-only", parse_errors=errors,
                scene_counts=dict(collections.Counter(r["file_coverage"] for r in rows)),
                reference_counts=dict(collections.Counter(
                    c for r in rows for c in [r["file_coverage"]] * len(r["quest_ids"]))),
                unique_quest_count=len(set(q for r in rows for q in r["quest_ids"])),
                scenes=rows)

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("resource_root", type=Path)
    args = ap.parse_args()
    if not (args.resource_root / "BinOutput" / "Quest").is_dir() or not (args.resource_root / "Scripts" / "Scene").is_dir():
        ap.error("expected authorized local resource root")
    output=inventory(args.resource_root)
    print(json.dumps(output, indent=2, sort_keys=True))
    return 1 if output["parse_errors"] else 0

if __name__ == "__main__":
    raise SystemExit(main())
