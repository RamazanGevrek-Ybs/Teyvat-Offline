# Permanent F2P save safety P0 / Kalıcı F2P kayıt güvenliği

30 Dec 2026. **Experimental integration; actual Mongo restore and native acceptance pending.** Clean base `1d231a994471056276f3277542a971ea75efcf83`, no experimental story/escort/rock overlay included. No user PC, real save, account provisioning, game client, Colab, external service, or downloads used. No account password, raw database documents or user log published. Separate branch `experiment/permanent-save-safety-20261230`.

## Türkçe

### 1. Release blocker: Theater login migration

Current clean base still unconditionally set `medalsReset=true` and `setToyMedals(0)` on ordinary login if marker false. This can delete any existing legitimate balance, even when the historical 10,000 value is unrelated. The earlier Theater integration's UID allowlist policy was on a different branch; not merged here. For permanent natural account the stronger policy is deliberate: **no automatic balance or marker migration, no opt-in deletion option at all**. Historical incorrect 10,000 can be preserved until separately reviewed offline and explicitly authorized; new natural account default property0 stays0. The marker field stays in persisted class for backward compatibility. Normal Theater run resumption and packet delivery remain unchanged.

- Production patch `7630319e175dc03cbab337fcfa8c57c5f5ac4925`; actual login regression source `f01bfb6519841a940acf4553af63f2ccf67708a6`.
- Real TheaterManager.onLogin plus actual Player property setter boundary with synthetic FixturePlayer/packet capture: 1/8→8/8. Before patch actual earned37, historical10,000 and history91 become zero; fresh0 receives migration marker, rejected setter still falsely marks, absent legacy record throws. Already migrated record remains untouched in both. Candidate all balances/history/marker unchanged and ordinary data notification sent. No actual game account or DB.
- Actual clean pinned classpath broader Theater panel: **36/43→43/43**, 35 original upstream Theater controls +8 new tests, no skip/fail candidate, engine3.773s. Existing clean 191 panel selection supplied by root; no full Gradle build. Prior separate UID allowlist test5 not applied because permanent preserve-only behavior supersedes that opt-in. Compiled Theater delta one class 25,354 bytes, SHA256 `c79df6eb3de0ec8f0175d8cfcb16de136876f2a23e2192c09fc6930d5554b531`.

### 2. Kalıcı yedek/geri dönüş kapısı

`tools/save_guard.py` standard library only. Exact role `permanent`, both server/game DB names **teyvat_permanent_f2p** (HYBRID one whole database, account+player), same explicit plain loopback Mongo port; QA/test/official/external/credential-bearing URI rejected. Restore only to fresh separate `teyvat_qa_natural_<16lowerhex>_0` alias, different port, reserved private empty physical DB directory and review-only `TEYVAT_NATURAL_QA=1`. Never uses permanent alias as destination. No Mongo or game process start/stop, no snapshot overwrite, no auto prune/delete/drop, no config edit or auto promotion. No GM, no state editing. Original archives and existing saves are read-only.

`capture`: after launcher proves actual Java process stopped and operator confirms quiescent/no writers, requires exact closed session log with no known upstream save/logout/queue-failure markers; scans without outputting raw lines, only SHA/bytes and status. Existing Grasscutter stops admission, tries player logic/logout and world saves, then database writer drain(5s); `saveWithRetry` can still log write failure. Process exit or queue completion alone is not durability. Log scan identifies positive failure markers, absence is **not proof of database write success**. Archive must be newly produced from a fresh staging path; complete full DB mongodump archive assertion (not inferred from gzip); independent SHA and gzip CRC/decompression verification, file copy/readback, no symlink/hardlink/path traversal, mode0700 dedicated root and file0600. Output directory reserved once; manifest written and fsynced before READY hash marker, incomplete names remain blocked rather than deleted. Artifact/config/resource metadata exact hash pin + clean commit, Mongo server version, FCV and Database Tools version operator asserted. Old config and old base/overlay/resource manifest must remain protected independently; tool does not copy or output config contents, secret or raw archive into GitHub. Snapshot status ARCHIVE_VERIFIED_NOT_DATABASE_RESTORED.

`due`: once per Europe/Istanbul date after a verified snapshot; at every graceful session-end always due. Reads newest valid manifest+READY, verifies archive, falls back to older good on corruption. Never deletes last good or any other snapshot. If daily becomes due during active game, launcher must defer until safe stop, not force restart. This is executable trigger decision; actual launcher integration/scheduling still pending, not claimed implemented on user's PC.

`plan-restore`: verify old snapshot/pins, exact compatible Mongo/FCV/tools versions, reserve new distinct QA alias/port/dbpath and byte-identical archive copy; rejects protected/source ports and existing directories, no --drop. Generates review-only mongorestore argv including --stopOnError, namespace filter/remap to exact new alias. Launcher/operator verifies target process is isolated standalone and empty before executing commands. Tool NEVER invokes them.

`fingerprint`: from independently generated **whole** collection exports, canonical Extended JSON typed records, exact document field/array order, _id uniqueness, per-collection count, sorted record digests independent of query cursor order and options/index metadata digests. Reject missing/duplicate docs, unexpected files, plain floats (canonical BSON typed values expected), changed documents/counts/collection/index/options and malformed schema. It does not filter to a player subset; every actual collection declared from independent listCollections is covered, so all avatar, weapons, artifacts/items, quests, chest/group states, currencies/gacha pity, friendships, housing, mail, Welkin fields, daily tasks and future guild ledger are included if persisted there. No guessed guild schema. Fixture tests changed Welkin, dailytasks and arbitrary future ledger document independently and all blocked. Update-review requires exact one account and one player in source inventory, distinct target aliases/port, matched all source/restore fingerprints, exact resource hash and clean target artifact pins. Source capture without inventory is allowed for backups but cannot yield update review. Result is FILE_EVIDENCE_MATCH_ONLY_NATIVE_AND_DB_PROVENANCE_REVIEW_REQUIRED, never deployment approval.

**Limitations**: root launcher must check actual source/target processes, exact FCV/tools, independent listCollections/counts, real archive namespace and restore CLI success, native logout/relogin/readback and user-approved pointer switch. Operator asserts complete quiescent export; supplied files cannot prove all collections were independently enumerated or their database origin. Canonical Extended JSON is diagnostic (official docs note type-wrapper ambiguity), not the restore format. Gzip CRC does not establish BSON/archive validity. Real Mongo tools not available in Dot cloud (prior inventory and present PATH/scratch checks). No downloads, so native Mongo not tested. Do not infer durable save guarantees from hashes alone. Store copies offline/Drive separately with independently pinned hash if authorized; tool has no network. No known backup pruned.

### 3. Kullanım (operatör/launcher, ileride yerel; şimdi çalıştırılmadı)

Use private existing folders mode0700 and umask077. Dedicated source Java stopped and write queue drained, Mongo remains isolated loopback; never connect to shared/QA/remote source. Inspect scoped logs and actual process state. Obtain actual source Mongo server version, FCV and Database Tools version (not synthetic examples). Produce full, unfiltered archive with a unique name from the exact dedicated DB:

```sh
umask 077
# placeholders are actual local operator-reviewed values; do not run while Java/writers active
mongodump --host 127.0.0.1 --port "$PERMANENT_PORT" \
  --db teyvat_permanent_f2p --gzip --archive="$NEW_STAGE/archive.gz"
# PIN: exact old clean base/overlay/resources files + their SHA + full clean commit
# VERS: exact actual --mongo-version ... --mongo-fcv ... --mongo-tools-version ...
python3 tools/save_guard.py due --root "$BACKUP_ROOT" --profile permanent --trigger daily
python3 tools/save_guard.py due --root "$BACKUP_ROOT" --profile permanent --trigger session-end
python3 tools/save_guard.py capture --root "$BACKUP_ROOT" --id "$UNIQUE_SNAPSHOT" \
  --profile permanent --config "$PRIVATE_CONFIG" \
  --archive "teyvat_permanent_f2p=$NEW_STAGE/archive.gz" --trigger session-end \
  --confirm-closed --shutdown-log "$CLOSED_SESSION_LOG" "${PIN[@]}" "${VERS[@]}"
python3 tools/save_guard.py verify "$BACKUP_ROOT/$UNIQUE_SNAPSHOT"
```

For an update, before capture generate private exact source inventory from same quiescent DB. Independently list all regular collections using `db.getCollectionInfos()`, countDocuments and getIndexes; inspect any nonregular/view/system case manually. For every collection export complete canonical Extended JSON, no query/fields filtering, not CSV or relaxed mode:
```sh
mongoexport --host 127.0.0.1 --port "$PORT" --db "$DB" \
  --collection "$COLLECTION" --jsonFormat=canonical --out "$PRIVATE_EXPORT/collection-0.jsonl"
```
Supply `inventory.json` schema (synthetic illustrative one entry only; actual enumerate EVERYTHING, not just this entry):
```json
{"schema":"teyvat-save-export/v1","profile":"permanent","port":27126,"roles":{"server":"teyvat_permanent_f2p","game":"teyvat_permanent_f2p"},"all_collections_asserted":true,"quiescent_asserted":true,"databases":{"teyvat_permanent_f2p":[{"name":"accounts","file":"collection-0.jsonl","count":1,"options":{},"indexes":[{"name":"_id_","key":{"_id":{"$numberInt":"1"}}}]}]}}
```
Every entry options and indexes must be actual exported canonical metadata; exclude collection UUID info (not options), alias-specific namespace differences require manual review rather than silently stripping. Counts normal integers for manifest. Keep full exports and backup private; no plaintext credentials in command/manifest/report. DB archive naturally includes private account records, never upload to repo/chat. Use the fingerprint receipt, not raw documents. `fingerprint` writes only hash/count receipt at a new path.

```sh
python3 tools/save_guard.py fingerprint "$SOURCE_EXPORT" --output "$SOURCE_RECEIPT"
# capture again with a NEW snapshot ID; above capture arguments, --trigger update
# plus --source-inventory "$SOURCE_RECEIPT"
python3 tools/save_guard.py plan-restore "$BACKUP_ROOT/$UPDATE_SNAPSHOT" \
  --root "$SEPARATE_RESTORE_ROOT" --id "$FRESH_16_HEX" \
  --destination-port "$NEW_QA_PORT" --protected-port "$OTHER_QA_PORT" "${PIN[@]}" "${VERS[@]}"
# Read private plan.json and verify empty fresh separate Mongo process/port/dbpath;
# execute only reviewed argv; source remains untouched. No --drop.
# Export all restored collections independently, using generated QA DB as both roles,
# actual new port, matching metadata/version; no game started yet.
python3 tools/save_guard.py fingerprint "$RESTORED_EXPORT" --output "$RESTORED_RECEIPT"
python3 tools/save_guard.py update-review "$BACKUP_ROOT/$UPDATE_SNAPSHOT" \
  "$SEPARATE_RESTORE_ROOT/$FRESH_16_HEX" "$RESTORED_RECEIPT" "${TARGET_PIN[@]}"
```

Rollback: old verified snapshot + old artifact files retained unchanged; restore to fresh natural-QA copy, test old binary and compare exact inventory, then only a separately approved reviewed switch to a new dedicated physical permanent copy/launcher. Never restore over original/live permanent alias or existing DB directory. Existing source/old saves still preserved; if recovery fails, retry new ID, not drop/reuse old target.

### 4. Ölçüm ve kaynak

Actual local CPU Python gate **37/37 PASS**, 0 failed, including subprocess CLI capture→verify→due→plan→fingerprint→file evidence update-review; synthetic gzip text deliberately not BSON. Corruption, partial snapshots, alias/port/symlink/hardlink, source log failures, version mismatch, source/restore document/index/collection drift, single account/player and Welkin/daily/future ledger controls. 0.889 seconds measured final test script. No actual Mongo DB/restore claim. Exact source and test hashes + Java evidence in `qa-evidence/PERMANENT_SAVE_P0_MANIFEST.json`. User account creation, actual scheduling, DB recovery and natural client acceptance owned by main operator.

Official technical references:
- [mongodump](https://www.mongodb.com/docs/database-tools/mongodump/) / [restore namespace and stopOnError](https://www.mongodb.com/docs/database-tools/mongorestore/).
- [MongoDB dump/restore version and archive compatibility](https://www.mongodb.com/docs/database-tools/mongodump/mongodump-behavior/).
- [Canonical Extended JSON export](https://www.mongodb.com/docs/database-tools/mongoexport/) / [Extended JSON caveat](https://www.mongodb.com/docs/database-tools/mongoexport/mongoexport-behavior/).
- [list collection metadata](https://www.mongodb.com/docs/manual/reference/method/db.getcollectioninfos/) / [list index metadata](https://www.mongodb.com/docs/manual/tutorial/manage-indexes/).

## English

P0 clean base contained destructive implicit Toy Medal zeroing on ordinary Theater login. Exact preserve-only source patch retains all stored balances and the legacy marker unchanged, including fresh zero; no deletion option or migration is triggered. Actual synthetic Player property/original onLogin boundary 1/8→8/8; broader current clean Theater regression **36/43→43/43**.

The local-only immutable backup/restore-preflight CLI has **37/37** executable synthetic tests; not real Mongo proof. Exact permanent profile `permanent` with HYBRID source `teyvat_permanent_f2p` for both roles only, restored byte copy to fresh `teyvat_qa_natural_<16hex>_0` distinct alias, isolated port and empty physical directory, review-only natural QA environment. Full DB archive assertion, independent SHA+gzip validation, durable manifest/READY, safe daily Istanbul and every session-end decision, no overwrite or prune. Scoped shutdown error scan refuses known save/logout/writer failures without emitting logs. Exact version/FCV/tool assertions, artifact/resource/commit/config hashes. Update review compares complete independently listed collections, exact typed document/count/index/options fingerprints, one account/player, preserved Welkin/daily and future arbitrary ledger fields; not automatic deployment or durable native proof. Complete raw account/game archive and exports remain private and are never published. Actual standalone Mongo restore/readback, independent export provenance, native save/relogin, safe scheduling and separately approved rollback/pointer switch are pending. No real user save touched. No new data creation or live installation.
