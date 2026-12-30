# Composite frozen objective / Bileşik challenge donma olayı
Base QA11 7eadd9eccd2756d65b9af0b88a43fc37dd79b2ea, exact overlay SHA33a7a8d4c127f9be147ddbfac366e7ee24a7b866072aaf35f4f99bb0ffc1d04f. Original FatherChallenge Git blob 3f85f9b916e535f496f72ac78269b227b1d010a0. Production 4ac38e4fd1b195d4a029e3ed2f375dccaf9fe75e. Test 4ad50af997be1511ef743e9c206789d2d60afb2b.

## TR
AbilityManager gerçek reaksiyon raporunda kendi EntityAvatar'ını ve Frozen türünü doğruladıktan sonra scene.getChallenge().onAvatarFrozen() çağırır. Mevcut FatherChallenge, öldürme/gadget/grup olaylarını child challenge'lara yollar ancak bu reaksiyon olayını iletmez. Mevcut FatherChallenge.attach fabrika yolları CHALLENGE_KILL_COUNT_FROZEN_LESS türünü destekler; limit üzeri donma failWeight sayımını tetiklemeli. Child event hiç gelmeyince bu kural uygulanmıyordu.

Dar düzeltme tek sınıf: FatherChallenge.onAvatarFrozen aktif father için super çağrısını korur ve diğer olaylar gibi mevcut child'lara iletir. ChildChallenge kendi inProgress ve failWeight kontrollerini uygular. Başlamamış/bitmiş görevler, farklı child, ordinary standalone, mevcut eşikler korunur. Ödül, yeni quest, kaynak, save şeması, yapay ilerleme yok.

## EN
AbilityManager dispatches the validated avatar-frozen reaction to the current scene challenge. FatherChallenge forwarded monster, gadget and group events to its children but omitted frozen reactions even though attach delegates the supported frozen-count type to the existing factory. The narrow override preserves the parent dispatch and forwards to active child state logic. The original trigger counts and failure weights determine outcomes. No forced completion or invented gameplay data.

## Matched actual Java
- Actual QA11 classpath and official fat JAR; real FatherChallenge.attach, ChallengeFactory, ChildChallenge, FrozenLimitTrigger, event entry point scene.getChallenge().onAvatarFrozen; synthetic metadata and scene only.
- Baseline exit1 3/5 (1501ms), candidate exit0 5/5 (1602ms), no skips. Two baseline failures: limit exceeded without child failure and missing independent child weights. Candidate correctly fails once at above-limit, weighted multiple child transitions exactly; pre-start/post-stop, unrelated survival and ordinary frozen standalone controls pass.
- Expanded candidate actual 10/10, engine1954ms, old FatherChallengeTest and FrozenLimitTriggerTest compiled exact QA11 sources. Synthetic tests do not establish actual authored composite instance frequency, real client packet capture, native use or concurrent race guarantees. No install/deployment, protected source data or real account touched.

SHA256:
- FatherChallenge.java 6b0e62cf90c0244b030358d5f5130018dad55a7c0c7b36272281110974560b2a
- FatherFrozenChildTest.java 704bdc3b71f71267a21816ccb74aaf79f9e19b22f12a58a753bf37aaf2bb313f
- baseline.log 617b10160c8e68ed6f8c6d1ba5eef6fb3fd0155c4b7d77917a63187f4e34eb1f
- candidate.log 018af6c10cb44d02bd9ce8025eb4c1bf31178dacb7cc9c64b2c7dc4a4eb3ab76
- control.log 229142ac3b9feb5ffd0f967e15941763ba6dc1c304afffc9e73bcd04d430e032
