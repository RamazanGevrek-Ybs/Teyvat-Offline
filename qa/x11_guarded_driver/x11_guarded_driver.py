#!/usr/bin/env python3
"""Tiny guarded X11 QA adapter. Dry-run by default, no security bypass or game hooks."""
from __future__ import annotations

import argparse
import json
import os
import shutil
import signal
import struct
import subprocess
import time
from dataclasses import dataclass, asdict
from pathlib import Path

MAX_HOLD = 0.60
ALLOWED_KEYS = frozenset(("w", "a", "s", "d", "f", "e", "q", "space", "Escape", "Return", "1", "2", "3", "4", "Shift_L"))
MAX_WIDTH, MAX_HEIGHT = 2560, 1440
COMMAND_TIMEOUT = 2.0
MAX_PNG = 16 * 1024 * 1024


class Blocked(RuntimeError):
    """Fail closed if identity, focus, capability or command cannot be verified."""


@dataclass(frozen=True)
class Window:
    pid: int
    start_ticks: int
    xid: int
    title: str
    width: int
    height: int


class X11Backend:
    """Normal OS commands only, without root privileges or window focus changes."""
    def command(self, *args: str, timeout: float = COMMAND_TIMEOUT, binary: bool = False):
        # No shell and no arbitrary command text from user input.
        if not shutil.which(args[0]):
            raise Blocked(f"MISSING_TOOL:{args[0]}")
        try:
            p = subprocess.run(args, capture_output=True, timeout=timeout, check=False)
        except (OSError, subprocess.TimeoutExpired) as ex:
            raise Blocked(f"COMMAND_FAILED:{args[0]}:{type(ex).__name__}") from ex
        if p.returncode != 0:
            raise Blocked(f"COMMAND_EXIT:{args[0]}:{p.returncode}")
        return p.stdout if binary else p.stdout.decode("utf-8", errors="replace").strip()

    def process_start(self, pid: int) -> int:
        if pid <= 1:
            raise Blocked("INVALID_PID")
        path = Path("/proc") / str(pid)
        try:
            if path.stat().st_uid != os.getuid():
                raise Blocked("PID_NOT_OWNED_BY_CURRENT_USER")
            # /proc/PID/stat field 22, comm may contain spaces and parentheses.
            data = (path / "stat").read_text()
            return int(data[data.rfind(")") + 2:].split()[19])
        except (OSError, ValueError, IndexError) as ex:
            raise Blocked("PID_NOT_VERIFIABLE") from ex

    def require_x11(self):
        if not os.environ.get("DISPLAY"):
            raise Blocked("NO_X11_DISPLAY")
        if os.environ.get("XDG_SESSION_TYPE", "").lower() == "wayland":
            raise Blocked("REQUIRES_EXPLICIT_X11_SESSION")

    def discover(self, pid: int, expected_title: str) -> Window:
        self.require_x11()
        if not expected_title or "\n" in expected_title or "\r" in expected_title:
            raise Blocked("INVALID_EXPECTED_TITLE")
        start_ticks = self.process_start(pid)
        raw = self.command("xdotool", "search", "--onlyvisible", "--pid", str(pid))
        try:
            ids = sorted(set(int(x, 0) for x in raw.split()))
        except ValueError as ex:
            raise Blocked("INVALID_WINDOW_LIST") from ex
        if not 1 <= len(ids) <= 8:
            raise Blocked("WINDOW_CANDIDATE_COUNT_OUT_OF_BOUNDS")
        candidates = []
        for xid in ids:
            if self.command("xdotool", "getwindowname", str(xid)) == expected_title:
                candidates.append(xid)
        if len(candidates) != 1:
            raise Blocked(f"EXPECTED_EXACTLY_ONE_VISIBLE_WINDOW:FOUND_{len(candidates)}")
        xid = candidates[0]
        try:
            owner_pid = int(self.command("xdotool", "getwindowpid", str(xid)))
            active = int(self.command("xdotool", "getactivewindow"))
        except ValueError as ex:
            raise Blocked("WINDOW_PID_OR_FOCUS_INVALID") from ex
        if owner_pid != pid:
            raise Blocked("WINDOW_PID_CHANGED")
        if active != xid:
            raise Blocked("WINDOW_NOT_ACTIVE")
        geometry = self.command("xdotool", "getwindowgeometry", "--shell", str(xid))
        values = dict(x.split("=", 1) for x in geometry.splitlines() if "=" in x)
        try:
            width, height = int(values["WIDTH"]), int(values["HEIGHT"])
        except (ValueError, KeyError) as ex:
            raise Blocked("INVALID_WINDOW_GEOMETRY") from ex
        if not 1 <= width <= MAX_WIDTH or not 1 <= height <= MAX_HEIGHT:
            raise Blocked("WINDOW_GEOMETRY_EXCEEDS_CAPTURE_BUDGET")
        # A second focus check after potentially slow geometry commands.
        if int(self.command("xdotool", "getactivewindow")) != xid or self.process_start(pid) != start_ticks:
            raise Blocked("IDENTITY_OR_FOCUS_CHANGED")
        return Window(pid, start_ticks, xid, expected_title, width, height)

    def key_down(self, key: str):
        # Foreground XTEST via normal OS command, not SendEvent to a hidden window.
        self.command("xdotool", "keydown", key)

    def key_up(self, key: str):
        self.command("xdotool", "keyup", key)

    def capture(self, window: Window) -> bytes:
        # Direct XID capture only; never use root/window selection fallback.
        # ImageMagick may have different semantics if the window is obscured.
        # No assertion of visibility from active/focus alone.
        return self.command(
            "import", "-window", hex(window.xid), "-silent", "png:-", timeout=4.0, binary=True
        )


def verify(backend, expected: Window) -> Window:
    actual = backend.discover(expected.pid, expected.title)
    if actual != expected:
        raise Blocked("WINDOW_IDENTITY_OR_GEOMETRY_CHANGED")
    return actual


def tap(backend, expected: Window, key: str, hold: float, execute: bool = False, sleep=time.sleep) -> dict:
    if key not in ALLOWED_KEYS:
        raise Blocked("KEY_NOT_ALLOWED")
    if not 0.015 <= hold <= MAX_HOLD:
        raise Blocked("HOLD_OUT_OF_RANGE")
    verify(backend, expected)
    if not execute:
        return {"mode": "DRY_RUN", "key": key, "hold_s": hold, "input_sent": False}
    # Always attempt release even if keydown timed out or partially failed.
    # A release is necessary after focus loss even though it is foreground-global.
    try:
        backend.key_down(key)
        sleep(hold)
    finally:
        try:
            backend.key_up(key)
        except Blocked:
            # One release-only retry; never retry the actual press.
            backend.key_up(key)
    verify(backend, expected)
    return {"mode": "EXECUTED", "key": key, "hold_s": hold, "input_sent": True, "focus_after_verified": True}


def png_dimensions(data: bytes):
    if len(data) < 33 or len(data) > MAX_PNG or not data.startswith(b"\x89PNG\r\n\x1a\n"):
        raise Blocked("INVALID_OR_OVERSIZED_PNG")
    if struct.unpack(">I", data[8:12])[0] != 13 or data[12:16] != b"IHDR":
        raise Blocked("INVALID_PNG_IHDR")
    return struct.unpack(">II", data[16:24])


def observe(backend, expected: Window) -> tuple[dict, bytes]:
    verify(backend, expected)
    start = time.monotonic_ns()
    data = backend.capture(expected)
    end = time.monotonic_ns()
    verify(backend, expected)
    if png_dimensions(data) != (expected.width, expected.height):
        raise Blocked("CAPTURE_GEOMETRY_MISMATCH")
    return ({
        "mode": "READ_ONLY_CAPTURE",
        "capture_ms": round((end - start) / 1e6, 3),
        "bytes": len(data),
        "width": expected.width,
        "height": expected.height,
        "visibility": "NOT_INDEPENDENTLY_VERIFIED",
        "state": "UNCLASSIFIED",
    }, data)


def main() -> int:
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--pid", type=int, required=True)
    p.add_argument("--title", required=True, help="Exact X11 window title provided by operator")
    p.add_argument("--window-id", type=lambda x: int(x, 0), help="Required for capture or input")
    p.add_argument("--start-ticks", type=int, help="Required for capture or input; from inspect output")
    sub = p.add_subparsers(dest="mode", required=True)
    sub.add_parser("inspect")
    k = sub.add_parser("tap")
    k.add_argument("--key", choices=sorted(ALLOWED_KEYS), required=True)
    k.add_argument("--hold", type=float, default=0.05)
    k.add_argument("--execute", action="store_true", help="Explicit opt-in for one bounded keypress")
    o = sub.add_parser("observe")
    o.add_argument("--out", required=True, type=Path, help="New private local file; never uploads")
    args = p.parse_args()
    b = X11Backend()
    try:
        expected = b.discover(args.pid, args.title)
        if args.mode != "inspect":
            if args.window_id is None or args.start_ticks is None:
                raise Blocked("INSPECT_AND_PIN_IDENTITY_FIRST")
            if (args.window_id, args.start_ticks) != (expected.xid, expected.start_ticks):
                raise Blocked("PINNED_IDENTITY_MISMATCH")
        if args.mode == "inspect":
            result = {"mode": "INSPECT", **asdict(expected)}
        elif args.mode == "tap":
            result = tap(b, expected, args.key, args.hold, execute=args.execute)
        else:
            if args.out.exists():
                raise Blocked("CAPTURE_FILE_ALREADY_EXISTS")
            result, data = observe(b, expected)
            # Exclusive create, no overwrite. Caller keeps all screenshots private.
            with args.out.open("xb") as f:
                f.write(data)
        print(json.dumps(result, sort_keys=True))
        return 0
    except (Blocked, OSError, ValueError, KeyboardInterrupt) as exc:
        print(json.dumps({"status": "BLOCKED", "reason": str(exc) or type(exc).__name__}))
        return 3


if __name__ == "__main__":
    def _terminate(signum, frame):
        # Best-effort release for ordinary termination; SIGKILL/process death cannot be guarded.
        raise KeyboardInterrupt("TERMINATED")
    signal.signal(signal.SIGTERM, _terminate)
    raise SystemExit(main())

