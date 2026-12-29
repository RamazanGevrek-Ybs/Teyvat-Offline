# Three successive source-backed worktop steps / Üç ardışık doğal sunucu etkileşimi

29 Dec 2026 19:10 TRT. Stage5f packed candidate ec0f53e (22 classes, SHA256 2bcd01bb5e6d0cd328b17df981fc7d6685ec24d159412d94abdea3f697c01f19) with hardened batch and exact fixture [f762b61](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/f762b61743abf564e09783a9ae7c22f2658d7a88/src/test/java/emu/grasscutter/game/quest/SnezhnayaRepeatedWorktopChain.java), compiled source blob1a3e22ee8f8e5141d081c97f53cba6c53a8ede06. Fresh physical test-only Mongo, loopback, unique account, recording transport, no client/auth. Only initial quest701730 seeded, positions deliberately set (not physical walking); successors actual server admission. Full story not claimed.

| Mechanism | Actual observation |
|---|---|
| Invalid personal scene point0 | No scene/token change |
| Authored scene3 point2207→1163, point3/dungeon1341→scene20373 | Real PersonalSceneJump and PlayerEnterDungeon handlers; destination handshake acknowledged |
| 701730 | Native worktop8081, invalid10113003 did not progress; first correct10113004 finished with Lua progress1 |
| 701727 | Naturally admitted, not prematurely finished/progressed by first action; second identical valid option finished native Lua1 |
| 701735 | Naturally admitted; distinct worktop8125, wrong10113004 did not progress; correct10113005 finished native Lua1 and native option removed |

Actual final log markers: PERSONAL_JUMP_DUNGEON_ENTER_PASS, REPEATED_WORKTOP_CHAIN_PASS 701730 701727 701735, LOGOUT_AND_OWNERSHIP_VERIFIED expectedAccounts=1 expectedPlayers=1 activePlayers=0, exit0. Login/scene recording writes160/62. No manual suite/option state, arbitrary quest completion, client-side plot simulation or native visual/gameplay promise. Thai textmap warning nonfatal. Actual run bounded 3 CPU and Xmx2048, initial available RAM3.7GiB, last observed during active test1.8GiB, CPU86.9°C; after exit RAM3.7GiB, CPU69°C. These are sampled, not peak metrics.

**TR:** Gerçek kaynakta tanımlı kişisel sahne geçişi ve zindan girişinden sonra yalnız ilk görev test için açıldı. Aynı nesnenin iki ardışık seçimi iki ayrı adımı doğru şekilde ilerletti; ilk seçim ikinciyi atlatmadı. Üçüncü farklı nesne yalnız doğru seçimle bitirdi, doğal seçenek silindi. Sunucu mekanikleri doğrulandı, gerçek oyun istemcisinde oynanış veya bütün bölge hikâyesi henüz doğrulanmadı. Çalışan sunucuya dokunulmadı.