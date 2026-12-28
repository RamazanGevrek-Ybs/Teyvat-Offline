# File checkpoint and reversible update procedure

Reference: upstream `d39e7352260b8962eec408096401da895a0aa840`. Independent extension of the previously tested `teyvat-save-safety.py` Mongo backup. **Offline filesystem and manifest-pair tests only; no live save, gameplay, Mongo deployment, or cross-release migration was executed in this stage.**

## Source audit: why a database dump alone is not sufficient

| Path | Evidence / interpretation |
|---|---|
| `data/explore_claimed.json` | `NodKraiExploreSpawnHelper` constructs `ExploreClaims`; `ExploreClaims.save()` persists per-player claimed exploration IDs. The legacy `nodkrai_explore_claimed.json` and `snezhnaya_explore_claimed.json` are read as shared claims. Preserve them unchanged. |
| `data/investigation_elite_respawn.json` | `InvestigationSpawnHelper.KILL_STORE` loads/saves defeated-elite timestamps and thus affects respawn eligibility. |
| `data/offering_levels.json` | `OfferingHelper.LEVELS_FILE` loads and writes offering progression. |
| `data/escoffier_skill_cook.json` | `EscoffierSkillCookHelper` loads/saves weekly cook state. |
| `data/artifact_transmuter_state.json` | `ArtifactTransmuterSystem.state()` imports legacy state when player state is absent; current state subsequently saves via `player.save()`. Retain legacy file without repeating migration manually. |
| `data/nodkrai_guard_respawn.json`, `data/snezhnaya_guard_respawn.json` | Upstream ignore list marks these as server-local state; current pinned Java source did not reveal active literal readers/writers. Preserve if present rather than treating them as authoritative. |
| `config.json` | `Grasscutter.saveConfig()`, e.g. GachaSystem saves initial rotation configuration. Contains operator settings and potentially private credentials; never publish. |
| `config/`, `rewards/`, local plugins/keys, `keystore.p12`, data, optional local language/lua/webstatic | Operator rules, customizations and keys; source `FileUtils`, `RewardConfiguration`, configuration and HTTPS settings reference these; they belong to the matching installation version. |

Concrete regression in local privacy: `offering_levels.json` and `escoffier_skill_cook.json` were written at runtime but were not ignored by Git at the pinned commit. This branch adds root-anchored rules for those files plus locally generated `backups/` and `.update/`. Git ignore matching checked before/after: the two state paths were unmatched before and matched after; all four new roots match after.

`ServerUpdate.sh` backs up old JAR/scripts and **changed** data files, then writes new files into the running folder, updates metadata and optionally pulls resources. It does not coordinate Mongo with other state. A copy-over rollback can leave files introduced only by the new release. This experiment intentionally does not patch the existing updater or perform an in-place rollback.

## Private tool scope

`tools/teyvat-files-safety.py` (Python 3.11+, Linux): snapshots exactly one named `grasscutter-*.jar`, mandatory `config.json`, existing launcher/updater/README/release notes, keystore and two specific `.update/` files, plus regular files and empty directories under the explicit trees `data/`, `config/`, `rewards/`, `plugins/`, `keys/`, `language/`, `languages/`, `lua/`, `webstatic/`. The selected JAR is not downloaded or executed. `resources/`, game client, logs, cache, packet captures, arbitrary other roots and any other JAR are excluded. The resource revision and authorized resource availability must be recorded and preserved separately; a file checkpoint is **not** a runnable offline installation.

The tool refuses custom data/plugin/script/keystore paths rather than silently missing their contents. For other externally referenced plugin data, configure an independent reviewed backup first; third-party plugin behavior is outside this audit. File types other than single-link regular files and directories, symlinks, hardlinks and traversal are rejected. It refuses a destination overlapping the server or inside an actual Git worktree, does not overwrite any destination and bounds copied file bytes (default 4 GiB; configurable). It checks free storage and retains a 32 MiB reserve. The manifest includes per-file size/SHA256, original owner-executable bit, release, schema version and directory list; the selected source is inventoried before/after backup. The manifest is written last. Hashes detect mismatches, not a stolen/tampered-and-rehashed manifest: store the printed manifest SHA separately.

Backup and candidate directories are 0700, files 0600. Config/key contents are not printed or rewritten. These are **not encrypted backups**; the local operator must keep them on a private, protected volume and never commit/upload them. Backups may contain game state, personal information, login secrets and key material. Git ignore rules are defense in depth, not disclosure protection.

## Transaction-like update and rollback design

The Java server, filesystem and Mongo do not support a shared atomic transaction. The safe procedure creates immutable checkpoints and uses **a single operator-confirmed cutover to a verified isolated installation**, never an in-place overlay. No cutover, migration or server launch is implemented by these tools.

1. **OLD_ACTIVE -> QUIESCENT:** cleanly stop Grasscutter and all writers; leave the old MongoDB running for read-only backup. Discover actual release and config/Mongo build, authorized resource revision/hash, plugin versions and legitimate client version. Require enough storage for two copies and test DB. Do not restart any writer between the file and Mongo snapshots. Record a maintenance window.
2. **QUIESCENT -> CHECKPOINTED:** choose two previously nonexistent paths outside repository and live server:
   ```sh
   python3 tools/teyvat-files-safety.py checkpoint --server-dir /server \
     --output /private/checkpoints/old-files --jar grasscutter-7.3.0.jar \
     --release v7.3.0-15 --confirm-stopped
   python3 tools/teyvat-save-safety.py backup --config /server/config.json \
     --output /private/checkpoints/old-mongo --release v7.3.0-15 --confirm-stopped
   ```
   Record both manifest digests separately. If either fails, there is no complete paired checkpoint; leave the live installation untouched and investigate.
3. **CHECKPOINTED -> PAIRED:** verify both, compare release, config version and source Mongo role/name/port mapping in the saved private config:
   ```sh
   python3 tools/teyvat-files-safety.py verify-pair \
     --files-backup /private/checkpoints/old-files --files-manifest-sha256 "$FILES_SHA" \
     --mongo-backup /private/checkpoints/old-mongo --mongo-manifest-sha256 "$MONGO_SHA" \
     --confirm-same-stop
   ```
   Save the printed hash-only paired receipt privately with the window record. Manifest pairing verifies consistency and private permissions; the continuous stop is the operator's confirmation, not a measured cross-store transaction.
4. **PAIRED -> CANDIDATE_VERIFIED:** materialize the filesystem to a NEW staging directory, with nonexecuting files inside `candidate/files/` and a receipt written last:
   ```sh
   python3 tools/teyvat-files-safety.py restore-candidate /private/checkpoints/old-files \
     --output /private/candidate --manifest-sha256 "$FILES_SHA" --expect-release v7.3.0-15
   ```
   This produces no runnable installation at the candidate root. The private saved config still points to its original DB: **do not launch anything from the staged payload**. Restore Mongo via the previous [isolated restore-test procedure](SAVE_SAFETY_EN.md), on a new empty loopback instance with a different port, exact recorded Mongo version, fresh randomly generated namespace(s).
5. **CANDIDATE_VERIFIED -> OLD_RELEASE_SMOKE:** in a NEW disposable server directory, intentionally select the validated files. Write a separate reviewed configuration pointing only to the isolated test Mongo DB names/port and isolated game/HTTP ports; keep original config backed up and do not copy it over blindly. Preserve only authorized, matching assets separately. Manually set executable bits for reviewed launch scripts; never run a downloaded or unknown script unreviewed. Start old pinned release with a test client only when resources and authorization exist. Record save/data hashes and normal login, quest/world state, pity, daily/weekly reset, inventory and two clean restarts.
6. **OLD_RELEASE_SMOKE -> UPGRADE_SMOKE:** create another fresh candidate and test DB from the same verified pair (never mutate old DB or old candidate). Install only the verified new release/data/resources in this separate copy; use no resource downloads here until legally authorized. Test schema migration, normal fresh account and existing-save progression. If any check fails, stop and retain the original as the only accepted active version.
7. **UPGRADE_SMOKE -> ACTIVE_NEW:** only after human approval and successful game test, cut over the launcher/service to the new server directory and matching Mongo namespaces together. Record exact old/new paths, ports, release and manifest pair IDs in a private journal. Never run both versions of the same logical save concurrently. A rollback switches the launcher/service as a single controlled operation to the untouched old installation + original DB (or the validated old candidate and exact-version restore); do not mix new Mongo with old binaries or vice versa. Any progress after cutover needs a new checkpoint and an explicit data-retention decision before reverting. This branch does not automate the switch or delete anything.

## Evidence

2026-12-28, own cloud only. 28/28 synthetic regression tests passed. Included: byte-for-byte copy of binary placeholders and timer/state JSON, empty dirs, owner-only mode and no config/key contents in output, no overwrite, missing stop proof, path/traversal/symlink/hardlink rejection, byte limit, mismatched release, modified source or same-size corrupt backup, incomplete manifest and unexpected payload files. The pair tests exercised the actual prior Mongo verifier on a synthetic archive manifest (not a live Mongo round trip in this stage): matching roles passed; mismatch, insecure modes and missing stop confirmation failed. Actual Git ignore matcher confirmed the four new ignore paths. Previous separate Mongo 7.0.24 two-instance integration evidence remains unchanged.

```sh
python3 -m unittest discover -s tests -p test_teyvat_files_safety.py -v
```

Turkish: [FILE_CHECKPOINT_TR.md](FILE_CHECKPOINT_TR.md).
