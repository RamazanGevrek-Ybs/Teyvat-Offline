# Mondstadt ordinary commissions nominated for QA / Mondstadt doğal günlük görev adayları

2026-12-30 • actual installed 7.3 metadata read-only • **SOURCE_CANDIDATES_ONLY; PRODUCTION_CERTIFIED_COUNT=0**. Production policy candidate [5981346](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/commit/5981346045bf7ce15782fcddfae4f5092baaf8e7) remains fail-closed. No game/client/server or database launch, no local writes or raw game script transfer.

## TR

Kurulu `DailyTaskExcelConfigData`, `DailyTaskLevelExcelConfigData`, `DailyTaskRewardExcelConfigData`, `RewardPreviewExcelConfigData`, item ve MonsterExcel tabloları; yalnız Scene3 scene:block:group dosyaları okunarak kaynak eşleşmesi incelendi. Gerçek manager'ın desteklediği type/finishType/pozitif reward ID/kaynak grup kıstasları uygulandı; açık statik Lua tablolarından ilk suite ve monster config listesi parse edildi. Lua çalıştırılmadı, dinamik script güvenliği varsayılmadı.

| Elek | Sonuç |
|---|---:|
| Mondstadt city1 kayıtları | 131 |
| Single-group monster-number combat | 32 |
| Scene block kayıtları ve script'ler mevcut | 32 |
| Block içinde group id kayıt izi | 32 |
| AR12 task reward + bonus payable metadata | 32 |
| İlk suite ve monster config listesi çözümlendi | 32 |
| İlk suite sayısı gereken kill sayısına eşit | 17 |
| Açık tide/death/extra-suite/spawn kodu yok | 17 |
| Deterministik initial suite | 6 |
| Native tamamlanmış/certified | **0** |

Scene3 on-disk declared block count 146. MonsterExcel 3.574 rows; six selected group definitions all map to MONSTER_ORDINARY (23 monsters total, no missing definition). This source-only conservative screen is not a guarantee of combat accessibility, correct position, quest conflicts, native triggers, runtime group loading or reward payout.

### QA sıralaması (teknik ID'ler, hikâye detayı yok)

| Task | Group | Kill/initial config | Group SHA256 |
|---:|---:|---:|---|
| 10500 | 133004253 | 1/1 | `2705c58ff28f031dafab0f93536c3b337450495f8d36d0444d205cae57c57411` |
| 11100 | 133008493 | 1/1 | `0fcf85dcb689fd8037c6420525c7854982a26e3faf37f05bcd8ea079af40dbe4` |
| 10107 | 133003503 | 5/5 | `815498445f4fc0058aba267fe1118648d8ffc7e51f4c6216e56e094743f01a67` |
| 10203 | 133004263 | 5/5 | `51034ab241eadea302195733520629ec806cd405ab6568762d471404e1fe4e12` |
| Backup 10204 | 133004264 | 5/5 | `0a3a1f7d3e5effc4e75975407301cbdf2102ade4348ba73b0c87f436f9ee9761` |
| Backup 10106 | 133002318 | 6/6 | `f2d1670fb9b1b5d6a93b204a6dab220f47397e6b02a1c41ec38f10af8aa34e6f` |

Native QA ayrı hesapta sadece bu dört sealed candidate seçimine ihtiyacı olan test harness ile, kullanıcı hikâye/hesaplarına dokunmadan, AR12 board normal creation. Do not use GM finish. Test each exact group: yaklaşma, uzaklaşma, 1× doğal combat, doğru sayıya ulaşma ve distinct task ödülü. Uzak/wrong-group ölümünün sayılmadığı; aynı entity/claim tekrarının ödeme yaratmadığı; dördüncü görev öncesi/sonrası bonus otomatik ödenmediği; gerçek NPC etkileşimiyle Katheryne normal claim; inventory currency/EXP pre-post; reload aynı board; ertesi gün güvenli yeni board. Gerçek client, server event, authored reward table ve hash ile kanıt saklanmadan permanent allowlist boş kalır. Aday sayısı dört değil altıdır, production certified sıfırdır.

## EN

The actual installed source scan narrows 131 Mondstadt records to 32 matching the ordinary single-group battle task schema, with registered block and group files, payable AR12 task and score metadata. Seventeen have matching first-suite kill counts, six deterministic initially populated groups survive a conservative no-explicit-wave/script filter. Every monster definition in these six is present and marked MONSTER_ORDINARY. These are proposed native QA candidates only; IDs and script hashes above support native reproduction, not actual gameplay or successful reward proof. No raw source asset was transferred. The cloud lacks those exact Lua/monster scripts: actual runtime spawn and associated game mechanics are therefore explicitly pending. 
