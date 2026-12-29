# Clean v16 mechanics candidate / Temiz v16 mekanik adayı

TR: 85849c7 temiz PointArray + pending-suite adayına 2f32101 mekanik guard'ın yalnızca tek satırı ve exact testleri, ab0e5f2 native-derived gift/clock testleri taşındı. Kaynak çakışması yok: ChallengeFactory tabanı byte-exact bağımsız adayla aynı. Orijinal davranış korunuyor; eksik challenge konfigürasyonu mevcut kontrollü hata yolu ile reddediliyor. Quest skip/force yok.

Aynı 33 test sınıfı seçicisiyle actual Java21 / official v16 jar / clean118 / PointArray / pending-suite / native replay:
- Guard olmadan 154/156 PASS, 2 eksik satır NPE.
- Guard ile 156/156 PASS, 39 containers, 0 failed/skipped/aborted.
- 3129ms ve 2803ms engine süreleri; performans iddiası değil. Farklı yerel fixture sınıf öncelikleri nedeniyle bu panel önceki 145+4+9 rakamlarının toplamı olarak sunulmaz; aynı bu çalışmadaki iki panel karşılaştırılır.
- Baseline log SHA256 0cb4012e4022384cd0483678832c61388f2676ef029940c5fc84556dda92f5de
- Candidate log SHA256 591c9c76c4ba5aa584560f2e82a62ea023981966c252ca62a28785367b55fe97

Native taşıma/rock/fence diagnostik deneyleri bu adaya eklenmedi; ScriptLib çakışmaları kaynak düzeyinde ayrıca çözülecek. Canlı oyun, user PC, save, Colab ve Gradle full suite kullanılmadı. Eksik satır sentetik, 201309 gerçek escort row15'in eksikliği kanıtlanmadı. Native acceptance bekliyor.

EN: Exact minimal missing-row guard and two test sources ported onto the independently verified clean PointArray/pending suite base. Matched runtime classpath and 33 selectors: 154/156→156/156, only missing metadata NPE controls changed. No experimental rock/fence/escort layers, fabricated scenario progress, deployment, local machine or actual client acceptance. Different fixture class precedence means the panel count is measured independently, not a sum of earlier panels.