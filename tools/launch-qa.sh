#!/usr/bin/env bash
set -euo pipefail
profile="$(cd "$(dirname "$0")" && pwd)"; runtime="$(dirname "$profile")"
# Never connect a QA launcher to the original server ports.
ready() {
  [[ -f "$profile/current-session" ]] || return 1
  local session pid
  session="$(cat "$profile/current-session")"
  [[ "$session" =~ ^[a-f0-9]{32}$ ]] || return 1
  [[ -f "$profile/sessions/$session/server.pid" ]] || return 1
  pid="$(cat "$profile/sessions/$session/server.pid")"
  [[ "$pid" =~ ^[0-9]+$ ]] || return 1
  [[ "$(readlink -f "/proc/$pid/cwd" 2>/dev/null)" == "$profile/server" ]] || return 1
  curl --noproxy "*" -fsS --max-time 2 http://127.0.0.1:8089/status/server 2>/dev/null | grep -q '"version":"7.3.0"'
}
if ! ready; then
  x-terminal-emulator --title="Teyvat Story QA Server" -- bash -c 'cd "$1"; ./start-qa-server.sh; echo "QA sunucu durdu."; read -r -p "Kapatmak için Enter"' bash "$profile" &
  for i in $(seq 1 150); do ready && break; sleep 1; done
fi
ready || { echo "QA server unavailable; no normal profile launched."; exit 1; }
export PATH="$HOME/.var/app/com.heroicgameslauncher.hgl/config/heroic/tools/runtimes/umu:$PATH"
export XDG_CONFIG_HOME="$profile/launcher/config" XDG_DATA_HOME="$profile/launcher/data" XDG_CACHE_HOME="$profile/launcher/cache" XDG_STATE_HOME="$profile/launcher/state" UMU_RUNTIME_UPDATE=0
exec "$runtime/launcher/squashfs-root/AppRun" >> "$profile/launcher/launcher.log" 2>&1
