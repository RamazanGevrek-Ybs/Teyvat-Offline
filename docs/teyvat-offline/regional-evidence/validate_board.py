#!/usr/bin/env python3
"""Validate the regional evidence-board structure (does not verify external claims)."""
import argparse
from collections import Counter
import json
from pathlib import Path

REGIONS = {"mondstadt", "liyue", "inazuma", "sumeru", "fontaine", "natlan", "nod-krai", "snezhnaya"}
CATS = {"archon", "story", "world"}
STATUSES = {"NOT_TESTED", "BLOCKED", "SKIPPED", "FORCED", "SOURCE_FIXED", "AUTOMATED_VERIFIED", "CLIENT_VERIFIED"}
ORIGINS = {"UPSTREAM_REPORTED", "FORK_SYNTHETIC", "NO_REGIONAL_EVIDENCE"}
SCOPE_TYPES = {"archon_quest_evidence", "story_quest_evidence", "world_quest_evidence", "world_quest_coverage_gap", "world_system_context_not_quest_completion"}
ID_TYPES = {"chapter", "main_quest", "subquest", "quest", "scene", "group", "gadget"}


def need(condition, message):
    if not condition:
        raise ValueError(message)


def validate(board):
    need(board.get("schema_version") == 1, "unsupported schema")
    need(set(board.get("allowed_statuses", [])) == STATUSES, "unexpected status vocabulary")
    need(set(board.get("allowed_origins", [])) == ORIGINS, "unexpected origin vocabulary")
    need(board["our_execution"]["full_story_walk"] is False, "snapshot does not certify our full walk")
    need(board["our_execution"]["client_playtest"] is False, "snapshot does not certify our client test")
    regions = board["regions"]
    need(len(regions) == len(REGIONS) and {r["region"] for r in regions} == REGIONS, "expected exactly eight unique regions")
    keys = set()
    counts = Counter()
    kinds = Counter()
    for region in regions:
        need(set(region["categories"]) == CATS, "expected three quest categories")
        need(region["our_live_client"] == region["our_full_regional_walk"] == "NOT_TESTED", "our evidence must remain untested")
        need(region["regional_completion_proven"] is False, "no regional completion proven")
        for category, entries in region["categories"].items():
            need(bool(entries), "empty category")
            for e in entries:
                need(e["key"] not in keys, "duplicate item key")
                keys.add(e["key"])
                need(e["status"] in STATUSES, "unknown status")
                need(e["origin"] in ORIGINS, "unknown provenance")
                need(e["scope_kind"] in SCOPE_TYPES, "unknown evidence scope")
                if category != "world":
                    need(e["scope_kind"] == category + "_quest_evidence", "wrong category scope")
                else:
                    need(e["scope_kind"].startswith("world_"), "wrong world scope")
                need(all(isinstance(e[k], str) and e[k].strip() for k in ("scope_en", "scope_tr")), "missing bilingual note")
                need(e["priority"] in {"P0","P1","P2"}, "invalid priority")
                refs = set(e["references"])
                need(bool(refs) and refs <= board["sources"].keys(), "unknown source")
                if e["status"] == "CLIENT_VERIFIED":
                    need(e["origin"] == "UPSTREAM_REPORTED", "no own client verification in this board")
                if e["origin"] == "FORK_SYNTHETIC":
                    need(e["status"] in {"SOURCE_FIXED","AUTOMATED_VERIFIED"}, "synthetic evidence cannot certify live game")
                if e["origin"] == "NO_REGIONAL_EVIDENCE":
                    need(e["status"] == "NOT_TESTED", "no evidence cannot certify a result")
                for i in e.get("known_ids", []):
                    need(i["kind"] in ID_TYPES, "unknown ID type")
                    need(i["reference"] in refs, "ID provenance missing from references")
                    vals = i["values"]
                    need(bool(vals) and all(type(v)==int and v>0 for v in vals) and len(set(vals))==len(vals), "invalid IDs")
                counts[e["status"]] += 1
                kinds[e["scope_kind"]] += 1
    need(STATUSES <= counts.keys(), "expected all seven evidence statuses")
    return {"regions": len(regions), "categories": len(regions)*len(CATS), "evidence_items": len(keys), "status_counts": dict(sorted(counts.items())), "scope_kind_counts": dict(sorted(kinds.items())), "note": "Counts are evidence items, not distinct quests or completion rates."}


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("board", type=Path)
    args=p.parse_args()
    try:
        b=json.loads(args.board.read_text(encoding="utf-8"))
        print(json.dumps(validate(b), ensure_ascii=False, indent=2))
    except (ValueError,KeyError,TypeError,AttributeError,OSError) as exc:
        p.exit(1, f"Invalid board: {exc}\n")


if __name__ == "__main__":
    main()
