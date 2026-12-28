# Ortak maksimum HP durumu: modifier değişiminde sıfır HP korunsun

Temel commit: `2097a0039f31e2f6c64310bd68b6cc60242dc4d3` (7.3.0 geliştirme checkpointi). Kapsam: Columbina C2, Yelan C4, Furina gibi mekaniklerin kullandığı ortak `AbilityMaxHpRatioHelper`. Bu düzeltme **avatar olmayan entity** yolunda; Columbina C2'nin gerçek savaş davranışının doğrulandığı anlamına gelmez.

Helper mevcut HP'nin maksimuma oranını korumayı, iyileştirme veya hasar vermemeyi hedefliyor. Avatar tarafında mevcut HP 0 olduğunda oran 0. Avatar olmayan tarafta ise mevcut HP pozitif olmadığında oran 1 seçiliyordu; eski maksimum geçerli olsa bile. Böylece sıfır HP'li hedefe modifier eklemek veya HP sıfıra düştükten sonra modifier kaldırmak mevcut HP'yi yeniden tam maksimuma çıkarabiliyordu.

Düzeltme: mevcut HP pozitif değilse sıfır oranını koru. Pozitif HP ve geçersiz eski maksimum için önceki davranış aynı. Karaktere özel çarpan, limit veya hasar formülü değiştirilmedi; yapay revive/life-state olayı eklenmedi. Testler sentetik HP ve gerçek public modifier girişleriyle, minimum entity üzerinde, oyun varlığı olmadan.

Regresyonlar:
- Sıfır HP hedefe modifier ekle/kaldır; maksimum değişir, mevcut HP sıfır kalır.
- Canlı hedefte modifier ekle; HP sıfıra ulaşır, modifier kaldırılır, HP sıfır kalır.
- Canlı hedefte oran ekle/kaldır boyunca değişmez (geriye uyumluluk).

**Gerçek JVM RED:** 1/3 geçti; beklenen 2 regresyon başarısız. **GREEN:** 3/3 geçti, atlanan/hata yok. [Sınıf kanıtı ve tekrar çalıştırma komutu](MAX_HP_SHARED_RESULTS.json). Birleşik koşuda ilgisiz hikâye-bölge testi başarısızdı; genel testlerin tamamı geçti iddiası yok. Gerçek oyun testi yok.

İstemci sonrası: normal hedef/modifier için pozitif ve sıfır HP, ölümde gerçek entity yaşam döngüsü; avatar C2 için ayrıca artış/azalış, istatistik hesabı, saha dışı, takım değişimi, teleport/yeniden giriş. Beklenen değerler sentetik sabitlerden değil, yetkili kaynaklardan belirlenmeli.
