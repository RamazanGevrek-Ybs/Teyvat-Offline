# Native portal map snapshot consistency / Portal harita durum tutarlılığı

30 Dec 2026 — candidate; no real game test, no deployment.

## TR

Mevcut v7.3.0-16 kodunda `HandlerSceneTransToPointReq` native kaynakta başlangıçta açık `type=PORTAL, unlocked=true` noktalarını sıradan waypoint gibi oyuncu tarafından açılmadan kabul eder. Upstream HandlerSceneTransToPointReqPortalTest bu sözleşmeyi sahne3 nokta25 için 7.2 kaynak satırı ile açıklar. Ancak `PacketGetScenePointRsp` aynı noktayı sadece oyuncunun kaydedilmiş unlocked set'inde ya da açık PersonalSceneJumpPoint kapısı olarak varsa unlocked list'e koyar. Dolayısıyla actual v16 C2S/RSP server fixture'da geçerli portal seyahat isteği başarılı olmasına karşın harita snapshot'ı aynı portalı kilitli göstermeye elverişlidir. Gerçek 7.3 istemcisinin snapshot omission gözlemi yok; oyuncuda kesin görünmez/kapalı portal hatası oluştuğu söylenmez. 

Düzeltme dar: ortak `PointData.isInitiallyOpenPortal()` mevcut predicate'ini sender/receiver paylaşır. Harita snapshot'a yalnızca kaynakta başlangıçtan açık ve hedef pozisyonu olan portal uygun olur; mevcut quest force-lock kontrolü her iki tarafta sürer. Quest hide/unhide explicit state ayrı kalır ve gerçek teleport handler hide/lock koşullarını reddeder. Bu düzenleme player unlocked set'i, pending reward, görünürlük save, story gate veya harita unlock mutasyonu yapmaz. Sıradan waypoint, kapalı portal, hedefi olmayan portal ve başka tür noktalar otomatik açılmaz. Kapı davranışı aynen korunur. Gerçek seyahat transferinin sonu TestWorld sınırında kaydedilir; gerçek client/world loader/DB yoktur.

| Ölçüm | Pristine | Candidate |
|---|---:|---:|
| Yeni 10 fixture + upstream 20 portal/door/hidden-waypoint | 27/30 | 30/30 |
| f0e3069 birleşik QA overlay ile aynı panel | 27/30 | 30/30 |

Üç kırmızı gerçek snapshot tutarsızlığı: portalın ilk snapshot'a eksik iletilmesi, force-lock kaldırılınca hâlâ eksik kalması, gerçek HandlerSceneTransToPointReq başarılı cevabı ve snapshot'ın birbirini tutmaması. Diğer negatif kontroller ve eski fixture'lar her iki koşulda geçti. Actual handler kaynaklı başarılı request, bir transfer, kaynak hedef X=1649.37 ve portal ID'si doğrulandı; doğrudan native oyun test edilmiş sayılmaz. İlk yeni fixture denemesinde SceneData eksikliği iki tarafta da transfer reddine neden oldu; fixture metadata düzeltildi, aynı koşullarda yeniden çalıştırıldı. JUnit süreleri pristine703→413 ms, birleşik480→496 ms; oyun performansı değil. 

Gerçek QA: doğal ayrı QA save ile kurulu 7.3 portal metadata eşleşmesini doğrula (oyuncu save veya kaynak değişmeden). Doğal görünür portalın map durumunu ve izinli seyahati, quest ile kilitlenen/gizlenen noktayı, normal waypoint'in elle açılıp yeniden girişte görüntülenmesini ve ödül sayısının değişmemesini test et. Bunlar yapılmadan gerçek oynanış kabulü yok.

## EN

v16's actual teleport receive handler admits a native initially-open PORTAL (existing upstream fixture uses scene 3 point 25 from 7.2 metadata). Its actual scene-point response omitted the same point from unlocked IDs unless it was persisted or an open building door. The candidate shares the existing portal predicate between sender and receiver; response additionally checks a usable authored destination, consistent with admission. It does not change teleport permissions, explicit hide/lock state, persisted unlocks, rewards, or progression. Ordinary and invalid portal controls remain closed, doors and persisted waypoints stay unchanged. Actual decoded packets and the transfer boundary are exercised; no full loader, native client or real DB. Three red cases become green and existing 20 controls pass throughout. Native 7.3 occurrence remains unknown, test fixture is sourced from prior upstream 7.2 row rather than downloaded game data.

## Reproduce

Source base f0e3069b4ec553f39b7fc408d8804449bc922c3f. Changed sources are identical in upstream 277606a and this base (PointData blob 788969225493a330ca79bb91ddf8dbe64b2c1b8b, PacketGetScenePointRsp ff53383ee459925553868695e19ec22834d96198, HandlerSceneTransToPointReq c67953ba4c30a0038e7ad14d2f9d32b26d241be2). Pinned v16 fat JAR SHA256 63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5; f0e3069 overlay SHA256 e36e339a09906c773268d9251659e57e2d9710270bf48567510101a2b8d1a1ae.
Java 21, JUnit 6.1.3, Lombok 1.18.48 processor for PointData. Compile against pinned JAR, candidate classes before runtime; isolated project harness initializes Grasscutter first. Fully provisioned checkout: `./gradlew test --tests '*PortalSnapshotAdmissionTest' --tests '*HandlerSceneTransToPointReqPortalTest' --tests '*PacketGetScenePointRspOpenDoorTest' --tests '*HiddenWaypointVisibilityTest'`. Full Gradle not executed. No user PC, downloads, real save or Colab.
