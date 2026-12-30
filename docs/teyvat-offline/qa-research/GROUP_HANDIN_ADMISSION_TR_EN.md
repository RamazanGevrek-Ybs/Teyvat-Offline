# Activated group hand-in admission — TR / EN

## TR

**Durum:** Gerçek Java paket handler'ı ve envanter ödeme yolu üzerinde kaynak düzeyi fark doğrulandı. Gerçek oyuncu/istemci, MongoDB ve kurulu GivingExcel kaynaklarıyla canlı kabul bekliyor. Kullanıcı PC'si/interneti, Colab, oyun dosyası, ücretli hizmet, gerçek hesap veya canlı kurulum kullanılmadı.

Sorun: `QuestManager.tryCompleteGroupItemGiving` kayıtlı (activated) hand-in varsa açık görevin beklediği grupları denetlemiyor. Bu durumda yanlış ama genel GivingData kümesinde yer alan malzeme gerçekten düşülüyor; başarı dönüyor ve activation siliniyor, görev ise bitmiyor. Aday temel hata olan ödeme öncesi grup doğrulamasını uygular; hiçbir görevi doğrudan bitirmez.

**Kritik uyumluluk:** Aktif finish koşuluna sahip olmayan kayıtlar otomatik olarak geçersiz değildir. Orijinal ItemGivingRequestTest bunu açıkça destekliyor; ayrıca kaynakta 48905 ve 48906, giving 5 için sırasıyla group 3/4 ile ITEM_GIVING_FINISHED accept koşulu içeriyor. `restored_accept_conditions.json` ve `talk_deadlock_6_5.json` gerçekten accept-branch mekanizması içeriyor. Bu yüzden aday:
- Kayıtlı hand-in ve açık, belirli finish grupları bulunur, aynı giving kimliği için *herhangi* yüklü authored accept consumer bulunmazsa yalnız beklenen grupları kabul eder.
- Wildcard 0, kayıtlı acceptance-only, yüklü olası accept consumer ve kayıtsız normal akışların mevcut davranışını korur. Herhangi bir consumer bulunması halinde eski davranış bilinçli korunur, tam branch eligibility kanıtı değildir.
- Yanlış grup ödeme ve activation kaldırma öncesinde reddedilir. Doğru retry bir kez çalışır.
- Eski activation kaydı olup normal finish koşulu yoksa geniş ret kuralı eklenmez; evrensel orphan/duplication veya Mongo transaction çözümü değildir.

| Aynı panel | Önce | Sonra |
|---|---:|---:|
| ItemGivingRequestTest (8 eski +4 yeni) | 11/12 | 12/12 |
| Candidate4 önceki 517 +12 | 528/529 | 529/529 |

Tek red testte gözlemlenen gerçek wire retcode 0; yanlış malzeme 3→2; activation kaldırıldı; quest UNFINISHED kaldı. Aday yanlış grup retcode başarısız, her iki stok 3, activation korunur, quest UNFINISHED; doğru retry ve tekrar koruması geçer. Fixture actual HandlerItemGivingReq, protobuf request/response, gerçek QuestManager ve Inventory.payItems ile kontrollü TestInventory.removeItem sayımını kullanır; GameQuest.finish ve DB save sınırları fixture'dır. Kaynak grup ID/nesne fixture yapısı önceki sekiz testten alınmıştır; yeni canlı oyun görevi veya kaynak verisi doğrulanmadı.

## EN

**Status:** paired actual Java packet/validation mechanism, not native client, installed GivingExcel, DB or player acceptance. No user PC, game download, Colab, paid service, real account or deployment.

An existing activation record bypassed the pending group's eligibility preflight. A request for the wrong but generally valid group returned success, took the material (3→2), removed the activation and left the actual objective UNFINISHED. The narrow candidate applies the existing pending-group predicate even with an activation, only if a pending finish group exists and no authored acceptance consumer is found for the giving ID in the loaded quest definitions. Activated acceptance-only and ambiguous branch cases keep the previous behavior. This is deliberate: source acceptance branches 48905/48906 use the same giving ID with different groups. No forced completion or broad stale-record ban is introduced.

With unchanged prior 517 selectors plus the entire original request test including four new controls, the current baseline passed 528/529 and the candidate 529/529, 8.463 seconds, zero skipped/aborted. All eight legacy request cases also pass. Actual Mongo transaction or live client re-entry is not proven.

## Evidence / reproducibility

Base: `d27293c61438a34e044a384ddc90392761ccab78` (candidate4); exact QuestManager blob `dc98c9c630354e080c78a61f67c322f7face2110` from current source; original request-test blob `20c50dca7e5f50334ce173f4131e7d7e6f9f9441`. Production `561251d01142a6643e2879e15609f0dd3a9e330b`, test `d5ed6b81aaf307dcde6fe844507abff53e453a6c`. Exact source and test readback verified.

- Source SHA256 `50c2f5c2ed09efea342dd39ca2588f07e0277978ac9f5499d4b7b905c4c40571`
- Test SHA256 `1bcea9733e8738feb6a90124036a534d8bbf4ebf3d1b96e5e0831dc09c3f52ca`
- Main compiled class SHA256 `70761f758c53709fbf8e15a45efe12c31df215dfbd5ccbee67da3240ef897a1e`

Compile QuestManager with Java21, Lombok pinned and exact candidate4 overlay/classpath; compile existing test with candidate4 fixture dependencies. Run JUnit selector `emu.grasscutter.server.packet.recv.ItemGivingRequestTest` then append to candidate4's identical 517 prior tests. For candidate place new compiled directory before candidate4 overlay. Upstream official JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`. Existing repository default DungeonDrop.json in broad fixture, no external game resources. No native data required.
