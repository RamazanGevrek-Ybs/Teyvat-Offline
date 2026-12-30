# Natural progression unlock / doğal ilerleme denetimi

**Scope:** exact permanent release parent 36b32adf64db690084b9ccea9d4ff3565e976572; authorized source only, no real account, save, client, database, paid service or local device. Spoiler-free. Candidate is not deployed.

## TR — Kanıtlanmış sorun ve dar düzeltme

Upstream `UnplayableQuests.onQuestStarted`, bilinen veya eksik konuşma/sahne kaynağı nedeniyle oynanamaz görünen AQ/LQ/WQ adımlarını asenkron `skip()` ile tamamlıyor. `GameQuest.start` bu çağrıyı yapıyor, `QuestManager` girişte `resumeOnLogin` ile tekrar deniyor. `skip()` normal olmayan bir tamamlamayı ve oyuncu mesajını doğrudan tetikliyor. Bu, kaynakları eksik upstream sunucuda bilinçli bir devam kolaylığıdır fakat kalıcı hesabın görev atlamama kuralıyla uyuşmuyor.

Düzeltme yalnız NaturalProfilePolicy.enabled() olan kalıcı ve ayrı doğal QA profillerinde otomatik skip'i engelliyor: kuyruğa alma öncesi ve önceden kuyruğa alınmış iş çalışırken. Mevcut kayıtlar sıfırlanmıyor, doğal finish mekanizmasına dokunulmuyor, normal QA/default upstream davranışı değişmiyor. Eksik görevler artık başarılmış görünmez; testte doğal ilerleyemeyenleri P0/P1 mekanik onarım kuyruğuna alın. Bu bir görev mekanik düzeltmesi veya tamamlanmış hikâye iddiası değildir.

## EN — Verified issue and narrow fix

The upstream missing-resource compatibility helper `UnplayableQuests` schedules direct forced child-quest completion for AQ/LQ/WQ. It is intentionally convenient on incomplete resource deployments, but conflicts with the natural profile's explicit no-skips rule. Guard both enqueue and actual deferred execution using the existing NaturalProfilePolicy; its isolated natural QA aliases behave like permanent profile. Ordinary/default QA stays unchanged. Missing content remains blocked; existing quest state is preserved; no normal completion path is changed.

## Other source-only findings / Diğer kaynak bulguları

| Source path / Kaynak | Evidence / Kanıt | Status / Durum |
|---|---|---|
| `game/combine/CombineManger.java` | Login unconditionally adds all combine IDs; a request adds a missing ID after player-level validation. Diagram item action has a legitimate unlock method. / Girişte bütün tarifler ve istekte eksik tarif açılıyor. | Known advantage; not changed. `isDefaultShow` alone is not proven to mean actual ownership for every recipe, and quest-specific formulas must be preserved. Need authorized native resource classification + acquisition/crafting/relogin acceptance. |
| `game/managers/cooking/CookingCompoundManager.java` | Static global unlocked set includes resource default rows and all group 3. Comment explicitly describes fishing workaround; both response/notify and request validation use this global set. / Grup 3 de herkese açılıyor, oyuncuya özel unlock kaydı yok. | Known convenience; not changed. Removing group 3 alone may permanently deny fishing-derived processing because no implemented earned per-player unlock path was found. Need actual compound group metadata and native acquisition path first. |
| `game/managers/cooking/CookingManager.java`, `game/managers/forging/ForgingManager.java` | Cooking uses resource default unlocked OR per-player learned recipe. Forging permits resource default show OR learned blueprint plus AR and cost validation. | Existing native gates retained; not blanket proof of resources. |
| `game/player/PlayerProgressManager.java` | Explicit global region fallback 48; login initializes missing statue heal capacity to 500,000, refills if zero. Resource default/condition gates and opt-in bulk unlock are separate. | Do not change unverified region fallback or healing baseline; verify native new-account acceptance and genuine statue behavior before modifying. |
| `server/packet/send/PacketOpenStateUpdateNotify.java` | Explicitly sets state 45=1 for resin HUD, separate from resin spending. | UI compatibility; not a demonstrated economic award. |
| `server/packet/send/PacketGetScenePointRsp.java` | Only recorded points or resource-default unlocked PersonalSceneJumpPoint doors, no blanket waypoint unlock. | Preserve; real client validation needed. |
| `game/quest/ForcedQuests.java`, `game/quest/StoryChapterSeed.java`, `command/commands/QuestCommand.java` | Forcibly marked parent quests can persist from prior GM actions; chapter seed is command path. | Permanent account freshly created with commands denied; do not mutate QA/old records. Check new-account save has zero forced-parent IDs. |
| `server/packet/send/PacketBeyondHallUnlockNotify.java` | Built-in private themes with valid scenes exposed to client, not an ownership mutation. | Miliastra semantic/UX proof absent; do not change. |

Acceptance gates: on a synthetic newly created natural QA account, verify empty forced-parent history; relevant legitimately acquired unlocks persist after login; deliberately missing AQ/LQ/WQ stays UNFINISHED, no reward, no synthetic finish; ordinary QA still has upstream compatibility; naturally played same supported quest completes normally. Use authorized native resource metadata for combine/compound rather than inferred names. No permanent deployment before tests.

## Evidence / Test kanıtı

- Exact parent `UnplayableQuests.java` blob 87bec3c9b360a7c9227556a796f708c1a711bfd6 matches verified base.
- Java 21 compiled overlay against local exact permanent QA release artifact and preexisting upstream dependencies. New tests exercise actual upstream private deferred skip method via reflection, synthetic Player and quest state; enqueue guard before query; ordinary compatibility control; isolated natural QA. No DB/client.
- Baseline 13/16 (3 new natural profile failures; all 12 upstream discovery tests and ordinary QA control pass). Candidate 16/16 (all pass). Native legitimate finish is not modified; the test double finisher control is not a full real quest completion test.
6d3504c1839a2abe8aacad80e3861de14332366d8d7ea03c46d2d3626448c2f5  v16-natural-skip-guard-20261230/baseline.log
dd3c57a902653c252eff6866ce4f7bb127709709b140f1dd0ce77c1cd89c85c9  v16-natural-skip-guard-20261230/candidate.log
