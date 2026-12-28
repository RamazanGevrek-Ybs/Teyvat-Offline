# Linux Mint 22.3 — pinned 7.3.0 local deployment plan (EN)

**Status: design/source and release metadata verified, no game launch or installation tested.** 28 December 2026. Target: ASUS TUF A15 FA506NC, Ryzen 5 7535HS, 8 GB RAM, RTX 3050 Laptop 4 GB VRAM, Linux Mint 22.3 x86-64. Neither this machine nor the user's internet, paid resources or Colab were accessed. No client, game assets, or resource pack were downloaded. The cloud disk had about 19 GiB available when inspected; it is not suitable for the client.

## 1. Pin the compatible versions

- Official client: **7.3.0** only. User obtains the legitimate client themselves. Do not replace/update it with a different game version. Use one chosen voice language; no Android mirror, optional mods, or extra voice packs for the first test.
- Server: [upstream v7.3.0-15 release](https://github.com/propanisen/Grasscutter/releases/tag/v7.3.0-15), source commit `d39e7352260b8962eec408096401da895a0aa840`, GPLv3. Keep clean official upstream release separate from any experimental build.
- Launcher compatibility candidate: [GCLauncher v0.11.4](https://github.com/propanisen/GCLauncher/releases/tag/v0.11.4) (GPL-3.0-or-later). Upstream reports Linux on Bazzite/NVIDIA and support for this client, not a verified Mint test. Its compatibility component must match the client and remain within authorized use. No official-game credentials or connections to official services from an experimental client; if the software requires an unauthorized modification or circumventing a technical restriction, stop that route. We are not providing bypass instructions.
- MongoDB Community Server **8.0**, on loopback only; the launcher's pinned source selects the latest 8.0 package for Ubuntu 24.04 on Linux Mint 22.x by checking `UBUNTU_CODENAME=noble`. [MongoDB official install guide](https://www.mongodb.com/docs/v8.0/tutorial/install-mongodb-on-ubuntu/) lists native Ubuntu support, not a separate tested Mint certification. No cloud DB.
- Java **21** JRE for running, JDK 21 only for building. [Eclipse Temurin](https://adoptium.net/temurin/releases/) or the official distro package; reuse a compatible installed Java. The server's [build guide](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/README.md#building-from-source) requires JDK 21; the release ZIP avoids a local build/dependency download.
- Runtime: archived launcher and pinned compatible Proton/umu build, Vulkan-capable NVIDIA driver; inspect existing installations first. The [umu project](https://github.com/Open-Wine-Components/umu-launcher) requires a Steam Linux Runtime container even without the Steam client. Cache the required legitimate runtime during authorized initial setup, and do not assume an existing unrelated Wine prefix meets this requirement. A compressed archive size alone excludes unpacked/runtime/prefix overhead. AppImage/FUSE compatibility must be verified; if absent, use the publisher's supported approach only. Local offline boot is unproven.

## 2. Download budget: exact metadata versus estimates

The following **are release/API metadata values, not downloaded bytes or integrity checks performed on local files**.

| Component | Bytes | Decimal MB | SHA-256 from publisher release metadata |
|---|---:|---:|---|
| Server ZIP v7.3.0-15 | 120,367,191 | 120.37 | `8b4b2cf189822e5638ea834eee3ad017508340062fdda33456245d8a14a792f4` |
| Standalone server JAR (alternative, not additional to ZIP) | 128,594,455 | 128.59 | `966181dd2b979b200c5cc20a8535c34fee5a68bdfdada1e8b599d6aec831eaee` |
| GCLauncher x86-64 AppImage v0.11.4 | 100,354,552 | 100.35 | `f51b3086d7087104ce797202169dc94b8503d2016621e10cadac3bd109c4b54b` |
| Publisher-listed compatibility component v0.4.0, metadata only | 721,408 | 0.72 | `66d154e490765c58f0d7e027be727ecf977c1bf5c65c17d8b8dc72662dec9b3a` |

Known ZIP+AppImage subtotal **220,721,743 bytes = 220.72 MB**. If the user's authorized compatible component is present/required, add its measured size. Source: [server API](https://api.github.com/repos/propanisen/Grasscutter/releases/tags/v7.3.0-15), [launcher API](https://api.github.com/repos/propanisen/GCLauncher/releases/tags/v0.11.4), [compatibility release metadata](https://api.github.com/repos/propanisen/hk4e-patch-universal/releases/tags/v0.4.0). The actual server SHA verification is a next-installation step.

Approximate only (per [pinned launcher local-server guide](https://github.com/propanisen/GCLauncher/blob/v0.11.4/docs/local-server.md)): MongoDB ~100 MB and JRE ~50 MB if missing, respectively. Database Tools (mongodump/mongorestore), driver dependencies, umu and matching Proton/Steam Linux Runtime archive/expanded sizes are **unknown until the installed runtime and candidate releases are measured**. Do not quote them as zero. Fetch actual asset metadata before user-authorized download. Current Adoptium JRE metadata request returned HTTP 503 during this planning session; the ~50 MB figure remains a guide estimate.

**Mandatory resource gate:** the server expects version-bound game data in `resources/` with specific tables and scene scripts. [Upstream setup](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/setup.md) and [resource documentation](https://github.com/propanisen/Grasscutter-Resource/blob/main/README.md) describe this requirement; the latter acknowledges game data ownership. Launcher documentation estimates ~500 MB transfer/~3 GB unpacked for its reference pack. This estimate is **not** a download recommendation. A repository licence cannot establish redistribution or use rights to third-party game data or leaked scripts. Do not fetch or package that corpus, import leaked scripts, or mirror assets. Full local deployment remains blocked until a lawfully obtained, authorized compatible resource set can be verified; use synthetic fixtures for development in the meantime. Avoid the launcher's automatic “download everything” operation, which includes the resource pack.

### Official-client footprint planning

Upstream's pinned downloader source records the following part sizes in bytes ([source](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/tools/windows-client-7.3.0.py)); it references official CDN manifest metadata. These are declared part/file sizes, not a measured wire download or authorization to redistribute anything. Compression, partial files, launcher strategy and temporary unpacking can change the actual transfer/peak.

| Choice | Bytes total | Decimal GB | GiB |
|---|---:|---:|---:|
| Base, no voice | 142,786,177,719 | 142.786 | 132.98 |
| Base + English | 162,203,962,182 | 162.204 | 151.06 |
| Base + Japanese | 160,633,217,637 | 160.633 | 149.60 |
| Base + Korean | 158,608,743,559 | 158.609 | 147.72 |
| Base + Chinese | 157,811,930,171 | 157.812 | 146.97 |
| All voices | 210,899,320,392 | 210.899 | 196.42 |

The last reported laptop free storage was 248.4 decimal GB; **recheck before installation**. English single-voice leaves about 86.2 GB nominally before runtime/cache, databases, backups and archive staging. All voices leave only ~37.5 GB before those costs. Prefer one voice, keep at least 20 GiB free after staging as an engineering reserve; allow more for unpacking and an independent backup. If the downloaded archive and unpacked game coexist, reassess peak demand rather than assuming enough space. Never keep duplicate full client folders on this disk just for a backup; use already-owned external storage if available and lawful. No automatic deletion.

## 3. First-install sequence (future user authorization required)

1. Before any download, record free disk on destination and temporary filesystem (`df -h /path/to/game /path/to/server`), free RAM (`free -h`), current driver/Vulkan availability (`nvidia-smi`, `vulkaninfo --summary` if installed), `java -version`, `command -v mongod mongodump mongorestore umu-run`, local ports (`ss -ltnup`). These are read-only checks, never run on the user's device in this research. Check the official client directory and its version using publisher/launcher metadata; do not alter it.
2. If authorized server resources are not yet available, stop the integrated setup; keep the server source-only testing workflow. When available, stage the pinned publisher server ZIP, verify SHA-256 against release metadata and publisher SHA256SUMS, and unpack into a fresh separate directory. Keep client, runtime, server and backup directories separate. Record hashes and exact release/commit identifiers, plus licensed resource-set revision, in a private deployment manifest.
3. Use a fresh isolated database for experiments. If any existing MongoDB answers on port 27017, **do not connect automatically**: launcher source reuses an answering process on that port. Choose another explicitly identified local test instance/port or dedicated isolated DB and confirm `databaseInfo` settings before startup. Keep the original save read-only and out of experimental tests.
4. For one-PC usage do not open inbound firewall ports or expose an unauthenticated database. The pinned server source defaults HTTP/game **bind** addresses to `0.0.0.0` while access addresses are `127.0.0.1`; set both bind and access addresses for HTTP and game to `127.0.0.1` in the test config, and verify after launch. Expected TCP 8088 dispatch, UDP 22101 game, TCP 27017 MongoDB (or isolated test port); local account credentials only, never official credentials. Do not accept a server root path if it points to the official game directory.
5. Memory is a major risk: upstream server start script and launcher v0.11.4 both specify `-Xms2g -Xmx6g` (see [launcher source](https://github.com/propanisen/GCLauncher/blob/v0.11.4/gclauncher/local_server.py)). On a machine with 8 GB physical RAM, this plus client, OS and database is not assured to fit. Prefer a detached standalone test server with controlled Java heap, first try an explicitly experimental `JAVA_OPTS="-Xms512m -Xmx2g"` using the publisher's startup script (only after resource authorization). Monitor Java RSS, MongoDB RSS, swap, memory available, GPU memory and client FPS. If startup OOM occurs, stop/reassess; do not raise the heap blindly, create massive swap, use thermal limits as a fix, or promise performance. Run the server separately and then the client only after server-only headroom is measured.
6. Once the baseline actually works, use the separate experimental fair-progression profile from `community/f2p-baseline`; test it on copied data before committing to a campaign. Do not mix upstream mechanics fixes with personal preferences or automatically apply experimental branch code.

## 4. Offline verification matrix (nothing passed yet)

Only after the required components are staged legally and the online preparation is completed: preserve a baseline record of client and server versions, hashes, initial save and network status. Disconnect WAN physically/by normal network settings **at the user's discretion**; loopback remains available. Do not alter their system network during preparation.

| Check | Evidence |
|---|---|
| O1 offline cold start | After complete exit (and optional reboot with approval), start DB, server, launcher; no component download, no authentication to external services, no forced update. |
| O2 loopback isolation | `ss -ltnup`: only expected local listeners for this stack, no public bind; log connection errors; no credentials in screenshots or logs. |
| O3 fresh test account | Local login, character creation, first spawn, world entry. No official login. |
| O4 ordinary progression | Normal movement, monster spawn and battle, rewards, chest, quest step, teleport/region change. No give/skip/admin workaround. |
| O5 save integrity | Note one acquired item, location, quest and timestamp; clean logout, stop server, restart offline, log in; all four persist, no duplicate reward. |
| O6 longer offline test | 30–60 minutes, revisit spawn and reset/daily behaviors if naturally available, record failures and resource use. |
| O7 network independence | Restart while still disconnected; optional launcher news/background/update errors must not block gameplay. Runtime/prefix must already be cached. If dependencies require internet or unsupported security modification, mark blocked, not passed. |

Explicitly separate **source verified / synthetic tested / end-to-end offline tested / blocked** states. Passing the server unit-test suite does not verify this table.

## 5. Incremental updates without re-downloading the game

Stay on **client 7.3.0** for all routine updates. Change only the compatible versioned server runtime; do not touch the client or update to a new game version. Important: the pinned [ServerUpdate.sh](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/ServerUpdate.sh) points to GitHub's `releases/latest`, fetches the full server ZIP (~120 MB for this release), and pulls the resource Git clone. This is not an immutable-version updater, and the first update may replace altered data files. Do not use it blindly, `--yes`, or the launcher's auto-update; it can switch version, overwrite experimental files or pull unapproved data.

Safer approach with a future authorized transfer:

- Review specific release notes and game-version compatibility; stage precisely the chosen `v7.3.0-N` artifact from publisher and verify its SHA-256. Reuse existing Java/DB/runtime, download only changed compatible source/server components as needed. Do not automatically pull resources; compare revisions and rights, keep old approved pack intact. A new pack may be needed; never silently mix incompatible resources.
- Stop application cleanly, create independent database backup (see [MongoDB backup/restore docs](https://www.mongodb.com/docs/manual/tutorial/backup-and-restore-tools/)); capture exact MongoDB version/FCV, both server/game DB configuration identities, private config, plugins, keys, changed data and baseline hashes. Do not publicly commit backups/config/keys. Use matching major/FCV for restores.
- Stage new release in a different versioned directory. Compare changed data files with prior shipped manifest, preserve local edits, review conflicts manually. Test the candidate against a **restored copy** of the save in an isolated DB, with distinct ports. Never overwrite the original save just to test a release. Run O1–O7 and representative quest/spawn/gacha/daily integration checks. If fails, revert to the old directory + original DB with no reverse migration. If passes, only promote after approval.
- Keep at least one verified recoverable prior runtime/save pair. An upgrade to 7.4+ would require a new official matching client, so remains outside the pinned project. No claim that cross-version saves are universally compatible.

## Sources and limits

- [Linux Mint 22.3 platform release notes](https://linuxmint.com/rel_zena_whatsnew.php) identify Ubuntu Noble as package base.
- [Pinned server setup](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/setup.md), [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md), and [pinned launcher guide](https://github.com/propanisen/GCLauncher/blob/v0.11.4/docs/guide.md): upstream implementation/claims, not a measured local test here.
- [MongoDB tools](https://www.mongodb.com/docs/database-tools/) and [dump compatibility](https://www.mongodb.com/docs/database-tools/mongodump/).
- Upstream contributors retain all applicable attribution and licences. Installation of proprietary content, private saves or unsupported restrictions is not authorized by this plan.

**Decision:** prepare only open-source server engineering and documentation today. Deployment readiness is blocked by resource authorization and real device/runtime validation; full offline story completeness is not implied.
