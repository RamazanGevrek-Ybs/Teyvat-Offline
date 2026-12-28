# Shared maximum-HP state: preserve zero HP on modifier changes

Base: `2097a0039f31e2f6c64310bd68b6cc60242dc4d3` (7.3.0 development checkpoint). Scope: `AbilityMaxHpRatioHelper`, shared infrastructure whose documented users include Columbina C2, Yelan C4 and Furina. This particular fix concerns the **non-avatar** fallback, not a claim that Columbina's C2 combat behavior has been verified.

The helper documents carrying current HP across at a constant fraction of max HP, without healing or killing. The avatar branch uses fraction 0 when current HP is zero. The non-avatar branch instead used fraction 1 whenever current HP was not positive, even when old maximum HP was valid. Consequently applying a max-HP modifier to a zero-HP target, or removing one after its HP dropped to zero, could restore current HP to the new full maximum.

Fix: preserve the zero fraction when current HP is non-positive. Retain the existing positive-HP and invalid-old-max behavior. No character-specific multiplier, cap or damage formula changed; no explicit revive/life-state event was added. The tests use synthetic HP values and the actual public modifier entry points with a minimal entity, no game assets.

Regression cases:
- Attach + remove modifier on a zero-HP target (max changes, current stays zero).
- Attach on living target, HP reaches zero, remove modifier (current stays zero).
- Living target retains the same fraction during add/remove (compatibility).

**Actual JVM RED:** 1/3 passed; 2 expected regressions failed. **GREEN:** 3/3 passed, no skips/errors. [Class evidence and reproduction command](MAX_HP_SHARED_RESULTS.json). The aggregate run included an unrelated story-region failure; this is not a claim of a fully green combined suite. Gameplay not tested.

Live checks after client installation: ordinary target and supported modifier with positive/zero HP; real entity lifecycle around death; separate avatar C2 gain/expiry, equipment-stat recalc, off-field, team switch, teleport/relogin. Determine expected results from authorized character data, not synthetic constants.
