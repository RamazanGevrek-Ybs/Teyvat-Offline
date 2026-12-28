# Dosya checkpoint'i ve geri alınabilir güncelleme

Referans: `d39e7352260b8962eec408096401da895a0aa840`. Önceki Mongo yedek aracından türeyen bağımsız deney dalı. **Bu aşamada yalnızca gerçek dosya işlemleri ve sentetik manifest çiftleri test edildi; gerçek kullanıcı kaydı, oyun, Mongo kurulumu veya farklı oyun sürümleri arasında geçiş yapılmadı.**

## Kaynak denetimi: neden Mongo yedeği tek başına yeterli değil?

| Dosya | Kaynak kanıtı ve önemi |
|---|---|
| `data/explore_claimed.json` | `NodKraiExploreSpawnHelper` / `ExploreClaims.save()` oyuncu başına alınmış keşif noktalarını yazıyor. Eski Nod-Krai/Snezhnaya claim dosyaları ortak geçmiş olarak okunuyor. |
| `data/investigation_elite_respawn.json` | `InvestigationSpawnHelper.KILL_STORE` elite yaratık öldürülme/yeniden doğma zamanlarını kalıcı tutuyor. |
| `data/offering_levels.json` | `OfferingHelper.LEVELS_FILE` sunu ilerlemesini okuyor/yazıyor. |
| `data/escoffier_skill_cook.json` | `EscoffierSkillCookHelper` haftalık yemek durumunu okuyor/yazıyor. |
| `data/artifact_transmuter_state.json` | `ArtifactTransmuterSystem.state()` eski kaydı yalnız oyuncu durumu yoksa aktarıyor; güncel durum Mongo oyuncu kaydına geçiyor. Eski dosyayı değiştirmeden koru. |
| `data/nodkrai_guard_respawn.json`, `data/snezhnaya_guard_respawn.json` | Upstream ignore listesinde yerel kayıt sayılmış, bu commit'te açık aktif Java okuma/yazma bağlantısı bulunamadı; mevcutsa korunmalı. |
| `config.json` | `Grasscutter.saveConfig()`; örneğin GachaSystem rotasyon başlangıç ayarını yazıyor. Özel kimlik bilgileri içerebilir. |
| `config/`, `rewards/`, plugins, keys, `keystore.p12` ve veri/yerel dil/lua/webstatic | Sunucuya özgü kurallar, düzenlemeler ve anahtarlar; FileUtils, RewardConfiguration ve HTTPS ayarlarıyla ilişkili. İlgili sürümle korunmalı. |

Önemli mahremiyet açığı: offering ve Escoffier durum dosyaları çalışma anında yazılıyor ama Git ignore listesinde değildi. Bu dalda iki dosyaya ve yerel `backups/`, `.update/` alanlarına root-anchored ignore kuralı eklendi. Git ile öncesi/sonrası kontrol edildi: önce iki dosya eşleşmiyordu; sonra dört yeni kural da eşleşti. Bu, gizli dosya paylaşımını tek başına engellemez.

`ServerUpdate.sh`, eski JAR/başlatıcı/değişen data dosyalarını yedekliyor, yeni sürümü mevcut klasörün üzerine yazıp kaynak pack'i güncelleyebiliyor. Mongo yedeğiyle ortak işlem yok. Eski dosyaları aynı klasöre kopyalamak yeni sürümün ek dosyalarını arkada bırakabilir. Yeni araç orijinal updater'a dokunmuyor; canlı klasörü geri alma yerine ayrı ve doğrulanmış aday kullanıyor.

## Araç kapsamı

`tools/teyvat-files-safety.py` Linux/Python 3.11+. Seçili tek `grasscutter-*.jar`, config, mevcut başlatıcı/güncelleyiciler, README/release notu, keystore ve iki `.update/` dosyası ile `data/`, `config/`, `rewards/`, `plugins/`, `keys/`, `language/`, `languages/`, `lua/`, `webstatic/` altındaki normal dosyalar ve boş klasörler. Oyun istemcisi, `resources/`, log, cache, paket kayıtları, başka JAR ve diğer rastgele dizinler dahil değil. Yetkili resource sürümünü ayrıca not et ve sakla. Bu yedek tek başına çalışan offline kurulum değildir.

Özel data/plugins/script/keystore yolları varsa araç güvenle durur; ayrı incelenmiş yedek gerekir. Eklentilerin bilinmeyen harici verisini yakalayacağını iddia etmiyoruz. Symlink, hardlink, özel dosya, yol geçişi reddedilir; hedef canlı sunucu ile örtüşemez, Git worktree içinde olamaz. Eski yedeğin üzerine yazılmaz. Varsayılan 4 GiB kopyalama sınırı ve 32 MiB boş disk rezervi var. Manifest dosya boyut/hash, ilk sahibi için çalıştırma biti, sürüm, config şeması ve dizinleri kaydeder. Kaynak önce/sonra taranır, manifest en son yazılır. Manifest SHA256'yı ayrı yerde saklamak gerekir.

Aday ve yedek klasörleri 0700, dosyaları 0600. Config ve key içeriği yazdırılmaz, düzenlenmez. Bunlar **şifreli arşiv değil**; özel güvenli diskte tutulmalı. Oyuncu kaydı/şifre/key içerebilir, GitHub'a ya da başka kişiye yüklenmemeli. Ignore kuralları ek korumadır.

## Birleşik rollback tasarımı

Mongo ve normal dosyaları tek atomik transaction'a sokamıyoruz. Güvenli yaklaşım, aynı durdurma aralığında doğrulanmış iki checkpoint ve ayrı aday oluşturup **tek kontrollü, kullanıcı onaylı geçiş** yapmaktır. Araç otomatik güncelleme, oyun başlatma, veri taşıma veya canlı geçiş yapmaz.

1. **DURDUR:** Grasscutter ve tüm kayıt yazıcıları düzgün kapalı; eski Mongo yedek için açık. Sürüm, config, Mongo build, istemci, plugin ve yetkili resource revision/hash not edilir. İki kopyaya ve test DB'sine yer olduğundan emin ol. İki yedek alınana kadar yazıcı başlatma.
2. **CHECKPOINT:** Önceden olmayan, repo ve sunucu dışında iki özel klasör:
   ```sh
   python3 tools/teyvat-files-safety.py checkpoint --server-dir /sunucu \
     --output /ozel/checkpoints/eski-files --jar grasscutter-7.3.0.jar \
     --release v7.3.0-15 --confirm-stopped
   python3 tools/teyvat-save-safety.py backup --config /sunucu/config.json \
     --output /ozel/checkpoints/eski-mongo --release v7.3.0-15 --confirm-stopped
   ```
   İki manifest hashini ayrı kaydet. İkisinden biri başarısızsa çift hazır değil; eski kurulum korunur.
3. **ÇİFTİ DOĞRULA:** Aynı kesintisiz durdurma aralığını onaylayarak release, config sürümü ve Mongo role/isim/port eşlemelerini iki doğrulanmış manifest üzerinden karşılaştır:
   ```sh
   python3 tools/teyvat-files-safety.py verify-pair \
     --files-backup /ozel/checkpoints/eski-files --files-manifest-sha256 "$FILES_SHA" \
     --mongo-backup /ozel/checkpoints/eski-mongo --mongo-manifest-sha256 "$MONGO_SHA" \
     --confirm-same-stop
   ```
   Yazdırılan hashli çift sonucunu özel bakım günlüğüne kaydet. Aynı durdurma aralığı insan onayıdır, gerçek atomik transaction kanıtı değildir.
4. **İZOLE ADAY:** Yeni bir staging dizinine dosya kopyası:
   ```sh
   python3 tools/teyvat-files-safety.py restore-candidate /ozel/checkpoints/eski-files \
     --output /ozel/aday --manifest-sha256 "$FILES_SHA" --expect-release v7.3.0-15
   ```
   Aday kökünde çalışır sunucu oluşturulmaz; dosyalar `files/` altında çalıştırma izni olmadan saklanır, makbuz en son yazılır. **Staged config eski canlı DB'yi gösterir; hiçbir şeyi doğrudan çalıştırma.** Mongo'yu [önceki izole restore-test prosedürü](SAVE_SAFETY_TR.md) ile farklı portta boş instance'a, aynı Mongo sürümüyle, yeni rastgele namespace'lere doğrula.
5. **ESKİ SÜRÜM TESTİ:** Yeni test kurulumuna doğrulanmış dosyaları bilinçli aktar. Ayrı ayar dosyasını yalnız izole Mongo port/adlarına ve izole oyun/HTTP portlarına yönelt; config'i körlemesine kullanma. Yetkili ve eşleşen kaynakları ayrıca yerleştir. Gözden geçirilmiş başlatıcılara çalıştırma izinlerini manuel ver. Oyun istemcisi ve kaynaklar meşru biçimde hazır olunca eski sürümde normal giriş, görev, dünya, pity, günlük/haftalık süreler, envanter ve iki temiz restart doğrula.
6. **YENİ SÜRÜM TESTİ:** Aynı manifest çiftinden ayrı yeni bir aday + test DB üret. Yeni sürüm/uyumlu kaynaklar sadece o ayrı kopyada. Eski DB veya eski aday değiştirilmez. Gerçek kayıtta uyumsuzluk olursa dur, orijinal sürümü aktif kabul et.
7. **ONAYLI GEÇİŞ:** Başarılı gerçek oyun testi ve kullanıcı onayı olmadan geçme. Başlatıcı/hizmeti yeni kurulum + eşleşen Mongo namespace'leriyle birlikte kontrollü değiştir. Eski/yeni yolları, portları, sürümleri, manifest çiftini özel günlüğe yaz. Aynı mantıksal kaydı iki sürümde aynı anda çalıştırma. Rollback, eski sunucu + eski Mongo'ya (ya da aynı sürümde doğrulanmış aday + restore) beraber dönmek demektir; eski JAR/yeni Mongo karıştırılmaz. Yeni sürümde ilerleme varsa geri dönmeden önce yeni checkpoint ve kullanıcının veri koruma kararı gerekir. Araç geçişi otomatik yapmaz, hiçbir veri silmez.

## Test kanıtı

28 Aralık 2026, kendi bulutunda: **28/28 sentetik regresyon** başarılı. Binary yer tutucu ve zaman/ilerleme JSON'ları birebir korundu; boş dizinler, 0600/0700 izinler, config/key içeriğini loglamama, yol/hardlink/symlink reddi, disk sınırı, üzerine yazmama, kaynak değişimi, aynı boyutlu bozuk yedek, eksik manifest, beklenmeyen dosya ve yanlış sürüm reddi test edildi. Manifest çifti gerçek önceki Mongo doğrulayıcısını sentetik arşiv üzerinde çağırdı; role uyuşmazlığı, yanlış sürüm, güvensiz izin ve eksik durdurma onayı güvenle reddedildi. Bu aşamada gerçek Mongo yeniden çalıştırılmadı; önceki 2-instance gerçek sentetik veri tabanı round-trip kanıtı aynen korunuyor. Dört Git ignore kuralı gerçek Git eşleştiricisiyle doğrulandı.

```sh
python3 -m unittest discover -s tests -p test_teyvat_files_safety.py -v
```

English: [FILE_CHECKPOINT_EN.md](FILE_CHECKPOINT_EN.md).
