# Deferred quest-variable receipt — TR / EN

## TR

**Durum:** gerçek Java deferred quest action/var setter ve save sınırı doğrulandı. Oyuncu, MongoDB, kurulu kaynak ve native relog kabulü bekliyor. Tamamen bulut; kullanıcı bilgisayarı, yerel internet, Colab, oyun dosyası, ücretli servis veya canlı hesap/kurulum yok.

Kök neden: QuestSystem.triggerExec eylemleri eventExecutor'a bırakır. GameQuest state save'inden sonra çalışan ExecSetQuestVar/Inc/Dec, gerçek GameMainQuest setter'ları ve normal quest-var event'lerini çağırır ancak parent.save yapmaz. Kaynakta batch/closed random/talk variable action'lar açıkça save eder. Önceki live-variable koşul düzeltmeleri, mevcut değişkenleri okuyup doğru karşılaştırır ama yeni değer yazma kaydını kendiliğinden düzeltmez.

Gerçek kaynak kanıtı: `restored_execs_6_5.json` 34 INC_QUEST_VAR occurrence içeriyor. Örnek test gerçek JSON kaydından 1204210 slot2+1, 1204211 slot3+1, 7210301 ve 7210302 slot1+1 yükler. SET/DEC bu public restored dosyada bulunmadı; ortak handler mekanizması için sentetik kontrol. Random-open save eksikliği bu adayda değiştirilmedi, kaynak kanıtı ayrı.

Aday sadece üç handler: aynı mevcut signed setter/math ve queue davranışı; valid slot/parse, mevcut parent nesnesi doğrulaması, değişen state için post-action parent.save. Silinmiş/değişmiş parent'a eski deferred eylem yazmaz. Reward-index alias kendine ait eski `updateRewardIndex` yolunu kullanmaya devam eder; GameMainQuest/QuestManager, history, live conditions, quest completion, restore kaynakları değiştirilmedi. Transaction, geçmiş save tamiri, action dedup veya native yeniden giriş garantisi değildir.

| JUnit | Önce | Sonra |
|---|---:|---:|
| Yeni exact-akış/controls | 1/7 | 7/7 |
| Kombine candidate2 önceki 855 +7 | 856/862 | 862/862 |

Baseline gerçek in-memory değişken ve protobuf update doğru iken önceden kaydedilmiş değer 0, save count1; aday exact action sonrası yeni snapshot ve save, takip eden ayrı action'lar korunur. Signed negatif sonuçlar, stale parent, invalid slot, reward-index alias kontrolü. Fixture actual QuestSystem, actual eventExecutor, GameQuest/GameMainQuest setters ve protobuf notify, parent.save snapshot kaydı; gerçek Mongo DB değildir. Tam panel 6.668 sn, 862 started/success, 0 skip/abort/fail.

## EN

**Status:** paired actual Java deferred execution / quest variable / persistence-boundary proof, not real MongoDB or client relog. Cloud-only, no game resources, user computer/internet, Colab or deployment.

The three regular SET/INC/DEC quest variable handlers mutate the actual parent through its ordinary notification/event methods but omit a post-deferred-action save. The earlier quest transition snapshot can therefore retain the old value. The public restored table contains 34 INC occurrences; the tests read exact actions for 1204210, 1204211, 7210301 and 7210302 from that table. SET and DEC tests are synthetic controls for shared implementation behavior, not claims of a particular authored row.

The narrow shared helper validates inputs and current parent identity, applies unchanged signed math/notifications and saves the updated parent before its appended events are processed. A stale removed/replaced parent is rejected; the existing reward-index alias keeps its own existing receipt behavior. No GameMainQuest or QuestManager edit, no artificial completion, no historical repair or new DB transaction. Original random-open variant is not changed; no corresponding public restored row was available for that path.

Focused 1/7→7/7, exact combined candidate2's previous 855 plus seven new cases 856/862→862/862, 6.668 seconds. Persistence is a recording boundary only.

## Exact evidence

Base `54d4b0954e7067cc64471764bcf438d4699cf172` combined natural/story QA2; official upstream JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`. Original three source blobs match pristine v16.
- Set handler `ee251d468099ba41a16ffecf1205d15893b692d2`, SHA256 `89682bea1ad80db6b022b10b5981af76ab38da464de8392c523c746384b0a07e`.
- Inc handler `0a0eec96d0277c1a8c3c31de73f835bf1e02f73b`, SHA256 `4145fffe6ea4658270e9a466eacfe49d5081d49153e6db5a8daaad1774c76445`.
- Dec handler `f5212e57669abe6f706355a611b7206f45ed4eb5`, SHA256 `d5834721e706ad27e1a4001c5c3c1111f724ea0b28be5f2c1866aa79c87346de`.
- Test `a1005c39dda67ca66037e56563ed71ca7c756b57`, SHA256 `ec665a58146ffd7bf0042d32c5efe14259be95657725552ef0c02c327bcced05`.
- Compiled SHA256: Set `1ee1ec547e9e6cb0c0cd02c8de790f1eedbcfdbf87525b5f4f47f34c0242963f`, Set switch `1a8ba7d48b3617153aef6841bf68c05bf10208e77c1710761bf9f4bc3dc22b92`, Inc `6193a85acfdd3f173f2ab85d7bc0620195ab8d097fbd5f0b2011a25cf9888126`, Dec `4a4015475ba1b2817de7a3164fdfa09eed88c8c2c55835167209a0793bfb6692`.

All four source files byte-exact readback. Compile Java21 using exact QA2 overlay; new JUnit selector `emu.grasscutter.game.quest.exec.DeferredQuestVarReceiptTest` plus prior 855 class/method selectors, with new classes before QA2 overlay. Existing repository-default DungeonDrop.json and config hash `6a3fa609a2268f3b366a926a63eab847474925ab76d6dceafd20ce482a83c532` for shared fixture. No game resource download.
