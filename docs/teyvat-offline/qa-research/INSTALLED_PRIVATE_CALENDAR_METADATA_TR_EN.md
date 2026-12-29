# Installed private-calendar metadata gate / Kurulu kaynaklarla gizli takvim ön denetimi

2026-12-30 — candidate source `a5231130cb3e850582bd8aca5c1bedc0254e915d`, private calendar loader source `8f358afcdf703b9ab18cdcc960c61b6b3fc8817f`, v7.3.0-16 original JAR. **METADATA_PREFLIGHT_PASS; NATIVE_DRAW_PENDING.** No future roster names, IDs, items, schedule dates or private table contents are reported.

## TR

Kurulu 7.3 kaynak paketinin yalnız bilinen `resources/ExcelBinOutput` klasörü kısa, düşük öncelikli, read-only Python geçişleriyle okundu. Game/DB/personal files/oyun asseti aktarımı/indirme/sunucu başlatma yapılmadı. Kurulu klasör kaynak paketinin tamamına eşit olduğu iddia edilmez; denetlenen 10 tablonun varlığı ve SHA256 kontrol bilgileri özel çalışma kaydında tutuldu. Kullanıcı cihazına takvim aktarılmadı ve dosya yazılmadı. Yalnız kaynak tablolardan türetilmiş adsız, metinsiz, sayısal katalog projeksiyonu özel bulut testine taşındı: 60.160 ASCII bayt (sıkıştırılmış taşıma), kaynak JSON dosyası/varlık yok. GitHub'a yalnız kaynak test kodu ve toplulaştırılmış ölçümlerin yazılması.

| Ölçüm | Sonuç |
|---|---:|
| Denetlenen tablolar, eksik | 10 / 0 |
| Material / Weapon / Avatar satırı | 10.781 / 291 / 171 |
| Reliquary / HomeWorldFurniture / TpsWeapon satırı | 4.412 / 2.577 / 10 |
| Farklı item tanımı / çift ID | 18.071 / 0 |
| Normalize gacha metadata satırı | 572 |
| Takvim satırı / provisional dönem | 40 / 18 |
| İlk provisional dönemde aktif satır sayısı | 5 |
| Tüm 1/10 adet ödeme ve izinli hedef kombinasyonu | **152/152 PASS** |
| Eksik drawable item / hatalı maliyet | 0 / 0 |
| Hatalı tür / rarity / avatar gain metadata | 0 / 0 / 0 |
| Linked banner nedeniyle değerlendirilmemiş satır | 0 |
| Kaynaktan türetilen 4★ karakter / silah fallback sayısı | 57 / 150 |

**Yöntem:** Manifestteki table SHA (archive/calendar manifest sha değil) ile gerçek `PrivateBannerCalendar.load`, gerçek `GachaBanner.onLoad`, `ensureFallback4Pools`, `GachaEpitomizedCompanionHelper.resolveRateUp4`, source `BannerPools` ile aynı featured/fallback çıkarımı ve gerçek `validRewardPools` kullanıldı. `getCost(1)` ve `getCost(10)` tüm izinli hedefler için ayrı test edildi. GameData yalnız kaynak tablolardan çıkarılmış item type/rarity/material primitive projeksiyonuyla dolduruldu; item varlığı gerçek tam 18.071 ID kataloğu üzerinde kontrol edildi. Avatar item gain işaretleri/GAIN_AVATAR op varlığı ve ilişkili AvatarExcel row varlığı da ek kontroller. Bunlar tam avatar nesnesi, item-use parametreleri, envanter debiti veya client wish sonucu değildir. İlk çalıştırma yanlış manifest hash türü nedeniyle kapandı (IOException); doğru table pin ile PASS. Provisional dönemin aktif sayısı saat simülasyonu/source predicate; takvim aktive edilmedi.

**Negatif kontroller:** Yalnız derived catalog kopyasından bir drawable çıkarıldı → 2/152 guard fail, status BLOCKED. Bir cost tanımı çıkarıldı → 4/152 guard fail, status BLOCKED. Bir avatar gain descriptor bozuldu → mevcut ID-existence guard hâlâ 152/152 fakat ek metadata preflight bir invalid-gain tanımıyla BLOCKED. Bu son kontrol, ID varlığının native grant başarısı olmadığını gösterir. Orijinal takvim/katalog değişmedi. Hangi kayıtların kullanıldığı açıklanmaz.

### Battle Pass

Kurulu tablolar: 616 mission, 200 reward, 15.821 general reward, 7 grouped selection satırı. Free track 200 listelenen/200 farklı reward ref, paid track 256 listelenen/214 farklı ref; ikisinde de bütün reward item referansları kurulu katalogda bulundu. Free track bu taramada 0 selectable chest entry; paid track unique reward içinde 12 selectable-chest entry, 4 ayrı chest item tanımı. Dördünün ilk nonempty seçim parametresi var (3 reward-select, 1 item-select). 7 grouped seçim satırı mevcut. Literal CHEST trigger adına sahip görev sayısı 0; WORLD_BOSS_REWARD/LEYL/BLOSSOM/DUNGEON alt dize eşleşmesiyle kaba sayım 22. Bu sayı işleyen görev/ödül ya da native UI claim ispatı değildir. Bir BP item ref'in varlığı option index'in her seçeneğinin gerçekten çözülmesi demek değildir; özel selectable chest varlığının native claim testi ve free-only profile gating ayrı doğrulanmalı.

### Native sonraki şart

Önce ayrı QA hesabında gerçek sunucu ayağa kalksın; provisional takvim değil sahibi onaylı ve pinli final metadata kullanılsın. Kalıcı hesaba ücret/ödül uydurma yok. Gösterilecek aktif banner listesi sayısı, para öncesi/sonrası, doğru 1/10 ödeme, item/character roster claim, pity ve relog kalıcılığı; başarısız ödeme sıfır debit. Gelecek banner isim/ID/takvim tarihi log veya public rapora yazılmaz. QA sonucunun native olmadığı durumda permanent hesabı aktif ilan etmeyin.

## EN

The read-only installed-resource pass confirms 10 exact Excel tables and 18,071 distinct item definitions. No game files or private banner list were copied or published, only a 60,160-byte encoded primitive catalog projection was used on the cloud. The actual pinned loader and fallback/cost admission methods accepted 152/152 single/ten-pull and valid-target cases across the provisional table. There are zero missing drawable IDs, invalid costs, item types, rarities or avatar gain descriptors in this projection. The first phase active count is a predicate check, not calendar activation or a native draw. Three intentionally damaged catalog copies blocked. The existing runtime guard is an existence check; the independent gain check catches a condition the guard alone cannot.

The installed Battle Pass tables provide 616 mission rows, 200 reward rows, all 200 unique free and 214 unique paid reward references resolving to present item definitions. Twelve paid selectable-chest entries resolve to four distinct chest definitions whose leading choice parameters are nonempty; this is not a proof every selectable choice or actual reward claim succeeds. Native server launch, real QA wish, roster/debit/pity and relog validation remain outstanding. No production account, save or game state changed.

Reproduction: `tools/qa/installed-resource-preflight/PrivateCalendarResourcePreflight.java` is generic; it accepts a private primitive metadata projection, private table path and its table SHA through arguments and emits counts only. Java21 classpath uses candidate private-loader jar + upstream v16 JAR; use an isolated empty `resources/BinOutput` and `ExcelBinOutput` test cwd. Never commit input projection, private table, calendar manifests with actual dates, or unredacted output. This report stores only counts and exit codes. 
