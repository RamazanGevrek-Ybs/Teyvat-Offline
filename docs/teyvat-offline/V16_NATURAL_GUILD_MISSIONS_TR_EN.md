# V16 — Bağımsız Maceracılar Loncası / Independent Adventurers' Guild (TR/EN)

**Durum: aday, kurulu değil / Status: candidate, not deployed.** Base permanent profile: `f27b9f6769d808198a71df1ea378cda5771936e6`; source baseline: `1d231a994471056276f3277542a971ea75efcf83`. Seven existing action source blobs were equal in both bases. Production + login hook commit: `9a58bf31df9efcfa95a1235eea52dba4b5f289d9`. No client/resource package changes, no live account, no test rewards, no local user machine, no Colab and no paid service.

## Türkçe

### Uygulanan
- Özel yeni günlük/haftalık lonca defteri, orijinal hikâye veya dört günlük görev kimliklerine dokunmaz. Yalnız kalıcı profil politikası + açık `TEYVAT_NATURAL_GUILD_ENABLED=1` kapsamına girer; normal QA ve varsayılan profil değişmez. Mongo çalışma ve gerçek istemci QA tamamlanana kadar bayrak kapalı kalmalıdır.
- Başlangıç politikası: AR5+ günlük 8 benzersiz faaliyet; AR12+ haftalık 30 benzersiz faaliyet. Düşman ve materyal noktaları her açık dönemde yeterli olabilir; kalıcı sandık keşfi de sayılır. AR16+ gerçekten ücret ödenmiş üretim, reçineli zindan ve boss ödülü isteğe bağlı ilave ilerleme sağlar. Böylece kilitli içerikleri yapmak zorunlu olmaz.
- Aynı doğal düşman/materyal noktası veya üretim tarifi dönemde bir defa sayılır. Gerçek reçineli yeni koşuların farklı kalıcı işlem kimlikleri sayılır. Günlük ve haftalık aynı faaliyetle ilerleyebilir; her dönem tek ödeme. Sıfırlama UTC+3 04:00, haftalık Pazartesi 04:00. Günlük dönem özeti ve otomatik tamamlanma ödülü mevcut oyun içi sunucu mesaj kanalından; GM komutu veya değiştirilmiş istemci yok. Mesajın 7.3 istemcide görünmesi henüz doğrulanmadı.
- Aday ödüller: günlük 10 Primogem + 80 AR EXP + 1.000 Mora + 1 düşük seviye karakter EXP materyali; haftalık 30 + 250 + 4.000 + 3. Tam haftada en çok 100 Primogem, 810 AR EXP, 11.000 Mora, 10 materyal. Welkin/resmî günlük görevler bu deftere dahil değildir.

### Yetkili olay sınırı
| Kaynak | Kabul edilen kanıt | Bilinçli dışarıda bırakılan |
|---|---|---|
| Normal düşman | Native EntityMonster.onDeath, sunucu HP=0, ölen world-spawn, doğrudan avatar sahibi/host; benzersiz scene:group:config | Script/GM öldürme, hayvan, balık, kimliği belirsiz summon, dinamik/metadata olmayan spawn |
| Toplama | GadgetGatherObject/Point native etkileşim, kabul edilmiş inventory ekleme, authored world-spawn | Sadece istemci istekleri, yerdeki maden drop'u henüz gerçekten alınmamış, belirsiz spawn |
| Üretim | CombineManger native AR kontrolü, gerçekten pozitif materyal maliyeti ve tüm çıktı kabulü | Bedava tarif, başarısız ödeme, bağımsız forge/cooking geliştirmesi |
| Zindan | DomainStatueDropService tamamlanan native ödül receipt'i, resin kullanım açık ve debit dolu | Sahte görev tamamlama, ödeme yok |
| Dünya boss | GadgetChest native ödenen boss çiçeği, tamamlanan receipt | Yalnız boss adı/istemci iddiası |
| Keşif | WorldChestLootHelper normal, authored, kalıcı sandık receipt'i; host dünyası ve confirmed journal | Geçici sandık, arama noktası, teleport otomatik açılması |
| Balıkçılık | Henüz kapalı | FishingManager.endBattle istemciden success enum alıyor; server faz/bait/entitlement doğruluyor ama QTE başarısını bağımsız olarak ispatlamıyor. Ek ödül bağlamak için sıkı kanıt gerekir. |

### Kayıt güvenliği ve sınırlar
`natural_guild_periods` koleksiyonunda şema 1, oyuncu+dönem anahtarı, benzersiz olay dizisi (en fazla 8/30), sayım, sabit hedef ve ödül snapshot, OPEN/RESERVED/DELIVERED kalır. Mongo güncellemeleri tek belge CAS, JOURNALED write concern ve mevcut DatabaseHelper admission barrier. TTL veya eski veriyi silme yok. Backup/restore bütün koleksiyonla birlikte zorunlu. Dönem hedef/ödül değişikliği sessizce değiştirilmez, uyumsuz şema reddedilir. Inventory full admission sonrasında grant öncesi CAS rezervasyon; başarısız admission ödeme almaz, tekrar denenebilir. Belirsiz kesinti sırasında RESERVED kalır, tekrar otomatik ödeme yok. Mevcut inventory materyal kayıtları ayrı asenkron işlemler olduğundan tam çok-belgeli atomiklik iddia edilmiyor; player sanal sayaçları için savePlayerNow çağrılır. RESERVED veya DELIVERED + kayıt uyuşmazlığı otomatik replay değil, yedek üzerinde araştırma gerektirir. Ödül politikası ancak gerçek QA ile açılabilir. 
Sabit saat öncesine dönse bile mevcut dönem kimliği ve ödeme işaretleri durur; sistem saatinin elle geleceğe alınmasına karşı kapsamlı güvenlik yoktur ve test hesabıyla ölçülmelidir.

### Kanıt ve sıradaki zorunlu kabul
- 11 üretim Java dosyası derlendi; resmi v16 fat JAR, Lombok ve aynı permanent policy kullanıldı.
- 16/16 yeni JUnit testi: AR, zaman sınırları, dönemler, kategori ayrımı, aynı olay, kişi izolasyonu, capped ödül, başarısız admission, yeniden giriş, kesinti, paralel CAS-model, opt-in kapalı. Bu testlerde bellek store kullanıldı; Mongo sunucu çalıştırılmadı.
- Eski 99/99 ilgili test aynı upstream compiled runtime'da önce ve sonra geçti (DomainClaimPayment, DomainDropSafety, CombineRequestFailure, GadgetChestBossClaim, GatherInteractHelper, WorldChestAutoCollect, RewardClaimFlow, InventoryRewardAdmission, RewardGrantJournal). İlk denemede 19 data-fixture eksikti; kaynak aynı resmi JAR içinden geçici runtime'a alındığında iki tarafta da 99/99. Bu panel default kapalı davranışı koruyor; yeni canlı ödül entegrasyonunu tek başına doğrulamaz.
- GitHub 12/12 kaynak/test dosyası exact ref üzerinden geri okunup karşılaştırıldı.
- Gerçek Mongo yok. Yayın öncesi izole kopyada server kill, iki eşzamanlı işlem, yeniden giriş, saat değişimi, materyal bag full, ödül öncesi/sonrası crash, DB yazma barrier, restore ve istemci mesaj görünürlüğü ölçülmeli. Aktif doğal hesap/QA kayıtlarına dokunulmadı. Bu ilk katman genel günlük/haftalık hedef; ileride AR/access'e özel döner görev panosu, balıkçılık/cooking/forge ve ilerleme bildirimlerini genişlet.
- Player onLogin hook, `getQuestManager().onActivitiesReady();` ardında tek satırdır; Welkin MoonCard bloklarına dokunmaz.

## English

The candidate is a standalone, opt-in, permanent-profile guild activity ledger. It awards only accepted native actions: authored world-spawn avatar kills and material interactions, paid combines, receipted resin domain/world-boss claims, and permanent native treasure chest claims. It deliberately excludes unverifiable fishing QTE outcomes, uncollected ore drops, synthetic quest completion, forced/script deaths, generic client notifications, and locked/unknown activities. It never changes original story tasks or standard commissions.

Daily AR5/8 points, weekly AR12/30 points; optional additional receipts at AR16. Turkish 04:00 daily reset, Monday 04:00 weekly. Unique authored identities or paid-run receipts; hard event caps. Maximum incremental week: 100 primogems, 810 AR EXP, 11,000 Mora, and 10 low-tier character EXP materials. Native server chat provides login progress and completion; payout is automatic after verified inventory admission and an atomic one-period claim reservation. No slash command, client patch, or real payment.

The Mongo collection is versioned and journaled, contains immutable reward snapshots, and must be included intact in the verified backup and restore. An ambiguous interruption is never auto-replayed; actual multi-document delivery is not claimed transactional, and items still use upstream async persistence. Activation remains off by default pending isolated real-Mongo crash/reload/restore and actual native-client message/payout acceptance tests. Six native action categories are wired; fishing and more tailored/rotating missions remain deferred on purpose.

**Evidence:** all 11 production sources overlay-compiled, 16/16 new policy/model tests passed, 99/99 existing focused tests passed both before and after (initial 19 missing resource fixture failures were resolved using existing jar fixture). 12/12 GitHub files read back exactly. No real Mongo/actual client/login/account test performed, no deployment, no changes to user data. See Turkish section for detailed acceptance boundary. 

SHA256 of core ledger: `add79b1b8391c8524f94aa27a779e993c1a0cad27a42464827e23cceb482aeee`
Mongo adapter: `9eba956b1ec8d080418fb7fd5462da5eb0b8579e62324ee382847452178b369e`
Native integration: `8921e5a813635f4b15a7455c073d15847ef768c9951a729c4d8a8c78e2ab6061`
New test: `d37e5d1bc22d9d4a678137eb1e89ad6478e66d7a6eb9618886bb06dbd7c58925`
