# Strict + snapshot integration: real runtime checks / Gerçek çalışma zamanı doğrulaması
29 Dec 2026 16:15 TRT. On authorized local project machine, not original player DB. Integration source ref 97b5929 plus existing fixture test sources. Four file Git blob SHA checks passed on readback. Compiled actual Java 21 sources against actual Stage4 server JAR and fixture classes, no Gradle full suite. Existing snapshot/fixture/strict selected JUnit **6/6**, 836 ms. 

Actual separate test on stopped baseline physical database copy at explicitly opted-in loopback 27032:
- Legacy baseline snapshot contains 5,967 journal entries with exact order/provenance.
- Existing snapshot name refused.
- Restore into fresh UUID walk namespace, content collections (excluding marker and journal) **8/8 and 2026/2026 documents equal**.
- Refused already reserved restore destination; wrong-owner cleanup did not remove data; proper owner cleaned its fresh namespace only.
- Two concurrent actual driver reservations for one fresh destination: **exactly one owner**.
- Original snapshot's journal and meta count unchanged after operations.
- JUnit selected 1/1 (1,625 ms latest gated run); without env, 1 skipped and 0 started: normal suites do not inadvertently connect. Earlier ungated actual trial passed 1/1 as well.
- Separate data archive restore from baseline report matched 10 collections and 7,994 exact documents (includes snapshot metadata and journal). These are different scopes and not additive.
- Corrected strict fresh prologue earlier yielded BLOCKED_FIXTURE main 306/sub30602; no forced success. Actual Player.onLoad/resumed game progress, snapshot save race with concurrent entity changes, and real client play still unverified.

The new test depends on the explicitly copied baseline fixture only. **Do not run against real game DB**. In isolated copy with port 27032 and verified baseline snapshot, select `StoryWalkSnapshotRealMongoTest` with `TEYVAT_SNAPSHOT_TEST_MONGO=mongodb://127.0.0.1:27032`. Source [5fbd5f8](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/5fbd5f8235bab638ed9187b67bbb784658cc2bcc). Use separate fresh physical DB for test; no credentials, raw save, assets or narrative committed.

**Türkçe:** Birleşik katı hedef/snapshot test kodu gerçek server JAR'ıyla derlendi, 6/6 odaklı JUnit geçti. Ayrıca ayrı sentetik Mongo kopyasında 8 içerik koleksiyonu 2026 belge eşleşti. Aynı hedefe iki eşzamanlı rezervasyonda tek sahip çıktı; yanlış sahip silemedi, gerçek sahip sadece kendi test ad alanını temizledi. Kaynak günlük değişmedi. Doğal oyun kaydı ve Columbina yedeği korunuyor. Gerçek oyuncu tekrar giriş/ilerleme testi değildir.
