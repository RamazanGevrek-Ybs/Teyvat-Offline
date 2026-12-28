# Teyvat Offline — community contribution workspace

An unofficial, independent research fork of [propanisen/Grasscutter](https://github.com/propanisen/Grasscutter), based on release `v7.3.0-15` (commit `d39e7352260b8962eec408096401da895a0aa840`).

**Thank you to propani and the Grasscutter contributors** for the ongoing work on game-world reliability, quests, protocol support and the numerous public regression tests. The goal of this fork is to give something back: reproduce defects carefully, write focused regression tests, and propose small, reviewable fixes to upstream when evidence supports them. It is not an official Genshin Impact project, not a competing service, and not a claim that every feature works.

## Scope

- A fair, single-player progression profile: no giant starter-currency gifts, normal reward rate, resin consumption and three-week character/weapon banner rotation.
- Keep the server and client version pinned during early playtests; preserve saves before switching builds.
- Prioritize missing or duplicate world spawns, quest continuity, daily commissions, reward accounting and stable saves.
- Keep upstream's existing license (GPL-3.0), copyright notices, documentation, and history. No game client, proprietary assets, leaked scripts, personal saves, credentials or generated private configs are distributed in this fork.
- No live gameplay has yet been verified by this fork. See upstream's [feature status](../status.md) and [story coverage](../story.md).

## Usage of the experimental profile

Generate the configuration with the pinned server first. On a **copy** of the configuration, use Python 3:

```sh
python3 tools/teyvat-f2p-profile.py config.json
python3 tools/teyvat-f2p-profile.py config.json --output config.f2p.json
python3 -m unittest discover -s tools/teyvat-offline-tests -v
```

The first command previews only setting names and does not write. The second creates a new mode-0600 file, never overwrites existing files, checks schema version and all selected paths/types, and preserves unrelated settings. Inspect the resulting file locally. Stop the server and back up the database and old config before any manual activation; don't commit either config. No network/database settings are changed by this tool.

The profile is intentionally opt-in. It does not remove previously granted rewards, enforce administrator restrictions, implement missing quests, or guarantee exact live-server economics. Resin cap 200 and 480-second recharge are **chosen gameplay targets**, not a client-verified 7.3 rule. The profile retains an existing banner rotation start timestamp rather than resetting it.

## Türkçe

Bu dal, propani ve Grasscutter ekibinin emeğini temel alan küçük bir katkı çalışmasıdır. Amacımız tek oyunculu ilerlemeyi mümkün olduğunca doğal tutmak, hataları tekrar üretilebilir testlere bağlamak ve doğrulanmış düzeltmeleri topluluğa geri kazandırmaktır.

Ana dalı temiz tutuyoruz. Önce ayrı deney dalında küçük, test edilebilir değişiklikler; sonra gerçek oyun testi. Hilesiz ilerleme profili, otomatik olarak eski bir kayıt dosyasını değiştirmez. Oyun henüz indirilmeden yalnızca kaynak kodu ve sentetik testler üzerinde çalışılmıştır.
