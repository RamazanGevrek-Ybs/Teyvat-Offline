# Stage5j: Missing dungeon metadata — safe rejection / Eksik zindan metadatası

## TR
Gerçek izole sunucu testinde 703101 (nokta2325, dungeon1344, scene20378) girişinde SceneScriptIndex blok dosyaları gördüğü için DomainDungeonHelper girişe izin verdi. Ancak ana scene20378.lua kök metadatası yoktu, DungeonData.getStartPosition() null SceneMeta üzerinde config alanına erişirken istisna verdi. Bu gerçek bir sunucu hata yolu; eksik hikâye içeriğini düzeltmiş değiliz. 701519/scene20375 ayrı olarak block yokluğundan güvenli şekilde giriş reddediliyor. Reddetme korumaları kaldırılmadı, kaynak uydurulmadı.

World.transferPlayerToScene, yalnız dungeon girişinde SceneMeta'yı yükleyip metadata/config yoksa world/player durumu değiştirmeden false dönüyor. Var olan metadata için önceki born_pos/born_rot akışı korunuyor; iki ayrı metadata yüklemesi yerine tek yükleme. Mevcut DungeonSystem dönüşü ve PlayerEnterDungeonRsp başarısızlığı aynı kalıyor. Bu dar düzeltme önceki kayıtların bozuk olmasını veya eksik içeriği oynanabilir yapmaz.

Gerçek aday testi: eksik sahneye iki giriş denemesi, her ikisinde cevap paketi var, yeni sahne bildirimi yok; sahne kimliği/token/yükleme durumu/konum değişmedi, görev UNFINISHED. İkinci bağımsız hesapta çalışan dungeon1322 point2025 doğru görev FINISHED, karşıt görev UNFINISHED. Logout sahipliği 1/1/0 ve 2/2/0; exit0. Önceki eksik kök gerçek test exit1, kaynağı d9b3afc raporunda. Native 7.3 istemci kontrolü henüz yok.

## English
The server script index previously admitted scenes with blocks even if root metadata was absent; actual dungeon admission for 20378 threw a null pointer exception. Refuse cleanly before world state transfer, preserving original spawn semantics where metadata exists. This does not reconstruct missing resources or complete the affected story. Repeated real server-handler refusal and a known positive dungeon control passed on isolated MongoDB; the response was recorded by class and absence of scene-entry notice (not a raw client wire capture). No production deployment, no unauthorized files uploaded.

Source c4b52e6 blob92e0557e785e308066e5ddba9bfe40042600cc2b; exact fixture05964aa. Stage5i reported presence patch retained. Compiled World.class and both generated nested classes; packed Stage5j SHA256 075d0ea78bc995279e573eea329beed7d1aed7a1d171386f65e43b20350520df; ZIP integrity passed. 143/143 selected regressions (134 previous,9 additional teleport/scene gates) passed. Original protected backup files SHA256 verified.

Known missing root/block resource constraints stay BLOCKED, toward authored mechanic only. Other DungeonData metadata reader in DomainDungeonHelper is not claimed fixed by this entry guard for an already corrupt historical save; no evidence of such a user save.


20:26 TRT packed Stage5j actual prior reported-presence fixture, fresh physical Mongo27111, both single/batch early reports UNFINISHED with no ack, correct post FINISHED, logout ownership 1/1/0 and 2/2/0, exit0. This confirms the packed combination retained Stage5i controls. Non-live candidate may be promoted; native gameplay and missing resources remain pending.
