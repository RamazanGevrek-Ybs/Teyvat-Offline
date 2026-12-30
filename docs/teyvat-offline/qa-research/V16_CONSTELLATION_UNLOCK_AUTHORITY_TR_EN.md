# V16 — Constellation unlock authority / Takımyıldız ödeme güvenliği

## TR
- Baz: 54d4b0954e7067cc64471764bcf438d4699cf172 (birleşik QA2), Avatar blob 92a53961496c8863be7937064844b790c27b1937.
- Gerçek sunucu yolu: HandlerUnlockAvatarTalentReq → Avatar.unlockConstellation → Inventory.payItem. Mevcut aşama kontrolü ödeme kilidinden önceydi. İki eşzamanlı aynı hedef isteği aynı aşamayı gördüğünde, tek açılan takımyıldız için iki malzeme harcanıyordu.
- Yalnızca ücretli normal oyuncu açma yolunda mevcut Inventory monitörü altında doğrulama, ödeme ve uygulama birleştirildi. Önceki yetenek seviyesi düzeltmesi, skipPayment/GM ve mevcut maliyet miktarı davranışı korunuyor. Herhangi bir yeni ödül, fiyat veya oyun verisi eklenmedi.
- ThreadMXBean ile gerçek envanter monitöründe bekleyen iki gerçek handler; gerçek envanterde 20→18 hatalı, düzeltme sonrası 20→19, tek başarılı yanıt, tek RET_FAIL, tek avatar kayıt çağrısı.
- Sıralı tekrar + sonraki aşama, yanlış sıra ve yetersiz malzeme kontrolleri de geçti.
- Hedefli aynı test: 3/4 → 4/4. Birleşik QA2 855/855 üzerine 4 yeni kontrol: 859/859. Gerçek v16 Java sınıfı derlendi, gerçek protokol handler + envanter kullanıldı. İzole örnek veri kimlikleri; avatar kayıt/istatistik yenileme fixture sınırı.
- Yerel kullanıcı bilgisayarı, gerçek hesap, MongoDB, Colab, istemci veya oyun kaynakları kullanılmadı. Canlı istemci, DB çökme/geri-yükleme ve yeniden giriş doğrulaması yapılmadı. Doğal kabul için ayrı QA hesabında gerçek takımyıldız malzemesiyle tek açma, tekrar isteği/red, çıkış-giriş bakiyesi ve aşama doğrulanmalı. Kalıcı hesaba kurulmadı.

## EN
- Base combined QA2 SHA above, exact original Avatar blob above. A duplicate concurrent normal constellation request could debit twice while enabling one stage because the stage check preceded the inventory monitor. Actual server packet handlers and actual material inventory reproduced 20→18. Serialize eligibility/debit/application under existing monitor for paid owner-backed path only; 20→19, one success, one refusal, one save call. Existing skip-payment branch and costs unchanged.
- Matched baseline 3/4, candidate 4/4, combined regression 859/859. Synthetic metadata and test boundary for stats/save; neither actual client nor MongoDB durability verified. Real-client acceptance pending. No deployment, protected asset retrieval, user PC, Colab, or account changes.
- Overlay SHA256 ee05df46113c603e6ac4a995fa85e325da6a24fdf8ba17e648a66d2dfd4e9213. Updated Avatar blob 6c87795827fd66d76f8ee746be597f44ae6554b3; regression fixture blob cbf1d352ff22a3fa3605861c3fb7bed79c4fe55e.
