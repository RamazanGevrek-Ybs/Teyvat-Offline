#!/usr/bin/env bash
set -euo pipefail
umask 077
profile="$(cd "$(dirname "$0")" && pwd)"; runtime="$(dirname "$profile")"
exec 9>"$profile/launch.lock"; flock -n 9 || exit 0
fail(){ echo "$1" >&2; command -v zenity >/dev/null && zenity --error --text="$1" || true; exit 1; }
game_active(){
 python3 - <<'PY'
import pathlib,sys
for f in pathlib.Path("/proc").glob("[0-9]*/comm"):
 try:n=f.read_text().strip().casefold()
 except OSError:continue
 if n.startswith(("genshinimpact","yuanshen.exe")):sys.exit(0)
sys.exit(1)
PY
}
game_active && fail "Genshin zaten açık; QA ayrı oturum başlatmadı."
sha256sum -c "$runtime/launcher/original-client-dll.sha256" >/dev/null 2>&1 || fail "Orijinal istemci dosyası doğrulanamadı; hiçbir değişiklik yapılmadı."
# Protect RAM and the running normal/Columbina server; never stop another profile.
python3 - <<'PY' || fail "Normal sunucu veya eski QA oturumu açık; hiçbir hizmet durdurulmadı."
import socket,sys
for port in (8088,8089,27028,27029,27113):
 with socket.socket() as s:
  s.settimeout(.2)
  if s.connect_ex(("127.0.0.1",port))==0:sys.exit(1)
PY
export PATH="$HOME/.var/app/com.heroicgameslauncher.hgl/config/heroic/tools/runtimes/umu:$PATH"
export XDG_CONFIG_HOME="$profile/launcher/config" XDG_DATA_HOME="$profile/launcher/data" XDG_CACHE_HOME="$profile/launcher/cache" XDG_STATE_HOME="$profile/launcher/state" UMU_RUNTIME_UPDATE=0
py="$runtime/launcher/squashfs-root/usr/bin/python3.12"
"$py" "$profile/tools/qa_autolaunch.py" --check || fail "QA başlatıcı önkoşulları eksik. İndirme yapılmadı."
stamp="$(date +%Y%m%d-%H%M%S)"
log="$profile/launcher/launch-$stamp.log"
"$profile/start-qa-server.sh" >"$log" 2>&1 & owner=$!
cleanup(){
  if game_active; then
    # Never interrupt gameplay on a launcher error. Stop only our QA server after the game closes.
    (while game_active; do sleep 5; done; kill -TERM "$owner" 2>/dev/null || true) </dev/null >>"$log" 2>&1 &
  else
    kill -TERM "$owner" 2>/dev/null || true
    wait "$owner" 2>/dev/null || true
    if ! sha256sum -c "$runtime/launcher/original-client-dll.sha256" >>"$log" 2>&1; then
      echo "Original client restore could not be verified; no automatic overwrite." >>"$log"
    fi
  fi
}
trap cleanup EXIT
trap 'exit 130' INT TERM
ready(){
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
for i in $(seq 1 150); do ready && break; kill -0 "$owner" 2>/dev/null || fail "QA sunucu başlamadı. Ayrı log kaydedildi."; sleep 1; done
ready || fail "QA sunucusu hazır olmadı; normal kayıt açılmadı."
"$py" "$profile/tools/qa_autolaunch.py" >>"$log" 2>&1
