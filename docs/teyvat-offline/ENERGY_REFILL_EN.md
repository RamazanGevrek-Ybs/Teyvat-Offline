# Shared energy-refill safety for burstless avatars

Base: `2097a0039f31e2f6c64310bd68b6cc60242dc4d3` (7.3.0 development checkpoint).

## Evidence and fix

The existing `BurstlessAvatarEnergyTest` establishes that some legitimate trial/Beyond avatars have no burst or energy bar. It guards death/consumption at the entity level. The shared `EnergyManager.refillActiveEnergy` was still dereferencing the depot and energy skill without validation (invoked by `ExecAddCurAvatarEnergy`), while `refillTeamEnergy` checked only the depot. A legitimate depot without a burst therefore throws; team refill stops before reaching subsequent valid party members. Missing depot also crashes the active path.

The narrow fix no-ops on missing active entity/avatar/depot/energy skill and returns false (no energy was added); team refill skips invalid/burstless entries and keeps going. Existing configured energy cost, ordinary refill return behavior, energy-recharge multiplier, special-energy rules and resource data are left untouched. Test fixtures record calls to the avatar energy methods, rather than manufacturing energy from hard-coded game data.

Regression cases:
- Active burstless avatar (depot exists, no energy skill): no throw, no add, false result.
- Active avatar with unresolved depot: same safe result.
- Party with burstless member preceding valid member: the later one receives its configured amount exactly once, with unchanged reason and flat flag.
- Active ordinary avatar: correct configured amount and return value.

**Actual JVM RED:** 1/4 passed; 3 expected regressions failed. **GREEN:** 4/4 passed, no skips/errors. [Class evidence and reproduction command](ENERGY_REFILL_RESULTS.json). The aggregate run included an unrelated story-region failure; this is not a claim of a fully green combined suite. Gameplay not tested.

## Other reviewed paths and limits

- `EnergyManager.handleBurstCast / confirmBurstCast`: pending burst waits for confirmation, expires if not confirmed, and has duplicate suppression. Concurrent invocations/late confirms after team swaps remain a test hypothesis; no timing constants changed on source intuition.
- `getCastingAvatarEntityForEnergy`: maps direct caster or client-gadget original owner to a team member. Real off-field Columbina E particle creation still needs authorized packet traces; unseen gadget ownership is not assumed.
- `ShareCDHelper`: shared dive/absorb cooldowns use scene-local time and data-driven max charges. It is not proof of Columbina's normal E/Q cooldowns. Test scene transition/reload separately; no cooldown numeric changes.
- `DoActionByElementReactionMixin` and `LaumaC1HealHelper`: Lunar Bloom mixin/GV paths can signal healing. Verify actual reaction and cooldown before changing trigger semantics.
- `handleUpdateMoonOvergrowValue`: update packet mirrors Dew and signals Lauma helper; source alone does not establish whether SET payloads include consumption, initialization and duplicate reports, so no speculative behavior change.
- `DPSReactionHelper` labels reactions but is not full damage calculation parity; real client tests still required.
- Prior team-zero Dew fix is preserved; this independent branch changes only refill safety.

## Live matrix (pending)

1. Ordinary avatar quest that refills energy when partly depleted: changes once, then capped; a burstless trial character does not crash or misreport.
2. Mixed team with ordinary/special-energy/burstless avatars: the valid members still receive existing refill behavior; test party swap and relog.
3. Columbina E active and off-field: correct particle ownership/element/count, no duplicate per legitimate event. Q: successful cast/confirmation versus canceled cast and late duplicate; actual energy and cooldown on client and server agree.
4. Lunar Bloom, Charged, Crystallize with positive and negative controls; check actual damage, not just DPS classifier. E/Q/constellation effects remain unverified.
