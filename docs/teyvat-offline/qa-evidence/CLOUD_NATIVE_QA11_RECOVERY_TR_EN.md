# QA11 cloud reset recovery / bulut sıfırlama sonrası doğrulama
QA11 exact source 7eadd9eccd2756d65b9af0b88a43fc37dd79b2ea; overlay SHA256 33a7a8d4c127f9be147ddbfac366e7ee24a7b866072aaf35f4f99bb0ffc1d04f. Official v16 server SHA63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5, JUnit console6.1.3 SHAe62b96ac475dbcde8599ea905d088f65d90778f86e259b856a49fa5c4ea256ec, actual official mongo7.0.50 binary SHA c8d5b1e6bb8401f33e00e13c782f3e9c024a75e3ea9db742d89f843caed2e37d.

## TR
13 dosya (8 test/runner, 2 yardımcı ve 3 eski rapor) kaynak Git blob ve SHA256 ile geri alındı. Sıfırlama sonrasında hiçbir fixture değiştirilmedi. Gerçek Mongo7 loopback 29018 üzerinde dört farklı boş, test sahibi veri klasörü; sırasıyla her write ve read içinde ayrı JVM ve temiz Mongo stop/restart. **4/4 native sentetik set, 8/8 JUnit fazı, 8/8 owned Mongo exit0, sonunda port boş.** 
- Generic Mongo write/restart/copy: 1/1+1/1, 2202+2292ms. Dört sentetik BSON entity/collection, ayrı DB'ye raw copy eşitliği ve gerçek codec decode.
- Async global quest değişkeni: 1/1+1/1, 3205+2193ms. Gerçek yazıcı drain ve kayıtlı değişken yeni JVM decode.
- Welkin/pity: 1/1+1/1, 1857+2432ms. Ayrı karakter/silah sayaçları, gün ve tekrar kuralları; yalnız sentetik QA gate.
- Earned BP: 1/1+1/1, 1522+2467ms. Sentetik daily/weekly görev, iki earned level, duplicate claim yok, season/anchor/receipt restore; ayrı sentetik başlangıç anchor.
Gerçek kayıt, native client, Mongo8, gerçek banner çekimi veya authored görev, gerçek ödeme, crash/power-loss veya dump-restore kabulü değildir. Kullanıcının PC, internet, Colab kullanılmadı, oyun varlığı indirilmedi, deployment yok. Kaynak-only recovery paketi 26,269 B SHA256 45a8b4a94d6d8d6b90dce6c4a5df1ed315894c25147ca4d3f952c4919034a208, hiçbir DB/raw log/client içermiyor.

## EN
All eight original test/runner files and both helpers, plus three earlier reports, restored from exact Git commits with blob and SHA256 validation; no fixture change. Four real Mongo7 synthetic write/restart/read suites pass on exact QA11 artifact, eight JUnit phases and all eight owned Mongo child processes exit 0, loopback port clear afterward. Independent suite storage and explicit synthetic QA benefit gates. Not native client, real player, paid currency, authored missions, actual wishes, Mongo8, official dump/restore or crash transaction proof. No deployment.

## Evidence SHA256
```json
{
  "mongo": {
    "marker": "NATIVE_SYNTHETIC_WRITE_RESTART_COPY_PASS",
    "logs": {
      "java-write.log": "d22a00c9d7f7dda73e9659033f43547a62ec59ed0361db0fc75c55e877adf6d7",
      "mongod-write.log": "7e840084895c8ded912836c2ebf7e7067b4150f121635b76ec6971c85c175047",
      "java-read.log": "b79a542c2b0d653e50878060ad8b0e46395288e68c168ecfc61dee29e5f92b97",
      "mongod-read.log": "38210a58e38ceda32896b5480021f712d170494ea0ba2c555a61107b6d272c6e"
    }
  },
  "quest": {
    "marker": "NATIVE_SYNTHETIC_ASYNC_QUEST_WRITE_RESTART_PASS",
    "logs": {
      "java-write.log": "f62d3a8f6ad76c598f6ff1c4f20fab2e1373be15230b74c559345483b35bddf7",
      "mongod-write.log": "ed1513c9058f9b6822eb0f8c0dd6189f00bf33248b685aa390521e87c426b7e8",
      "java-read.log": "3d4edddd69c0b4a5bbca5ec4545f43be33652de1ec20daf399627e0b07b9bb51",
      "mongod-read.log": "43cc660a67dd80a6e5b206e47591d5b3285d4f6167cd4bed7ba7eae5c423986e"
    }
  },
  "benefits": {
    "marker": "NATIVE_SYNTHETIC_BENEFITS_RESTART_PASS",
    "logs": {
      "java-write.log": "d053c0585e1f05fbdbe0e4c5f0b147e3a39764695c5bd308e8e9e8e8b4d8bb40",
      "mongod-write.log": "53953e0fd9c1c9cebb1d95b72572fda9079f5d2cc88a56eccbf6c9c43e76be9a",
      "java-read.log": "3273bd71ae91019a4c632dfb4060d84764d4297d95ff6652297b894eea52fea2",
      "mongod-read.log": "df1781a40ff9e5d1e051ecab34fbc17106a543c57ee8e749570844249bb015ad"
    }
  },
  "bp": {
    "marker": "NATIVE_SYNTHETIC_BP_RESTART_PASS",
    "logs": {
      "java-write.log": "91100ce088660f1bac6535d4890b1aaf621dc243a25e2efcac2516bd8de1939e",
      "mongod-write.log": "a36905caa89c1e8b08059ae3a9d168d0e5555b8420815192d2c622a4e93363ac",
      "java-read.log": "b6ddfdd993fe87608f18568e9f4866ae6046205d5240b864b036ac2d8a566432",
      "mongod-read.log": "f8fe20612d6411c726567beac2227793e650eb14831b0455621923ffd7c9967a"
    }
  }
}
```
## Exact recovered source manifest
```json
[
  {
    "path": "src/test/java/emu/grasscutter/database/CloudNativeMongoRoundtripTest.java",
    "ref": "64390cc879250ee912101e7ff7b46751bcc665f0",
    "git_blob": "26f9c1eb29386183ced6767cfb916a1391884f0e",
    "sha256": "465dc92df0a4e439f0cf588a028978d7608f4627e863dc433519d6750e1d4d2f",
    "bytes": 6895
  },
  {
    "path": "src/test/java/emu/grasscutter/database/CloudNativeQuestSaveTest.java",
    "ref": "22fc26191d2666a1e77daa8f4701e773826162ab",
    "git_blob": "66106c656fcaa17ac7590e5990ca941e49164254",
    "sha256": "7208fae2b65cd030c11f7b92c6ba5b8c69188394d4a9c99193072119e75b40f6",
    "bytes": 4845
  },
  {
    "path": "tools/teyvat-offline/run_synthetic_native_mongo.py",
    "ref": "64390cc879250ee912101e7ff7b46751bcc665f0",
    "git_blob": "9dfa76693287ed4ce6c361bd430f1e75e9f3123d",
    "sha256": "45e854626e6bbe2bb6c31d00bd236849f0433c280a72c2b235fee0420eac6c8d",
    "bytes": 2561
  },
  {
    "path": "tools/teyvat-offline/run_synthetic_native_quest.py",
    "ref": "22fc26191d2666a1e77daa8f4701e773826162ab",
    "git_blob": "978fa5da13eee77013751a0b671a5d7c66439bed",
    "sha256": "0c044a47cbe0dcc096a64d2e5b5f02f6b1f82e5743d0c298c07025440f711a01",
    "bytes": 2563
  },
  {
    "path": "src/test/java/emu/grasscutter/game/battlepass/CloudNativeBattlePassSaveTest.java",
    "ref": "a8d886acd4792330b825ae258d6c44f2698b04dd",
    "git_blob": "762e79d67014e601de54c08d37df2d45ec850e37",
    "sha256": "b68173ac50da65edd257257f6ae4421b4313647d8dea287e8e47d45cce722982",
    "bytes": 5109
  },
  {
    "path": "src/test/java/emu/grasscutter/game/player/CloudNativeBenefitsSaveTest.java",
    "ref": "a8d886acd4792330b825ae258d6c44f2698b04dd",
    "git_blob": "1e85aecd7f9a431b837d5054933feff393703dc8",
    "sha256": "872b1186ed9abaad0ad5e276279f8449b1900b9636f20440ccd84a2fdba39d03",
    "bytes": 6203
  },
  {
    "path": "tools/teyvat-offline/run_synthetic_native_benefits.py",
    "ref": "a8d886acd4792330b825ae258d6c44f2698b04dd",
    "git_blob": "738cf6eb349e0cb133d1914f38a0182ab395d535",
    "sha256": "e52286936f2a0010375269d67e408ec3f963142136496d8b7be8e613c2dc7131",
    "bytes": 2560
  },
  {
    "path": "tools/teyvat-offline/run_synthetic_native_bp.py",
    "ref": "a8d886acd4792330b825ae258d6c44f2698b04dd",
    "git_blob": "0c06d06d10cc729a00820873665a839434fbc34e",
    "sha256": "c9b6bd332ba0c7ef34deaa78ae37d14573d8d260105823239173fd8eb8eef80a",
    "bytes": 2560
  },
  {
    "path": "src/test/java/emu/grasscutter/ServerResourceFixture.java",
    "ref": "9a6cbdfa19dbab469126e891cec09d107dcbfaf1",
    "git_blob": "0a2d4ccb02b4936b55a07c91dbad843940660f1b",
    "sha256": "51c18a567233d4296a59228856859b1c47124518953c4aea454f1865a407ecc9",
    "bytes": 1375
  },
  {
    "path": "src/test/java/emu/grasscutter/database/MorphiaDocuments.java",
    "ref": "9a6cbdfa19dbab469126e891cec09d107dcbfaf1",
    "git_blob": "dbe0190f2f55c317d569dd61f1d5acdba0da9bef",
    "sha256": "87c76592ce6f318a384dc3492c2211e2018cf0b0ffddd100469c91167deb3cf6",
    "bytes": 1547
  },
  {
    "path": "docs/teyvat-offline/qa-evidence/CLOUD_NATIVE_GLOBAL_QUEST_SAVE_TR_EN.md",
    "ref": "22fc26191d2666a1e77daa8f4701e773826162ab",
    "git_blob": "f07494fa63b92d3bff02e05a8f4c8fe3cd236abf",
    "sha256": "908ec229701b2ae657944ba47a916cdd94efcfb98c5c468fa4280b9f702a21f8",
    "bytes": 2257
  },
  {
    "path": "docs/teyvat-offline/qa-evidence/CLOUD_NATIVE_MONGO7_ROUNDTRIP_TR_EN.md",
    "ref": "64390cc879250ee912101e7ff7b46751bcc665f0",
    "git_blob": "f8db9b46a06b82f21a275a1977fad1bac0f9d39b",
    "sha256": "35a1268509642bf082705cdb4cd0897efa0eb328fa57eab3d6e8f746039df20c",
    "bytes": 3880
  },
  {
    "path": "docs/teyvat-offline/qa-evidence/CLOUD_NATIVE_NATURAL_BENEFITS_TR_EN.md",
    "ref": "a8d886acd4792330b825ae258d6c44f2698b04dd",
    "git_blob": "68b8d06a91dc725974d7472fe8667b058b9d15e9",
    "sha256": "5efef36d585d02e6688f2618bd4a129bd90fa81a13c8d552af4ccd6c373343fe",
    "bytes": 3088
  }
]
```
