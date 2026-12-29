# 03 — Colab Java + Mongo isolated QA / İzole Java ve Mongo QA

**Scope:** synthetic CPU-only, no Genshin assets, user save, PC, Drive mount, or Colab credit usage by the author. Manual notebook only. No actual Colab runtime was run by the author. No remote desktop, SSH, public service, persistent server or anti-idle behavior.

## Türkçe hızlı başlangıç

1. [03_Colab_Java_Mongo_Isolated_QA.ipynb](03_Colab_Java_Mongo_Isolated_QA.ipynb) Colab'a yükle. Runtime türü **CPU / Hardware accelerator=None** ve ücretsiz standart profil. Kod kredi/billing doğrulayamaz. `CONFIRMED_FREE_CPU=True` ancak bu kontrolü yaptıktan sonra.
2. `ALLOW_OFFICIAL_BOOTSTRAP=False` (varsayılan) ile çalıştır: ağ erişimi yok. Java/JDK, Mongo araçları ve PyMongo mevcutsa test; yoksa SKIPPED. Ücretsiz CPU kullanımı onayı, GPU/TPU ortam göstergeleri ve aygıtlar kontrol edilir. İşlem güvence vermez, yalnız yanlışlıkları engellemeyi hedefler.
3. İsteğe bağlı `ALLOW_OFFICIAL_BOOTSTRAP=True`, yalnız x86_64 Ubuntu 22.04 Jammy/24.04 Noble. Resmi MongoDB 8.0 key endpointi ve apt InRelease (gpgv imza doğrulama), imzalı metadata'da exact SHA256 ve boyut, pinli 8.0.12 server .deb (≤40 MiB, installed size ≤220MiB), **yalnız dpkg-deb -x**, sistem servisi veya sudo yok. PyMongo 4.17.0 / dnspython 2.7.0 resmi PyPI release JSON'dan uyumlu tek exact wheel ve SHA256 kontrolü, offline pip --no-index --no-deps temp dizine; uygun wheel yoksa dur. Official TLS host allowlist ve redirect guard, toplam 48 MiB, metadata başına ≤2MiB, download deadline 100s ve socket timeout 10s, paket çıkarma ve pip timeout 25s; timeout/size/unsupported OS/dependency/signature/hash sorunu BLOCKED. Ubuntu'da bu yol henüz denenmedi; mevcut cloud Debian'da opt-in testi sıfır indirmeyle doğru biçimde BLOCKED.
4. Test koşumu sonunda `Teyvat_Cloud_QA_03_*.json` oluşur. Files panelinden indirilir. Bilgisayar veya Drive'a otomatik aktarım yok. 300s notebook watchdog, kendi süreç grubuna SIGINT/TERM/KILL; başkasının sürecine dokunmaz. İş bitince runtime kapatılmalı. Normal Java birkaç saniye, Mongo/opt-in indirme birkaç dakika olabilir; bu Colab performans tahmini, ölçüm değil.

## Teknik test

Java `javac` varsa compile+run; yoksa JDK compiler modülü mevcutsa source-file launcher compile+run. Sınırlı heap 128m, 2 sentetik assert, kesin stdout marker. Mongo varsa yalnız kendi Popen PID sahipliğine ait `127.0.0.1:random-port` TCP listener, /proc fd socket inode ve tam loopback doğrulaması olmadan bağlantı yok. Temp dbpath (2 ayrı fiziksel dizin), 0.25 GB WiredTiger cache, no unix socket ve diagnostic data kapalı. Aynı kaynağa yazma ve yedek dışında giriş yok. CRUD, duplicate unique index reddi, kanonik JSON checkpoint SHA, SIGTERM clean restart persistence, yeni fiziksel instance restore ve data/index hash eşleşmesi. Mevcut native mongodump+mongorestore bulunursa küçük archive+gzip + SHA + namespace rename restore; ikisi yoksa **logical JSON** restore, native backup olarak raporlanmaz. Her instance finally cleanup, fail/forced kill ayrı; temp directory cleanup rapora yazılır. Mongo başarısı, Genshin save migration veya crash atomicity kanıtı değildir.

## Gerçek ölçüm (Dot bulut, Debian 13 x86_64, Python 3.12.16)
- 7/7 test: CPU guard, hash tamper, owned loopback listener inode, SKIPPED eksik Mongo, official URL allowlist, Release index parser, package pin/size.
- Standalone entrypoint gerçek Java 21.0.13.1 source-file compile/run, `JAVA_SYNTHETIC_OK`, **PASS**. javac binary yok. Mongo araçları (mongod, mongosh, dump/restore) ve PyMongo yok: **SKIPPED**, overall **PARTIAL / exit 2**, 1.361s, downloads=0, temp cleanup true. [Result JSON](dot_cloud_result.json).
- Notebook embedded cell ayrıca gerçek cloud testinde çalıştı: Java PASS, Mongo SKIPPED, PARTIAL exit2, 1.027s. JSON syntax ve her code cell AST parse başarılı.
- Opt-in unsupported Debian testi: bootstrap BLOCKED, reason `BOOTSTRAP_REQUIRES_UBUNTU_JAMMY_OR_NOBLE_AMD64`, zero bytes, Java PASS, Mongo SKIPPED. [Result JSON](bootstrap_blocked_result.json).
- **Gerçek Mongo server başlatma/CRUD/restart/restore ve Ubuntu package download doğrulanmadı.** Sadece test path hazır. Colab'da gerçek PASS alınana kadar bu kısmı SKIPPED/UNVERIFIED sayın.

```sh
python3 -m unittest -v
python3 qa_java_mongo.py --confirm-free-cpu --out fresh_report.json
# Optional only with confirmed Ubuntu CPU + explicit bounded download consent:
python3 qa_java_mongo.py --confirm-free-cpu --allow-official-bootstrap --out fresh_bootstrap_report.json
```

SHA256 (cloud exact files):
```
8152ad0e2c841977ae6494472575e21fff665b6550f7ed6ca774f9e376193ad3  qa_java_mongo.py
316eea3332799a57a1580c2c5481e873797760bf18c9787072ced5e1bd77a5a0  test_qa_java_mongo.py
f466e7a817333055f9d751720ba2fb71f75d66231a46f162cb01f7391831d04d  03_Colab_Java_Mongo_Isolated_QA.ipynb
9df4936607527b074de3f750f531e6549f5969c799273f1d8f0445685e12381b  dot_cloud_result.json
17dd3736cdd507104ba980e7baf999c8afec169da85d93d96dca6edaeed6b142  bootstrap_blocked_result.json
```

## English

A self-contained manual Colab notebook, fail-closed standard CPU confirmation, no network by default, no accelerator or billing guarantee. Optional explicitly enabled official dependencies only: documented Ubuntu 22.04/24.04 x86_64, MongoDB 8.0 apt signing key from official TLS endpoint, signed InRelease and SHA256 verified package metadata, pinned version, hard download size budget, bounded deadline, private extraction without service installation or sudo; compatible official PyPI wheel metadata SHA256 verified, offline target install. Actual Ubuntu download has not been exercised; unsupported Debian opt-in refused before any download. No Colab runtime execution by author.

Actual Dot cloud CPU evidence: 7/7 tests, Java source compile/run PASS; Mongo SKIPPED because mongod/PyMongo not installed. Overall PARTIAL, exit 2; notebook's embedded entrypoint independently reproduced the same result. Future Mongo test uses own loopback listener PID/inode, two disposable physical databases, CRUD/unique index, checkpoint hash, clean restart, archive (if tools present) or logical JSON restore and data/index hash. Safe cleanup always attempted; forced cleanup is a failure. No claim of actual Mongo or 7.3 gameplay verification.

Sources (official):
- [Google Colab FAQ](https://research.google.com/colaboratory/faq.html): CPU accelerator None, dynamic free resource limits, restricted remote-control use.
- [MongoDB Community on Ubuntu 8.0](https://www.mongodb.com/docs/v8.0/tutorial/install-mongodb-on-ubuntu/): documented package repository/key and supported distributions.
- [mongod options](https://www.mongodb.com/docs/manual/reference/program/mongod/), [mongodump examples](https://www.mongodb.com/docs/database-tools/mongodump/mongodump-examples/), [mongorestore](https://www.mongodb.com/docs/database-tools/mongorestore/): isolated dbpath, loopback, archive/namespace mechanics.
- [Official PyMongo release](https://pypi.org/project/pymongo/4.17.0/), [dnspython](https://pypi.org/project/dnspython/2.7.0/): version-specific official wheel metadata.
