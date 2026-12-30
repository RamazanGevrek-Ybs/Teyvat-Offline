# Environmental chest seal: one attack, one processing / Çevresel sandık mührü: bir saldırı, bir işlem

**QA_ONLY_NOT_DEPLOYED — gerçek istemci kabulü bekliyor / native client acceptance pending.**

## TR

- Kaynak: upstream v7.3.0-16 `277606a80aa9816413410ce2c2fc96864e98065c`; exact QA8 `6d0dea1575014113fbab83c013a2010fb40e3876`. `OreMiningHelper.java` iki kaynakta aynı Git blobu `596599ddf78c4e78efc78d270b0ea4a21f3b6d97`; QA8'de `Scene.handleAttack` önce bu helper'ı çağırır, mevcut sandık koşulunda EnvironmentalSealHelper'a ikinci kez gider.
- Gerçek hata: 600 HP'li prosedürel bramble mührüne 100 Fire saldırısı, aynı saldırıda iki kez EnvironmentalSealHelper çalıştığından 400 HP bırakıyor (500 beklenir). Water gibi uyumsuz element, seal helper tarafından reddedilse bile sonraki mining clamp/prepareOre yoluyla sandığın görünen HP'sini 600→100 ve lock durumunu değiştiriyor; en son Scene sandığa hasarı reddediyor. Sentetik UnknownField üzerinden mevcut defense remap yolunda aynı çift tüketim ortaya çıktı. Gerçek paket alan numarası tahmin edilmedi.
- Aday, mevcut defense ID çözme/remap sonrasında, Scene'in kullandığı aynı chest koşulu (`GadgetChest` content veya `EntityType.Chest`) geçerliyse sonucu hemen döndürür. Scene'in mevcut tek seal işlemi otoritedir; `EntityGadget.damage` doğrudan yolu değişmedi. Nonchest flora, wall, ore ve diğer hasar davranışları aynı kaynak yolunda kalır. Mührün element kuralı, HP miktarı, minimum hasarı veya gerçek sandık/canlı ödülü değiştirilmedi; otomatik açma, sahne sinyali taklidi, görev tamamlatma, save değişikliği yok.
- Gerçek QA8 `Scene.handleAttack` + gerçek `OreMiningHelper`, `EnvironmentalSealHelper`, gerçek EntityGadget ve updateState, HP/lock/registry, paket ve script event sınır kayıtları. Prosedürel metadata. Fire 100→500, altı eşit hit sonunda 0 state+korunan sandık; beşinci hitte hâlâ sealed, Water 600 HP ve lock korur; direct damage tek tüketim, normal chest, mevcut frozen/rock element geçişleri ve nonchest ore clamp kontrolü geçti. Scene/HP ve state olayları kaydedildi; sandık açma/ödül gerçek istemci üzerinden çalıştırılmadı.
- Odak **3/7→7/7**; aynı 7 + değişmeden `GatherInteractHelperTest`, `ChestConsumptionPersistenceTest`, `ChestTypeResolverTest`, `WorldChestGradeTest` **19/23→23/23**, 0 skip. Dört kırmızı mührün iki kez yanması, altı hit, uyumsuz element ve remap. Sentetik nonchest ore clamp yine 100/6+0.01, HP100, unlocked.
- Bu gerçek kaynak hatasıdır; 7.3'ün bir gerçek harita sandığı, Liyue taş/seed bulmacası veya Inazuma balonunun asıl sebebi değildir. Native visual/interaction/loot, authored Lua, DB, eşzamanlı saldırılar ve nonchest wall çift işleme ihtimali bu adayda doğrulanmadı/düzeltilmedi. Var olan fallback hasar kuralları başka bir asıl oyun değerini temsil ettiği iddia edilmez. Kullanıcı PC, Colab, yeni oyun varlığı, ücretli servis veya gerçek kayıt kullanılmadı.

## EN

Matching upstream v16 and QA8 source shows two seal updates for one chest attack: the defense remap/mining pre-processor invokes EnvironmentalSealHelper, then the actual Scene chest branch invokes it again. A 100 Fire hit on the procedural 600 HP bramble fixture left 400 rather than 500; a wrong Water hit entered mining preparation and reset visible HP to 100 despite Scene rejecting chest damage. Remapped defense ID showed the same duplicate burn.

The narrow fix returns the original or remapped attack result before mining/seal pre-processing for the same chest classification used by Scene. Existing Scene chest handling remains the single authority. Direct EntityGadget.damage stays unchanged; all non-chest mining/elemental flora/wall paths retained. No altered damage constants, element rule, loot, forced state, quest completion or save mutation.

Actual QA8 attack entry, real entity/HP/lock, real state transitions, existing registration, recorded packets/events. Procedural metadata and synthetic unknown field, not a guessed protocol ID. Six proper 100-point hits open existing seal state instead of three; after five remains sealed, unsupported Water leaves lock/HP unchanged, chest stays present. Existing normal/frozen/rock/direct damage and nonchest ore clamp controls pass. **3/7→7/7** focused; **19/23→23/23** expanded, zero skips. No native resources, client, loot claim, actual quest state, concurrent attacks, or wall double-processing test. This is not the exact stone/seed or escort root cause.

## Reproduce

```sh
./gradlew test --tests emu.grasscutter.game.entity.gadget.ChestSealSingleHitTest --tests emu.grasscutter.game.entity.gadget.GatherInteractHelperTest --tests emu.grasscutter.game.entity.gadget.ChestConsumptionPersistenceTest --tests emu.grasscutter.game.entity.gadget.chest.ChestTypeResolverTest --tests emu.grasscutter.game.entity.gadget.chest.WorldChestGradeTest
```

Actual execution: Java21 compiler module, JUnit6.1.3 standalone, upstream fat JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`, matched QA8 clean rebuilt overlay SHA256 `ed6baab51f7f59deda88339c72d3ac4e30f7b2b7f072c4022a1bbb09c7706377`. Same test binaries and classpath, prepending only candidate class directory in green. Empty scratch game resource folders; no full Gradle or native test claimed. Source SHA256 `0836366d9786cd73ba9f051281461d4c050fea33f5dbd03d86b6e4a77b5320e6`.
