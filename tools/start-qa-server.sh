#!/usr/bin/env bash
# Independent QA only; never run against the normal or Columbina datastore.
set -euo pipefail
umask 077
profile="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
runtime="$(dirname "$profile")"
exec 9>"$profile/run.lock"; flock -n 9 || { echo "QA already running."; exit 2; }
python3 - "$profile" "$runtime" <<'PY'
import hashlib,json,pathlib,socket,sys
p,r=map(pathlib.Path,sys.argv[1:]);c=json.loads((p/"server/config.json").read_text());m=json.loads((p/"manifest.json").read_text())
for k in ("server","game"):
 assert c["databaseInfo"][k]=={"connectionUri":"mongodb://127.0.0.1:27113","collection":"teyvat_human_story_qa"}
for k,port in (("http",8089),("game",22102)):
 d=c["server"][k];assert d["bindAddress"]==d["accessAddress"]=="127.0.0.1" and d["bindPort"]==d["accessPort"]==port
for f,key in ((p/"qa-overlay.jar","overlay_sha256"),(r/"server-candidate/grasscutter-7.3.0.jar","base_sha256"),(r/"teyvat-playtest-fixes-overlay.jar","playtest_overlay_sha256")):
 h=hashlib.sha256()
 with f.open("rb") as src:
  for b in iter(lambda:src.read(1024*1024),b""):h.update(b)
 assert h.hexdigest()==m[key]
# Normal and old QA ports are deliberately excluded from this profile.
for port in (8089,22102,27113):
 with socket.socket() as s:s.bind(("127.0.0.1",port))
PY
session="$(python3 -c 'import uuid;print(uuid.uuid4().hex)')"
run="$profile/sessions/$session"; mkdir -m 700 "$run"
if [[ -d "$profile/server/logs" ]]; then
  mv "$profile/server/logs" "$run/previous-logs"
fi
mkdir -m 700 "$profile/server/logs"
export TEYVAT_QA_SESSION="$session" TEYVAT_QA_UID=701
m="$runtime/mongodb/bin/mongod"
"$m" --bind_ip 127.0.0.1 --port 27113 --dbpath "$profile/mongo" --logpath "$run/mongo.log" --pidfilepath "$run/mongo.pid" --wiredTigerCacheSizeGB 0.25 --fork
mpid="$(cat "$run/mongo.pid")"; spid=""; monitor=""; hotkey=""; speedkeys=""
cleanup() {
  if [[ -n "$spid" ]] && kill -0 "$spid" 2>/dev/null; then kill -TERM "$spid" 2>/dev/null || true; wait "$spid" 2>/dev/null || true; fi
  [[ -z "$speedkeys" ]] || { kill "$speedkeys" 2>/dev/null || true; wait "$speedkeys" 2>/dev/null || true; }
  [[ -z "$hotkey" ]] || kill "$hotkey" 2>/dev/null || true
  if [[ -n "$monitor" ]]; then kill -TERM "$monitor" 2>/dev/null || true; wait "$monitor" 2>/dev/null || true; fi
  kill -TERM "$mpid" 2>/dev/null || true
  if [[ -f "$profile/current-session" ]] && [[ "$(cat "$profile/current-session")" == "$session" ]]; then rm -f "$profile/current-session"; fi
  rm -f "$run/console.fifo"
}
trap cleanup EXIT; trap 'exit 130' INT TERM
mkfifo -m 600 "$run/console.fifo"; exec 8<>"$run/console.fifo"
manifest="$profile/manifest.json"
read -r commit hash < <(python3 -c 'import json,sys;m=json.load(open(sys.argv[1]));print(m["server_commit"],m["overlay_sha256"])' "$manifest")
args=(run --quest-trace "$profile/server/logs/quest-trace.log" --event-trace "$profile/server/logs/qa-event-trace.log" --uid 701 --session "$session" --out "$run/diagnostics" --speed 1x --server-commit "$commit" --overlay-sha256 "$hash" --from-start --capture-game-window)
[[ -z "${QA_WINDOW_ID:-}" ]] || args+=(--window-id "$QA_WINDOW_ID")
python3 "$profile/tools/teyvat_qa_monitor.py" "${args[@]}" > "$run/monitor.log" 2>&1 & monitor=$!
cd "$profile/server"
taskset -c 0,2,4 java -XX:ActiveProcessorCount=3 -Xms256m -Xmx2048m -cp "$profile/qa-overlay.jar:$runtime/teyvat-playtest-fixes-overlay.jar:$runtime/server-candidate/grasscutter-7.3.0.jar" emu.grasscutter.Grasscutter <&8 >"$run/server.log" 2>&1 & spid=$!
printf "%s\n" "$spid" > "$run/server.pid"
ready() { curl --noproxy "*" -fsS --max-time 2 http://127.0.0.1:8089/status/server 2>/dev/null | grep -q '"version":"7.3.0"'; }
for i in $(seq 1 150); do ready && break; kill -0 "$spid" 2>/dev/null || exit 1; sleep 1; done
ready || { echo "QA server did not start; stopped safely."; exit 1; }
account_state() {
  "$runtime/db-tools/bin/mongoexport" --quiet --uri mongodb://127.0.0.1:27113/teyvat_human_story_qa --collection accounts --fields username,reservedPlayerId,permissions --jsonArray 2>/dev/null |
  python3 -c 'import json,sys; a=json.load(sys.stdin); print("empty" if not a else "valid" if len(a)==1 and a[0].get("username")=="storyqa" and a[0].get("reservedPlayerId")==701 and not a[0].get("permissions") else "invalid")'
}
state=$(account_state)
if [[ "$state" == empty ]]; then
  password="$(cat "$profile/account-password")"
  printf 'account create storyqa %s @701\n' "$password" >&8
  unset password
  for i in $(seq 1 30); do state=$(account_state); [[ "$state" == valid ]] && break; [[ "$state" != invalid ]] || break; sleep 1; done
fi
[[ "$state" == valid ]] || { echo "QA account ownership check failed; no existing account changed."; exit 1; }
if [[ "${1:-}" == --reset-password-only ]]; then
  password="$(cat "$profile/account-password")"
  printf 'account resetpassword storyqa@701 %s\n' "$password" >&8
  unset password
  verified() {
    "$runtime/db-tools/bin/mongoexport" --quiet --uri mongodb://127.0.0.1:27113/teyvat_human_story_qa --collection accounts --fields username,reservedPlayerId,password --jsonArray 2>/dev/null |
    python3 -W ignore::DeprecationWarning -c 'import crypt,json,pathlib,sys
a=json.load(sys.stdin); expected=pathlib.Path(sys.argv[1]).read_text().strip()
assert len(a)==1 and a[0]["username"]=="storyqa" and a[0]["reservedPlayerId"]==701
h=a[0].get("password") or ""
sys.exit(0 if h and crypt.crypt(expected,h)==h else 1)' "$profile/account-password"
  }
  ok=0; for i in $(seq 1 30); do if verified; then ok=1; break; fi; sleep 1; done
  [[ $ok == 1 ]] || { echo "QA password verification failed."; exit 1; }
  echo "QA password hash verified for storyqa only."
  exit 0
fi
echo "READY: separate storyqa UID 701, no GM grants."
printf '%s\n' "$session" > "$profile/current-session"
if [[ "${1:-}" == --prepare-only ]]; then exit 0; fi
if [[ "${TEYVAT_QA_HOTKEY:-0}" == 1 && -n "${DISPLAY:-}" ]]; then python3 "$profile/tools/teyvat_qa_monitor.py" hotkey --out "$run/diagnostics" > "$run/hotkey.log" 2>&1 & hotkey=$!; fi
if [[ -n "${DISPLAY:-}" ]]; then
  python3 "$profile/tools/qa_speed_keys.py" "$profile" "$session" > "$run/speed-keys.log" 2>&1 & speedkeys=$!
fi
echo "Automatic diagnostics active; F7=1x, F8=2x trial, F9=5x only after native verification. Ctrl+C: stop QA only."
wait "$spid"

