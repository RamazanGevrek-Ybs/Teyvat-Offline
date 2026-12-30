# Weapon ascension authority / Silah yükseltme ödeme güvenliği

**Status:** verified actual server handler and inventory debit with isolated fixture; native client and persistence pending, not deployed.

## TR
Temiz v16 adayında `1d231a994471056276f3277542a971ea75efcf83` ve upstream `277606a80aa9816413410ce2c2fc96864e98065c` InventorySystem aynı kaynak blob `80bf83900d33a2da0bd2d4222eecd422c041f697`. Silah geliştirme/refinement zaten aynı oyuncunun Inventory monitor kilidini tüm işlem boyunca kullanırken promoteWeapon, hedef GUID ve aşama uygunluğunu kilit dışında okuyor, yalnız ödeme sırasında kilide giriyordu. Eşzamanlı iki istekte aynı aşama ücretinin iki kez alınması veya bekleme sırasında envanterden çıkarılmış hedef için ücret/yükseltme mümkün. Tek oyuncuda gerçek istemci tarafından gözlemlendiği iddia edilmez.

Dar düzeltme: native WeaponPromoteReq yolundaki hedef lookup, mevcut/sonraki aşama kontrolü, maliyet, ödeme, yükseltme ve bildirim mevcut Inventory monitorü altında birlikte çalışır. Aynı gider kilidi diğer silah işlemlerinde de kullanıldığı için eski referansın kullanılması engellenir. Ücretler, item verileri, AR, silah seviyesi ve başka sistemler değiştirilmedi. Mongo işlemleri atomik hale gelmiş değildir.

Gerçek HandlerWeaponPromoteReq, gerçek InventorySystem ve gerçek Inventory ödeme/mora prop ile sentetik silah/aşama fixture (yalnız GameItem.save veri tabanı yerine sayılıyor). Gerçek monitor beklemesi ThreadMXBean ile doğrulanır, rastgele sleep ile yarış tahmin edilmez. Eski 2/4 -> aday 4/4. İki çakışan istekte eski 1000->800, tek aşama; aday 1000->900, tek aşama, tek save, tek başarı cevabı. Beklerken hedef envanterden çıkarıldı: eski 1000->900, aday 1000->1000, aşama/saves sıfır. Normal ardışık tekrar ve yetersiz mora eski ve yeni geçer. Gerçek response protobuf alanları doğrulandı. 143/143 mevcut v7.3 odaklı geniş regresyon, resmi v16 JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5` ile overlay compile. Tam Gradle değildir. Silah yükseltme maliyetleri sentetik test verisidir, gerçek 7.3 tabloları hakkında yeni iddia yok.

Native QA: ayrı hesapta max seviyede gerçek silah yükseltme, materyal ve mora gideri, yetersiz kaynak, tekrarlanan UI isteği, ekipman kaydı, ekipli karakter statları, relog ve save/restore. Oyun istemcisi, PC, internet, Colab veya canlı save kullanılmadı. Gerçek DB işlemleri ve native UI doğrulanana kadar tamamlanmış sayılmamalı.

## EN
Weapon enhancement/refinement already hold the inventory monitor; ascension previously looked up the weapon and stage outside it. Two overlapping requests could pay twice for the same promotion, or pay for a weapon removed before payment. The fix encloses lookup, validation, payment, mutation and response under the existing inventory monitor. No costs, resource tables, other systems, or player saves changed; Mongo crash atomicity is out of scope.

Real handler, InventorySystem, actual inventory debit and protobuf response (only DB write is recorded): baseline 2/4 -> candidate 4/4. Verified monitor-block race shows duplicate debit 1000->800 instead of 1000->900; removed-target debit 1000->900 instead of preserving 1000. Ordinary sequential repeat and insufficient funds remain safe. Broad 143/143 selected current protocol fixtures. Native client and real persisted inventory reload remain pending.
