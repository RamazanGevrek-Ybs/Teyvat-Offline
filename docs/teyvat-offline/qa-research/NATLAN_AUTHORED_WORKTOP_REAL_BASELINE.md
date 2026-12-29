# Natlan — authored worktop initial options / Yerel çalışma masası başlangıç seçenekleri
29 Dec 18:06 TRT. Stage5d packed actual server scene fixture, no native client or natural story claim. Seed only 500106 and fixture movement, use real Scene.checkGroups nearby loader, actual entity and actual HandlerSelectWorktopOptionReq. No fake option or quest event.

Actual baseline 0/1: scene20227 group220227001 actual worktop entity config1028 exists, type Worktop; source literal worktop_config.init_options contains1194, but actual GadgetWorktop options do not. Assertion fails before selecting. Source SceneGadget has no worktop_config field and GadgetWorktop constructor doesn't load authored options; script's event requires option1194, so the real handler cannot accept it. Generic candidate pending; cannot use invented option injection.

Source metadata: 509 literal init_options config occurrences, 502 simple positive nonempty lists across344 group files/71 scene directories,119 distinct option IDs; seven non-simple/empty patterns not assumed valid. These are resource counts, not verified defects.
500106/107/108 expected Lua keys Q500106/Q500107/Q500108 and native configs1028/2017/3034. Actual first two finishExec references next group's suite2 but source package has only suite1 in groups220227002/3; do not fabricate missing suites. Separate actual option availability and quest event from missing art/mechanics.

TR: Gerçek sunucuda mobilyanın yerel başlangıç seçenekleri tabloda yazmasına rağmen boş geliyor. Bu nedenle doğru etkileşim kullanılamıyor. Kaynağın genel veri alanı desteklenmediği için yalnız bu göreve özel çözüm yerine yerel Lua metadata desteği geliştirilecek. İlk testte hata doğrulandı, gerçek kullanıcı hesabı ve oyun dosyaları korunuyor.
