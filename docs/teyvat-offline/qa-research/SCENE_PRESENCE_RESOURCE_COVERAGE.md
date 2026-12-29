# Scene-presence resource coverage / Sahne varlığı kaynak durumu

Source-only, local authorized resource pack, all supplemental BinOutput Quest finish conditions of type PRESENT_AT_SPECIFIC_SCENE. 361 unique referenced child quest IDs; 367 distinct (scene ID, quest ID) relations; 153 distinct scene IDs, zero parser errors. This is not the scope of the entire story, nor completion or confirmed failure.

| File coverage | Scenes | Relations |
|---|---:|---:|
| Root + at least one block | 101 | 249 |
| Root only | 28 | 65 |
| Groups without root/block | 7 | 12 |
| Blocks without root | 2 | 3 |
| No scene script files | 15 | 38 |
| Total | 153 | 367 |

52 scenes / 118 relations lack the root+block combination. Some deliberately simple scenes, personal rooms or built-in fallbacks may work without blocks; root+block itself does not prove valid or complete content. Thus these are resource-risk candidates, not 52 proven broken scenes. Actual server proof currently: 20375 refused (missing block), 20378 threw on missing root then safe refusal with Stage5j. 20385 is the other block-without-root candidate, two distinct references. 20376 group-only;20396 absent. Focus next on functional mechanics supported by available source, no invented or downloaded unauthorized files.

TR: Araç yalnız dosya varlığı ve sayısal görev/sahne bağıntılarını sayar; hikâye metni veya ham varlıkları dışa aktarmaz. 52 sahnenin eksik olabileceğini gösterir, hepsinin oynanamaz olduğunu göstermez. Kullanıcıya yüzde100 ilerleme iddiası sunulamaz. Eksik kaynak nedeniyle engellenen bölümler ayrıca takip edilecek.

Reproduce `python3 tools/teyvat/scene_presence_resource_audit.py <authorized-local-resource-root>`; output JSON, zero parse errors measured, local inventory SHA256 8ed19c7968640d24c9bf71cc08b22ea0ace4af6c57f86ebe8c06b71041e8e71e. Synthetic five-class + duplicate/parse error test passed (`cd tools/teyvat && python3 -B -m unittest test_scene_presence_resource_audit`). Exact tool/test 93f019e/8a92eb3. No resource archive or raw game data uploaded.
