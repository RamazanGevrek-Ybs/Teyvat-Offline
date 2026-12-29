# QA-02 — Revival trace parser / Yeniden doğma kayıt ayrıştırıcı
**Status / Durum:** Prototype for offline research, **not deployed**. Branch `experiment/qa-revival-trace-parser-20261229`. No client, server, user computer, save or paid resource touched.

## Türkçe

Amaç: 7.3.0 izole QA sunucusunun **önceden alınmış** ve paket adı dışında içerik içermeyen kayıt kesitinden yeniden doğma sahne el sıkışmasının kanıtını çıkarmak. Ağ bağlantısı veya oyun başlatmaz. Kayıt üzerindeki scope ve provenance CLI kullanıcısının beyanıdır; parser bunları bağımsız doğrulayamaz. Kaynakta correlation ID bulunmadığından bir ID uydurmaz, aynı oturum olduğu yalnız `single-qa-session` olarak açıkça beyan edilen dar gözlem penceresinde varsayılır. Bir sonraki yeniden doğma isteği önceki kapanmadan gelirse iki deneme de FAIL_TRACE olur. Dışarıda kalan scene paketlerini normal teleport olarak varsaymaz; ayrı QA penceresine kırpılmalı, aksi halde UNCORRELATED_SCENE_PACKETS.

### Zorunlu sequence

Kaynak: [7.3.0 PacketOpcodes.java](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/net/packet/PacketOpcodes.java), [gerçek test notları](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/docs/teyvat-offline/PLAYTEST_FIXES_20261229.md).

1. RECV WorldPlayerReviveReq
2. SEND PlayerEnterSceneNotify
3. RECV EnterSceneReadyReq
4. SEND EnterSceneReadyRsp
5. RECV SceneInitFinishReq
6. SEND SceneInitFinishRsp
7. RECV EnterSceneDoneReq
8. SEND EnterSceneDoneRsp
9. RECV PostEnterSceneReq
10. SEND PostEnterSceneRsp

Observed duplicate Done Req/Rsp **pair** may repeat *after* original Done and *before* Post; unpaired, unexpected or out-of-order retries fail closed. Packet names, numeric values and direction must match known source mappings; no guessed unknown revive/drown response opcodes. Optional peer notify does not satisfy a required step. Timestamp retains server literal Z spelling, not wall-clock calibration. Backward/invalid timestamp, malformed relevant packet lines, mismatches, out-of-order/missing steps in a complete stream, uncorrelated required scene traffic and overlap prevent PASS. 30 seconds default is a **provisional QA threshold**, not a measured universal gameplay bound; configurable 1–3600s. Complete observed after deadline or still incomplete after a sufficiently long explicit observation window is FAIL_TRACE. Incomplete log without enough observation time does not prove a failure. EOF cannot prove timeout merely by itself.

- `PASS_SERVER_HANDSHAKE`: all required names, directions, mapped opcodes, order, timing and declared complete scope/provenance; does **not** prove actual graphical scene, controls/physics, death type, HP or save durability.
- `FAIL_TRACE`: contradictory trace, strict full-stream gap or timeout. This is trace-level result; still distinguish logging errors from actual game defects.
- `INCOMPLETE_EVIDENCE`: no attempts, unresolved scope/provenance, filtered excerpt or incomplete observation. No false PASS for filtered input even if all names happen to be present.
- GUI / persistence always NOT_INFERRED, not derived from handshake. Synthetic positive data checks parser logic only, never a live-client success.

### Gerçek çıkarılmış kayıt sonucu

`fixtures/live-sanitized-filtered.log`: earlier read-only packet-name log review's two precisely observed revival windows, with unrelated lines removed and comments added. No payloads or real account/entity IDs. This is **not a complete raw log** and the original grep omitted SceneInitFinishReq/Rsp. The existing playtest narrative mentioned scene init; we do not synthesize lines/timestamps to fill the gap.

| Window / Pencere | Req→PostRsp | Paired Done retry | This parser |
|---|---:|---:|---|
| 14:24:05–14:24:08 (drowning context reported by player) | 3 s | 1 | INCOMPLETE_EVIDENCE, two Init lines absent |
| 14:27:23–14:27:25 (fall context reported by player) | 2 s | 1 | INCOMPLETE_EVIDENCE, two Init lines absent |

Human actual game acceptance already exists separately for these two death paths; this parser doesn't alter that evidence. The excerpt cannot independently certify the whole handshake or infer death type from these packet names.

### Test and reproducibility / Test ve tekrar üretim

Run on a development computer with node 18+ (no npm dependencies, no game/server):
```sh
node tools/qa/revival-trace/revival-trace.test.js
node tools/qa/revival-trace/revival-trace.js --file tools/qa/revival-trace/fixtures/live-sanitized-filtered.log --scope single-qa-session --coverage filtered-excerpt --provenance sanitized-live-excerpt
```
Second command intentionally exits 2, not 0 (incomplete evidence). Exit codes: 0 PASS_SERVER_HANDSHAKE, 1 FAIL_TRACE, 2 INCOMPLETE_EVIDENCE, 3 CLI input error. --observation-end accepts an explicit second-resolution Z timestamp from the same capture; --max-seconds sets the provisional timeout. Full strict mode requires a **complete whitelist** recording with all required step names in the correct single-QA-session window and honest provenance. No need to run this on the laptop yet.

**Measured** 29/29 tests passed in hosted V8 evaluating the exact module sources (shebang skipped, CommonJS fs/console adapter for the fixture). Including full synthetic sequence, missing Init, incomplete Post, timeout, paired/unpaired duplicates, wrong direction and mismatched known opcode, overlap, malformed timestamp/log, unspecified scope/provenance, orphan entries, and CLI `main()` file/output logic. One initial hosted-only CLI test failed because V8 isolate had no console global; corrected harness adapter and reran, all 29 passed. Actual Node process/OS exit code has **not** been invoked in this environment. `evidence/HOSTED_V8_RESULTS.json` is raw result; `evidence/FILTERED_LIVE_RESULTS.json` is parsed excerpt output. The reported V8 wall-clock value is a tiny test harness measurement, not server or game speed.

### Sonraki gate

Full local trace only with user permission, single isolated test server, packet names whitelist including both Init messages, payload logging OFF, no raw save/auth data. Don't change running save, game or current server. If trace is clipped or calibrated clock unknown, report uncertainty. This standalone prototype is a parser, **not** an automation runner, headless transport client or game fix.

## English

QA-02 is a standalone, read-only parser for an already-captured single-session local QA packet-name trace; no network/game actions or invented correlation IDs. It checks expected direction, existing pinned mapping, order, complete required sequence and bounded timing. It tolerates complete paired repeated Done Req/Rsp only in the observed legal location. Overlapping revival starts, malformed events, mismatches, orphaned scene traffic and out-of-order/missing steps fail closed or yield incomplete evidence as appropriate. Filtered excerpts and unclear provenance/scope are never promoted to strict PASS, even if apparent events line up. A declared capture mode isn't cryptographic proof: isolate/crop each capture and retain provenance. The literal timestamps are preserved without calibrating timezone against wall clock.

The archived filtered live excerpt contains 3- and 2-second revive-request-to-post-response windows, one repeated Done pair each. Scene-init request and response were outside the previous log filter, hence both are INCOMPLETE_EVIDENCE; no missing timestamps supplied from the narrative description. User-confirmed live drowning/fall results are separately documented. Synthetic full-handshake parsing is not actual gameplay.

Executed the same 29 tests in hosted V8 using a minimal fixture filesystem/console adapter; all 29 passed after fixing the hosted adapter. A real Node process wasn't launched. Reproduce independently with the above Node commands. No server/client modifications, user PC or live save touched. A future full whitelist capture and explicitly authorized local test must separately verify actual UI, controls, health and persistence. No story content in logs or reports.

## Independent cloud Node verification / Bağımsız bulut Node doğrulaması

After the initial V8 result, the parent reproduced the exact three committed source/fixture files in the Dot cloud CPU environment using Node v24.24.0. All **29/29** tests passed in the actual Node process; filtered excerpt CLI exited **2** as intended. See `evidence/independent-node-tests.txt` and `evidence/independent-live-excerpt.json`. This supplements the original V8 measurement above, not new gameplay. No user PC or client interaction.
