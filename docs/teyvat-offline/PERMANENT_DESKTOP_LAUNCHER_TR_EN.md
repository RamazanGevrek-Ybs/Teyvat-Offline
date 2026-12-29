# Permanent F2P desktop launcher / Kalıcı F2P masaüstü başlatıcısı (TR/EN)

**Durum:** Bulutta hazırlanmış aday, gerçek kullanıcı bilgisayarında çalıştırılmadı. Supervisor referansı 5bba59ed7a72ca89a791a880c5a471ce32741c5c. Mevcut yetkili ordinary AppRun ve normal yerel launcher ayarları kullanılır; yeni client patch'i, mod, hızlandırma, otomatik input, kurulum veya indirme yok.

## Türkçe

- Ayrı private `permanent-f2p-v16/launcher` altındaki XDG config/data/cache/state ve data/prefix. Normal GCLauncher INI'sinden yalnız game_dir, proton, java, patch_source, patch_file okunur. Başka sunucu/credential/hesap ayarları kopyalanmaz; normal ve QA config/prefix'lerine yazılmaz. Tek loopback HTTP 18081 sunucusu, mods_enabled=0, background_online=0, UMU_RUNTIME_UPDATE=0 ve mevcut UMU/Java/Proton. Stock launcher yolunu değiştirmez.
- Yetkili kurulum sonrası hazırlama: `P="$HOME/Projects/Teyvat-Runtime/permanent-f2p-v16"; python3 "$P/tools/permanent_launcher.py" --root "$P" prepare`. Bu komut sadece yeni private launcher klasörü, config ve staged `Teyvat Permanent F2P.desktop` oluşturur; overwrite yok. İkonun gerçek masaüstüne yerleştirilmesi ayrıca yapılmadı.
- Kurulu GenshinImpact.exe ve mevcut tek satırlık original-client-dll.sha256 guard dosyasının gösterdiği original client dosyası launch öncesi ve session sonrasında SHA256 ile kontrol edilir. Stock launcher/config/manifest/supervisor/save_guard/stock launch artifact pinleri de korunur. Manifest veya pin değişiminde sessiz rebind yok; doğrulanmış release/restore sonrası açık pin incelemesi gerekir. İlk preparation sırasında guard yanlış/kaçışlı/çok satırlı ise fail-closed.
- İkona basıldığında benzersiz session ID ile yalnız worker-owned foreground supervisor başlar. Alive child ve exact READY.json status (`OWNED_SOCKETS_READY_NOT_NATIVE_CLIENT_VERIFIED`) görülmeden AppRun açılmaz. User normal GUI'den oyunu kendi seçer. Oyun ve launcher exit (own session, detached prefix, belirsiz process guard) sonrası 12 saniye temiz gözlem ve yalnız aynı session ID için supervisor stop. Başka süreç kill/signal yok; oyunu veya launcher'ı aktif/belirsiz haldeyken server durdurulmaz. Terminal kapatma sinyali gelse kullanıcı game/launcher close beklenir.
- Supervisor exit0 + verified result (session, trigger ve snapshot manifest) + save_guard ile bağımsız backup SHA doğrulaması + original client/runtime pinleri tekrar okunur. Timeout/uyuşmazlık başarı değildir, süreç zorla öldürülmez. Başarı etiketi `SESSION_BACKUP_VERIFIED_NOT_NATIVE_RESTORE`, native restore başarısı değil.

## Test ve sınır

19/19 sentetik unittest testi başarılı (0.106s). Ayrı INI/prefix/XDG, normal bytes korunması, secret alanların dışlanması, SHA guard bozuk/kaçış, exe değişimi, yanlış port/mod, semantic config reformat, env isolation, hazır olmadan launch yok, normal/ambiguous game/launcher engeli, detached process/prefix fixture, zombie/ilgisi olmayan process, exit→stop→verify, launch/backup failure ve final pin mutation kontrollü testleri. Test log `docs/qa/permanent-launcher/launcher-tests.log`.

Gerçek Qt QSettings persist formatı, actual AppRun process adı/fork davranışı, Wine detach env işaretleri, ilk prefix offline initialization, original exe/DLL hash'inin gerçek stock launch sonrası korunması ve actual Mongo backup/restore izole QA'da doğrulanmalı. UMU flag mevcut runtime update için; tüm dış ağ davranışını garanti etmez. Tanınmayan real process adları tespiti etkileyebilir, gerçek QA öncesi release-ready denmez. User PC/Colab/native database/game/app açılmadı, kaynak indirimi yok. Gerçek save/parola okunmadı veya değiştirilmedi.

## English

The independent candidate prepares a private config/data/cache/state/prefix and staged desktop icon around the already-authorized ordinary local GCLauncher AppRun. It allowlists existing stock installation path settings, uses one loopback HTTP 18081 server, leaves normal/QA files untouched, and verifies the pinned original DLL guard and game executable SHA before and after the session. It does not apply a new patch, download, add speed or game input, or start a real client in this task. The wrapper starts only its owned supervisor, validates READY and child-alive before opening the stock GUI, waits for game AND launcher closure (including ambiguous activity safeguards), requests only its own session graceful stop and verifies the resulting backup manifest. It never kills unrelated processes or claims native restore. Both environment and real process lifecycle need isolated actual-client acceptance; real Mongo backup/restore and offline first-prefix initialization remain pending. **19/19 synthetic tests passed.** No user device, network quota, Colab, real credentials or live save used.

Source SHA256:
- permanent_launcher.py: 1294ac1038a0f24209c05d38248a71bc8ec381bb899da54f8eb728f1716d3834
- test_permanent_launcher.py: 398d7f2303cdbc11803a7bfd92383580a767d8b5dbe80726a48b08a9c26bba7a
