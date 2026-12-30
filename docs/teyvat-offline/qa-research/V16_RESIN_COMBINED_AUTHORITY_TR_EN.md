# Resin addition + recharge authority / Reçine ekleme ve doğal dolum güvenliği

**Status:** server-side actual property event and packet fixtures green; not deployed. Native client, save/reload and purchase transaction verification pending.

## TR
Önceki ayrı GAME-01 addResin adayının (`experiment/game-01-resin-add-refresh-20261229`, kaynak blob `e1b9e8b477b5c0c0791808506d3a705c4522a329`) daha eski test doubles sonucu, güncel v16 gerçek Player event fixture ile yeniden araştırıldı. `c37a3311fb3687c12ee7df6186ac45e6fffdb8b1` doğal recharge adayında altı test zaten 6/6; ancak temiz addResin yöntemi aynı hataya sahip: başarısız ayar veya event azaltması sonrasında istenen değer cap'e ulaştıysa gerçek bakiye düşük bile olsa timer sıfırlanıyordu. Eski addResin yönteminden yalnız kanıtlanan iki satırlık kredi doğrulaması (reddedilen write return; gerçek property readback) aynen port edildi; doğal recharge düzeltmesi ve önceki altı test korunuyor.

Gerçek Player.setProperty, PluginManager, PlayerPropertyChangeEvent, ResinManager, ResinChangeNotify protobuf: altı ek test; iptal edilen grant, kısmi grant, normal cap altı, normal cap üstü, event cap üstü, gerçek property range reddi. Temiz upstream 3/12, önceki recharge-only aday 8/12 (addResin 2/6), birleşik 12/12. 151/151 odaklı geniş güncel v7.3 regresyon; resmi v16 JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`. Tam Gradle veya native DB testi değildir. Birleşim tek kaynak sınıfı, genişletilmiş test sınıfı ve bu rapor. Gider politikası, cap değerleri ve hız değiştirilmedi.

Sınır: bu yöntem buy() işleminin primogem ödeme/credit atomikliğini sağlamaz; property event iptali sonrası buy() sayacı veya tüketim ayrı işlem güvenliği araştırması olarak kalır. Native HUD ve gerçek save/restore, doğal cap/regen, fragiles/purchased resin yolunda ayrı QA gerekir. Kullanıcının hesabı, PC, internet, Colab ve ücretli kaynak kullanılmadı.

## EN
The older GAME-01 two-line addResin credit check was revalidated with the real current v16 Player property event path, not test doubles. Added exactly the verified rejected-write early return and actual-balance readback to the already-tested recharge candidate. The earlier six recharge cases remain unchanged; six new addition cases inspect rejected, reduced, ordinary below/above cap, upward adjusted, and real property-range refusal. Pristine 3/12; recharge-only 8/12 (2/6 addition); combined 12/12. Selected current-protocol broader 151/151. No rates/cap/other services changed.

A canceled addResin no longer discards an existing timer, and adjusted additions preserve or stop it according to actual credited balance. This does not make buy() primogem/payment and credit atomic; that is a distinct issue. No game client, production data, save restore, paid service or local device used.
