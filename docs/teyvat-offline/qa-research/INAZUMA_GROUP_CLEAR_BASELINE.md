# Inazuma main story first scoped blockers / Inazuma ilk ana hikâye hedefleri
29 Dec 2026. Explicit metadata chapter joins for 1201–1204 (source chapter II Inazuma; no region inference by ID). 1201 39 simulated done, 1202 71 done +1 forced, 1203 33 done +2 forced, 1204 80 done, total 223 simulated done +3 forced; no waiting in these joins. No real client natural completion. 
All three target finish conditions CLEAR_GROUP_MONSTER. Raw Excel beginExec incomplete; **server restored_execs_6_5.json verified** (lines108,116,119) supplies exact actions; actual loaded QuestData must be checked, not assume raw resource alone. 
| Sub | Parent | Exact restored action | Local script initial / suites | Test |
|---|---|---|---|---|
|200502|2005|scene3 133221001 suite2|init1 empty, suite2 three (1002,1003,1004), no triggers, ban_refresh true both|Actual begin, three real deaths, finish suite1 empty.|
|200911|2009|scene3 133212147 suite2|init1 empty, suite2 five (147001–147005), no triggers, ban_refresh true both|Actual begin and 4 partial + final death; no finish suite asserted.|
|200922|2009|REGISTER_DYNAMIC_GROUP_ONLY params 133212145,0|init1 two (145002,145003), one trigger, suite2 empty, both ban_refresh true|Actual dynamic registration/loading and trigger effects, not manual substitute.|
Current Stage5b next candidate only after packed regressions; no real gameplay route yet. Earlier outstanding native client acceptance: 30602 trial-avatar login; 100314 scene reentry (server replay passed), four Mondstadt + five Liyue battle fixture evidence. 
**TR:** İlk dört Inazuma ana hikâye bölümü için 223 simüle +3 zorla adım ayrıldı. Üçü de gerçek grup savaşıyla ilgili. Ham kaynakta eksik başlangıç eylemlerinin mevcut sunucu restore dosyasında tanımlı olduğu görüldü; gerçek çalışma zamanı ve sunucu mekanizmasını sınayacağız. No spoilers/assets exported.
