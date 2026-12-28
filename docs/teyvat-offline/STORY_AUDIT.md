# Story Walk evidence audit / Hikâye yürüyüşü kanıt denetimi

## English

Baseline: upstream Grasscutter 7.3.0-15, `d39e7352260b8962eec408096401da895a0aa840`. This is an independent contribution-oriented audit; no proprietary game client, assets, resource pack or leaked scripts were downloaded or used. No game session or full Story Walk was run.

### What the existing tests prove

- [Story Walk documentation](../dev/story-walk.md) describes a database-backed integration test using MongoDB and the full resources directory. The Java walk reports client-like quest events but cannot render scenes or play fights. It can force-finish fight/scene steps and may encounter server-side skips. The full integration test is blocked in this environment by the absence of verified authorized quest/scene data; a synthetic replacement cannot recover this missing evidence.
- [Upstream story report](../story.md) (as of 2026-12-26) distinguishes an actual playthrough up to Liyue's *The Fond Farewell* from server-side walk completion of later chapters. It reports limitations in later regions and many automatic skips. These are upstream findings, **not new playtests by us**.
- [Technical playtest notes](../dev/story-playtest.md) identify Mondstadt seal light disappearance after walking away, timer not shown for the battle, Dvalin story fight climbing not verified/working; a bow workaround exists. Liyue's displayed body is described as client-rendered. Inazuma Act I–III server walk reached the end with scene/fight skips; Ayaka and Yoimiya required free Story Quest handoffs are supported by `RequiredStoryChapterSupport`. None of these constitute proof of client-visible correctness.

### Verified reporting defect

The original `tools/storywalk-md.py` assigns an unqualified ✅ to any finished main quest, even if its journal contains `forced`, `seeded`, `unplayable`, or unrecognized outcomes. In addition, a not-started step in an entirely unreached main quest has an empty marker, which the old legend calls played. Finished database state without a journal entry also receives a misleading marker. The report title says 7.2 regardless of the supplied resource data.

The patch changes reporting only: ✅ records server-walk completion with known done evidence, 🟡 records finished quests with assisted or unknown evidence, '-' marks unreached/unused branches, '?' marks unknown completion evidence, and per-type counts distinguish done/forced/skipped/seeded/unknown/unrecorded. It does not change gameplay or force any quests.

From the repository root, run:

```sh
python3 -m unittest discover -s tools/tests -p 'test_storywalk_md.py' -v
```

Two end-to-end standard-library tests with **invented quest and text IDs**, all created and removed via temporary directories, exercised the actual tool entry point. Baseline (identical test fixtures, original script): **0/2 pass, 2 fail**. Patched script: **2/2 pass, 0 fail**. No MongoDB, real quest resources or client was involved. This does not retest the actual Story Walk.

### Prioritized follow-up — real gameplay pending

| Priority | Scope | Evidence required |
| --- | --- | --- |
| P0 | Mondstadt: seals (collect light, walk out, revisit, relog), challenge timer, Dvalin climb | Capture validated scene/group IDs, trigger/packet logs and actual player-visible transitions. Compare with weekly battle; do not mark quest finished or remove gates. |
| P0 | Inazuma: Act I → free Ayaka/Yoimiya chapters → Act II, AR and quest prerequisites, relog during open handoff | Real 7.3 test account, authorized data, verify natural unlock and finish events without force commands. |
| P1 | Liyue Act III: Golden House phase transitions, Guizhong siege, scene reloads | Confirm each native event causes a single transition, normal rewards and later handoffs; no manual completion. |
| P1 | Inazuma Acts II/III fight phases and return to open world | Client-visible combat, kill/group events and quest progression, no scripted skips accepted as pass. |
| P2 | Later regions, especially Caribert/Fontaine onward | First establish available, authorized scene support. Retain explicit unavailable status for missing server-only scripts; do not reconstruct proprietary content. |

Recommended test journal fields: pinned source SHA, client version, quest/scene/group IDs, prior and final quest state, concrete natural event, relog/teleport conditions, raw sanitized logs, automatic versus human result, forced/skipped counts. Preserve a fresh isolated save and compare after each change.

## Türkçe

Referans sürüm: Grasscutter 7.3.0-15, yukarıda sabitlenmiş commit. Yalnızca kaynak kod ve sentetik testler kullanıldı. İstemci, oyun varlığı, doğrulanmamış kaynak paketi veya sızdırılmış script indirilmedi. Gerçek oynanış ve tüm Story Walk çalıştırılmadı.

- Mevcut Story Walk MongoDB ve tam kaynak dizinine bağımlı. İstemci benzeri olaylar gönderiyor fakat dövüş ve sahneleri oynamıyor; bazı adımları zorla bitiriyor veya sunucu tarafından atlanan adımları kaydediyor. Sırf zincir sonuna ulaşmak oyun mekaniklerinin doğrulandığı anlamına gelmez.
- Upstream'in gerçek oyun deneyi Mondstadt ve Liyue Act III sonuna kadar; Inazuma otomatik yürüyüşü dövüş atlamaları içeriyor. Bu sonuçlar upstream'in raporu, bizim gerçek oyun ölçümümüz değil.
- Mondstadt'ta mühür ışıklarının uzaklaşınca kaybolması, süre göstergesi, Dvalin tırmanışı; Liyue'de Golden House fazları/sahne dönüşleri; Inazuma'da ücretsiz Ayaka ve Yoimiya hikâyelerinin doğal geçişi ilk gerçek oyun hedefleri.
- **Kanıtlanan rapor hatası:** eski araç zorla tamamlanan, atlanan veya seed edilen ana görevleri de ✅ gösteriyordu. Açılmamış ana görevlerin adımlarını da boş işaretle (oynanmış) gösteriyordu. Yeni araç sunucu yürüyüşü ve yardımlı/bilinmeyen tamamlamayı ayırıyor, sayıları ayrı tutuyor; oyun mekaniklerine dokunmuyor.
- Önce: aynı iki sentetik uçtan uca testten **0/2 başarılı**. Sonra: **2/2 başarılı**. Gerçek istemci veya veri kullanılmadı. Bu değişiklik atlama mekanizmasını eklemiyor; raporda atlamayı başarıyla karıştırmayı engelliyor.

Öncelik yukarıdaki tabloda. Yarın gerçek 7.3 istemcisi ve kullanım izni doğrulanmış kaynaklar mevcutsa ayrı test kaydı üzerinden doğal ilerleme, yeniden giriş, ışınlanma ve görev olaylarını kaydederek oynanış kanıtları elde edilebilir. Kaynak yoksa görev tamamlandı diye işaretlenmeyecek.
