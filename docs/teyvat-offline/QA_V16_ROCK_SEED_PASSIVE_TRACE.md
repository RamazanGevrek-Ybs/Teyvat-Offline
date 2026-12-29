# Geo seed native trace — passive QA only / yalnız pasif QA

## Türkçe

Bu **düzeltme değil**, mevcut v16 native davranışını tekrar ölçmek için ayrı tanı overlay'idir. Önceki aday 8b248c8'deki iki yönlendirme değişikliği bu pakette **yoktur**. Temel: v16 opt-in QA trace `7e7775abdeeac5a27a67ffff4ecaff9557771004` (pristine JAR `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`). Oyun/DB/istemciye dokunulmadı. Yalnız cloud CPU.

**Neden:** scene20121/dungeon1127/point430/quest1101309 gerçek 1× denemede altın taş görünüşte yeniden oluşuyor ve ilerleme yok. Önceki 5/7→7/7 kaynak sözleşmesi adayında iki ExecuteGadgetLua hedefi düzeliyor; ama gerçek istemcinin doğru action ID ile ability invocation mı, direct request mi yolladığı görülmedi. Önce gözlemle, sonra düzelt. Bu trace hiçbir quest, seed, gadget state, timer, teleport veya paket akışını değiştirmez.

Mevcut QA account/session env kullanılır; ek `TEYVAT_QA_ROCK=1`. Çıktı ayrı `logs/qa-rock-seed-trace.log` dosyası; 0600, yeni dosya, mevcut dosya üzerine yazılmaz, 2 MiB sınır, bounded queue 512, async daemon writer. Mevcut monitor allowlist'ine müdahale edilmez. Varsayılan kapalıdır. Yalnız scene20121 ve 70330017–70330022 tam eşleşen kaynak/alıcı; UID/session koruma mevcut QaEventTrace.enabledFor üzerinden. Ham payload, hesap, token, mesaj, konum, key veya arbitrary string yok. İlgisiz scene/account/gadget yok. Runtime entity ID'leri yalnız bu tanı dosyasında, yerel ve geçicidir; GitHub'a ham oyun logu yüklenmez.

Oyun yeniden açılmadan önce ayrı QA profilinin exact mevcut save ve konumu güvenli kapatma/backup ile korunur. 1× hızla tek taşın kırılması, native pickup/orbit ve yakın receiver'a yaklaşma ayrı aşamalar; 3 alıcının tümü ve ilgili quest progress ancak gerçek native eylemler çıkarsa doğrulanabilir. Uygun aralıkta logları kanıt olarak korele et, önce baseline (davranış değişikliği yok); aynı eylem sonucu actor/target ve callback yolu ile önceki hipotezi sınayın. Gözlem sonrası root cause'a uygun dar değişiklik, tekrar ayrı karşılaştırma. Fake GearStart, quest finish, seed üretme veya teleport ile test tamamlaması yok.

## English

This is a **diagnostic-only overlay** on the existing v16 opt-in native QA branch, not the previous speculative behavioral candidate. Exact gameplay save checkpointing and any installation are handled separately, after the client has closed. The new source adds only observations around existing native calls. It preserves direct handler result, original ability predicates/owner dispatch, and create/destroy semantics. No protocol guesses, forced state, game/client operation or assets.

Run with existing per-run QA UID/session variables and `TEYVAT_QA_ROCK=1`; archive the new private file alongside the original per-run trace before another run. Fresh file required; existing target or I/O error disables diagnostic writer. No modifications to existing monitor or allowlist; read raw new file locally. Only scoped scene and known gadget IDs, no PII/payloads. Private output must remain private.

### Schema (numeric fields, same for TR/EN)

Each row: ISO UTC timestamp, seq (monotonic allocated sequence), kind, scene, fixed v0–v20. Concurrent producers can enqueue in a different order than allocation; compare sequence gaps and timestamps, do not treat as durable causal order. Kind99 is drop count with only v0.

- v0–v8 = source runtime ID, gadget ID, group, config, native client owner runtime ID, native client target runtime ID, state (-1 for none), currently registered flag, linked owner gadget ID currently resolved from scene map (0 unknown/non-gadget).
- v9–v14 = resolved target runtime ID, gadget ID, group, config, state, registered flag.
- v15 = observed team `_HAS_ELEMFORCE_ROCK` float bits; decode with Float.intBitsToFloat; MIN_VALUE absent sentinel. This is observation of server value at the time of event only, not independent possession proof. A value after consumption can be zero.
- v16–v20 = event-specific:
  - kind10 source unresolved, 11 ability unresolved, 12 resolved action lookup (or no action), v16 raw source ID, v17 raw target ID, v18 local action ID, v19 instanced ability ID, v20 instanced modifier ID.
  - kind13 paired with kind12: v16 local ID, v17 action enum ordinal in pinned v16 (or -1 unresolved), v18 raw target ID, v19 known ability code, v20 zero.
  - kind20 ExecuteGadgetLua handler entry: v16 ability code, v17 authored target selection 1 Owner/2 Target/0 other, v18 server-owned chain flag, v19–20 zero.
  - kind21 predicate rejected; v16 ability code.
  - kind22 original owner controller dispatch, v16 ability code, v17–19 exact param1–3, v20 zero. Kind23 callback return v17, v16 ability code. Kind24 owner has no controller, v16 ability code. Note: these are original behavior, not corrected target.
  - kind30 direct request before handling: v16–18 param1–3, v19 raw source ID. Kind31 after actual response: v16 result, v17–19 param1–3, v20 raw source ID.
  - kind40 native create after registration: v16 source ID, v17 data gadget ID, v18 owner runtime ID, v19 target runtime ID. Kind41/42 native destroy before/after with v16 source ID and registered flags.
  - known ability codes: 1 Rock, 2 RockForce_Bullet, 3 Base_Rock, 4 Rock_AbsorbBullet, 5 Element_RockSeed_Controller, 6 RockSeed; 0 other/unresolved. Codes are exact allowlist names in source, arbitrary names not logged.

Limit: invocation with both unknown/unresolved source and unknown/unresolved target is deliberately not logged; direct request with nonexistent source not attributable to known gadget likewise omitted. Native packets arriving on different handlers, client-only actions and server code that never invokes this path can be unobserved. Absence of a trace is not proof a client never acted. Compare the two authorized run logs and inspect logging drops. A source/target admission issue can be investigated without defeating normal state.

### Evidence

Cloud exact v16 JAR + pinned existing QaEventTrace source, newly compiled seven diagnostic classes, no production recompile beyond these class overlays. Three genuine JUnit controls in disabled mode 3/3 (1.782s), enabled mode 3/3 (1.405s); actual private writer file had only the scoped row with mode0600 despite wrong account/scene/gadget controls; no file created when disabled. Previous independent 7-test RockSeedCallbackContractTest run against passive overlay remained **5/7**, both positive callback targets still fail, exit1 (2.026s), same failure set as the pristine baseline. This proves the tested contract wasn't accidentally repaired, not universal behavioral equivalence. No native game verification yet.

Delta archive: `qa-rock-seed-trace-overlay.jar`, 37,495 bytes, SHA256 `1b05f5a2f2667660391e094563694f27ba17fd683adaa13e4bc231a144b27f7d`. ZIP CRC integrity readback passed. Contains AbilityManager + one compiler-generated class, ActionExecuteGadgetLua, 3 handlers (direct/create/destroy), QaRockSeedTrace. Existing QaEventTrace and other 10-file native diagnostics not included; combine with original existing trace overlay, ensure these classes precede pristine JAR. No prior candidate fix inside archive. Source on experiment branch based only on existing diagnostic 7e7775a. Keep this trace separate from behavior candidate 8b248c8.

Repro: compile the six new/modified Java source files plus base QaEventTrace against exact v16 JAR + Lombok 1.18.48 with Java21, compile QaRockSeedTraceTest and existing ServerResourceFixture with JUnit 6.1.3, run in two fresh directories (disabled then with TEYVAT_QA_ROCK=1, TEYVAT_QA_UID=702, synthetic 32-hex TEYVAT_QA_SESSION in isolated test only). For behavior regression add prior RockSeedCallbackContractTest from 8b248c8 (test only, not its candidate source) and verify original two failures. Package compiled classes except base QaEventTrace*. No assets required.

No current game installation, restart, save change or user device usage in this work. Native retest must occur only after user finishes/consents and the exact checkpoint has been saved.
