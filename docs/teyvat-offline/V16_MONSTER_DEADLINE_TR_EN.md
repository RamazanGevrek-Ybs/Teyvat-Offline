# Timed monster challenge deadline / Süreli düşman görevi son sınırı
Base QA10: 9a6cbdfa19dbab469126e891cec09d107dcbfaf1. Pinned official 7.3.0-16 JAR SHA256 63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5. Three original trigger blobs verified identical to pinned upstream. Production last commit 475750f069caa1c0b94145c33597761a569bee04; fixture eff26a20f553ce4f8edece9e5892bc35d1ed1dc1.

## TR
Gerçek EntityMonster ölüm yolu sahne challenge nesnesine olay yollar; Scene.tick süreyi periyodik olarak ayrıca kontrol eder. Süreli öldürme fabrikaları (KillMonsterTimeChallengeFactoryHandler, KillMonsterInTimeChallengeFactoryHandler ve KillMonsterCountInTimeIncChallengeFactoryHandler) InTimeTrigger ile sayım/hedef tetikleyicisini birlikte kullanır. Eski durumda süre dolduktan sonraki ilk öldürme, periyodik kontrol gelmeden son hedefi tamamlayabiliyor veya hızlı öldürme süresini yeniden uzatabiliyordu.

Dar düzeltme: KillMonsterCountTrigger ve KillMonsterTrigger ilgili öldürme olayında, skor ve bitişten önce yalnız mevcut InTimeTrigger'ın aynı sunucu saati kontrolünü çağırır. Süre tam sınırdaysa mevcut > kuralı aynen korunur; on-time artış normal, süresiz görev değişmez. Süre aşılmışsa gerçek fail yolu çalışır, sonraki KillMonsterTimeIncTrigger mevcut inProgress kontrolüyle uzatma yapmaz. Yeni ödül, sunucu süre politikası, alan verisi, quest tamamlaması veya kayıt şeması yok.

## EN
The actual monster death dispatch is separate from the periodic scene timeout check. A timed monster count or exact target kill could therefore finish after the deadline; a non-final fast kill could revive the expired timer. The narrow fix evaluates the existing InTimeTrigger timeout rule before either kill objective can mutate score or settle. Inclusive boundary, valid timer extension, untimed objectives, identity and unrelated group routing remain unchanged. Failure uses the existing challenge path, not synthetic completion. No other objective triggers changed.

## Matched evidence
Actual compiled QA10 server-class overlay + official JAR, resource-free synthetic clock/metadata, actual WorldChallenge, KillMonsterCountTrigger, KillMonsterTrigger, InTimeTrigger, KillMonsterTimeIncTrigger and EntityMonster. No native packet/client, production save, network or deployment.
- Baseline exit1 5/8 (2.865s), candidate exit0 8/8 (2.568s), zero skipped. Three baseline failures: late final count, late nonfinal timer refresh, late exact target.
- Controls: exact inclusive deadline, valid refresh and subsequent kill, valid target with wrong-config control, no deadline trigger, unrelated group and actual periodic failure.
- Expanded candidate: all eight above + original baseline lifecycle/father/challenge factory controls, 17/17, engine1.732s. First expanded selection used absent chosen testclasses (discovery error, zero tests started), then compiled actual upstream test source and reran successfully.
- No authored resource frequency, real client timing, other time-based objective events or concurrent challenge mutation stress claimed. Preserve and validate in full candidate before local use.

SHA256:
- InTimeTrigger.java 569841feee387523bda78521f39af923a3a38d13ce2a8a7fce19690119f5e39d
- KillMonsterCountTrigger.java a0ed18b0c081bff5e6208db98b50866072937edbba6ba7d71303870761cfc357
- KillMonsterTrigger.java 42a85c72f80791647ba737f45765630262785e63573cbdb24cfa9584d1d6d804
- MonsterDeadlineTest.java adc76577b4ad99e11ed2e27c718c219b2282b03569ea09f9427bc38bab8e68ac
- baseline.log 23eef7f5171dcf271961441985230db29578121dc2832963e5c683254ae558be
- candidate.log 01e3a51439f2c74df81a4793944834d30d9fa8a41e64a474153430bc46d21889
- control2.log 54cf2fad9ce460540f1cceaa309fe71c2a8620ad0865cf8ebdd374439773b06e
