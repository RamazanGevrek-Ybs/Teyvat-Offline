#!/usr/bin/env bash
# Start the existing QA-only lifecycle in a transient user service, not the tool shell.
set -euo pipefail
umask 077
profile="$(cd "$(dirname "$0")" && pwd)"
unit=teyvat-human-qa.service
if systemctl --user is-active --quiet "$unit"; then exit 0; fi
stamp=$(date +%Y%m%d-%H%M%S)
diag="$profile/launcher/proton-managed-$stamp"; mkdir -m 700 "$diag"
args=(--user --quiet --collect --unit="$unit" --property=Type=exec --property=Restart=no --property=TimeoutStopSec=90 --working-directory="$profile")
for key in DISPLAY XAUTHORITY DBUS_SESSION_BUS_ADDRESS XDG_RUNTIME_DIR WAYLAND_DISPLAY; do
  if [[ -n "${!key:-}" ]]; then args+=("--setenv=$key=${!key}"); fi
done
args+=("--setenv=PROTON_LOG=1" "--setenv=PROTON_LOG_DIR=$diag" "--setenv=WINEDEBUG=-all,err+all,warn+seh")
exec systemd-run "${args[@]}" "$profile/launch-qa.sh"
