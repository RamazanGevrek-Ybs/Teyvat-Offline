# Mondstadt strict fresh-prologue run / Katı başlangıç koşusu

29 Dec 2026 16:13 TRT. Separate new synthetic Mongo loopback 27033. Base fat JAR + playtest fix overlay + weather candidate + fixture-provenance branch 57b30b5. Explicit strict targets 31101 (chapter 1001 declared end) and 37303 (first clear-group forced case). No seed/snapshot, no force, no save to original account. 

- Attempt 1: JUnit setup failed before test body: existing ServerResourceFixture missing from classpath. Added baseline test-classes (correct test directory name).
- Attempt 2: test reached report output but missing new working directory build/ led to NoSuchFileException. Fresh DB and created output directory. No gameplay claim from either.
- Attempt 3 **result BLOCKED_FIXTURE**, JUnit exit 1, test duration 18.287 s, journal and report saved. Exactly 57 simulated done; 0 forced, 0 unplayable, 0 seeded, 0 actionErrors, 1 blocked fixture action; 19 waiting, 0 unfinishable. Both explicit targets missing; no client verified. 
- Blocker exact main 306/sub 30602 (chapter 1001 verified join), QUEST_EXEC_GRANT_TRIAL_AVATAR, STORY_PLAYER_LOGIN_PACKETS_NOT_SENT. Previously uncounted async errors now recorded and strict gate fails as intended. Trial grant is not declared successful. No production login-bypass; no evidence of actual client fault. 
- SHA-256 JSON `48bfef347899a2c78976680db5ec973d2536e63454c1a7dc603f7b684eba2d8d`, companion text `8ba4655eef14ce0edb4a6a561b65c4c537e78813195864f28ffdcd75db397ea4`. Raw logs/narrative held locally only, no game assets pushed.
- Next: genuine headless server login fixture feasibility or alternative focused mechanic tests with honest prerequisites; never set the private login-ready flag just to bypass expected behavior. Four clear-group substeps from discovery remain next combat targets but strict run never reached them.
- Test-only integration branch 97b5929 actually compiled four source files against stage4 JAR and existing strict test fixture classes; six selected JUnit tests (snapshot fields/name/guard, strict policy, trial fixture) passed 6/6, duration 836ms. Source blob hashes matched GitHub reads. Real Mongo candidate test separate.

**TR:** Katı yürüyüş ilk bölümde 57 simüle adımdan sonra doğru biçimde durdu; önceki günlükte gizli kalan deneme karakteri engeli (30602) artık açıkça sayılıyor. Gerçek istemci oturumu başlamadığı için yanlış başarı üretilmedi. Bu durum oyun hatasının kanıtı değildir; doğrulanabilir oturum veya ayrı savaş testi ile ilerliyoruz. Yedekler ve oyun istemcisi değişmedi.
