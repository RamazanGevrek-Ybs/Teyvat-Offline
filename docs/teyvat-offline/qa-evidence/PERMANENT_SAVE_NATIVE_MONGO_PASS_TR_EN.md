# Permanent save P0 — gerçek sentetik Mongo yedek/geri yükleme PASS / Native synthetic Mongo backup/restore PASS
2026-12-30. The previous [blocked attempt and logger differential](PERMANENT_SAVE_NATIVE_MONGO_PRECHECK_TR_EN.md) is retained as historical evidence, not overwritten.

## TR
**PASS, 6.5 saniye.** Ayrı onayla gerçekleştirilen ikinci ve son küçük yerel sentetik deney. Aynı resmî 7.3.0-16 JAR ve save_guard (5e6e4 sonu SHA; tam hash aşağıda), özel sade logback ayarı, mevcut MongoDB 8.0.40, gerçek FCV 8.0, mevcut Database Tools 100.20.1. Fixture exact kaynak commit bf83ce71144c1dbd7b65e5000449b7f9f8f0e851. Yeni iki özel geçici Mongo dizini, ayrı OS-assigned loopback portları, kaynak ve restore PID'leri serverStatus ile **doğrulandı**. Var olan DB'lere, hesaplara, oyun istemcisine, parolalara dokunulmadı; indirme yapılmadı. İki Mongo süreci sırayla çalıştı, temiz kapanış kodları doğrulandı ve geçici sentetik veriler temizlendi.

Gerçek araç/ölçüm sırası:
- javac exit 0.
- Kaynak Java exit 0: PING, OWNER_AND_VERSION, SEED, EXPORT.
- mongodump exit 0.
- save_guard immutable capture, arşiv SHA/gzip, kaynak inventory.
- Restore Java exit 0: PING, OWNER_AND_VERSION.
- mongorestore exit 0, no-drop namespace remap (kalıcı alias yalnız sentetik kaynak sürecinde; ayrı teyvat_qa_natural_<16hex>_0 restore).
- Restore Java exit 0: PING, OWNER_AND_VERSION, EXPORT.
- Bağımsız gerçek BSON/canonical-EJSON bütün belge+indeks+collection seçenekleri karşılaştırması ve update-review başarılı.

| Ölçüm | Sonuç |
|---|---|
| Gerçek koleksiyonlar | 13 (12 belge barındıran, 1 boş) |
| Belge | 12 |
| Tüm belge, indeks, seçenek SHA eşleme | true |
| Arşiv | 1164 byte |
| Arşiv SHA256 | 31721d5466fc5bff70f34eede276141d6557a2d0421a29b891ee8275a0921f4b |
| Snapshot manifest SHA256 | 2efe337f56317ae268f07635145bd11cf975fde8bd4e69ff2368be197c28d2b5 |
| Save guard SHA256 | 542a526a5901d0341e9ac437ae334d8e700dbfc6e0e78b4ec548756f7375e6e4 |
| Toplam | 6.5 s (fixture derleme, iki Mongo, dump, restore, export, gate) |
| Son kullanılabilir RAM | 3,370,868 KiB |
| Temiz kendi Mongo kapanışı | 2 |
| Gate | FILE_EVIDENCE_MATCH_ONLY_NATIVE_AND_DB_PROVENANCE_REVIEW_REQUIRED |

**Sınır:** Bu test gerçek DB motoru ve DB Tools ile gerçek restore'u kanıtlar, ancak veriler tamamen sentetik ve küçük; gerçek oyuncu ilerlemesi, Morhpia oyun yükleyicisi, yeniden giriş, günlük/oturum sonu launcher zamanlaması, üretim artifact pinleri ve gerçek kalıcı kayıt henüz ayrı doğrulanmalıdır. Fixture pinleri sentetik. Üretim verisi/karakteri üzerinde restore veya deploy yok. Gate çıktısı bilinçli olarak otomatik kurulum yetkisi vermez.

## EN
**PASS, 6.5 seconds.** One separately approved final host retry using the fixture-only independent logger; same exact official upstream JAR, existing real MongoDB 8.0.40 with FCV 8.0 and Database Tools 100.20.1. Both independently owned process IDs were confirmed with serverStatus before writes, using distinct OS-assigned loopback ports and fresh private temporary directories. Source and restore ran sequentially, both terminated cleanly, and temporary synthetic data was cleaned. No actual save/account/game/password read or changed; no download.

All real native tools exited zero (javac, Java seed and independent source export, mongodump, restore PID/version check, mongorestore no-drop remap, independent restore export). Exact save_guard immutable archive copy and manifest checks ran, differing QA namespace was enforced, and all 13 native collections (including an empty collection), 12 documents and complete index/options fingerprints compared equal. Measurements and hashes above. Active application integration, full-sized real player data, game deserialization/relogin and launcher scheduling are still separate release gates. Test artifacts/pins were synthetic; no deployment. The gate deliberately remains review-only.
