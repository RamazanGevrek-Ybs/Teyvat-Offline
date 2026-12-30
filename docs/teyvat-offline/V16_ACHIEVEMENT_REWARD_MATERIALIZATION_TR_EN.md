# Achievement reward materialization / Başarım ödülü bileşenleri

## Türkçe

Pristine v7.3.0-16 kaynak `277606a80aa9816413410ce2c2fc96864e98065c` ve aynı resmi JAR kullanıldı. RewardData.getAllRewardItems() mevcut authored listeye ayrı scoin/playerExp/hcoin alanlarını ekliyor. Ancak Achievements.takeReward ve takeGoalReward yalnız getRewardItemList() okuyor: karma satırın para/EXP kısmı unutulabilir, yalnız ayrı alanları içeren satır reddedilir. Ayrıca tek başına boş ödül reddedilirken karışık ID isteğinde boş ödül valid başka ödülle birlikte alınmış işaretlenebiliyor.

Aday iki yolu tek özel materialization metodundan geçiriyor: her ödülün mevcut tüm bileşenleri InventoryGrantBuilder aracılığıyla doğrulanır, eksik tanım veya boş tekil sonuçta teslim başlamaz. Mevcut bütün-admission, claim, erişim, retcode ve tekrar engelleri korunuyor. Yeni metaveri/ödül yok; geçmiş alınan haklar yeniden açılmaz. Kurulu gerçek başarı satırlarında bu alanların bulunup bulunmadığı doğrulanmadı.

Aynı JUnit 12 test **7/12→12/12**, 0 atlama; 1,839→1,997 sn. Beş kırmızı: karma para kaybı; yalnız ayrı alanlar içeren goal reddi; iki farklı boş-batch kabulü; eksik ayrı alan tanımında kısmi teslim. Adayda örnek goal 3 Primogem, 7 Mora, 11 EXP tam bir kez teslim edildi. Altı özgün teslim/claim kontrolü ve yeni normal liste kontrolü geçmeye devam etti. Gerçek Inventory kabulü ve virtüel teslim, gerçek Achievements claim durumu, bellekte fixture para/EXP ve save/paket uçları. Mongo, native client, gerçek kaynak satırları/testleri ve full Gradle doğrulanmadı; deploy yok. Mevcut post-admission/persistence atomikliği değişmedi.

## English

The upstream RewardData contract includes standalone scoin/playerExp/hcoin fields through getAllRewardItems, but both individual and category achievement claims only read the explicit list. Mixed rows can lose a component while consuming the claim; scalar-only rows are rejected. An empty reward can also hitchhike in a batch despite being invalid alone. The candidate only shares full authored reward materialization, rejects missing metadata or an empty individual entitlement before inventory admission and preserves existing claim policy/access. No manufactured rewards or historical replay. Actual installed reward rows were not inspected.

Matched JUnit **7/12→12/12**, zero skipped, engine 1.839→1.997 s. Five new reds resolved; six existing controls plus the ordinary list control remain passing. The synthetic scalar-only example delivers exactly 3 Primogems, 7 Mora, 11 adventure EXP once. Actual Inventory admission/virtual delivery and Achievements state; fixture property/EXP/save/packet sinks. No Mongo/native or actual metadata claim, full Gradle or deployment. Post-admission persistence semantics unchanged.

Official JAR SHA256: `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.
Source SHA256: `b9d1fdceb3d06bd8a0150c43c71c24ad5f05516dbb34b1f8d360aca1b2f4ec5b`.
Test SHA256: `a29c973bccb4d7be525dc3ba6e63f0e0055a16d29e536ab788f38b7020ff4068`.
Baseline/candidate log SHA256: `32e3fbb201a881b6999e1c757c93391658ac714aac4fd3b8b32c6db76f609bc1` / `9fa4ce2295460d8ab21fb23d43ab99cbe37a83a6134fa6859472c4b40a38f3e5`.

Java21 compiler with Lombok 1.18.48 (copy original package lombok.config), official fat JAR, JUnit console 6.1.3, compiled ServerResourceFixture. Run the same three classes `AchievementRewardMaterializationTest`, `AchievementRewardDeliveryTest`, `AchievementRewardClaimTest` with/without production overlay preceding JAR.
