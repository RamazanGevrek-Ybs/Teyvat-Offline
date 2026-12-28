# Upstream değişiklik denetimi — 28 Aralık 2026 13:36 UTC

## Sürüm ve commit

- Upstream: [propanisen/Grasscutter](https://github.com/propanisen/Grasscutter).
- Main HEAD: [d39e7352260b8962eec408096401da895a0aa840](https://github.com/propanisen/Grasscutter/commit/d39e7352260b8962eec408096401da895a0aa840), commit tarihi 27 Aralık 2026 16:07:58 UTC. Konu: Kart masasında telefonlara autoplay script gönderilmemesi ve üretilmiş protokol güncellemesi.
- [GitHub compare](https://github.com/propanisen/Grasscutter/compare/d39e7352260b8962eec408096401da895a0aa840...main): **identical**, ileri 0, geri 0, değişen dosya 0, eklenen/silinen satır 0. Bulut `git ls-remote` ile main ve tag bağımsız doğrulandı.
- GitHub Releases API'den son yayımlanan [v7.3.0-15](https://github.com/propanisen/Grasscutter/releases/tag/v7.3.0-15), yayın tarihi 27 Aralık 2026 16:16:35 UTC; tag aynı commit'i gösteriyor. Görülen 7.3.0 tag'leri -13 (27f78c8f), -14 (36252376), -15 (d39e7352). Daha yeni 7.3 tag yok.
- Kendi fork [main](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/main) de aynı sabit upstream commit ile identical. Ana dal değiştirilmedi.

Bu referanstan sonra upstream'de cherry-pick/merge/rebase edilecek yeni commit bulunmadı. Upstream değişen dosya kümesi boş olduğundan yeni çakışma yok. Mevcut [entegrasyon adayı](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/integration-candidate-20261228), aynı base'e göre 1 commit, 15 değişen yol (6 production, 9 test), +431/-87 satır içeriyordu: Columbina takım/predicate, hikâye bölüm sınırı, investigation kill cooldown kayıt yönetimi, fallback spawn rezervasyonu, günlük stale-state ve önceki protokol test portları. Upstream farkı sıfır diye bu dal main veya orijinal projeyle otomatik birleştirilmeyecek; ayrı davranış testleri gerekiyor.

## Upstream issue durumu (4 toplam, 1 açık)

| Issue | Durum | Geliştiricinin son ilgili sonucu (bizim doğrulamamız değil) |
|---|---|---|
| [#1](https://github.com/propanisen/Grasscutter/issues/1) | Kapalı | v7.3.0-11 çift yetenek summon/hit olayını kaldırdı; Yaoyao Burst summon ömrü ve Zhongli C6 iyileştirme düzeltildi. Yanfei C6 tekrar üretilemedi. |
| [#2](https://github.com/propanisen/Grasscutter/issues/2) | Kapalı | v7.3.0-12 Aino/Collei Burst nesneleri, Cryo Traveler C6 talent ve HP döngüsü nedeniyle donma düzeltmeleri. Iansan normal düşmana karşı çalışmış; Sucrose eski 60 FPS vakasında çalışmış, fakat #4'e bakılmalı. |
| [#3](https://github.com/propanisen/Grasscutter/issues/3) | Kapalı | v7.3.0-14 tek seferlik domain ödülü, önceki tamamlamaların login'de ödenmesi, Temple of Lion donma sayısı challenge ve bütün grup ölünce tamamlanma düzeltmeleri. Geliştirici 33/36 domainin yeterli tamamlama verisi olduğunu söylüyor; 4061,4063,4064 challenge başlatma verisi eksik. Birçoğu oynanıp test edilmemiş. |
| [#4](https://github.com/propanisen/Grasscutter/issues/4) | Açık | [Geliştiricinin 27 Aralık yorumu](https://github.com/propanisen/Grasscutter/issues/4#issuecomment-8124783894): v7.3.0-15 Kinich gösterge tekrarı, Yae Miko Sakura seviye artışı (3 test edilmiş; C6 seviye 4 henüz test edilmemiş), Alhaitham Burst hit dizisi (60 FPS doğrulanmış; yüksek FPS bekliyor). FPS unlocker ile Sucrose ilk vuruş sorunu açık, 60 FPS çalışıyor. |

### Örtüşme ve kararlar

- #1 yetenek savaş summon kopyalanmasıdır, bizim dünya fallback spawn rezervasyonu değildir. Upstream'in mevcut savaş düzeltmesini sırf konu adı benzer diye yeniden uygulama.
- #3 domain ilk tamamlama ödülü ve challenge routing'dir. Investigation timer, daily, story boundary ve save güvenliği çalışmalarımız tamamlanan bu mekanikleri tekrar yapmamalı/bypass etmemeli. Verisi eksik challenge engelli kalmalı; görev atlama veya bedava ödül verilmemeli, izinsiz kaynak edinilmemeli.
- #4'ün düzeltmesi referans commit'imizde zaten var. Columbina efektif takım çözümümüz geç gelen savaş değeri senkron düzeltmesinin alternatifi değil. Sucrose yüksek FPS vakasında henüz test edilmeden yeni zamanlama ayarı yapılmamalı.
- Eski 7.2 test fixture'ları veya üretilmiş protokolleri toplu biçimde merge etme. 7.3 kaynakla eşleşen test portları hedefli gerçek Java koşusunda geçmeli. Belirsiz WorldPlayerReviveRsp negatif opcode ve Mail kimliği adayları bekler.
- Dış resource pack ayrı önkoşuldur; izinsiz kaynak indirilmemeli/dağıtılmamalı. Kaynak kod testi gerçek oynanış başarısı değildir.

Upstream senkronizasyon önerisi: **v7.3.0-15 sabit kalsın**, deney dalları ayrı korunsun. İstemciyle gerçek testten önce veya yeni upstream commit görüldüğünde compare yeniden çalıştırılsın. Dosya örtüşmeleri yine incelenmeli, otomatik merge/PR yapılmamalı. Bu rapor bir zaman noktasındaki gözlemdir.
