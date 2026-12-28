# Columbina and Lunar reactions — source audit

Upstream reference: `v7.3.0-15` (`d39e7352260b8962eec408096401da895a0aa840`). No game client, third-party game assets, account, or proprietary ability JSON was used. This is a source-only engineering audit, not a gameplay-completion claim.

## Public gameplay reference

HoYoverse's [Luna IV update details](https://www.hoyolab.com/article/43220659) describe a Hydro catalyst character converting all three Lunar reaction families. E creates a mobile Hydro follow-up and gathers Gravity from nearby Lunar events; reaching the limit invokes the most-contributing reaction family. Q creates an area that boosts Lunar damage and gives reaction-dependent effects. These are expectations for live verification, not inferred from the code. The [official character skill showcase](https://genshin.hoyoverse.com/en/news/detail/161971) and [7.3 update details](https://genshin.hoyoverse.com/en/news/detail/168359) are additional references. The latter's Columbina adjustment is for the trading-card character; do not conflate it with overworld combat.

## Existing implementation

| Area | Source | Observed implementation |
| --- | --- | --- |
| Quest-specific abilities | `ResourceLoader.mergeDynamicAbilitiesIntoEmbryos` and `QuestAbilityFilterTest` | Ordinary playable characters are not intended to inherit `Avatar_Columbina_MainQuest`, because its team-wide skill-slot restriction would disable E/Q. Existing regression test checks classification. |
| Skill and stats | `Ability`, `AbilityMaxHpRatioHelper`, `Avatar`, `ActionSetGlobalValueToOverrideMap` | Generic talent/constellation specials, live maximum-HP modifier handling (including Columbina C2), and safe off-field global-value reads are implemented. These helpers do not establish actual skill damage/timing parity. |
| Moonsign | `TeamManager.sendMoonsignState`, `AbilityManager.handleAddNewAbility`, `PacketPlayerEnterSceneInfoNotify` | Counts active Moonsign characters and resends team level when the ability is loaded; enter-scene and updates include Verdant Dew state. |
| Mountain Moon Dew | `ColumbinaMountainDew`, `ActionApplyModifier`, `PredicateEvaluator` | Special passive-2 modifier increments a separate UI counter capped at 3; team-level keys and dynamic predicate bounds support the passive. |
| Ordinary Verdant Dew | `AbilityManager.handleUpdateMoonOvergrowValue`, `handleGlobalFloatValue` | Client reports are recorded server-side for predicates rather than blindly echoed. |
| Lunar reactions | `DPSReactionHelper`, `DoActionByElementReactionMixin`, `LaumaC1HealHelper` | Recognizes Lunar Charged/Bloom/Crystallize names and attack tags, and runs reaction mixin action chains. Lauma C1 has a window and cooldown path. DPS labels are not a complete damage simulation. |

## Scoped fix: explicit zero is not absence

`PredicateEvaluator.byTargetGlobalValue` routes three known Columbina-related keys to the team entity: `_ABILITY_Columbina_IsTeamInField`, `MoonOvergrowPoint_All` and `RGV_TempMoonOvergrowPoint`.

Previously the code read the team value with default 0 and then fell back to the target's value whenever the result was zero. A team that explicitly reports 0 (e.g. spent Dew or ended field) is consequently indistinguishable from a team that has never reported the key. An old local copy of 2 or 1 becomes effective again. The narrow patch uses a nullable map lookup: an explicitly stored 0 is authoritative, while absence still uses the previously supported local fallback.

Synthetic regression tests exercise `PredicateEvaluator.evaluate` with real team state maps, without constructing a live world or running client content. Test cases cover both Dew counters, ended field, absent-team fallback, positive team priority and non-lunar local values. **RED: 2/4 passed, 2 failed exactly for the reported-zero regression. GREEN after the narrowly scoped fix: 4/4 passed, no errors or skips.** Both runs were actual JVM tests; see [recorded results](COLUMBINA_REGRESSION.json). This does not establish in-client parity.

## Open questions — require real 7.3.0 client or authorized data

1. **Verdant Dew initialization/rebuild:** `sendMoonsignState` sends 100f for the client-owned running counter whenever Moonsign is positive, including repeated ability-load calls. Enter-scene sends 50f on the team and Moonphase avatars, while the source comments describe a cap of 3. These literal values and comment disagree; their wire scaling/initialization sentinel semantics are not established. No speculative numerical change.
2. **Team versus avatar reports:** `handleUpdateMoonOvergrowValue` chooses the scene entity named by the invoke if it resolves and otherwise the player's team entity. Verify route/owner from the real client before forcing every report to team; the predicate's compatibility fallback intentionally remains when the team key is absent.
3. **Dew consumption and expiration:** `grantOne` caps the UI counter; no caller of `mirrorFromOrdinaryDewDelta` exists in the pinned source, and the helper itself provides no expiration timer. This is a limitation of what source inspection proves, not proof that the client never handles these transitions.
4. **Reaction attribution:** `DPSReactionHelper` also scans ability names and unknown protobuf integer getters; multiple tags have a fallback priority even when the element differs. Without representative 7.3.0 packet traces, do not change reaction identifiers or infer exact damage formulas from an auxiliary classifier.
5. **Damage and effects:** ordinary attacks, E/Q timing, actual passive proc frequency, lunar conversion, C1/C2 interactions, co-op targeting, and off-field modifiers still need end-to-end evaluation. No claim of completeness.

## Playtest matrix (pending)

- Single-player Columbina C0: ordinary attack, E and Q separately; repeat with another character active. Compare displayed state and target HP rather than just DPS labels.
- Lunar Bloom: field off/on/exited; ordinary Dew and Mountain Moon Dew tracked independently; consume ordinary before temporary when appropriate. Reach cap, wait for expiry, swap characters, change teams, teleport/relogin and compare state.
- Lunar Charged / Lunar Crystallize: run a positive case with the appropriate elements and a negative case with non-reaction damage; record actual damage/events and any displayed reaction name.
- C2 maximum-HP bonus: verify gain/removal at different current HP percentages, off-field, ability rebuild and relog; no duplicate accumulation.
- Lauma C1 with Columbina: repeated Bloom signals inside/outside its 20-second window, cooldown and positive healing only; do not treat duplicated network events as distinct reactions.
- Include exact build, character constellation/levels, team roster, scene, timing, expected/actual, screenshots/authorized logs and reproduction count. Do not publish account IDs or private saves.

Candidate patch is isolated from the personal F2P profile; no changes to the default branch, no changes to reaction damage constants or quest progression.
