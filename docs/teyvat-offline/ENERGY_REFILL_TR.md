# Burst yeteneği olmayan avatarlar için ortak enerji doldurma güvenliği

Temel commit: `2097a0039f31e2f6c64310bd68b6cc60242dc4d3` (7.3.0 geliştirme checkpointi).

## Kanıt ve düzeltme

Mevcut `BurstlessAvatarEnergyTest`, bazı geçerli trial/Beyond avatarlarında burst ve enerji çubuğu bulunmadığını gösteriyor. Entity ölüm/tüketim yolunu güvenli kılmış. Ancak `EnergyManager.refillActiveEnergy` (görevlerde `ExecAddCurAvatarEnergy` çağırıyor) depot/energy skill kontrolü olmadan erişiyordu. `refillTeamEnergy` yalnız depot var mı diye bakıyor. Burst içermeyen geçerli depot bu yüzden exception üretir; takım doldurma yolu sonraki geçerli üyeye varamaz. Aktif karakterde depot yokluğu da aynı biçimde hata.

Dar kapsamlı düzeltme: aktif entity/avatar/depot/energy skill yoksa işlem yapma ve false döndür (enerji eklenmedi); takım işleminde geçersiz/burst'süz üyeyi atla, kalanlara devam et. Mevcut veri kaynaklı enerji maliyeti, normal dönüş değeri, enerji verimliliği, özel enerji kuralları ve kaynak verileri korunuyor. Testler uydurma oyun enerjisi hesaplamak yerine avatarın enerji yöntemlerine yapılan çağrıları kayıt altına alıyor.

Regresyonlar:
- Aktif burst'süz avatar (depot var, energy skill yok): exception ve enerji ekleme yok, false.
- Aktif avatarın depot'u çözülmemiş: aynı güvenli sonuç.
- Burst'süz üye geçerli üyeden önce: sonraki üye veri kaynaklı miktarı bir kez, aynı sebep/flat ayarıyla alır.
- Aktif normal avatar: veri kaynaklı miktar ve dönüş değeri korunur.

**Gerçek JVM RED:** 1/4 geçti; beklenen 3 regresyon başarısız. **GREEN:** 4/4 geçti, atlanan/hata yok. [Sınıf kanıtı ve tekrar çalıştırma komutu](ENERGY_REFILL_RESULTS.json). Birleşik koşuda ilgisiz hikâye-bölge testi başarısızdı; genel testlerin tamamı geçti iddiası yok. Gerçek oyun testi yok.

## Diğer incelenen yollar ve sınırlar

- `EnergyManager.handleBurstCast / confirmBurstCast`: bekleyen burst doğrulamadan önce harcanmıyor, zaman aşımına uğruyor ve tekrar bastırma var. Takım değişimi sonrası geç/doğrulama ve eşzamanlı paketler gerçek test hipotezi; zaman sabitleri sezgiyle değiştirilmedi.
- `getCastingAvatarEntityForEnergy`: doğrudan veya client-gadget asıl sahibini takım üyesine eşliyor. Saha dışı Columbina E partikülleri için yetkili gerçek paket izi gerekli; görülmeyen gadget sahipliği varsayılmadı.
- `ShareCDHelper`: ortak dalış/absorb cooldown sahne zamanı ve veri kaynaklı charge sayısını kullanıyor. Columbina'nın E/Q cooldown'u için kanıt değil. Sahne geçişi/yeniden yükleme ayrı test edilmeli.
- `DoActionByElementReactionMixin`, `LaumaC1HealHelper`: Lunar Bloom mixin/GV sinyalleri iyileştirmeye bağlanabiliyor. Gerçek reaksiyon ve cooldown doğrulanmadan tetikleme semantiği değiştirilmedi.
- `handleUpdateMoonOvergrowValue`: Dew'ü aynalar ve Lauma helper'ına sinyal verir; SET paketinin harcama, başlangıç, tekrar anlamlarını kaynak tek başına açıklamıyor, bu yüzden spekülatif değişiklik yok.
- `DPSReactionHelper` reaksiyon etiketi üretir, tam hasar denkliği kanıtı değildir.
- Önceki takım-sıfır Dew düzeltmesi korunuyor; bağımsız dal yalnız refill güvenliğini değiştiriyor.

## Gerçek oyun test planı

1. Kısmen boş enerjiyle görev refill: bir kez değişim, sonra cap. Burst'süz trial karakter hata üretmemeli.
2. Normal/özel enerji/burst'süz karışık takım: geçerli üyelerin mevcut refill davranışı devam etsin; takım değişimi/yeniden giriş.
3. Columbina E saha içi/dışı: doğru partikül sahipliği, element/sayı, gerçek olay başına tekrar yok. Q: gerçek başlayan/iptal edilen burst ve geç tekrar; istemci ve sunucu enerji/cooldown'u birlikte.
4. Lunar Bloom, Charged, Crystallize olumlu ve olumsuz kontrol; yalnız DPS etiketi değil gerçek hasar. E/Q/constellation etkileri henüz doğrulanmadı.
