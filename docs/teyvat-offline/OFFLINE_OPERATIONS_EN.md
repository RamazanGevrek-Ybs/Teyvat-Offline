# Offline local operations and privacy-safe diagnostic reports (EN)

**Status:** source-reviewed procedures, diagnostic CLI tested with synthetic fixtures only. Real Linux Mint installation, client/gameplay and WAN-disconnected operations remain unverified. No user PC, internet, Colab, paid service, game client or game assets accessed. Deployment is still subject to the authorized compatible resource/runtime gate in [the Linux Mint planning branch](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/docs/linux-mint-offline-install/docs/teyvat-offline/LINUX_MINT_INSTALL_EN.md).

## 1. Daily start and stop (future local operation)

Use the exact chosen 7.3.0 release and commit, verified compatible lawful resources, cached legitimate runtime, Java 21 and MongoDB 8.0 already prepared. Do not run a download/update wizard at every start. Keep one clean server install and one isolated experimental directory/database; personal settings and upstream test changes remain separate.

**Before starting**, in normal terminals (commands only inspect):

```sh
df -h /path/to/local/server /path/to/local/game
free -h
java -version
ss -ltnup
```

Inspect the selected directories and make sure the existing ports belong to your own intended process. Do not kill unrelated processes or automatically reuse a MongoDB on port 27017.

**First isolated database only:** prepare a *new* empty private directory under a user-chosen private parent. In terminal A, start the verified MongoDB binary in the foreground using a free local test port (here 27018):

```sh
# Example only; replace path and ensure port is free before starting.
TEST_DB_DIR="$(mktemp -d /path/to/private/teyvat-test-db.XXXXXX)"
printf 'Keep this test DB path privately for the next start: %s\n' "$TEST_DB_DIR"
mongod --bind_ip 127.0.0.1 --port 27018 --dbpath "$TEST_DB_DIR"
```

For later starts, reuse this *same* private test directory, not a new mktemp directory. Keep the terminal and the path; never post it publicly. Do not run a second mongod on that DB path. The test DB may contain private account/save data, not just temporary files.

**Review existing generated test config** before starting the game server. In the pinned Java source, both database stores matter. The following is a **partial illustration**; merge the shown fields into the existing test config without overwriting other settings or the config schema version. Use two unique test names when the source deployment uses distinct databases; when both stores are intended to share a DB, retain that relationship using one unique test name.

```json
{
  "databaseInfo": {
    "server": {"connectionUri": "mongodb://127.0.0.1:27018", "collection": "teyvat_stage3_test"},
    "game":   {"connectionUri": "mongodb://127.0.0.1:27018", "collection": "teyvat_stage3_test"}
  },
  "server": {
    "http": {"bindAddress": "127.0.0.1", "accessAddress": "127.0.0.1", "bindPort": 8088},
    "game": {"bindAddress": "127.0.0.1", "accessAddress": "127.0.0.1", "bindPort": 22101}
  }
}
```

Do not substitute that partial JSON for the full config. If no verified full config exists, generate one only in a safe isolated environment with no reachable real MongoDB or other services; stop and inspect it before any real test. An upstream default config binds HTTP/game to all interfaces; no public port forwarding/firewall opening is needed for one-PC play. Keep database names, config, keys, backups and real accounts private. Verify expected TCP/UDP ports after launch.

**Terminal B:** switch to the verified standalone experiment server folder and start in the foreground. On the 8 GB target, this conservative heap cap is an **unmeasured trial**, not an assured working configuration:

```sh
cd /path/to/isolated/test-server
JAVA_OPTS="-Xms512m -Xmx2g" sh ./ServerStart.sh
```

Check logs locally, confirm the server is ready and listening only on loopback, and measure actual memory before starting a client. If OOM, heap pressure, swap or thermal problems occur, stop and reassess. Do not start a second server using the same ports/data or blindly use the launcher's default 6 GB heap. If permitted compatible client handling and resources are unavailable, stop; never use official credentials or attempt to circumvent technical restrictions.

**Stop in order:** save/logout via the local client when available, type `stop` into the test server's own console, wait for its clean exit, then stop the manually started MongoDB in terminal A with Ctrl+C and wait for clean shutdown. Verify the stack's ports are no longer listening. Do not `kill -9` Java/MongoDB, power off abruptly or move live database files. In an unexpected shutdown, preserve the original files; diagnose from a copy. For a logical database backup, keep MongoDB available after the game server and all other writers have stopped; perform/verify the backup, then stop MongoDB. A fully stopped stack is instead the point for a private installation-file snapshot.

## 2. Pin, update, validate, roll back

No game client download for routine same-version updates; the legitimate 7.3.0 installation stays untouched. This procedure is intentionally **manual and approval-driven**, not an automatic downloader.

1. Record the exact upstream tag, Git commit, artifact SHA-256, Java/MongoDB versions and FCV, resource manifest/revision, private database identities, and hashes of chosen config/data. The existing upstream updater follows GitHub's latest release and can update the resource clone, so do not run it blindly or with `--yes`.
2. Cleanly stop the active campaign. Leave MongoDB available after stopping all game/database writers. Create independent checked backup(s) with the [save-safety utility](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/experiment/save-safety/docs/SAVE_SAFETY_EN.md): its backup/verify/restore-test procedure handles both stores and requires an identical MongoDB **build version**, not merely compatible major/FCV. Record the manifest SHA separately. Its restore-test writes new randomly named namespaces on an empty test instance; use the printed role-to-namespace mapping in a copied config. Supply the original recorded release for the restore validation, not the candidate. A real disposable MongoDB 7.0.24 round trip passed, but MongoDB 8.0.13 startup was blocked in the cloud and target-device MongoDB 8 testing is pending. Capture private custom config/data/plugins/keys separately and keep credentials/backups out of commits and diagnostic reports. An installation-file snapshot helper can optionally be used only when independently verified and the stack is fully stopped; this report makes no claim about a pending helper.
3. Put the selected new `v7.3.0-N` server artifact into a new sibling directory. Verify expected hash, compare old/new shipped data, and merge reviewed local differences without silently overwriting. Keep old release, original database and approved resource set unchanged. Resource legality and version alignment must be confirmed independently; do not fetch unauthorized files.
4. First start the recorded old release with the verified test restore; then prepare a fresh verified restore copy for the candidate. Start only the candidate and that test DB copy, with explicit private names/ports. Repeat the prior Linux Mint guide's O1–O7 checks: first start, loopback, local login, normal progression, save/reload, longer test and WAN disconnected restart. New fixes additionally need their own regression test. The source-level test suite is not real client evidence.
5. If any candidate test fails, stop it; return to the original server runtime and original database without reverse migration. Document the failure. If all applicable tests truly pass, promote only after the user's decision; retain one recoverable prior runtime/save pair. A 7.4+ change is a different client/build compatibility project, not an ordinary update.

Sources: [pinned server configuration](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/main/java/emu/grasscutter/config/ConfigContainer.java), [startup script](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/ServerStart.sh), [updater source](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/ServerUpdate.sh), [MongoDB backup/restore documentation](https://www.mongodb.com/docs/manual/tutorial/backup-and-restore-tools/), [pinned launcher local server guide](https://github.com/propanisen/GCLauncher/blob/v0.11.4/docs/local-server.md).

## 3. Local-only diagnostic helper

`tools/teyvat-diagnostic.py` accepts an explicit observation and generates a small JSON report. Python standard library, Linux filesystem safety checks, no network calls, no automatic upload or GitHub issue creation. There is no recursive file scan, no collection read, no client or server log read by default. The report does **not** prove the supplied identifiers or build were correct.

Example (synthetic IDs/time; replace with actual verified values when a bug occurs):

```sh
python3 tools/teyvat-diagnostic.py \
  --server-release v7.3.0-15 \
  --server-commit d39e7352260b8962eec408096401da895a0aa840 \
  --event quest --outcome missing --scene-id 3 --quest-id 1234 \
  --observed-at 2026-12-28T13:00:00+03:00 \
  --output diagnostic-report.json
```

The baseline is fixed in the output, and the reported release/commit must be explicitly supplied (not falsely inferred from that baseline). Full 40-hex Git SHA and a numbered 7.3.0 release only. For an experimental commit, enter that actual commit, not the original upstream SHA. Use `--help` for event/outcome enumerations. Omitted scene/quest IDs remain absent rather than invented. Omitted observation time uses the current UTC time; explicit timezone-aware ISO time is normalized to UTC.

### Optional bounded, sanitized excerpt

If the user has deliberately prepared a text file containing diagnostic observations, pass `--diagnostic-file observations.txt`. This is not a raw log parser; **do not supply a whole log, identity file, database, save or configuration.** Only exact allowlisted lines of the following format can become records (examples synthetic):

```text
time=2026-12-28T10:00:00Z event=spawn outcome=missing scene_id=3
time=2026-12-28T10:02:00Z event=quest outcome=unexpected scene_id=3 quest_id=1234
```

Timestamp, event, outcome, optional scene ID and then optional quest ID are the only fields. Extra fields/free text, invalid calendar dates/offsets, arbitrary identifiers, IPs, paths, chat, URLs or secret-like raw text are not emitted. The helper reads at most 8,192 bytes at the end of an explicitly named regular .txt file, considers the last 40 lines, and reconstructs at most 12 valid records. The beginning of a truncated suffix is discarded conservatively. The output counts rejected lines, omitted valid records and truncation, not their contents. It rejects non-regular files, final-path symlinks, raw .log filename suffixes and non-text inputs. Merely naming a file `.txt` does not establish its permission/content; manually select a purpose-built file. Do not include an unrelated player's identifiers.

Example extra option:

```sh
--diagnostic-file observations.txt
```

Omitting `--output` prints only the sanitized JSON locally. Supplying it requires a new .json path, created with at most 0600 permissions; existing files and symlinks are refused. Command-line validation errors do not echo arbitrary supplied values. No raw path is included in the report. The report still contains times, build and observation facts; **review it manually before voluntarily sharing**. Do not attach the source text, full logs, saves, user/account names, credentials, IPs or exact private paths. For a contributor-ready issue, add reproducible steps and expected/actual results manually from the test, avoiding personal details. Nothing is posted automatically.

## 4. Synthetic tests and limits

Command run in the cloud directory:

```sh
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s tools/teyvat-offline-tests -p test_diagnostic.py -v
```

12/12 tests passed: timezone conversion, bounds and invalid IDs/build, strict grammar, private text rejection, byte/line/record limits, regular-file/symlink/FIFO checks, invalid CLI text suppression, non-JSON output rejection, private output creation, refusal to overwrite existing/symlink output. No real user log or gameplay file was read. This verifies only the tool's synthetic behavior, not complete anonymity, local stack operation or any in-game feature.
