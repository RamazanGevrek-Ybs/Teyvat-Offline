# Dynamic-group unregister persistence — TR / EN

## TR

**Durum:** Sunucu mekanizması için kaynak/JUnit farkı doğrulandı; gerçek istemci, MongoDB ve oyuncu save'i henüz doğrulanmadı. Sadece bulut, oyun dosyası/istemci indirmesi, kullanıcı PC'si, Colab, kalıcı hesap veya canlı kurulum yok.

- Temiz başlangıç: `2bc2593c3c8448f4b233b9c9047e29c3f2c04590` (v16). İlgili handler blob'u `6b660aa7ddbfcab49f207fe290711779e4d406e7` pristine upstream `277606a80aa9816413410ce2c2fc96864e98065c` ile birebir.
- Kaynaktaki restored_execs_6_5.json dosyasında 165 satır UNREGISTER_DYNAMIC_GROUP içeriyor; örnek gerçek görev kimlikleri 200206, 200209, 300910, 301203. 200206 beginExec'teki grup 133108003 ve bayrak 0 gerçek kaynak satırından; testin parent/child ve ilgisiz grup kimlikleri fixture.
- QuestSystem.triggerExec eylemi eventExecutor'a bırakıyor. GameQuest başlangıç/bitiş kaydını yaptığında grup override değişimi henüz işlenmemiş olabilir. Eski ExecUnregisterDynamicGroup hafızadan kaldırıyor fakat değişen parent için save çağırmıyor; QuestManager.getSceneGroupSuite kayıtlı açık parent'ın override listesini tekrar okuyor.
- Aday yalnızca ExecUnregisterDynamicGroup: eşleşen mevcut parent'a ait kaldırma sonrası değişiklik varsa parent.save; silinmiş/değişmiş parent için kaynak gruba dokunmama, kayıt öncesi yeniden kimlik kontrolü. Mevcut grup kaldırma/argüman grammar/diğer grup kayıtları korunur, tekrarlı eylem yeni yazma yapmaz; null legacy liste güvenli. Eski package-private void helper mevcut derlenmiş test ABI'si için korunmuştur.
- Bu bir transaction veya logout-drain garantisi değildir; gerçek Mongo/async writer, eşzamanlı admin işlemleri ve istemci sahne görünümü ayrıca kabul testi bekler. Eski save'lerden kaybolan override'lar otomatik tamir edilmez; hiçbir görev zorla ilerletilmez.

| JUnit | Önce | Sonra |
|---|---:|---:|
| Yeni async mekanizma | 1/6 | 6/6 |
| Aynı 486 önceki + 6 yeni | 487/492 | 492/492 |

Yeni fixture gerçek QuestSystem.triggerExec, eventExecutor flush, gerçek GameQuest/GameMainQuest ve gerçek QuestManager.getSceneGroupSuite üzerinden çalışır. Scene.unregisterDynamicGroup yalnızca kayıtlı fixture listesinden kaldıran test double; parent.save yalnızca anlık liste görüntüsünü alan test double. Yüklenmiş/yüklenmemiş hedef, yeniden kurulan parent, duplicate, malformed ve stale/replaced parent kontrolleri. İlgili upstream gerçek grup içeriği ya da istemciyle oynanmış kabul yapılmadı. Tam aday 7.122 saniye, 492 started, 492 success, 0 skip/abort/fail.

## EN

**Status:** verified server-source/JUnit differential, not native-client or MongoDB acceptance. Cloud-only, no game assets, user computer, Colab, permanent account or live deployment.

The existing deferred quest executor removes the saved group override in memory but never persists that mutation. Re-entry consumes the stored override for an unfinished parent, allowing stale overrides to reappear. The source contains 165 restored rows with the action; the test uses an actual action group/flag from quest 200206 and synthetic parent/child and unrelated group fixtures. The candidate saves only a modified receipt for the still-owned parent, declines a stale removed/replaced parent, and preserves unrelated records and the existing unload API. It does not add a quest completion, skip, resource replacement or automatic historical repair.

The focused actual Java path improved 1/6 to 6/6, and identical current regression selectors improved 487/492 to 492/492, all previous 486 retained. Persistence is a recording boundary, not actual Mongo durability; native re-entry and write-drain acceptance remain pending.

## Reproduction / hashes

- Production commit: `f1087200243b0bf2eb2766a3fda3937cb1d2787d`.
- Fixture commit: `f3e314541041f331286257c0e3ab67994217666b`.
- Source SHA256: `5c8951d92573721cc3f2dbd6bfa804edddcf25a1d6dafa7677ce10ec1a1a3ffa`.
- Fixture SHA256: `1b5e831485b3f993a1a6d24228495166d0042d2f7f4d3c7e425f29711b01dd65`.
- Compiled candidate class SHA256: `978e070e29536833c0c0b27fd19482a63da71f2eac4012bc6c496a0e459b3362`.
- Compile exact source with Java 21 compiler, pinned existing upstream server JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`, compile fixture with prior candidate3 tests and official JUnit console. Candidate class directory before candidate3 overlay in classpath; no difference other than that directory. Use existing ServerResourceFixture and repository-default DungeonDrop.json for the broad comparison, not a game resource download.
- Focused selector `emu.grasscutter.game.quest.exec.UnregisterGroupReceiptTest`. Broad panel uses candidate3's same complete previous selectors plus this class. Exact source and test were fetched back and compared with local bytes.
