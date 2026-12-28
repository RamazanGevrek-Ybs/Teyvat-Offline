# Stage 3 installation candidate / Aşama 3 kurulum adayı

Unofficial source candidate for **Grasscutter 7.3.0-15**. Original upstream remains pinned and credited. The original configuration is not changed; the F2P profile is opt-in. This candidate contains prior and new tested server patches plus local backup, file checkpoint, diagnostic and offline operations tools. It does not contain a Genshin client, game resources, actual save files, secrets or build binaries.

Resmî olmayan 7.3.0-15 kaynak adayı. Orijinal ayarlar varsayılan olarak korunur; hilesiz ilerleme profili isteğe bağlıdır. Mevcut model/oyun dosyalarına dokunmaz. İstemci, oyun kaynakları, gerçek oyuncu verileri veya derlenmiş ikili dosyalar bu dalda dağıtılmaz.

## Build and verification / Derleme ve doğrulama

JDK 21, Gradle 9.9.3; tested cloud sequence:

```sh
bash gradlew test jar -PskipHandbook=1 -PexcludeTags=integration,pending73
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s tests -p 'test_teyvat_*.py' -v
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s tools/teyvat-offline-tests -v
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s tools/tests -p test_storywalk_md.py -v
```

Java 2,210 pass / 0 fail / 6 skipped (2,216 total), Python 67/67. Local JAR 128,598,736 bytes; not launched with real game resources. These results are source/synthetic tests, not gameplay certification. The JAR build from the local checkout was based on the previous integration parent; its checksum is logged for traceability, not an official ready-to-download release.

- [Test evidence / Test kanıtı](STAGE3_TESTS.json)
- [Linux Mint installation TR](LINUX_MINT_INSTALL_TR.md) / [EN](LINUX_MINT_INSTALL_EN.md)
- [Offline start/stop/diagnostics TR](OFFLINE_OPERATIONS_TR.md) / [EN](OFFLINE_OPERATIONS_EN.md)
- [MongoDB save safety TR](../SAVE_SAFETY_TR.md) / [EN](../SAVE_SAFETY_EN.md)
- [File checkpoint and rollback TR](../FILE_CHECKPOINT_TR.md) / [EN](../FILE_CHECKPOINT_EN.md)
- [Opt-in F2P instructions](README.md)
- [Playtest checklist / Oyun testi](PLAYTEST_TR.md)
- [Story audit / Hikâye denetimi](STORY_AUDIT.md)

Use a separate isolated server directory, local DB and valid resources. Confirm game client version and authorized resource availability first. Do not run the updater blindly, connect to live accounts or publish diagnostic/private files. No automatic upload is performed by the new tools. The real client, memory performance on Mint, complete story, combat timings and save compatibility still need testing.
