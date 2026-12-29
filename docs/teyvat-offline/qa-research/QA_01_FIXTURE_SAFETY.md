# QA-01 — save and synthetic fixture safety / kayıt ve sentetik fixture güvenliği

**Status / Durum:** PREFLIGHT implementation and deterministic synthetic controls; real MongoDB backup/restore remains UNVERIFIED. Separate branch experiment/qa-fixture-safety-20261229. Existing Story Walk Java, client, server, saves and main branch unchanged.

## Türkçe

### Kaynak denetimi: gerçek nedenler ve mevcut korumalar

- [StoryWalkSnapshot.java:168-188](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshot.java#L168-L188): copy(from,to) hedefi önce target.drop() ile siler, ardından koleksiyonları kopyalar. Mevcut save işlevi aynı isimli snapshot'ı bilinçli olarak değiştirir. Silme ile belge ekleme arasında kesinti yaşanırsa önceki snapshot'ın korunması/kısmi işlemin atomik geri alınması garanti değildir. Özel copy metodunda kaynak/hedef eşitliği ve izinli hedef namespace ön kontrolü yok. **Bu kaynak düzeyinde görülen risk; mevcut çağrı yolunun üretimde yanlış database sildiğine dair kanıt değildir.**
- [StoryWalkFromChapterTest.java:89-109](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkFromChapterTest.java#L89-L109) ve [StoryWalkTest.java:79-97](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkTest.java#L79-L97): rastgele UUID tabanlı geçici grasscutter_storywalk_ DB adı mevcut faydalı izolasyon. Ancak MongoClient yapılandırılmış URI'yi kullanır ve cleanup DB'yi drop eder. DB adı ile aynı fiziksel Mongo sürecinin/scratch dbpath'in doğrulanması aynı şey değildir. Test yapılandırması gerçek DB sunucusuna yöneltilmemeli.
- [StoryWalkSnapshot.java:152-166](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshot.java#L152-L166) kuyruk boşalmasını her executor için en fazla 600 × 100ms bekler, zaman dolunca hâlâ aktif iş/kuyruk varsa görünür fail yok. Tam snapshot için bu ayrı doğrulama gerektirir. Kopyalama belge bazlıdır; tüm index/collection option'ların korunmasını göstermez.

Bunlar üzerinde mevcut çalışan Java davranışını değiştirmedik: Mongo testi gerekli, Mongo burada bulunmadı. Mevcut canlı kayıtların hiçbirine dokunulmadı; çalışan save'in güvenliği hakkında yeni doğrulanmış claim yok.

### Küçük bağımsız koruyucu

tools/qa/fixture_guard.py yalnızca **read-only preflight** yapar. Hiçbir Mongo client yaratmaz; shell/restore/drop işlemi çalıştırmaz; dosya yazmaz. Eşleşen manifest + payload byte sayısı + SHA256, 7.3.0, origin alanı, kaynak ve hedef adları, run kimliği, kaynak/target ayrımı ve loopback test portu kontrol eder. Ayrı namespace: sentetik fixture kaynağı teyvat_qa_fixture_<32 hex>, hedef teyvat_qa_run_<32 hex>; port yalnız 37000–37999 ve literal IPv4 loopback. Normal save adları, mevcut QA/live portları, yanlış host, yanlış origin, symlink, FIFO, traversal, döküman/tamper ve aşırı boyut DENIED (exit 2).

Manifest sentetik fixture örneği (sha256 ve bytes değerini gerçek byte'lardan hesapla; bu şema bir üretim kaydını uygun hale getirmez):

```json
{
  "schema": 1,
  "origin": "synthetic-test-only",
  "client_version": "7.3.0",
  "fixture_id": "0123456789abcdef0123456789abcdef",
  "source_namespace": "teyvat_qa_fixture_0123456789abcdef0123456789abcdef",
  "payload": "fixture.archive.gz",
  "bytes": 1,
  "sha256": "<actual 64 lowercase hex>"
}
```

manifest.json ve fixture.archive.gz aynı fixture dizininde olmalıdır. SHA manifestteki bildirimle eşleşir; **manifestin güvenilir kaynaktan geldiği, arşivin Mongo dump formatında olduğu veya gerçekten sentetik olduğu tek başına ispatlanmaz**. Guard arşiv açmaz. İzinli çalışma portu/namespace henüz boş olduğu, Mongo sürecinin doğru süreç olduğu, scratch dbpath'in başka süreç tarafından kullanılmadığı DB üzerinden **doğrulanmadı**. Bu yüzden PASS değil PREFLIGHT_ONLY, mongo_verified=false, restore_executed=false durumları döner. Aynı dosya/DB gerçek restore öncesinde yeniden doğrulanmalı. Bu araç bir kullanıcı save'i restore etmek veya mevcut snapshot değiştirmek için tasarlanmamıştır; Story Walk otomatik bağlanmadı.

### Gerçek test

Dot bulutunda Python 3.12.16; 9.7 GiB toplam, başlangıçta 9.2 GiB kullanılabilir RAM, 20G scratch filesystem (19G kullanılabilir). mongod, mongorestore, mongodump PATH'te bulunmadı; pymongo / mongomock yok. Büyük bağımlılık indirmedik, Mongo oturumu veya sunucu başlatmadık.

```bash
cd tools/qa
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest -v test_fixture_guard.py
```

**19/19 geçti, 0 başarısız, 0 skip; unittest ölçümü 0.180 s.** Sentetik gzip payload gerçekte mongodump değildir. İki olumlu vaka (salt okunur preflight ve CLI), 17 negatif test (alt vakalarda birden çok namespace/port/host). Hata durumunda stdout boş ve machine-readable DENIED stderr; geçerli durumda restore yapılmadığı açık. Pozitif fixture byte'ları test öncesi/sonrası birebir aynı. Aynı boyutta byte tahrifi de SHA256 ile yakalandı. [Ham test logu](qa-01-fixture-tests.log).

### Sonraki küçük adım ve kabul

1. Ancak izinli cloud tooling uygun olduğunda, benzersiz scratch dbpath ve ayrılmış loopback portunda *yeni* disposable Mongo süreci başlat. Süreç kimliği/owner/scratch dizini ve hedef namespace'in boşluğu bağımsız gözlenmeden restore yok. Önceden var olan süreç/DB gözlenirse dur; --drop yok.
2. Aynı testten üretilmiş küçük sentetik dokümanlar için arşiv öncesi/sonrası sayım, _id ve kanonik sıralı içerik hash'i karşılaştırımı; archive SHA ve versiyon pin. Sahte yanlış hedef/byte tahrifi negatif kontrol. İkinci ayrı restore, kesinti simülasyonu ile ilk korunmuş snapshot değişmemeli.
3. Yeni restore adapter gerçek Mongo doğrulamasından sonra upstream snapshot guard önerisiyle ayrı revizyonda bağlanabilir. Upstream overwrite davranışının kasıtlı olduğu ve atomik namespace yayınının nasıl yapılacağı ayrı tasarım/test. Mevcut QA-01 aracı **bunu tamamlamış değildir**.

## English

### Source audit and existing protections

The pinned [StoryWalkSnapshot.copy](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshot.java#L168-L188) drops the destination before inserting collections. Same-name replacement is currently intentional; interruption after the drop can lose the previous snapshot or leave a partial replacement. The private copy method itself has no disjoint-source/target or namespace guard. This is a source-level risk, not an observed production deletion. [StoryWalkFromChapterTest](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkFromChapterTest.java#L89-L109) and [StoryWalkTest](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkTest.java#L79-L97) already create randomized walk DB names; nevertheless their cleanup uses the configured Mongo URI. Random DB names alone cannot establish physical Mongo-process isolation. The [write drain](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshot.java#L152-L166) waits a bounded period without checking for persistent queued work on timeout, and the document copy does not demonstrate retention of collection options/indexes. No runtime/upstream behavior was modified.

### Read-only guard and tests

The standalone stdlib-only POSIX preflight in tools/qa/fixture_guard.py verifies an explicitly synthetic 7.3.0 manifest, exact schema, declared size and SHA256, source/target disjoint names and run IDs, a dedicated high port and literal loopback. Source is teyvat_qa_fixture_<32 hex>; destination teyvat_qa_run_<32 hex>; port range 37000–37999. It rejects production/source aliases, existing shared live ports, non-loopback hosts, path traversal, symlinks, FIFO, duplicate manifest fields, wrong versions, non-synthetic origin, oversize, corrupt or same-size tampered files. No network command, DB client, data write, restore, drop or extraction is executed. A matching checksum does not prove provenance, archive format, actual database emptiness or physical process identity. A successful plan is deliberately PREFLIGHT_ONLY with two false fields, not an authorization to restore. No live integration.

The synthetic suite ran in the Dot cloud with Python 3.12.16 (9.7 GiB total, 9.2 GiB available RAM; 20G scratch with 19G available at initial check). The command shown above produced **19/19 pass, 0 fail, 0 skip, unittest elapsed 0.180 s**. Two positive cases and 17 negative controls (some subtests multiple inputs), with unchanged fixture files in the positive case, explicit CLI error semantics and no false restore claim. Test payload is intentionally not a real mongodump archive. Read [raw log](qa-01-fixture-tests.log). Mongo tooling not present; no downloads or live runs. This is a deterministic preflight result only, not a Mongo backup/restore acceptance result.

Future acceptance: a fresh disposable cloud Mongo process in a unique scratch dbpath and reserved loopback port, verified process identity and empty target; never use --drop; verify archive digest again and compare collection counts, canonical document hashes/IDs, interrupted restore protection and two independent restores. Deny existing process/DB or uncertain fixture provenance. Integrate into upstream snapshot implementation in a later separately tested change; preserve intentionally maintained snapshots and test failure atomicity. User PC, production save, current client, Colab, paid compute and main not used.
