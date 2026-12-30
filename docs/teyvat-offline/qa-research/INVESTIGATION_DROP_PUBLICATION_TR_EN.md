# Open-world enemy drop publication / Açık dünya düşman ödülü yayın güvenliği

30 Dec 2026 — actual server fixture, no native 7.3 client, no production deployment.

## TR

InvestigationMonsterDropHelper.tryDrop, mevcut open-world material payout (preview kaynaklı eski mekanizma) rolled item listesini scene.addItemEntity ile teker teker yayınlıyordu. Her çağrı gerçek scene registration yapabilir. Sonraki bir kayıt, hazırlık veya packet yayını hata verirse eski catch bütün listeyi host envanterine yeniden ekliyordu; ilk yerde duran pickup da hâlâ mevcut olduğundan aynı ödülün iki kopyası oluşabiliyordu. Gerçek Scene.prepareItemEntities ve scene registry kullanılarak sentetik integer rate 2/1 ve mevcut Mora formülüyle yeniden üretildi: bir pickup gerçekten kaydedildikten sonra publication exception, eski kod 1 tam inventory replay; son item hazırlanırken exception, önceki ground pickups zaten kaydedilmiş + full fallback. Hata enjeksiyonu fixture amaçlıdır, gerçek native sıklığı bilinmiyor.

Dar düzeltme: tüm oluşacak ground item entity'leri Scene.prepareItemEntities ile önceden hazırla ve serialize et. Henüz hiçbir kayıt olmadığında keyfi olmayan mevcut inventory fallback tek kez denenir; kabul edilmediyse tanı, tekrar/yayın yok. Ground publication başladığında Scene.addEntities kısmen kayıt etmiş olabilir; bu belirsiz durumda full batch inventory replay yok, warning var. Bu fail-closed model güvenli şekilde duplicate'i önler, exception durumunda eksik item teslim edilmiş olabilir; rollback, journal, otomatik compensation veya durable crash transaction eklenmedi. Existing Loot/Preview kaynak politika ve drop miktarları değiştirilmedi, sahte reward eklenmedi. Normal koşulda actual Scene registry aynı material adetleri ve level20 Mora bandını üretti.

| Panel | Önce | Sonra |
|---|---:|---:|
| Pristine + 4 yeni actual helper/scene fixture | 1/4 | 4/4 |
| Pristine + geniş 21 test | 16/21 | 19/21 |
| Candidate4 + aynı geniş panel | 16/21 | 19/21 |
| Candidate4 resource-free 19 test | 16/19 | 19/19 |

Geniş panelde her iki koşulda 2 kaynak engeli: NativeDropGraphSafetyTest eksik native-snapshots/DropTableExcelConfigData.json; NativeInteractDropTest spincrystal/search-point authored fixture missing. Bunlar saklandı, başarı gibi raporlanmadı. Hiçbir korunan oyun kaynağı indirilmedi/kopyalanmadı. 19 kaynak-bağımsız panelde 15 önceki probability/count/ground-prepare testleri her iki tarafta başarılı. Gerçek packet teslimi, envanter DB, native client ve intentional failure sahadaki sıklığı test edilmedi. Synthetic Inventory returns admission result; actual Scene registration observes ground items. 

Native QA: izole QA save ile ordinary/elite enemy loot, gerçek pickup ve envanter miktarı; normal combat sonrası tekrar giriş/respawn ve duplicate reward yokluğu. Ağır veya kalıcı game-state bozulması yaratmadan server testinde kontrollü yayın hatası, mevcut log ile kısmi teslim incelemesi. Belirsiz yayın hatasını otomatik ödül grant ile "tamamlanmış" sayma. Preview kaynak politika ayrı mevcut tasarım, bu düzeltmenin kapsamı değildir.

## EN

The existing InvestigationMonsterDropHelper registered rolled ground pickups one item at a time. A later preparation or publication exception fell into a whole-batch inventory replay despite previous items already registered. The candidate prepares and serializes all items first, preserves the existing inventory fallback only before publication, and suppresses blind inventory replay after an ambiguous publication failure. This removes the demonstrated duplicate fallback path, not a guarantee of transactional delivery: some pickup may remain or be absent after a failure and requires reconciliation. Existing material rates/Mora formula and other native/legacy drop behavior are unchanged. The fixture invokes the actual helper, real EntityMonster, Scene.prepareItemEntities and actual scene registration, with deterministic synthetic rates and injected failure, recording inventory admission and packet boundary. No real client, actual Mongo or protected resource snapshots. Original full panel has two unchanged missing-data failures; resource-independent 19 tests all pass after correction. Native acceptance still pending.

## Reproduce

Source blob 8e5f2347096af10d62a8624259f64e3c6343fce3 is identical in pristine 277606a80aa9816413410ce2c2fc96864e98065c, f0e3069 and candidate4 d27293c61438a34e044a384ddc90392761ccab78. Candidate source SHA256 f71ce48452d97ea4f0cbb905ca0bf98481b231a8cd8af55a7c5a16c460a83a3f. Pinned v16 JAR SHA256 63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5; candidate4 overlay SHA256 bc63f60aa98fe7e5c03954633c10782ef5f075ac2bd7856dd900892f5f75e5cf. Java21, JUnit6.1.3. Compile via java --add-modules jdk.unsupported -m jdk.compiler/com.sun.tools.javac.Main -proc:none against pinned server and existing fixtures; candidate classes before runtime. Standard fully provisioned project command: `./gradlew test --tests '*InvestigationDropPublicationTest' --tests '*LootProbabilityTest' --tests '*LootCountNativeFractionTest' --tests '*SceneGroundRewardPreparationTest' --tests '*NativeDropGraphSafetyTest' --tests '*NativeInteractDropTest'`. Full Gradle not run. Cloud-only no user PC/save, downloads, Colab or native client.
