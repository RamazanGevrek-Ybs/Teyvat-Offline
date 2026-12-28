# Offline save-safety experiment (7.3.0-15)

**Status:** source-level utility and disposable MongoDB round trip verified. No game-client save, gameplay or cross-release upgrade was tested. This branch is independent of gameplay settings and requires no game assets.

## Why this exists

Upstream's [setup guide](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/setup.md) explains that the update script backs up the old JAR/scripts/data but leaves MongoDB untouched. Its manual downgrade procedure includes a destructive restore. The [database initializer](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/main/java/emu/grasscutter/database/DatabaseManager.java) opens the configured game database and, outside hybrid mode, the configured dispatch database. The two stores can have identical or distinct database names/ports. Save backups must not assume that only the default `grasscutter` database exists.

This opt-in utility reads both configured stores, deduplicates identical local endpoints/databases and never changes the configuration. It creates a new private directory and publishes the manifest last, with archive size/SHA256, MongoDB version, release string, config schema version and per-collection document count, raw BSON SHA256 in _id order, index-definition SHA256 and collection-option SHA256. Before/after source snapshots catch observable changes during each dump. They are not a substitute for stopping all writers first.

## Prerequisites

Linux; Python 3.11+; PyMongo (tested 4.13.2); official `mongodump` and `mongorestore` (tested 100.12.2); local MongoDB. Dependencies should be installed from authorized official sources before disconnecting. See [MongoDB's official tools verification guide](https://www.mongodb.com/docs/database-tools/verify/gpg/). Only unauthenticated `mongodb://localhost[:port]` and `mongodb://127.0.0.1[:port]` are supported by design. Remote databases, credentials, custom URI options, system databases, views and nonstandard collection types are rejected. Database exports contain accounts and other private save data: keep them private, do not publish or commit them.

## Safe procedure

1. Cleanly stop Grasscutter and all other writers; leave its MongoDB available. Do not run a backup while play is active. Record the exact server release, JAR/source commit, MongoDB build and actual client version separately. Preserve the entire existing server installation or at least its JAR, scripts, data, configuration, plugin versions and keys in a private backup; resource files only when authorized. This tool covers MongoDB, not the installation or secrets.
2. From the repository root:
   ```sh
   python3 tools/teyvat-save-safety.py backup --config /path/to/server/config.json \
     --output /private/backups/save-before-upgrade --release v7.3.0-15 --confirm-stopped
   ```
   Output must not already exist. Store the printed **manifest SHA256 separately** from the backup:
   ```sh
   python3 tools/teyvat-save-safety.py verify /private/backups/save-before-upgrade \
     --manifest-sha256 <recorded-sha256>
   ```
   Omit the digest only for archive consistency checks; that does not independently authenticate the manifest. An incomplete or changed archive is rejected. Preserve a second verified copy elsewhere. No data is deleted automatically.
3. Use a second, fresh, local MongoDB instance on an unused port different from all source ports. Example for an empty throwaway database directory:
   ```sh
   TEST_DB="$(mktemp -d)"
   mongod --dbpath "$TEST_DB" --bind_ip 127.0.0.1 --port 37017 \
     --nounixsocket --wiredTigerCacheSizeGB 0.25
   ```
   Run in a separate terminal; choose a different unused port if needed. Exact MongoDB build version must match the manifest. This instance must have no preexisting user DBs and must never be the original server.
4. In another terminal:
   ```sh
   python3 tools/teyvat-save-safety.py restore-test /private/backups/save-before-upgrade \
     --test-port 37017 --expect-release v7.3.0-15 --manifest-sha256 <recorded-sha256>
   ```
   The command only writes new randomly named `teyvat_restore_test_*` namespaces on this empty test instance; it never uses `--drop` or restores into original names. It verifies restored BSON, count, index definitions and options against the backup-time snapshot. A partial failure leaves the disposable test data available for diagnosis, not an in-place overwrite.
5. For a release upgrade, keep the original installation/DB intact. Point a **copy** of the server configuration at the verified isolated restore using its printed role-to-namespace mapping. First boot the recorded old release, then separately test a new release against a fresh verified copy, never the original. Check UID, inventory, wishes/pity, daily commissions, open world, story flags and repeated clean restarts; keep rollback copies until actual gameplay passes. The tool neither starts Grasscutter nor migrates saves, and refuses a release or MongoDB version mismatch for its restore-test operation. A successful byte-level restore is not proof of game-schema compatibility.

## Evidence (2026-12-28, Dot cloud only)

- Reference: upstream `d39e7352260b8962eec408096401da895a0aa840`; independent save-safety branch.
- Before: update workflow did not automatically create a database checkpoint; manually restoring with the documented destructive switch could overwrite an existing database. After: opt-in immutable archive, SHA manifest and fresh-namespaced restore-test added; existing updater unchanged.
- 18/18 standard-library unit/CLI tests passed, including loopback restriction, both-store parsing/deduplication, archive and manifest tampering, path/symlink guards, source-port refusal, release mismatch and missing proof, interrupted/changing source, no-overwrite and clean-stop confirmation.
- Final real integration: **PASS** on MongoDB 7.0.24, 100.12.2 tools, PyMongo 4.13.2; two disposable loopback instances, two source DBs, four collections (including one empty), five documents, compound and unique indexes. Restored snapshots exactly matched; source snapshots were unchanged; original source names did not appear on target; occupied target and damaged archive were rejected. Both test instances were stopped and temporary data removed. This was not a live player or game test.
- MongoDB 8.0.13 could not start in this sandbox (tcmalloc requires unavailable CPU sysfs metadata). MongoDB 7.0.24 initially hit a cloud-only startup permission error; disabling diagnostic data collection and Unix socket for this temporary loopback test allowed the verified integration to run. Standard installation on a real machine remains to be tested with the user's actual MongoDB version.
- MongoDB 7.0.24 official Linux Ubuntu 22.04 archive SHA256 matched published checksum `5ca152e055704619fdc6dc693b003b416570bead3a990df09870e3ce00b3b981`.
- MongoDB tools archive SHA256 `9a756be92b1de0a2578eceb4483fb1ba3e2ebecb45820cd46977edbdb084506b`; official detached signature verified with official documented public key fingerprint `D4E45C292A5C94962F0D10E13132835C1D925D5B`. No binaries or data included in repository.

Reproduce from the repository root:
```sh
python3 -m unittest discover -s tests -p test_teyvat_save_safety.py -v
# mongod, mongodump, mongorestore in PATH; PyMongo installed.
python3 tests/integration_save_safety.py
```
The integration script starts and stops two disposable local instances, binds only loopback on random unused ports and uses synthetic data. Do not run it against a live server. Python tests are separate from upstream's Java suite.
