#!/usr/bin/env python3
"""Collect a minimal, local-only, allowlisted observation for a 7.3.0 bug report."""
from __future__ import annotations
import argparse
from datetime import datetime, timezone
import json
import os
from pathlib import Path
import re
import stat
import sys

BASELINE_VERSION = "7.3.0"
BASELINE_RELEASE = "v7.3.0-15"
BASELINE_COMMIT = "d39e7352260b8962eec408096401da895a0aa840"
MAX_INPUT_BYTES = 8192
MAX_INPUT_LINES = 40
MAX_OUTPUT_RECORDS = 12
EVENTS = (
    "spawn", "respawn", "region_change", "quest", "login", "daily",
    "lunar", "save", "restore", "reward", "gacha", "startup", "shutdown",
    "other",
)
OUTCOMES = ("ok", "missing", "duplicate", "unexpected", "timeout",
            "blocked", "crash", "unknown")
# This is a purpose-built text format, not a general log parser.
# No arbitrary log message, username, path, URI, address or token is copied.
RECORD = re.compile(
    rb"time=([0-9TZ:.+-]+) event=([a-z_]+) outcome=([a-z_]+)"
    rb"(?: scene_id=([0-9]{1,10}))?(?: quest_id=([0-9]{1,10}))?"
)


def utc_timestamp(value: str | None = None) -> str:
    """Return UTC ISO seconds; reject timestamps with missing offsets."""
    if value is None:
        moment = datetime.now(timezone.utc)
    else:
        if len(value) > 40 or not re.fullmatch(
            r"[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}"
            r"(?:\.[0-9]{1,6})?(?:Z|[+-](?:[01][0-9]|2[0-3]):[0-5][0-9])", value
        ):
            raise ValueError("invalid timestamp; use an explicit ISO timezone")
        try:
            moment = datetime.fromisoformat(value.replace("Z", "+00:00"))
            if moment.tzinfo is None:
                raise ValueError
            moment = moment.astimezone(timezone.utc)
        except (ValueError, OverflowError) as exc:
            raise ValueError("invalid timestamp; use an existing calendar date") from exc
    return moment.astimezone(timezone.utc).isoformat(timespec="seconds").replace("+00:00", "Z")


def identifier(value: str) -> int:
    """Allow only unsigned numeric game identifiers (no free text)."""
    if not re.fullmatch(r"[0-9]{1,10}", value):
        raise ValueError("identifier must be an unsigned 32-bit decimal")
    number = int(value)
    if number > 0xFFFFFFFF:
        raise ValueError("identifier exceeds unsigned 32-bit range")
    return number


def parse_record(line: bytes) -> dict | None:
    # Strip only a single CR from CRLF; all other characters must match.
    match = RECORD.fullmatch(line.removesuffix(b"\r"))
    if match is None:
        return None
    ts, event, outcome, scene, quest = match.groups()
    try:
        event_name, outcome_name = event.decode("ascii"), outcome.decode("ascii")
        if event_name not in EVENTS or outcome_name not in OUTCOMES:
            return None
        record = {
            "observed_at_utc": utc_timestamp(ts.decode("ascii")),
            "event": event_name, "outcome": outcome_name,
        }
        if scene is not None:
            record["scene_id"] = identifier(scene.decode("ascii"))
        if quest is not None:
            record["quest_id"] = identifier(quest.decode("ascii"))
        return record
    except (ValueError, UnicodeError):
        return None


def read_excerpt(path: Path) -> dict:
    """Read only a bounded suffix of an explicitly chosen diagnostic .txt file."""
    if path.suffix.lower() != ".txt":
        raise ValueError("only a purpose-built diagnostic .txt file is accepted")
    # Linux: do not follow a symlink or wait for a FIFO/device. fstat asserts regular file.
    flags = os.O_RDONLY | os.O_NONBLOCK | os.O_NOFOLLOW
    try:
        fd = os.open(path, flags)
        with os.fdopen(fd, "rb") as source:
            metadata = os.fstat(source.fileno())
            if not stat.S_ISREG(metadata.st_mode):
                raise ValueError("diagnostic input must be a regular file")
            start = max(0, metadata.st_size - MAX_INPUT_BYTES)
            source.seek(start)
            tail = source.read(MAX_INPUT_BYTES)
    except OSError as exc:
        # Do not echo the user's path or OS error (can contain personal details).
        raise ValueError("cannot safely open the diagnostic text file") from exc
    if start:
        # Drop the first line when the start of the suffix might be mid-record.
        _, sep, tail = tail.partition(b"\n")
        if not sep:
            tail = b""
    # split only on LF; CR is handled above. No Unicode line separators accepted.
    lines = tail.split(b"\n")
    if lines and lines[-1] == b"":
        lines.pop()
    window = lines[-MAX_INPUT_LINES:]
    valid = [record for line in window if (record := parse_record(line)) is not None]
    return {
        "input_bytes_limit": MAX_INPUT_BYTES,
        "input_line_limit": MAX_INPUT_LINES,
        "records_limit": MAX_OUTPUT_RECORDS,
        "tail_window_truncated": bool(start or len(lines) > MAX_INPUT_LINES),
        "rejected_lines_in_window": len(window) - len(valid),
        "omitted_valid_records": max(0, len(valid) - MAX_OUTPUT_RECORDS),
        "records": valid[-MAX_OUTPUT_RECORDS:],
    }


# Exact QuestTraceLog.line output; account identifier is a local filter, never exported.
QUEST_TRACE_RECORD = re.compile(
    rb"([0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z)"
    rb" uid=([0-9]{1,10}) (start|finish|fail) main=([0-9]{1,10}) sub=([0-9]{1,10})"
)


def read_quest_trace(path: Path, uid: int) -> dict:
    """Read the exact, bounded quest transition trace for one explicitly selected account.

    A recent start without a later finish/fail is only a trace-window observation,
    never a claim that the quest is currently active, persisted, or blocked.
    """
    if path.name != "quest-trace.log":
        raise ValueError("only the exact quest-trace.log filename is accepted")
    flags = os.O_RDONLY | os.O_NONBLOCK | os.O_NOFOLLOW
    try:
        fd = os.open(path, flags)
        with os.fdopen(fd, "rb") as source:
            metadata = os.fstat(source.fileno())
            if not stat.S_ISREG(metadata.st_mode):
                raise ValueError("quest trace must be a regular file")
            start = max(0, metadata.st_size - MAX_INPUT_BYTES)
            source.seek(start)
            tail = source.read(MAX_INPUT_BYTES)
    except OSError as exc:
        raise ValueError("cannot safely open the quest transition trace") from exc
    if start:
        _, sep, tail = tail.partition(b"\n")
        if not sep:
            tail = b""
    # The real writer appends each line with LF. Do not parse an in-flight partial record.
    ends_complete = not tail or tail.endswith(b"\n")
    lines = tail.split(b"\n")[:-1]
    window = lines[-MAX_INPUT_LINES:]
    records = []
    last = {}
    for line in window:
        match = QUEST_TRACE_RECORD.fullmatch(line.removesuffix(b"\r"))
        if match is None:
            continue
        time, owner, event, main, sub = match.groups()
        try:
            if identifier(owner.decode("ascii")) != uid:
                continue
            record = {
                "observed_at_utc": utc_timestamp(time.decode("ascii")),
                "transition": event.decode("ascii"),
                "main_quest_id": identifier(main.decode("ascii")),
                "sub_quest_id": identifier(sub.decode("ascii")),
            }
        except (ValueError, UnicodeError):
            continue
        records.append(record)
        key = (record["main_quest_id"], record["sub_quest_id"])
        # Preserve the most recent append order, including same-second transitions.
        last.pop(key, None)
        last[key] = record
    candidates = [r for r in last.values() if r["transition"] == "start"]
    return {
        "scope": "bounded_selected_account_trace_not_current_state",
        "input_bytes_limit": MAX_INPUT_BYTES,
        "input_line_limit": MAX_INPUT_LINES,
        "records_limit": MAX_OUTPUT_RECORDS,
        "tail_window_truncated": bool(start or len(lines) > MAX_INPUT_LINES),
        "partial_final_record_ignored": not ends_complete,
        "omitted_selected_records": max(0, len(records) - MAX_OUTPUT_RECORDS),
        "records": records[-MAX_OUTPUT_RECORDS:],
        "recent_starts_without_later_terminal_in_window": candidates[-MAX_OUTPUT_RECORDS:],
        "omitted_recent_start_candidates": max(0, len(candidates) - MAX_OUTPUT_RECORDS),
    }


def commit_id(value: str) -> str:
    if not re.fullmatch(r"[0-9a-fA-F]{40}", value):
        raise ValueError("server commit must be a full 40-character Git SHA-1")
    return value.lower()


def release_id(value: str) -> str:
    if not re.fullmatch(r"v7\.3\.0-[0-9]{1,4}", value):
        raise ValueError("server release must be a 7.3.0 numbered release")
    return value


def build_report(args: argparse.Namespace) -> dict:
    report = {
        "schema": "teyvat-offline-diagnostic/v1",
        "scope": "local_observation_not_verified_gameplay",
        "generated_at_utc": utc_timestamp(),
        "baseline": {
            "client_version": BASELINE_VERSION,
            "server_release": BASELINE_RELEASE,
            "server_commit": BASELINE_COMMIT,
        },
        "reported_build": {
            "server_release": release_id(args.server_release),
            "server_commit": commit_id(args.server_commit),
            "verification": "user_supplied_not_verified",
        },
        "observation": {
            "observed_at_utc": utc_timestamp(args.observed_at),
            "event": args.event,
            "outcome": args.outcome,
        },
    }
    if args.scene_id is not None:
        report["observation"]["scene_id"] = identifier(args.scene_id)
    if args.quest_id is not None:
        report["observation"]["quest_id"] = identifier(args.quest_id)
    if args.diagnostic_file is not None:
        report["sanitized_excerpt"] = read_excerpt(Path(args.diagnostic_file))
    if (args.quest_trace is None) != (args.trace_uid is None):
        raise ValueError("quest trace requires both --quest-trace and --trace-uid")
    if args.quest_trace is not None:
        report["quest_transition_trace"] = read_quest_trace(
            Path(args.quest_trace), identifier(args.trace_uid))
    return report


def write_report(path: Path, payload: bytes) -> None:
    """Create a new private file; never overwrite existing data or symlinks."""
    if path.suffix.lower() != ".json":
        raise ValueError("output must have a .json suffix")
    try:
        fd = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL | os.O_NOFOLLOW, 0o600)
    except OSError as exc:
        raise ValueError("cannot create new report; output must not exist") from exc
    try:
        with os.fdopen(fd, "wb") as target:
            target.write(payload)
            target.flush()
            os.fsync(target.fileno())
    except OSError as exc:
        # Keep any partial output visible for manual investigation; never unlink
        # a name now potentially pointing at another process's file.
        raise ValueError("report write failed; output may be incomplete") from exc


class PrivateArgumentParser(argparse.ArgumentParser):
    def error(self, message):
        # argparse normally repeats untrusted invalid values in diagnostics.
        self.exit(2, "Invalid command-line arguments; use --help.\n")


def parser() -> argparse.ArgumentParser:
    p = PrivateArgumentParser(description=__doc__)
    p.add_argument("--event", required=True, choices=EVENTS)
    p.add_argument("--outcome", required=True, choices=OUTCOMES)
    p.add_argument("--scene-id", help="unsigned decimal scene ID (optional)")
    p.add_argument("--quest-id", help="unsigned decimal quest ID (optional)")
    p.add_argument("--observed-at", help="ISO timestamp including offset; default: now")
    p.add_argument("--server-release", required=True, help="actual numbered 7.3.0 release")
    p.add_argument("--server-commit", required=True, help="actual 40-character Git SHA-1")
    p.add_argument("--diagnostic-file", help="purpose-built allowlisted diagnostic text, not a server log")
    p.add_argument("--quest-trace", help="explicit local quest-trace.log (requires --trace-uid)")
    p.add_argument("--trace-uid", help="local account filter; not exported (requires --quest-trace)")
    p.add_argument("--output", help="new private JSON file; omit to print locally")
    return p


def main(argv: list[str] | None = None) -> int:
    args = parser().parse_args(argv)
    try:
        payload = (json.dumps(build_report(args), ensure_ascii=True,
                              sort_keys=True, indent=2) + "\n").encode("ascii")
        if args.output:
            write_report(Path(args.output), payload)
        else:
            sys.stdout.write(payload.decode("ascii"))
    except (ValueError, OSError) as exc:
        print(f"Diagnostic not produced: {exc}", file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
