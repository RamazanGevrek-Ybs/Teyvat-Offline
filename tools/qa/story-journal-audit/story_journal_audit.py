"""Read-only, spoiler-free accounting for the pinned StoryWalkFromChapter JSON."""
import argparse
import collections
import json
import pathlib
import re
import sys

MAX_BYTES = 16 * 1024 * 1024
CATEGORIES = ("done", "forced", "unplayable", "seeded")
FINISHED = 3  # QuestState at source pin; no other state is a finished state.
VALID_STATES = set(range(5))


class InvalidJournal(ValueError):
    pass


def unique_object(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise InvalidJournal("duplicate_json_key")
        result[key] = value
    return result


def invalid_if(condition, code):
    if condition:
        raise InvalidJournal(code)


def reject_constant(_):
    raise InvalidJournal("invalid_number")


def read_limited(path):
    with open(path, "rb") as stream:
        raw = stream.read(MAX_BYTES + 1)
    invalid_if(len(raw) > MAX_BYTES, "file_too_large")
    return raw.decode("utf-8", errors="strict")


def numeric_id(value):
    if isinstance(value, str):
        invalid_if(not re.fullmatch(r"[1-9][0-9]{0,9}", value), "invalid_id")
        value = int(value)
    invalid_if(type(value) is not int or not 0 < value <= 2147483647, "invalid_id")
    return value


def error_count(text):
    if text is None:
        return None
    results = re.findall(r"(?m)^Errors: ([0-9]+)\s*$", text)
    invalid_if(len(results) != 1, "missing_or_duplicate_error_summary")
    # Do NOT retain or output lines from the report; they could contain story details.
    return int(results[0])


def audit(journal, report_text=None):
    invalid_if(not isinstance(journal, dict), "root_not_object")
    required = {"steps", "states", "waiting", "unfinishable", "finishedMains"}
    invalid_if(not required <= journal.keys(), "missing_required_field")
    invalid_if(not isinstance(journal["steps"], list), "steps_not_array")
    invalid_if(not isinstance(journal["states"], dict), "states_not_object")
    counts = collections.Counter({category: 0 for category in CATEGORIES})
    steps = {}
    for step in journal["steps"]:
        invalid_if(not isinstance(step, dict) or not {"sub","how"} <= step.keys(), "invalid_step")
        sub, how = numeric_id(step["sub"]), step["how"]
        invalid_if(sub in steps, "duplicate_step")
        invalid_if(not isinstance(how, str) or how not in CATEGORIES, "unknown_provenance")
        steps[sub] = how
        counts[how] += 1
    states = {}
    mains = set()
    for main, children in journal["states"].items():
        mid = numeric_id(main)
        invalid_if(mid in mains or not isinstance(children, dict), "invalid_main_state")
        mains.add(mid)
        for child, state in children.items():
            sub = numeric_id(child)
            invalid_if(sub in states, "duplicate_sub_state")
            invalid_if(type(state) is not int or state not in VALID_STATES, "invalid_quest_state")
            states[sub] = state
    missing_state = sorted(set(steps) - set(states))
    mismatched_state = sorted(sub for sub in steps if sub in states and states[sub] != FINISHED)
    unjournaled = sorted(sub for sub,state in states.items() if state == FINISHED and sub not in steps)
    waiting = {}
    for key in ("waiting", "unfinishable"):
        invalid_if(not isinstance(journal[key], dict), key + "_not_object")
        # Values may carry dialogue or explanations; only record IDs and never echo values.
        waiting[key] = sorted(numeric_id(k) for k in journal[key])
    invalid_if(not isinstance(journal["finishedMains"], list), "finished_mains_not_array")
    finished_mains = [numeric_id(v) for v in journal["finishedMains"]]
    invalid_if(len(finished_mains) != len(set(finished_mains)), "duplicate_finished_main")
    extra_main = sorted(set(finished_mains) - mains)
    errors = error_count(report_text)
    issues = bool(missing_state or mismatched_state or unjournaled or extra_main)
    # Upstream's journal lacks error count/end reason; a JSON file alone cannot prove the run clean.
    if issues:
        verdict = "INCONSISTENT_JOURNAL"
    elif errors is not None and errors > 0:
        verdict = "REPORTED_ERRORS"
    elif counts["forced"] or counts["unplayable"] or waiting["waiting"] or waiting["unfinishable"]:
        verdict = "BLOCKED_OR_SKIPPED"
    elif not steps:
        verdict = "NO_STEPS"
    elif errors is None:
        verdict = "NOT_VERIFIED_ERROR_COUNT"
    elif counts["seeded"]:
        verdict = "PARTIAL_SIMULATION"
    else:
        verdict = "SIMULATION_ONLY"
    return {
        "scope": "story_walk_journal_accounting_only",
        "verdict": verdict,
        "simulated_done": counts["done"],
        "forced": counts["forced"],
        "unplayable": counts["unplayable"],
        "seeded": counts["seeded"],
        "actual_client_verified": 0,
        "actual_client_status": "NOT_TESTED_BY_THIS_TOOL",
        "finished_state_count": sum(s == FINISHED for s in states.values()),
        "main_count": len(mains),
        "finished_main_count_reported": len(finished_mains),
        "waiting_ids": waiting["waiting"],
        "unfinishable_ids": waiting["unfinishable"],
        "missing_state_ids": missing_state,
        "journal_state_mismatch_ids": mismatched_state,
        "finished_without_journal_ids": unjournaled,
        "finished_main_without_state_ids": extra_main,
        "reported_action_error_count": errors,
        "companion_report_binding": "UNVERIFIED" if report_text is not None else "ABSENT",
        "full_story_verified": False,
    }


def audit_files(journal_path, report_path=None):
    try:
        obj = json.loads(read_limited(journal_path), object_pairs_hook=unique_object,
                         parse_constant=reject_constant)
        return audit(obj, read_limited(report_path) if report_path is not None else None)
    except InvalidJournal as exc:
        return {"scope": "story_walk_journal_accounting_only", "verdict": "INVALID_INPUT", "error_code": str(exc),
                "full_story_verified": False, "actual_client_verified": 0}
    except (OSError, UnicodeError, json.JSONDecodeError, RecursionError, ValueError):
        # Avoid leakage from exception messages or path names.
        return {"scope": "story_walk_journal_accounting_only", "verdict": "INVALID_INPUT",
                "error_code": "unreadable_or_invalid_json", "full_story_verified": False, "actual_client_verified": 0}


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("journal", type=pathlib.Path)
    ap.add_argument("--report", type=pathlib.Path, help="Optional companion text report; only Errors count read")
    args = ap.parse_args()
    result = audit_files(args.journal, args.report)
    print(json.dumps(result, indent=2, ensure_ascii=False))
    return 0 if result["verdict"] == "SIMULATION_ONLY" else 2


if __name__ == "__main__":
    sys.exit(main())
