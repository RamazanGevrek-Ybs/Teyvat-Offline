# Natural handbook command authority / doğal profil handbook GM yetkisi

**Server candidate only, not deployed.** Exact QA5 parent ba364128bdb65678dd460a1c1612396f025ebb51; original HandbookActions.java blob 1fc2f74324ec254401441d93dd94aedb8260669a. Java 21 cloud CPU fixtures only. No real player, credential, client, live server, database, payment, local PC or external communication.

## TR

Handbook'un dört yazma eylemi (karakter verme, eşya verme, ışınlama, düşman oluşturma) CommandMap'in kalıcı profil GM engelinden ayrı doğrudan çağrılabiliyor. Bunlar oturum sahipliğini kontrol etse de oyuncunun doğal gelişim ile kazandığı içerik değildir; açıkça GM kolaylıklarıdır. Read-only handbook verileri ile GM eylemleri ayrı tutuldu.

Düzeltme yalnız kalıcı ve izole doğal QA profilinde bu dört yazma giriş noktasını daha oyuncu aranmadan 403 uygulama durumuyla reddeder. Mevcut oturum doğrulaması, normal QA/default, doğal eşya/karakter kazanımı, normal ışınlama ve düşman oluşumu, diğer handbook bilgileri korunur. Dört metot dışında değişiklik yoktur.

## EN

HandbookActions exposes four mutation functions, separate from CommandMap's natural-profile command guard: GM avatar grant, GM item grant, forced teleport, and spawn. They authenticate session ownership but do not constitute earned gameplay. The candidate gates all four methods before player lookup/authentication, returning the existing application Response type with status 403 only under NaturalProfilePolicy (permanent or isolated natural QA). Ordinary QA and read-only handbook metadata are untouched. This is application-level denial, not a claim that a live HTTP endpoint returns transport status 403.

## Evidence / Kanıt

- Exact policy5 reproducible-build overlay and upstream JAR used. Production class compiled without altered Lombok settings; edited interface does not use Lombok annotations.
- Actual static entrypoints called with synthetic Player/session/server and synthetic request objects; ordinary authenticated item grant uses a recording inventory and confirms amount 3 + original GM reason. Natural item action is blocked before grant; three other natural actions return denial before any valid-data/world lookup. No real user tokens or account.
- Baseline 1/5 -> candidate 5/5; four novel natural denial controls fixed, ordinary grant control unchanged.
- Combined existing NaturalProfilePolicyTest, CommandMapParsingTest and NaturalDpsGuardTest + new tests: 42/42 passed.
- No live HTTP traffic or real server acceptance. Before deployment, verify local natural runtime refuses mutating handbook action requests and normal read-only catalogue remains available; ordinary separate QA behavior preserved.
1bd52018a63b03f6ea39366fc292e24ef4eafc24d8aa3bdc46db4c245734248c  v16-natural-handbook-guard-20261230/baseline.log
c373a64cf0377021a892b896d9a19ed3cf9ab389786269199f333031f77375fb  v16-natural-handbook-guard-20261230/candidate.log
ac7b812f375c803b26a7cf2fddf1a39c9f7f381d07f44566bd0b584bbc1d62f7  v16-natural-handbook-guard-20261230/regression.log
