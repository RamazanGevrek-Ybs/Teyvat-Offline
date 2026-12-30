# v16 doğal profil + temiz hikâye QA adayı 6 / natural profile + clean story QA candidate 6

**30 Aralık 2026 04:15 TRT — QA_ONLY.** Kaynak / source: `361c830c75f71339a823f258c0b747e5b1f367ac`, upstream v16 `277606a80aa9816413410ce2c2fc96864e98065c`. Ana dal, kullanıcının bilgisayarı, gerçek istemci ve kayıtları değişmedi.

## Türkçe
* Kule yıldız haritası (7c499114): eski karışık String/int anahtarları aynı odanın yıldızını iki kere sayıyordu. Geçerli 0–3 yıldızlar için en büyük mevcut değer korunur; ödül geçmişi sıfırlanmaz. Gerçek TowerManager ödül fixture'ı 150 yerine 50, sonraki geçerli ödül 100 yalnızca bir kez. 8/15 → 15/15.
* Karakter EXP (e5d28a99): eşzamanlı aynı seviyede üst sınıra ulaşan istekler iki kez kitap/Mora tüketebiliyordu. Envanter otoritesi ve güncel kadro kontrolüyle tek masraf. 4/6 → 6/6.
* El kitabı GM (c2811f2): doğal QA/kalıcı modda dört yazma giriş noktası 403 uygulama cevabıyla reddedilir; salt okunur metadata ve normal QA korunur. 1/5 → 5/5. HTTP taşıma ve gerçek oyuncu henüz doğrulanmadı.
* Soğuk düşman başlangıcı (150d1365): doğru sahne hazır olduğunda mevcut yükleyicinin ertelenmiş girişi çağrılır; eski dünya/ana görev geri çağrısı reddedilir. Birleşik kaynak fixture 950/955 → 955/955.
* Eriyen buz zamanlayıcısı (c18d3232): eski yeniden donma geri çağrısı daha yeni nesneye etki edemiyor. Süre ve ödül değişmedi. 4/5 → 5/5; yaşam döngüsü 28/29 → 29/29. Inazuma taş bulmacasının birebir çözümü olduğu iddia edilmez.

### Tam kaynak ve arşiv
117/117 değişmiş üretim kaynak blobu GitHub ile doğrulandı. Orijinal Java paket hiyerarşisi ve Lombok konfigürasyonu korunarak resmi v16 JAR üstüne deterministik Java 21 derlemesi: 218 sınıf, 191 upstream örtüşmesi, eksik no-args yapıcı 0. Eski düzleştirilmiş overlay'ler kurulum için uygun DEĞİL. Yeni tam arşiv 1.022.370 byte, SHA256 `bdb95d6d37a146ca28f442819f525315baa8a41eae1787e06e6da255382c8a8f`; manifest `e8cd30f18198579159f06d4a02aeacc80604a15e2e3bec87a3ba41d0c14eeb69`. Özel arşiv ve manifest geri indirilerek byte-byte 2/2 doğrulandı.
 
Aynı desteklenen test paneli QA5 967/986 → QA6 986/986; başarısız, atlanan veya yarıda kalan 0. Ayrı eski günlük ödül 1/1, doğal BP 13/13. Gerçek izole MongoDB 7.0.50 üzerinde bu byte-birebir arşivle 4 sentetik doküman yazıldı, server durdurulup yeniden başlatıldı, başka JVM'de okunup ayrı DB'ye kopyalandı: 4/4 eşit, iki sahipli süreç temiz çıkış 0. Player, GameHome, Achievements, GameMainQuest. Bu, hedef Mongo8, gerçek istemci veya gerçek oyuncu hesabı kabulü DEĞİLDİR. Kalıcı hesap oluşturulmadı; aktif banner geleceği gizlidir; sertifikalı Mondstadt günlük havuzu native test bekliyor. 40 eski protokol Offering kontrolü ve iki eksik kaynak kontrolü desteklenen panelden ayrı, çözüldü denilmiyor.

### Log SHA256
Baseline `0eb93ed742895f3a455f8a31013f2edffb0798d21074cfe6dd6cd92f34fdcf32`; candidate `a2317dda183886c72c81201753dacfe14af327fc68ab97a26ce9417ae5c3386f`.
Daily `5845d98c4a32c2b039b086923f6ceca8ba477f17d72e9d8b57d97fede0e4f868`; BP `bc5877a60eb5526e280d13dbb109ce76fbfc0cc60c43d9bbded2f25cd37e235f`.
Mongo write `fea026fd21f543ea1dd72187cc0a19e35f6a85c743deab424d4b6352b5933bce`; read `dd6a0adee2306f6d9cd238a90478c9d46a463c777e05cb7fcf69e1a9294e0302`.

## English
Five limited source fixes address mixed legacy tower stars, duplicate concurrent character upgrade debits, direct handbook GM writes in natural modes, deferred monster loading, and stale ice reset callbacks. Original behavior outside identified authority/lifecycle issues is retained. Matched supported server panel 967/986 → 986/986; separate daily and earned BP controls pass. Full deterministic archive preserves package-specific Lombok settings. An actual isolated Mongo 7 synthetic save/restart/read/copy roundtrip passed on the exact archive, not Mongo8 or native client acceptance. No production deployment, real account, forced quest completion, or new playable-region percentage claimed. Local client tests remain batched in the native acceptance queue.
