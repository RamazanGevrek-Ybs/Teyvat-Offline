# Dört kaynak-şeması regresyon testi portu — 7.3.0

**Temel:** upstream `d39e7352260b8962eec408096401da895a0aa840`.

Bu ayrı dal dört küçük test-only değişiklik içerir. Üretim paket handler'larına, oyun mantığına, istemci oyun kaynaklarına dokunulmadı. Upstream'in mevcut 7.3 literal proto alanları ve PacketOpcodes değerleriyle eski test beklentileri güncellendi; bu kaynak şeması doğrulamasıdır, yeni istemci paket yakalaması veya oynanış doğrulaması değildir.

| Sınıf | İlk başarısız | Hedefli Java başarılı / toplam |
|---|---:|---:|
| MapAreaProtocolTest | 1 | 2/2 |
| DecodedPacketLoggerTest | 1 | 5/5 |
| TeamSwitchResponseProtocolTest | 5 | 5/5 |
| PushTipsSchemaTest | 6 | 6/6 |
| **Toplam** | **13** | **18/18** |

28 Aralık 2026 yaklaşık 13:12 UTC'de bulutta gerçek hedefli Java koşusu yapıldı; dört JUnit XML okundu: 0 hata, 0 başarısız, 0 atlanan. Bu daldaki tam Java test dosyaları, derlenen bulut test kaynaklarıyla bayt bazında birebir eşleşir. Bulut checkout'unda başka deneylere ait değişiklikler ve testler de vardı. Bu ayrı dal upstream'den türetilmiş ve yalnız dört test değişikliği içerir; sadece bu daldaki tam CI henüz çalıştırılmadı. [Ölçülen XML özeti ve Java dosya SHA256'ları](verified_port_results.json).

## Yeniden üretim

Yetkili Linux/bulut Java 21 ortamında repo kökünde:

```bash
bash gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 \
  --tests '*MapAreaProtocolTest' \
  --tests '*DecodedPacketLoggerTest' \
  --tests '*TeamSwitchResponseProtocolTest' \
  --tests '*PushTipsSchemaTest'
```

`build/test-results/test/TEST-*.xml` kontrol edilmeli; dört sınıfta 18/18 PASS beklenir. Ardından CI eşdeğeri tam regresyon seti çalıştırılmalı. Beklenen wire baytları, alan numaraları ve opcode'lar hâlâ literal olarak sabitlenmiştir; üretilmiş sınıflardan türetilmez. Transport davranışı, bozuk/bilinmeyen log kontrolleri ve işaretli negatif hata kodu kontrolleri aynen korunmuştur. Sınıf etiketlerinin kaldırılması ancak hedefli Java koşusu geçtikten sonra yayımlandı.

## Önce / sonra

- Harita alanı notify dış repeated field 12 → 6; ham bayt `720408381001` → `320408381001`. Çok alanlı durum testi aynı.
- Bullet deactivate raw log: entity_id alanı 5 → 15; raw/decoded/malformed/filter kontrolleri aynı.
- Takım geçiş ACK: opcode 8831 → 21023; cur_team_id alanı 2 → 15; retcode alanı 14 → 4. Gerçek transport sınırı, dört takım ID'si ve signed negatif retcode kontrolü korunur.
- Push tips: 8 opcode ve 9 proto dosyasında 7.3 kaynak şeması beklentileri yenilendi.

Mail protokolü kaynakta belirsiz opcode adayları nedeniyle beklemede; bu adayların istemcide doğru semantik davranış gösterdiği söylenemez.

[244 vakalık eski test borcu denetimi](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/legacy-test-debt-audit/docs/teyvat-offline/test-debt) farklı daldaki 9 önceki günlük giriş vakasını da içerir. Ayrı doğrulanan portlar toplam 22 tarihsel test başarısızlığını çözdü; 222'sinin henüz çözüldüğü gösterilmedi. Upstream PR gönderilmedi, ayrı kaynak katkısı geliştirici incelemesine hazır.
