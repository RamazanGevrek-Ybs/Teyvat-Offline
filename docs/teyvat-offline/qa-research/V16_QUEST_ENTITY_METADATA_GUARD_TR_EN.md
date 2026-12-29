# Quest entity metadata guard (TR/EN)

## TR
Orijinal v7.3.0-16 QuestCreateEntityReq ve QuestDestroyEntityReq handler'ları olmayan sahne veya gadget/item/monster metadata ile çağrılırsa NullPointerException atıp mevcut hata cevabı yoluna ulaşmıyor. Görevler tarafından kullanılan ortak entity mekanizması. Bu hata **sentetik eksik satır ve gerçek handler** ile kanıtlandı; herhangi belirli oyuncu takılmasıyla ilişkilendirilmedi.

Çözüm: create handler sahne yoksa mevcut -1/RET_FAIL cevabını döndürür. Eksik gadget (veya type), item veya monster metadata geçerli entity oluşturmaz; var olan failure response kullanılır. Destroy handler olmayan sahneyi olmayan entity gibi işler. Protokol opcode/alanları, geçerli entity davranışı, NPC mevcut unsupported davranışı ve quest progression değişmedi.

**Gerçek Java21 JUnit, upstream resmi JAR + synthetic metadata fixture**:
- Odaklı eşleşen test 3/8→8/8, 5 önceki NPE giderildi. Kurulu geçerli item metadata ile olmayan scene ayrı kontrol; var olan scene'de olmayan gadget/item/monster ayrı ayrı; olmayan scene destroy; NPC unsupported ve unknown entity fail aynı; actual Scene'de valid item create, lookup, destroy, repeated destroy (RET_FAIL) kontrolü iki sürümde PASS.
- Temiz 9766cb6 üzerine aynı 34 selector, 40 containers: **159/164→164/164**, 0 fail/skip/abort. Baseline 4055ms, candidate 3502ms; hız karşılaştırması iddiası değil. Actual serialized protobuf request/response; session send is recording boundary, client/DB/net transport not used.
- No real user resource pack, client, save, local PC, Colab or deployment. No forced/simulated quest completion. This change is independently reversible; full Gradle and real gameplay acceptance pending.

## EN
The two original network handlers dereference missing scene or entity metadata before their existing failure response. The candidate rejects absent data with the same RET_FAIL response and no new entity. No protocol mapping, reward, progress, or valid entity semantics changed. Actual Java handlers with serialized requests validated 3/8 to 8/8 and clean matched panel 159/164 to 164/164. Absent resources are synthetic, not measured in the user's live game; no native or production deployment claim.

### Evidence
- Base: clean 9766cb65308e438502a4f640a2cb8f6edecf8251, both handler source blobs exact upstream.
- Create source SHA256: 86990906acbb1926684f975a4b42e6bbdeb8665712f2c44e88dcb567456af61f
- Destroy source SHA256: 0410d3f75c5ba2c46b6a39b657a2eb61d53bcbbce83acf77478200eaa8ab8b7b
- Test source SHA256: bc82512e5ddc1f11f258a168926825984881dacf6852e35aaec657fe7351a68f
- Focus base: 538e7d5d59e45f700da474c6b893599d23d3ebcd08f6bc4bea353628d3aafb39
- Focus candidate: 7b5844d6daf1bdc194fe35c34c2a3de1939d6c33ca130091191d0a2bd59e42ed
- Combined base: 3f124fdfaf6d716633475f4b4efdd02fcc8a41d895e2cd6d62c5a39f407d68ee
- Combined candidate: c3f02892b2431e299f97aedd8987df3fb713edd054467b4e9d229bb70fe03246

### Packaged check / Paket doğrulaması
29 unique class-only entries, 2 expected EntityGadget overrides, ZIP CRC and each selected class byte exact. 210,269 bytes SHA256 8b9b5ad6810a0f133e3053d962c83742bdde31bcc3738af0093e7aeee3a1fb72. Single overlay+official v16 rerun 164/164; 40 containers zero skip/fail. Log SHA256 e9f5dc8ae86a77716b25936c5e5257eb2c5f3e802d3ac6ffd7b6a35cf8a94515. Artifact retained privately; clean source+manifest public, no deployment, native pending. Rock QA overlay + two entity handler classes 178/178 tested separately, not bundled here. 
