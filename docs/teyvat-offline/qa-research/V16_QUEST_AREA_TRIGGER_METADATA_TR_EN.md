# Quest-area trigger metadata (TR/EN)

TR: QuestAreaMonsterFilter.groupIds, QUEST_CONTENT_TRIGGER_FIRE sırasında param[0] okuyor; param boş olduğunda ArrayIndexOutOfBoundsException oluşuyor. SceneScriptManager.questAreaFor bu hatayı yakalayıp **bütün** filter'ı NONE'a indiriyor; böylece aynı quest'teki diğer geçerli grup kanıtı da kaybolabiliyor. Bir bozuk trigger satırının tüm grup seçimini bozmasını engellemek için tek length guard. Boş row yok sayılır, gerçek scene/group metadata ve dinamik/quest grup istisnası aynı kalır. Gerçek oyuncunun no-enemy veya taş/eskort sorununun bu olduğu iddia edilmez. 
- Actual Java method synthetic fixture, 5 yeni +5 mevcut test **8/10→10/10**. Malformed empty trigger followed by valid trigger now retains actual group and correctly blocks unrelated open-world monster nearby without blocking quest monster; malformed-only yields no group. Valid scene, wrong scene, missing trigger and null param unchanged.
- Matched clean + gather/cooldown candidate panel **189/191→191/191**, 45 containers, 0 fail/skip/abort. No actual resource row observed, no artificial quest/game state, no live or client test.

EN: Empty trigger parameters threw before the valid group search, causing the caller's fallback to discard all filtering. Single guard skips only absent evidence. Actual Java 8/10→10/10, matched panel189/191→191/191. No claim of a live malformed resource or game progress; no deployment.

Source SHA256 fb4073b0b31dcc26261bb31178054a827fc793ab7353fff411057916eb6a07e8.
Test SHA256 8959178bf7979a32f17539a4f704e6f98bd61925fe31160a348c1d787fe44c34.
Focus baseline be203ef21b7a252064c0f323db2124529bca97a0ab640c6de3b5038726939c94; candidate 7aae5ba1ca7936e869ff5b1b14dff9e6c4aa1c731603ae35c03fd5a88943e27d.
Combined baseline de47abb5db031dd868b92cf5ace79d4d4e84f3c305ab1cc1701504ecc9c40224; candidate 01af8cec976901c7a0ca6101f4d0ef44a462d9c3658b3f4e33742f69c191fe64.
