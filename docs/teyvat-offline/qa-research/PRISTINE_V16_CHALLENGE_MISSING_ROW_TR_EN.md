# v7.3.0-16 — Missing dungeon challenge metadata guard (TR/EN)

## TR
- Taban: upstream v7.3.0-16 `277606a80aa9816413410ce2c2fc96864e98065c`; mevcut 118 test katmanı ve pending-suite düzeltmesiyle birlikte de ölçüldü.
- Gerçek hata: ChallengeFactory.getChallenge, bulunmayan DungeonChallengeConfigData satırını dereference ederek NullPointerException üretir. ScriptLib.ActiveChallenge zaten null dönüşü için hata kodu 1 kullanır. Yalnızca bir null kontrolü eklendi; sahte challenge, görev ilerlemesi veya kaynak satırı üretilmedi.
- Bağımsız gerçek Java sınıflarıyla yapay eksik satır: 2/4 -> 4/4. Eksik satır fabrikası ve gerçek Lua giriş noktası artık kontrollü başarısız olur; desteklenmeyen/null tür reddedilir; geçerli SURVIVE gerçek nesneyi doğru ID/süre ile yaratır.
- Birleşik eşleşmiş panel: 123/125 -> 125/125 (32 container, 0 skip). Her iki panel aynı pending-suite düzeltmesini içerir. Baseline 3137 ms, aday 2287 ms; hız ölçümü değildir.
- Inazuma eskort 201309'da gerçek kaynak satırı 15'in eksik olduğu doğrulanmadı; bu düzeltme eskortun kök nedeni olarak değerlendirilmemeli. Gerçek istemci kabulü ve kayıt entegrasyonu bekliyor. Canlı sunucu, PC, kayıtlar ve Colab kullanılmadı.

## EN
The upstream factory blindly dereferences a missing challenge row. It now returns null, allowing the existing Lua failure path to reject the request without creating or completing a challenge. Actual Java fixture tests: 2/4 to 4/4; matched current overlay plus pending-suite fix: 123/125 to 125/125. Unchanged unsupported/null type and valid SURVIVE control. Synthetic absent row is a proven server defect, not proof that the actual escort resource row is missing. No live deploy or client acceptance.

## Evidence
- Source SHA256: `1d92ba95cbea71277ed4a921c015977df22b0dad45e600435763ab0b5052c37a`
- Test SHA256: `cc7bfe16340c6a0f78f11f6b7a6c2668c2b39131afb680fa7aabb331aaa01981`
- Focus baseline log: `a38235c2821d77a52f2af98accaefb7f9abbe47442dc1ddd7eb97e3fb5e0e472`
- Focus candidate log: `007d2a23c8f613dd45074389bbcd951d6f65ce3edd028ed93fe39b04c8ca79ca`
- Combined baseline log: `4faa71070a374c27d2f4dc4bd6628e688989acd6bfc5d19c9dccf7567f19140f`
- Combined candidate log: `367482f25ed37ab4e2e165dc12906366f21233118d41f7b182529984bf7b65ba`
