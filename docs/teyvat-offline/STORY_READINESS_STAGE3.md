# Story readiness: client-independent Stage 3 / Hikâye hazırlığı: istemcisiz Aşama 3

Base: pinned Grasscutter 7.3.0-15 upstream source `d39e7352260b8962eec408096401da895a0aa840`. Prior contributions separated server-walk assisted outcomes and chapter-boundary recovery. This stage uses authored server code and invented Java/Lua test fixtures only. No 7.3 client, game resources, private saves, or leaked scene scripts. A full Story Walk remains blocked: it requires authorized quest/scene data and MongoDB, and its assisted completion is not equivalent to a real playthrough.

## English — prioritized mechanics and real-game gates

| Priority | Region | Source / documented evidence | Next test |
| --- | --- | --- | --- |
| P0 | Mondstadt — Kaeya, Stormterror seals | `GameQuest.registerTriggers` documents Kaeya 1010001 losing region triggers after scene unload. Region membership emission carries group/config/source entity ID; the callbacks must survive missing transient metadata and isolate the correct group/instance. [Upstream playtest notes](../dev/story-playtest.md) report lost seal lights when wandering, lingering lights, absent timer; Dvalin climb in story fight unresolved. | Fresh test account; enter/leave a quest trigger, move across nearby regions, relog/re-enter, verify exact objective and no unintended action. Carry seal light directly and after wandering, verify recovery/timer. Compare story and weekly Dvalin; do not force a finish. |
| P0 | Inazuma — Act I to Act II/III | `RequiredStoryChapterSupport` requires the natural Ayaka/Yoimiya handoff; prior synthetic regression fixed wrong declared chapter head. Upstream Story Walk encountered forced scene fights; not a new human test. | Complete actual prerequisites, including AR and the two free chapters; relog in each. Verify Act II opens only on both completions, fight objectives, natural return to open world and no manual skip. |
| P1 | Liyue — Act III / Golden House | `LiyueGoldenHouseCombatSupport` is limited to two exhausted transform phases in quest dungeon 101; upstream actual Liyue Act III playthrough reached The Fond Farewell. `LiyueRescueFilmWatch` uses player movement as evidence of a completed rescue cutscene, as documented, not a general automatic success. | Repeat the real fight and phase transitions, cinema playback and relog; inspect the native death/group events, verify one phase and reward only, no timer/scene fallback masquerades as gameplay. |
| P1 | NPC/dialogue | Existing `ContentCompleteTalk` and `ContentCompleteAnyTalk` check current event rather than historical talk state. Scene-specific missing NPCs need actual resources or live evidence. | Talk to wrong/right NPC, revisit after relog, confirm no erroneous completion, no absent NPC. |
| HOLD | Worktop selection predicate | `HandlerSelectWorktopOptionReq` publishes config ID and option ID; `ContentWorktopSelect` uses OR. Yet enum documentation marks it unused and no verified real quest condition in tracked source establishes pair/wildcard semantics. | Capture authorized 7.3 condition data before changing predicate; test wrong gadget/option, zero wildcard semantics if documented; do not assume AND. |
| P2 | Later story | Upstream [story overview](../story.md) notes missing server-only scenes from Caribert/Fontaine onward; automated walk can skip. | Obtain only legitimately authorized resources. Report missing scene as BLOCKED, not completed; avoid reconstructing protected scripts or skipping. |

## Türkçe

- Geçmiş upstream raporunda gerçek oyun ilerleyişi Liyue Act III sonuna kadar; daha sonraki Story Walk dövüş veya sahne atlamaları içeriyor. Bunlar bizim yeni gerçek oyun testimiz değil.
- Mondstadt: Kaeya bölge tetikleyicisi, Stormterror mühür ışıkları/süre göstergesi, Dvalin tırmanışı. Yeniden giriş ve bölge değişiminde doğru görev ve doğru bölge kimliği; oyuncu tarafından oynanan görevler öncelikli.
- Inazuma: Ayaka/Yoimiya bölümlerinin ücretsiz ve doğal başlatılması, her iki bölüm tamamlanmadan Act II açılmaması, gerçek dövüş ve relog. Önceki bölüm sınırı düzeltmesi sentetik olarak doğrulandı; gerçek istemci bekliyor.
- Liyue: Golden House faz ve ödül geçişleri, sahne tekrar yükleme ve kurtarma cutscene'i. Gerçek tetikleyici, öldürme ve diyalog olaylarıyla test; yapay görev bitirme yok.
- NPC/diyalog: yanlış/doğru NPC, eski diyalog ile yeni olay ayrımı ve yeniden girişte tekrar.
- Worktop seçim koşulu şüpheli OR kullanıyor ancak veri kaynaklarında gerçek örneği ve sıfır joker semantiği doğrulanmadı; tahmin ederek AND'e çevrilmedi.
- Caribert ve sonraki bölgeler: mevcut kaynakların yetkisi ve sahne scriptlerinin varlığı önce doğrulanmalı; eksik sahne, gerçek başarı olarak raporlanmayacak.

Each playtest must store client version, commit SHA, natural quest event, quest/scene/group/config/entity identifiers, before/after state, relog and teleport sequence, scrubbed server log, expected/observed result, and explicit forced/skipped count. Save one clean isolated test copy before each run.
