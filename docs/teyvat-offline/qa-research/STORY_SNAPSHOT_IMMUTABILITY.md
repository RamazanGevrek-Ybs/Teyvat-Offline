# P0 Story Walk checkpoint immutability / görev yürüyüşü güvenli checkpoint

**Status / Durum:** test-only candidate; exact-source deterministic contract 13/13. Real MongoDB/driver integration and full Story Walk after patch pending. Baseline 7e7c2f4e77f041f3d554a6ede55d79d0f0b01488. Separate branch experiment/story-snapshot-immutability-20261229. Three source files at 1f0dc232d8d61d245bf094e46eb9b2acbedb01fd, existing JUnit guard addition at 2a36dd6ffa170627ca8baf6f02d70c5e1ec83562. No current live test, save, client, resource pack or actual MongoDB touched.

## Türkçe

### Kanıt ve kapsam

[Eski StoryWalkSnapshot.copy](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshot.java#L168-L188) koşulsuz target.drop() çağırıyordu. [Eski caller açıklaması](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkFromChapterTest.java#L64-L75) resume/save aynı ad olursa var olan snapshot ileri taşınır diyordu. Bu kasten overwrite davranışı, yeni "önce kayıt güvenliği, overwrite yok" önceliğine aykırı ve araya kesinti girerse önceki veriyi kaybetme riski taşıyor. Ayrıca kaynak/hedef eşitliği kontrolü yoktu; [eski save](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshot.java#L79-L119) hedef META'yı journal'dan önce yayımlıyordu. Bu geçmişte gerçek save'imizin kaybolduğunu göstermez; kaynak düzeyinde risk ve kontrollü fake-driver deneyinde yeniden üretimdir.

### Aday davranışı

- Snapshot immutable: resume snapshot:story-01, save story-02. Aynı ad veya mevcut herhangi collection/marker-only partial hedef reddedilir. Caller yürüyüşe başlamadan read-only unused-name preflight yapar, save anında yeniden reservation.
- Sadece tam rastgele UUID (32 lowercase hex) içeren grasscutter_storywalk_... walk DB ve geçerli grasscutter_storywalk_snapshot_... DB arasında copy. Aynı source/destination, snapshot→snapshot, walk→walk ve production-shaped ad reddedilir. Gerçek Datastore database adı walk source ile uyuşmuyorsa yazmadan önce durur.
- Reservation için createCollection kullanmıyoruz: MongoDB aynı collection adı/option ile create başarılı dönebilir; [create command resmî belgesi (7.0)](https://www.mongodb.com/docs/v7.0/reference/command/create/) bunu açıklar. Önce boş hedefi listeliyor, sonra ayrı storywalk_reservation collection'ına fixed unique _id=reserved ve **her denemeye rastgele UUID owner token** içeren acknowledged insertOne yazıyor. [Mongo unique _id/duplicate insert davranışı](https://www.mongodb.com/docs/manual/reference/method/db.collection.insertOne/) ve [single-document atomicity](https://www.mongodb.com/docs/manual/core/write-operations-atomicity/) aynı namespace'i isteyen iki uyumlu caller'dan ikinci reservation'ın duplicate-key ile reddedilmesini destekler. Gerçek sürücü yarışı bu koşuda ölçülmedi.
- Hedef write concern ACKNOWLEDGED; önce copy data, sonra journal, en son META insert. Reservation marker copy edilmez. Yarım kalırsa META görünmez, snapshot resume edilemez, mevcut isim tekrar kullanılmaz, otomatik drop yok. Önceki snapshot aynen kalır. Legacy META içeren snapshot'lar marker olmadan da okunabilir; eski snapshot journal'ının gerçekte eksiksiz olduğunu geriye dönük kanıtlamaz.
- Restore fresh walk token'ını sadece başarılı copy sonrası caller'a verir; fresh walk da reserve eder. @AfterAll cleanup sadece token varsa, helper walk DB adı ve marker owner eşleşmesini kontrol eder. Snapshot drop yolu yok; reddedilen/yarım restore sonrası caller token almaz, otomatik drop uygulanmaz. Kendi başarılı throwaway walk temizliği haricinde drop yok. Source/target list-check ile insert arası dışarıdan marker protokolüne uymayan writer'a karşı DB genel transaction/lock değildir; reserved hedef başka bir collection oluşturduysa failure, marker dahil dokunulan test namespace operatör incelemesine bırakılır. Ayrı disposable Mongo süreci şart; fiziksel Mongo kimliğini bu test tek başına sağlamaz.
- Var olan DB write-queue wait timeout davranışı, source snapshot alınırken tutarlı Mongo collection içeriği/index/options ve crash sonrası durable restore bu değişikliğin dışında. ACKNOWLEDGED yazma sonucu alır, dayanıklılığı tam garanti etmez. Bunlar sonraki gerçek disposable Mongo testinde ayrıca denetlenmeli.

### Test

Dot bulut, OpenJDK 21.0.13.1 compiler module, gerçek pinned StoryWalkSnapshot.java tam kaynak derlendi. Explicit in-memory Mongo/Player doubles kullanıldı; gerçek driver semantics (duplicate _id ve write concerns dahil) taklittir, real DB doğrulaması değildir. mongod/mongorestore bulunmadı; büyük indirme/Colab/PC kullanımı yok.

**Baseline 3/13 PASS, 10 FAIL; aday 13/13 PASS.** Baseline 1.043 s; candidate 0.873 s, tek derleme+test süresi. [Ham log](story-snapshot-immutability-contract.log).

| Kontrol | Taban | Aday |
|---|---|---|
| Dolu restore hedefi | FAIL kabul | PASS reddedilir |
| Aynı source/target | FAIL kabul | PASS reddedilir |
| Legacy snapshot → fresh walk | PASS | PASS |
| Mevcut snapshot'a save | FAIL overwrite | PASS reddedilir, source store yazmaz |
| Fresh snapshot save | PASS | PASS |
| Journal insert kesintisi | FAIL META erken | PASS META yok |
| Marker-only yarım hedef | FAIL yeniden kullanır | PASS reddedilir |
| İki caller aynı hedef, ikisi empty preflight | FAIL ikisi kabul | PASS biri kazanır (fake unique _id) |
| Eski snapshot → ayrı next | FAIL yeni marker/no-drop şartı eksik | PASS ikisi korunur |
| Production-shaped hedef adı | FAIL kabul | PASS reddedilir |
| Cleanup owner token | FAIL eski API yok | PASS sadece doğru token ile owned walk drop |
| Datastore adı uyuşmuyor | FAIL kabul | PASS yazmadan reddedilir |
| Data copy kesintisi | PASS META yok | PASS META yok |

Token API ve ayrı next no-drop/marker beklentisi yeni safety acceptance kriterleridir; eski oyunda gözlemlenmiş iki bug olarak sayılmamalı. Gerçek DB testi değildir; sahte driver concurrent preflight barrier ile iki caller'a aynı boş görünüm verir, fixed key insert'ini synchronized unique-ID contract olarak test eder.

Tekrarlama (aynı script, iki revision):

```bash
git show 7e7c2f4e77f041f3d554a6ede55d79d0f0b01488:src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshot.java > /tmp/story-snapshot-baseline.java
python3 tools/qa/snapshot_immutability_contract.py /tmp/story-snapshot-baseline.java
# exit 1
python3 tools/qa/snapshot_immutability_contract.py src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshot.java
# exit 0
```

Actual JUnit StoryWalkSnapshotTest.java'ya namespace contract için bir test eklendi; bu bulut koşusunda gerçek bağımlılıklarla çalıştırılmadı. Actual Mongo sürücü ile derleme, isolated scratch db üzerinde legacy snapshot restore, yarış, interrupt, source korunması ve owned cleanup kontrolü ayrı adayda gerekli.

### Zorunlu merge incelemesi

[Ayrı trial fixture/strict branch](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/experiment/qa-story-trial-fixture-blocker-20261229) ile aynı iki caller dosyası örtüşüyor. Source incelendi: StoryWalkFromChapterTest.setUp() içinde trial branch StoryWalkStrictPolicy.configure ve requireDedicatedDatabase **Mongo preflight öncesinde** çalıştırıyor; sonraki test gövdesinde StoryWalkFixtureTrialGrantHook.install ve fixture evidence var. Merge'de bu iki strict çağrı ilk sırada korunmalı, ardından reservation=null / resumed=null reset, requireNewSnapshotName, random DB, restore().meta()/reservation() veya reserveWalkDatabase ve var olan init akışı. dropDatabase sadece token-verified helper olmalı. StoryWalkTest'te reserve before initialize + owned cleanup ile fixture hook/evidence korunmalı. Trial dalı StoryWalkSnapshot.java değiştirmiyor. Kördüğüm cherry-pick veya tüm caller'ın diğerini üzerine yazması kabul edilmez. Şu anki full baseline Story Walk'a hiçbir değişiklik uygulanmadı; ayrı candidate compile/test.

## English

The pinned [StoryWalkSnapshot.copy](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshot.java#L168-L188) dropped the destination before copying. The [caller docs](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkFromChapterTest.java#L64-L75) expressly allowed same-name overwrite. [Old save](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshot.java#L79-L119) published metadata before the journal. These are design risks against the immutable-checkpoint requirement; no historical real save loss is claimed.

Candidate: resume under old name, save under a different unused name; early read-only check plus final acknowledged reservation. Copy only between distinct exact randomized walk DB and validated snapshot DB. Reject any pre-existing collection, marker-only interrupted namespace or mismatched actual game datastore. MongoDB createCollection alone is idempotent for identical name/options ([official Mongo create command](https://www.mongodb.com/docs/v7.0/reference/command/create/)); reserve with fixed unique _id=reserved and random per-attempt owner token inserted with acknowledged writes. The unique _id guarantee and duplicate rejection ([insertOne](https://www.mongodb.com/docs/manual/reference/method/db.collection.insertOne/), [single-document atomicity](https://www.mongodb.com/docs/manual/core/write-operations-atomicity/)) mean only one cooperating caller can win; real Mongo concurrency is not tested here. Copy data, then journal, then META last, exclude marker from copy, never drop/reuse snapshot targets. Legacy snapshots remain readable; interrupted new destination remains occupied and incomplete before META. Retry with a fresh name; do not delete old snapshot. A successful restore returns owner token; failed restore gets no token and no automatic cleanup. Fresh walks reserve too. Only exact walk DB with matching owner marker can be dropped during owned scratch cleanup. This is not a global DB transaction or server-identity verification against external/noncooperating writers: use a separate disposable Mongo process. Existing queue-drain timeout/consistent document snapshot, index/collection preservation and crash durability remain pending.

Exact StoryWalkSnapshot source compiled in Dot cloud Java 21.0.13.1 against deterministic in-memory Mongo/Player **doubles**, no real DB connection. **Baseline 3/13 pass; candidate 13/13 pass**, 1.043/0.873 sec compile+test. Three retained controls legacy restore, successful fresh snapshot, and data-copy interruption not published. Red cases: occupied restore, same names, overwrite save, journal interruption prematurely published, marker-only reuse, two competing restores both succeeded, new next-marker/no-drop requirement, production-shaped target accepted, cleanup owner API absent, mismatched datastore accepted. Marker and owner cases are new acceptance gates rather than observed gameplay bugs. Synthetic race forces both callers to observe empty destination before synchronized unique-ID insert; does not prove real DB driver behavior. [Raw log](story-snapshot-immutability-contract.log), rerun command above, source SHA in log. The existing JUnit suite gained a pure namespace test, not run with real dependencies here. Mongo tools absent; no downloads or live data.

**Mandatory merge review:** [Trial fixture/strict branch](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/experiment/qa-story-trial-fixture-blocker-20261229) modifies both StoryWalkTest and StoryWalkFromChapterTest. Preserve StoryWalkStrictPolicy.configure and requireDedicatedDatabase *before any MongoDB preflight or reservation*. Then initialize reservation/resumed state, perform unused-save preflight, allocate randomized DB, unpack new Restored(meta,reservation) or reserve fresh and continue original setup. Keep fixture trial grant hook/evidence/strict behavior unchanged, replace unconditional cleanup with ownership-token helper. For StoryWalkTest retain hook/evidence and add reservation before initialization plus guarded cleanup. The trial branch does not modify StoryWalkSnapshot.java. Do not blindly replace the other caller or cherry-pick overlapping blocks; compile combined sources and validate on isolated candidate after the existing full baseline checkpoint. No current baseline/live run modified.
