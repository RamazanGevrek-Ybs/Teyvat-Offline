# GatherPoint pickup world persistence / Toplama noktası kalıcılığı

**30 Dec 2026 — candidate only, no native deployment.** Follow-up of f2c3c5723622286531fd5d886515a90a37228cf9; not a second metadata guard.

## TR

Upstream `GadgetGatherPoint.onInteract` envanter ödülünü ve quest etkileşim credit'ini veriyor; fakat çocuk `GadgetGatherObject.onInteract` içindeki `OpenWorldSpawnHelper.onGathered` kalıcılık yolunu çağırmıyor. Parent'in generic `EntityGadget.onDeath` işlemi script deadEntities kaydı yapabilir ancak item türü + refresh + consumedAt saklayan open_world_spawns yolunu çağırmaz. Dolayısıyla direct parent pickup için gerçek kayda sahip bir oculus veya bitki tüketiminin kalıcı ledger'a kaydedilmediği gösterildi. Upstream OculusIndexTest fixture'ı scene3/group133001801/config1826, parent70500000, point4001001, item107001 ilişkisini belgeliyor. Bu fixture gerçek kaynak indeksinden alınmış mevcut upstream testidir; burada child gadget, refresh ve konum detayları sentetiktir. Gerçek istemcinin parent ya da child paketini kullanma dağılımı bilinmiyor; kullanıcıda belirli oculus'un tekrar doğduğu ileri sürülmüyor.

Dar değişiklik: yalnızca başarılı envanter admission sonrasında, tekrar hasat engeli işaretlenmişken mevcut `OpenWorldSpawnHelper.onGathered(getGadget(), getItemId())` çağrısı. O zaten world-owner, scene, group, config, gadget, item, konum, authored refresh ve consumedAt belirler; domain/dungeon ve eksik identity filtrelerini kendi mevcut yolunda uygular. Ödül miktarı, inventory admission, quest credit, metadata ve başka doğal progression kuralları değiştirilmedi. Bu patch kapsamındaki parent pickup ile child pickup arasındaki native event order bilinmiyor; eşzamanlı parent/child olaylarının tek-grant atomikliği veya DB kesintisinde transaction garantisi iddia edilmez.

Test edilen: exact parent doğrudan interaction ve envanter kabulü, actual OpenWorldSpawnHelper.persistGather Mongo replaceOne çağrısı (recording proxy), doğru belge alanları, tekrar parent çağrısı, envanter reddi ve retry, dungeon/olmayan open-world sınırı, ordinary plant authored refresh, cache eviction sonrasında exact BSON filtreyle okuma, 240 saat eski permanent item'ın hâlâ respawn-blocked olması; komşu config etkilenmez. True Mongo/persisted process restart kullanılmadı; proxy bir belgenin yazılmasını ve okuma filtresi uyumunu gözlemler, cache temizleme process-restart simülasyonudur. 
     
| Panel | Önce | Sonra |
|---|---:|---:|
| Önceki metadata guard + yeni 5 persistence | 9/13 | 13/13 |
| f0e3069 + önceki iki OpenWorld refresh/cooldown düzeltmesi + 27 toplama testi | 23/27 | 27/27 |

5 yeni testin 4'ü önce başarısız; world dışı negatif kontrol önce de geçiyor. Önceki 8 metadata kontrolü her iki koşulda başarılı. JUnit süreleri 515/521 ve 668/949 ms; istemci FPS/gerçek oyun performansı değil.

Native kabul: ayrı QA profilde 1x exact authored parent/child etkileşiminde hangi entity ID isteniyor, envanterin gerçek artışını, oluşan open_world_spawns identity/item/refresh kaydını, sahne çıkış/dönüş ve sunucu yeniden girişinde respawn durumunu ölç. Aynı dünyada daha önce görülen bir oculus, komşu normal bitki ve normal bitki cooldown sonrası dönüş kontrol edilmeli. QA dışı save veya kaynakları değiştirmeden. Gerçek native/DB koşulları bekleniyor; bu patch ile gerçek gameplay tamamlandı denmemeli.

## EN

A successful direct GatherPoint parent interaction grants the item and quest credit but did not take the world cooldown path used by the child GatherObject. Generic gadget death is not the item-aware persisted gather ledger. A source-authored OculusIndexTest identity demonstrates this is a real object category, not evidence of a particular native packet route. The narrow change records the already accepted parent pickup through the same existing server helper, after marking the one-harvest guard, without changing reward or normal quest credit. Tests exercise real server constructors/content, actual world ledger writes and readback through a recording Mongo interface proxy; no true Mongo restart or native client acceptance. Adjacent identity isolation, old permanent item, ordinary authored cooldown, inventory rejection/retry and outside-world negative pass. No claim regarding atomic parent-versus-child simultaneous pickups or failure transactions. Counts above distinguish previous independent fixes; not all code was changed here.

## Reproducibility

Java 21, JUnit standalone 6.1.3, actual v16 jar SHA256 63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5.
Baseline source f2c3c5723622286531fd5d886515a90a37228cf9; prior metadata class SHA-source 0479ec8956a822570a4edf0b9956e07755938c432dca74045f75140aa7ebab02.
Combined f0e3069 overlay SHA256 e36e339a09906c773268d9251659e57e2d9710270bf48567510101a2b8d1a1ae; add already available LocalGatherCooldownMetadata candidate (incorporates GatherRefreshPrecedence).
Compile with java --add-modules jdk.unsupported -m jdk.compiler/com.sun.tools.javac.Main -proc:none; upstream jar, JUnit and test fixture classes. Put candidate classes before runtime; JUnit initialized through project harness/Grasscutter bootstrap. Normal fully provisioned checkout command: `./gradlew test --tests '*GatherPointPersistenceTest' --tests '*GatherPointMetadataGuardTest' --tests '*GatherInteractHelperTest' --tests '*GatherRefreshPrecedenceTest' --tests '*LocalGatherCooldownMetadataTest'`. Full Gradle not executed. No client, local PC, downloads, real Mongo or Colab.
