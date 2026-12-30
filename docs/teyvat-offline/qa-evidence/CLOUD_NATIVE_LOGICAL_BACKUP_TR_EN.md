# Native logical backup / geri yükleme kanıtı
30 Aralık 2026 04:34 TRT. Gerçek MongoDB 7.0.50, resmi MongoDB Database Tools 100.20.1. Yalnız bulut ve önceden oluşturulmuş, kapanışı doğrulanmış sentetik QA kaynakları; gerçek kullanıcı DB'si veya hesap yok.

Resmi Debian 12 paket indexi: `https://repo.mongodb.org/apt/debian/dists/bookworm/mongodb-org/7.0/main/binary-amd64/Packages.gz`. Tools paket 69,134,372 byte, index SHA256 `3659cc8f0a39b551e079dd86624bd1b9422a32333bcc9f1efd8c2f5eaa83dc91` ile birebir doğrulandı; `mongodump` ve `mongorestore` version100.20.1. Kullanıcı interneti kullanılmadı.

## Türkçe
Dört farklı sentetik QA veritabanı gerçek `mongodump --archive --gzip` ile arşivlendi, benzersiz boş ayrı Mongo ortamına `mongorestore` ile geri yüklendi. 7/7 koleksiyon, 7/7 doküman ve 7/7 mevcut index fingerprint eşleşti (ordered canonical extended BSON SHA256); kaynak dump öncesi/sonrası da aynı. 0 başarısız restore. Kaynaklar normal kapanışlı owned server; hedef başka dizin, alias allowlist ve port guard; her owned süreç temiz exit0. Archive içeriği yalnız sentetik:
- QA8 generic Player, Home, Achievements, Quest dört doküman;
- QA8 gerçek journaled Welkin/pity dokümanı;
- QA8 gerçek earned BP dokümanı;
- QA7 actual async global quest dokümanı.

[Manifest](CLOUD_NATIVE_DUMP_RESTORE_MANIFEST.json) SHA256 `41307b9250a3a6936c38eba9c619aea23d9670cd8a010f386d19604341dbf75c`. 4 gzip archive + manifest özel yedekte 5/5 birebir readback. İlk denemede Java fat-jar logging initialization bağımsız uygulamada 30s timeout oldu ve owned Mongo exit0; minimal logging config ile ikinci tamamlandı. Sadece sentetik DB yollarını kabul eden runner, dört kaynak ve hedef izole. Bu, gerçek Mongo8, bütün gerçek koleksiyonlar, native istemci, power-loss atomicity, full schema migration veya gerçek permanent profile backup wrapper'ın bütün kabulü DEĞİL. Üretim hesabı henüz yaratılmadı.

## English
Official logical dump/restore of four previously owned synthetic Mongo7 databases to a separate fresh instance. Exact canonical data/index fingerprints matched 7 collections/7 docs/7 indexes; each archive and manifest verified on private readback. Source data unchanged by logical dump. No production data or paid services. Real local Mongo8 game data, automatic session-end wrapper, full inventory of game collections, migration and user client acceptance still pending.
