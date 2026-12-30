# Natural home earned-selection authority / doğal ev kazanılmış seçim yetkisi

**QA candidate only, no deployment.** Exact QA6 parent 361c830c75f71339a823f258c0b747e5b1f367ac; base blobs direct handler b97f924a045c1072d857b82ba61a769c53fbe72b, arrangement handler 21b50b6c081589f8434ee77ca2a36e76b2ae8d76, response a290abf77aaf3ad8ad16916d96c6303e1af36f56. CPU-only; no real player, account, client, DB, copyrighted audio/assets, internet downloads, local device, or real payment used.

## TR

Ev/müzik seçimi için oyuncuya ait yetkili açılma kaydı zaten mevcut: GameHome.getUnlockedHomeBgmList kaydedilmiş kazanımlar ile kaynakta defaultUnlock olan satırları birleştiriyor. Ancak doğrudan seçim isteği bu kaydı kontrol etmiyor; düzenleme kaydı da aynı istemci değerini alan ve ham arrangement baytları olarak saklıyor. Yalnız ilk yolu kapatmak yetersiz kalır.

Aday yalnız doğal kalıcı ve izole doğal QA profilinde iki giriş yoluna aynı kontrolü koyuyor. Sıfır değeri mevcut unset/reset olarak korunuyor; pozitif seçim gerçekten kaynakta bulunmalı ve oyuncunun default/kazanılmış listesinde olmalı. Uygun olmayan istekler mevcut 7.3 retcode'larıyla reddedilir. Direkt seçim ayrıca düzenleme yolu ile aynı mevcut kişisel ev/sahip yetkisi kontrolünü kullanır. Reddedilen düzenleme önceki yerleşim BGM alanına veya ham baytlarına dokunmaz. Normal QA/default isteği, kayıtlı açılma hakları ve diğer ev mekanikleri değişmedi.

Gerçek 7.3 istemcide mevcut varsayılan/kazanılmış seçim, sıfıra dönüş, reddedilen seçim, oda/realm durumu ve relog/upgrade kabul testleri bekliyor. Bu çalışma hiçbir ses içeriğini oluşturmaz, kopyalamaz veya edinmez; yalnız sunucu sayısal metadata ve sahiplik denetimidir.

## EN

The authoritative home BGM ownership list already combines earned records with source-declared defaultUnlock entries. Both direct selection and full arrangement save previously accepted the client-provided selection without that authority check. The candidate applies one shared natural-profile-only validation to both entrypoints before mutation. Existing zero reset/unset is preserved; nonzero selection must exist in metadata and be unlocked. Direct path also uses the same own-home authority already present on the arrangement path. Native NOT_UNLOCKED/ID_NOT_FOUND errors are emitted. Rejected arrangements preserve previous field and serialized layout bytes. Ordinary QA, stored ownership, other housing systems, and all audio content are untouched.

## Evidence / Kanıt

- Exact QA6 reproducible overlay, upstream JAR, Java21 compilation passed. No Lombok hierarchy edits; changed classes use no generated annotations.
- Native request handlers and real GameHome default/earned ownership getter with synthetic resource rows. Baseline 2/5 -> candidate 5/5. Tests cover direct unknown/unearned denial, arrangement denied with unchanged raw bytes, source-declared default unlock, earned selection, zero reset, outside-home denial and ordinary QA compatibility.
- 25/25 combined selected housing regressions including home coin, initialization clock, borrowed layout/room protection, bundle harvest, sow admission.
- Optional module/UI refresh warning in isolated home fixture is expected, not proof of native real-client behavior. No deployment.

## Other reviewed issues deliberately not patched / Bilinçli olarak bekletilenler

- Statue healing is explicitly free in upstream SotSManager.checkAndHealAvatar (exact blob c4d090fb76bedaa5aefe7c5a3dbc4dba5e8160b0), refill hardcodes maximum and force-enables 100%. Native per-statue capacity, actual spent volume units, revive and regen cadence are not available as acceptance proof. Restore only with actual authorized 7.3 resource semantics and natural tests; do not replace healthy healing with guessed debit.
- PlayerProgressManager.maybeSpawnQuestBypassResonateProxy is an explicit in-world alternate resonate interaction preserving quest receivability, not a proven synthetic quest finish. User asks to investigate alternate natural access; retain until native/desired path verified.
- Private gacha already validates exact paid cost, reward metadata and prohibits non-vanilla C6-removal and wish plugin substitutions; no private calendar inspected or disclosed.
- Debug ACCEPT_CLIENT_TOKEN in source is compile-time false; Beyond start-currency config is already natural guarded. No speculative recipe/region blockers added.
f35ffbc1ad8c443ee791c5c833715ba0016289683877144e7fe88bff0566c564  v16-natural-home-unlock-guard-20261230/baseline.log
9af6d0e04ad67b2d701fdf64d945b5d42f8ea56af0dc6d6f4a6b313c04a81c72  v16-natural-home-unlock-guard-20261230/candidate.log
1da32b30248e75dd7397534c4b973f2b3d6cb6e784dd464935d2b4fcd5dad687  v16-natural-home-unlock-guard-20261230/regression.log
