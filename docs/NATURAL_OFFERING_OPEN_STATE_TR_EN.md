# Natural offering access / doğal sunu erişim yetkisi

**Experimental server candidate; not deployed.** Exact combined parent `e2162a337d1927608f246e3034e949027f79f632`, source blob `a967fc466aa31b48171e1940db6159ca01616d9b`. No real account, database, resource download, client, local device, or credentials used.

## TR

Bilinen sunu sisteminin (offeringId=2, openstate=2000) normal seviye yükseltme ve ödül istekleri zaten oyuncunun sunucu açık durumunu zorunlu tutuyor. Bununla çelişen eski özel sunucu kolaylığı: giriş ve eşya etkileşimi bu durumu `forceSetOpenState` üzerinden koşulsuz açıyor. Bu metot koşulları ve izinleri yok saydığını açıkça belgeliyor. Ayrıca kapalı olduğunda bile `syncOfferingNotify` yedek liste girdisi sunuyor.

Dar düzeltme yalnız kalıcı veya izole doğal QA profilinde bu iki koşulsuz açılışı engeller. Kapalı bilinen sunuya etkileşim, mevcut doğal ret kodu `RET_OFFERING_NOT_OPEN` ile döner; hatalı başarı etkileşim paketi veya yedek sunu girdisi göndermez. Önceden gerçekten açılmış durum korunur ve aynı normal mekanik üzerinden çalışır. Başka sunuların varsayılan açık olma kuralı, kayıtlar, harcama ve ödül atomik kayıt mekanizmaları değiştirilmedi. Normal QA ve varsayılan profilin eski kolaylığı aynen korunuyor.

Bu, sunucu tarafında yetki düzeltmesidir. Gerçek 7.3 kaynaklarında ilgili görevin doğal açılma anı, harita/arayüz, gerçek istemci, veri kaydı ve ödeme/ödül zinciri henüz doğrulanmadı. Doğal açılma yolunun eksik olması halinde sunuyu zorla açmak yerine gerçek koşulu inceleyin. Diğer sunulara aynı kuralı körlemesine genişletmeyin.

## EN

The existing native offering upgrade and claim path already gates offeringId=2 by player open-state 2000. Two convenience paths contradict it: login and gadget interaction unconditionally call `forceSetOpenState`, which explicitly ignores prerequisites, and full-sync fallback advertises the locked offering anyway. Natural-permanent and isolated natural QA profiles now suppress both forced unlocks and the fallback advertisement; closed known-offering interaction returns the existing native not-open response without a success gadget packet. Already-earned open state stays usable. Default/ordinary QA keeps upstream behavior. Other offering IDs and the previously corrected atomic reward ledger are unchanged.

## Evidence / Kanıt

- Exact combined release artifact + upstream dependencies on Java 21, overlay compilation exit 0.
- Actual OfferingHelper login, interaction, full-sync, and actual PlayerProgressManager state changes in memory; recorded packet data parsed with existing 7.3 protobuf definitions.
- Baseline 2/4 (both natural closed controls fail; already-open and ordinary profile pass). Candidate 4/4.
- Candidate regression: same 4 + 7 existing OfferingLedgerPersistenceTest = 11/11. The fixture has no native resource pack or Mongo; missing-resource warnings and intentional corrupt-ledger test exception are not native failures. Tests are CPU-only and no real client or actual player.
- Required acceptance: on isolated natural QA with authorized native resources, verify no offering state on login before actual condition, legitimate authored prerequisite grants state, naturally opened interaction/upgrade/claim and relog behavior, and no QA regressions. Natural access remains **pending** until verified.
af0f0875408c43af08f94d65e9986ba2b3c8a299c338fd60a0c93ac12b128894  v16-natural-offering-guard-20261230/baseline.log
db6c2769a89b2b28740fd58f6573a86c5a3ff1b6a1193762048bc8fa082c0bba  v16-natural-offering-guard-20261230/candidate.log
3f6fb1d65cc0349b43b300c525f08ecbf1c9936e16c53b061afe9ac4c186a5be  v16-natural-offering-guard-20261230/regression.log
