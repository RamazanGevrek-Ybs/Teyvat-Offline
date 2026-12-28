# Required Story Quest chapter boundary / Zorunlu hikâye bölümü sınırı

## English

Scope: `RequiredStoryChapterSupport`, introduced to handle required free Story Quest chapters when their first quest's placeholder prerequisite is "quest 0 is finished" (e.g. the Ayaka/Yoimiya gate between Inazuma Acts I and II).

**Observed source defect, reproduced with synthetic game-independent fixtures:** the old reverse search from the declared chapter-end quest checks every Story Quest main for a predecessor. It never stops at the chapter's own `beginQuestId`, which is provided by `ChapterData` and used elsewhere in the project. A different earlier LQ that suggests the opening can therefore become the head selected for start. Under malformed/disconnected metadata the old heuristic can also choose an unrelated LQ as the start. This is a real algorithmic defect, not evidence that the specific Ayaka/Yoimiya chain in the game has such links.

**Change:** when the opening subquest exists, resolve the explicit opening's main quest. Verify that the end main quest is reachable from it through LQ suggestions (cycle-safe), then require the same placeholder check as before. If an explicit opening cannot reach the end, do not guess another chapter. If the opening data is missing, preserve the previous fallback. Existing story-key restriction, rank check, start method and actual completion events remain in place; no quest is marked complete and no scene is skipped by this patch.

**Live-game pending:** test both free story chapters on a clean 7.3 account with authorized resource data, check prerequisites, natural unlock and progression, relog before and during each chapter, and verify no earlier/unrelated Story Quest begins; check the Act II unlock occurs only after both chapter endings. Verify the actual resource metadata before merging. Do not use force or skip commands during this playtest.

## Türkçe

Inazuma I ve II arasındaki ücretsiz Ayaka/Yoimiya görevi desteği, başlangıç koşulları kayıp olup "quest 0 tamamlandı" bekleyen hikâye bölümlerini normal şekilde başlatıyor. Eski geri arama bölümün `beginQuestId` alanını sınır olarak kullanmadan tüm LQ görevlerini tarıyor. Önceki ilgisiz hikâye bölümü hedef bölümün ilk görevini öneriyorsa yanlış başlangıç seçilebiliyor; kopuk bölüm zincirinde de yanlış başlangıcı tahmin edebiliyor. Bu sentetik veride kanıtlanan algoritmik sorun; gerçek Inazuma verisinde bu bağlantı var diye raporlanmıyor.

Yeni yöntem, bölümün başlangıç kaydı varsa onu kullanıyor, LQ bağlantılarıyla belirtilen bitişe ulaşılıp ulaşılamadığını döngü güvenli kontrol ediyor. Ulaşılmıyorsa başka başlangıç seçmiyor. Başlangıç kaydı tamamen eksikse eski geri arama korunuyor. Mevcut hikâye anahtarı, AR seviyesi ve doğal görev bitirme koşulları değişmedi. Zorla tamamlanan görev yok, sahne atlaması yok.

Gerçek oyun testi bekliyor: 7.3 istemcisi ve yetkili kaynaklarla iki ücretsiz görevin doğal açılışı, sırayla ilerleme, yeniden giriş sonrası kayıt ve iki bölüm bittikten sonraki Act II geçişi doğrulanmalı. Bu yapılmadan gerçek oyun hatası giderildi denmemeli.

## Regression evidence / Regresyon kanıtı

Run only the targeted resource-independent JUnit class:

```sh
./gradlew test -PskipHandbook=1 --tests '*RequiredStoryChapterSupportTest' -PexcludeTags=integration,pending73
```


Measured on the cloud, in a targeted multi-class Gradle run using the same seven tests before and after the patch: baseline **5/7 pass** (2 failures); patched **7/7 pass** (0 failures, 0 skipped). The first failing case expected 99120 but selected the unrelated 99119; the second expected no safe chapter head (0) but selected 99119. Both now pass; the missing-opening fallback and four existing checks also pass. [Sanitized per-test results](story-chapter-test-results.json).

Bulut ortamındaki aynı yedi test: önce **5/7 başarılı**, sonra **7/7 başarılı**, atlanan test yok. Gerçek oyun testi değildir.
