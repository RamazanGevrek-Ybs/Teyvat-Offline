# Story Walk and native evidence / Story Walk ile gerçek istemci kanıtını ayırma

## Source review
The pristine v16 [StoryWalkTest.java](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/reference/upstream-v7.3.0-16-pristine/src/test/java/emu/grasscutter/game/quest/StoryWalkTest.java) is useful for discovery, not a full player substitute. It does the following deliberately:
- lines 163–188: iterates scripted finish conditions, directly triggers a quest event;
- lines 194–223: inserts required items into inventory and submits hand-in;
- lines 226–240: raises Adventure Rank to gate rank;
- lines 243–270: triggers start talk and opens story keys;
- lines 273–297: calls step.finish() for certain blocked cases, recording skipped;
- lines 387–415: directly sets region triggers, unlocked points, Lua progress, obtained inventory, completed dungeon bit and game time.
The `finishedOrder` therefore contains both direct synthetic condition paths and forced steps; **it is not a natural route**. Existing strict policy and snapshot tools remain; do not remove or rewrite them. Actual client traces establish phase order and real finish-event observations, not whether every prerequisite was natural. User gave QA currency and AR aids; exclude normal economy claims.

TR: Mevcut otomatik yürüyüş görev koşullarını doğrudan bildirebilir, eşya/AR ekleyebilir ve takılan görevi zorla bitirebilir. Bu bir keşif aracıdır. Gerçek istemci davranışını kanıtlamaz. Özellikle `ReportedScenePresenceFixture` ve `PackedDungeonPresenceFixture` eski sahne tokenini doğrudan gönderiyor; native 7.3 istemci alanlarının farklı temsillerini ölçmüyor. Böyle bir testte PASS, telde gerçek token eşitliğini kanıtlamaz. Aynı şekilde point22 ile başlayan eski sentetik test, actual113 gibi geçerli girişlerin reddedilmesini haklı çıkarmaz.

## Reusable evidence crosswalk
Added a dependency-free tool accepting sanitized numeric native finish IDs with speed/assistance context and optional StoryWalk JSON journal. Outputs disjoint matches (done, forced, skipped/unplayable, seeded, unknown, conflicting), native-only and walk-only IDs, unique observed IDs and provenance. Does not equate event counts with unique quest completions; missing walk journal means coverage unknown rather than failure. Conflicting duplicate journal entries never promoted to done. Example:
```sh
python3 tools/teyvat-offline/story_native_crosswalk.py sanitized_native.json --walk build/story-walk-from.json --out crosswalk.json
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s tools/teyvat-offline -p 'test_story_native_crosswalk.py' -v
```
Cloud CPU measured **6/6 unit tests passed**, no resources/client/save required. Code SHA256 b1e98bba930cfbe9a16b3dabfddd14fd8f2ddc413ab20156a1b6cab2447fe7b1; test SHA256 3d79379a4fa8e95bef4a9d3162ea1759afdd63c615befdb6740b2054cca4faeb. 
Actual current full StoryWalk journal is not in cloud workspace; no percentage or real overlap fabricated; next compare to locally authorized existing journal if available. The production source tree does not change.

## Actual aggregate ingestion (22:39 TRT)
Independent sanitized [10-session aggregate](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/b1c5f0841b96a9eee1f39455c314ee076c5ac58f/docs/teyvat-offline/qa-human-session-aggregate/HUMAN_QA_AGGREGATE.json) contains **168 finish events / 167 unique IDs**. The schema intentionally exports unique IDs per session, so crosswalk input has 167 observations and must not be mistaken for 168 raw events. All 167 in the final assisted mixed-request session, native per-event speed undetermined. No grant observation in other sessions is not proof of no assistance. Updated implementation reads the aggregate directly and passes **7/7** unit tests. Updated SHA256 code 35836039ee0b9dbb79a830a077fe463e9cc8cf530b8776a144d344b52e4dbcc9, tests 7c5b701c34a3ec6aa57449eb682c8ad9d54bf3e3d6faecec6ba47601c38bc24e. [Measured crosswalk result](NATIVE_CROSSWALK_20261229.json) explicitly leaves walk comparison null because no full journal was located in the cloud workspace. No fake overlap, story completion or actual per-event speed claims.

Separate upstream source restoration: [Theater room-entry exact v16 blob](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/commit/a5e4490821599e9d624b890bfea33d1b3d4ed7a7) on separate branch, not deployed; independent behavior test pending.

## Actual saved-journal crosswalk (22:39 TRT; supersedes earlier no-journal note)
Independent local log analyst located three saved StoryWalk journals, sanitized IDs/status only [source](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/f51317f2fe8a64d221dc6cde327001deff5f5147/docs/teyvat-offline/qa-human-session-aggregate/STORYWALK_SANITIZED_JOURNALS.json). Ran the actual Python tool against all three in cloud; [numeric results](NATIVE_STORYWALK_CROSSWALK_20261229.json).

| Saved journal | Unique walk IDs | Native intersection done (simulated) | Native intersection forced | Native-only in this journal | Walk-only, not observed native |
|---|---:|---:|---:|---:|---:|
| Baseline discovery |5967|164|1|2|5802|
| Stage5f pass2 discovery |5965|164|1|2|5800|
| Strict partial Mondstadt |57|57|0|110|0|

Native 37303 was forced in both discovery journals, yet its finish event appeared during real client QA. Native 30303 and 37603 absent from both full discovery journals. These are now the next source-backed mechanism investigation candidates. Strict partial coverage is deliberately not a complete story run. Do not count artificial test grants or assisted mixed-speed play as normal economy/route proof; investigate associated events individually before attributing success or failure. All saved journals and upstream data unchanged.
