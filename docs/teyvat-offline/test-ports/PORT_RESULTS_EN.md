# Four source-schema regression test ports — 7.3.0

**Base:** upstream `d39e7352260b8962eec408096401da895a0aa840`.

This branch contains four isolated, test-only changes. No production packet handlers, game logic, proprietary data or client resources are changed. The test expectations now pin the literal 7.3 values already declared in this upstream revision's .proto and PacketOpcodes sources. This is source-schema validation, not a new client packet capture or proof of gameplay behavior.

| Class | Historical failures | Targeted Java pass / total |
|---|---:|---:|
| MapAreaProtocolTest | 1 | 2/2 |
| DecodedPacketLoggerTest | 1 | 5/5 |
| TeamSwitchResponseProtocolTest | 5 | 5/5 |
| PushTipsSchemaTest | 6 | 6/6 |
| **Total** | **13** | **18/18** |

Cloud run 28 December 2026 at approximately 13:12 UTC: four actual JUnit XML files inspected; 0 failures, 0 errors, 0 skipped. Exact Java test files matched those compiled in the cloud checkout byte for byte; the checkout also included other experimental tests and changes being checked by the parent development run. This branch is independently based on upstream, with only the four test changes. The full branch-only CI has not been run separately in this task. [Measured XML summary and test source SHA256](verified_port_results.json).

## Reproduction

Run on an authorized cloud/Linux Java 21 environment from repository root with the Gradle wrapper:

```bash
bash gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 \
  --tests '*MapAreaProtocolTest' \
  --tests '*DecodedPacketLoggerTest' \
  --tests '*TeamSwitchResponseProtocolTest' \
  --tests '*PushTipsSchemaTest'
```

Check `build/test-results/test/TEST-*.xml`; the four classes must total 18 passing tests. Then run full CI-compatible test suite. The branch retains hard-coded expected wire bytes, field numbers and opcodes independently of generated class values; transport semantics, malformed and unknown logging behavior, and signed error response checks are unchanged. Only after the targeted pass did we publish the class tag removals.

## Before/after details

- Map area notification's outer repeated field 12 → 6; raw bytes `720408381001` → `320408381001`. Multi-area behavior unchanged.
- Bullet deactivate raw logging: entity_id field 5 → 15; all raw/decoded/malformed/filter checks remain.
- Team switch acknowledgment: opcode 8831 → 21023; cur_team_id field 2 → 15; retcode field 14 → 4. Retains real transport boundary, four team IDs and signed negative retcode, without injecting acceptance.
- Push tips: eight opcode assertions and field expectations across nine .proto definitions updated to the pinned 7.3 source schema.

Mail protocol remains pending because current source explicitly labels competing opcode identities as candidates. This change does not prove the client communicates correctly via those candidates.

The 244-case [historical test debt audit](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/legacy-test-debt-audit/docs/teyvat-offline/test-debt) includes 9 previously ported daily login cases on another branch. Combined, these independent verified ports address 22 historical test failures; 222 remain not shown as resolved. No upstream pull request was submitted; the patch is ready for developer review.
