# Story Walk journal audit / Story Walk günlük denetimi
Read-only QA-03 prototype, no server/client connection. Source pin: 7e7c2f4e77f041f3d554a6ede55d79d0f0b01488.
- Existing JSON schema: [StoryWalkFromChapterTest.java lines 432–503](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkFromChapterTest.java#L432-L503). QuestState FINISHED=3: [QuestState.java](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/quest/enums/QuestState.java).
- Existing runner can force or seed quest steps and logs "done" for simulated actions. JUnit green is not genuine client progress. JSON also omits action error count and termination reason: companion text can supply reported error count but pairing is UNVERIFIED until same-run manifest/hash gate exists. No assertion of completeness.

## Türkçe
Salt okunur araç, journal JSON içindeki done, forced, unplayable, seeded, waiting, unfinishable durumlarını ayrı sayar; finish state ve journal uyuşmazlığını/çift kimliği geçersiz kabul eder. Varsayılan olarak hiçbir gerçek istemci doğrulaması saymaz. Yalnız ID ve sayılar raporlanır; metin, diyalog, dosya yolu, görev adı veya ham hata yayınlanmaz. Sadece companion text içinden Errors sayısı okunur; iki dosyanın gerçekten aynı çalışmaya ait olduğu henüz doğrulanmıyor. Sıfır hata raporu ve simüle bitiş bile SIMULATION_ONLY; zorla bitiş/atlama/blocker varsa BLOCKED_OR_SKIPPED, seed varsa PARTIAL_SIMULATION. Simülasyon, gerçek sunucu protokolü veya gerçek istemci testiyle karıştırılmaz. Henüz gerçek Story Walk çalıştırılmadı: mevcut kaynakların yetkisi ve gerçek journal kanıtı olmadan içerik indirilmedi.

## English
CLI audits the actual documented journal shape without changing any state. Bounded file reads (16 MiB each), strict duplicate JSON keys and states, missing state/journal discrepancies, provenance counts, optional companion error line, and numeric blocker IDs. It reports only a simulation scope and never full-story success. Exit 0 means clean simulation accounting with a supplied zero-error summary, not live success; all partial/invalid/blocked outcomes exit 2. A hand-built journal can fabricate data, so reports must be bound to immutable run/fixture manifests in the next stage.

## Reproduce
Run from this directory, Python 3.12 stdlib, no install:
```sh
python3 -m unittest -v
python3 story_journal_audit.py synthetic-journal.json --report synthetic-report.txt
python3 story_journal_audit.py synthetic-journal.json  # exits 2 by design
sha256sum -c SHA256SUMS
```
Cloud CPU actual run (Python 3.12.16): 19/19 tests, 0.031317 s wrapper elapsed and process peak RSS 12544 KiB, synthetic input only. Positive CLI 0, missing report 2; see test-results.txt and CLI evidence files. Measured only small fixtures, not game or full journal performance. First attempt at timing via /usr/bin/time was blocked because binary unavailable; used standard Python time/resource instead. Original source, save, game and main branch unchanged.

Next: bind journal and text SHA256 to same-run manifest, enforce action-level provenance during strict walk, then run against legally available real journal in isolated cloud fixture. No forced completion as proof.
