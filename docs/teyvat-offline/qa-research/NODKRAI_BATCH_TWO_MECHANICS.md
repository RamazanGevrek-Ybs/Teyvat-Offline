# Nod-Krai: two actual mechanics in one isolated server boot / İzole tek sunucuda iki gerçek mekanik

2026-12-29 18:30 TRT, client version 7.3.0. **SEEDED_MECHANIC**, not native-client or uninterrupted story completion. Stage5e candidate 1ef8ac137c506858130299fb613da651efb38a69; hardened batch factory 4ad1c456bc3e2bbe9816915a15a737de9af28fec. Fixture source SHA256 b2e032cef480373bf1c65c963d0734a8a04e310133e9bdf38874624e0517d92d.

| Scenario | Real server observation | Isolation |
|---|---|---|
| 600509 | Actual restored group 133509164, two authored monsters; first death did not complete, final death emitted native progress and finished | After logout exact 1 account/1 player, 0 active |
| 602020 | Actual authored group 133606255, config 255001, unsupported worktop option 10055003 rejected; option 10055002 emitted native progress and finished | After logout exact 2 accounts/2 players, 0 active |

Exit 0, marker `BATCH_TWO_DISTINCT_ACTUAL_MECHANICS_PASS`. Actual recording transport login/scene writes 160/62 and 160/554 respectively. One fresh physical Mongo namespace; no real client authentication or visuals. Quest admission and movement were fixture seeds, entity death was server-side simulation, no manually assigned quest completion. The normal save was not accessed. Both protected archive hashes verified. Missing Thai text map emitted a nonfatal warning. No speed comparison or native combat claim. No game resources, personal logs or save contents included.

**TR:** İki farklı mekanik aynı JVM'de, farklı sentetik hesaplarda ve yeni fiziksel veritabanında çalıştı. İki logout sonrasında aktif oyuncu sıfır; hesap ve oyuncu sahipliği birebir doğrulandı. İlk savaşta kısmi öldürme ilerletmedi, son öldürme doğal sunucu olayını üretti. İkinci senaryoda geçersiz etkileşim ilerletmedi, doğru etkileşim bitirdi. Görev başlangıcı ve konum test için hazırlanmıştır; tam hikâye, gerçek istemci, doğal savaş, gerçek istemci oturumu veya süre kazanımı doğrulanmış değildir.

Reproduction uses the existing authorized local 7.3.0 resource/runtime environment and Stage5e overlay; follow the batch fixture ownership preconditions in REAL_POST_AUTH_BATCH_FIXTURE.md. Compile NodKraiSeededMechanicsBatch alongside the hardened batch harness and run its main with the isolated batch opt-in, fresh physical database, loopback-only ports and bounded JVM. No game assets belong in this repository.

Next: run distinct mechanics using this harness, retain independent save fixtures, and stop at client-only evidence boundaries.