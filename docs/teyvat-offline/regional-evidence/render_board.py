#!/usr/bin/env python3
"""Render English and Turkish human views from JSON (no network, no resource pack)."""
import json
from pathlib import Path
from validate_board import validate

ROOT=Path(__file__).resolve().parent
b=json.loads((ROOT/"REGIONAL_PROGRESS.json").read_text(encoding="utf8"))
summary=validate(b)
headers={
"en":"""# Regional story evidence board — 7.3.0

**Baseline:** Grasscutter 7.3.0-15, pinned upstream `d39e7352260b8962eec408096401da895a0aa840`. Fork candidate `62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3`. Date: 28 December 2026.

Eight regions and three separately tracked categories (Archon, Story, World). This is a **documented evidence inventory**, not a complete quest database or new full Story Walk. All eight regions' own client and full-walk status remain NOT_TESTED. The full walk is blocked here because verified authorized scene data and real runtime prerequisites have not been established. No proprietary/client data, user's computer, or paid resources were used.

The regional World category includes **explicitly marked world-system context**, not only World Quests; e.g., chest, puzzle, fishing or weather evidence does not count as completed quests. The machine-readable JSON labels these scope kinds separately. IDs appear only where pinned docs name them; no missing IDs are inferred from names. Counts belong to the documented scope, not a claim of regional completion.

**Actual fork evidence:** Stage3 Java 2,210 pass / 0 fail / 6 skipped (2,216 total), Python 67/67, including the story report's synthetic tests (0/2 before, 2/2 after). The fixed report distinguishes assisted/skipped/forced/unrecorded completion. None of these tests is a game playthrough.

| Status | Meaning |
|---|---|
| NOT_TESTED | No evidence at this scope, or our client/walk remains untested. |
| BLOCKED | Explicit missing data, script or observed blocker; does not necessarily block an entire region. |
| SKIPPED | Reported bypass or skipped step/fight; not natural completion. |
| FORCED | Explicit forced completion, e.g. command; not played. |
| SOURCE_FIXED | Source implementation or correction exists; no claim of live verification for that item. |
| AUTOMATED_VERIFIED | Server-side walk or scoped automatic test reported; not proof of visual/fight correctness. |
| CLIENT_VERIFIED | **Upstream maintainer** reports actual client operation for explicitly scoped item. Not an independent fork result. |

The origin column identifies `UPSTREAM_REPORTED`, `FORK_SYNTHETIC`, and `NO_REGIONAL_EVIDENCE`. P0 is the next-client critical path; P1 next relevant checks; P2 later region/dependency checks. No progress percentages: incomplete and differently scoped denominators make such a percentage invalid.

## Read carefully: conflicting snapshots

- Pinned story.md (2026-12-26) and changelog report Nod-Krai VI–X server traversal with skips. Older dev/story-walk.md states a stop at 602731 and unreached VII–X. Treat the former as newer upstream reporting, keep historical caveat, and require a fresh authorized, versioned walk for current certainty.
- status.md reports **149** broken World Quests not offered. dev/quest-data-gaps.md separately reports **345** excluded/125 retained of **470** broken World Quests in a 7.2 scan. Do not derive an improvement count by subtracting these, or treat either as a regional denominator.
- 7.2 scan totals: Archon 303 mains (106 with unplayable steps, 1,114 unplayable steps); Story 467 mains (102 affected, 684 unplayable); World 3,118 mains (470 affected, 1,826 unplayable). Latest status describes 49 Story Key quests in automatic menu/walk tests, 18 Tribal Chronicles acts in server tests, 102 Hangout endings in server tests. These are global counts with scope limits.
- One hidden unplayable step reported between Prologue and Sumeru Act V is cross-region, not one gap per region. Resource scan counts for later acts are not unique by region and must not be added indiscriminately.
- Snezhnaya main quest IDs 7025, 7026, 7027, 7029 are explicitly not part of the Act VI chain even though carrying its chapter ID; they are not started by that act. No completion or blockage is inferred.
- The furthest continuous upstream real playthrough is *The Fond Farewell* (Liyue Act III). The named 18 completed story/side quests are kept in [JSON](REGIONAL_PROGRESS.json); where documentation does not establish a regional/type label, it is left unassigned.

""",
"tr":"""# Bölgesel hikâye kanıt panosu — 7.3.0

**Referans:** Grasscutter 7.3.0-15, upstream `d39e7352260b8962eec408096401da895a0aa840`. Fork aday `62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3`. Tarih: 28 Aralık 2026.

Sekiz bölge, üç ayrı kategori (Archon, Story, World). Bu **belgelere dayalı kanıt envanteri**, tam görev veritabanı veya yeni tam Story Walk değildir. Sekiz bölgenin de bizim gerçek istemci/tam bölgesel yürüyüş durumumuz NOT_TESTED. Tam Walk burada doğrulanmış izinli sahne verileri ve gerçek çalışma önkoşulları sağlanmadığından engelli. Oyun istemcisi/varlığı, kullanıcı bilgisayarı veya ücretli kaynak kullanılmadı.

Bölgesel World kategorisi **ayrı etiketlenen dünya sistemi bağlamı** da içerir (sandık, bulmaca, balık, hava vb.); bunlar tamamlanmış World Quest sayılmaz. JSON kapsam türünü ayırır. ID yalnız sabit belgede açıkça belirtilmişse kullanılır; adından kimlik uydurulmaz. Sayılar ait oldukları belge kapsamıdır, bölge tamamlanma yüzdesi değildir.

**Gerçek fork kanıtı:** Stage3 Java 2.210 başarılı / 0 başarısız / 6 atlanan (toplam 2.216), Python 67/67; hikâye raporu sentetik öncesi 0/2, sonrası 2/2. Düzeltilen rapor yardımlı/atlanan/zorlanan/kayıtsız tamamlanmayı ayırıyor. Hiçbiri gerçek oyun oturumu değildir.

| Durum | Anlam |
|---|---|
| NOT_TESTED | Bu kapsamda kanıt yok veya bizim istemci/yürüyüş denenmedi. |
| BLOCKED | Açıkça eksik veri/script veya gözlenmiş engel; tüm bölgenin kitlendiği anlamına gelmez. |
| SKIPPED | Bildirilmiş bypass/atlama; doğal tamamlanma değildir. |
| FORCED | Komut vb. zorla tamamlanma; oynanmış değil. |
| SOURCE_FIXED | Kaynakta uygulama/düzeltme var; bu kayıt için canlı doğrulama iddiası yok. |
| AUTOMATED_VERIFIED | Sunucu yürüyüşü veya belirli otomatik test bildirildi; görüntü/dövüş doğrulaması değil. |
| CLIENT_VERIFIED | **Upstream geliştiricinin** belirli kapsamda gerçek istemci gözlemi; kendi fork sonucumuz değil. |

Köken `UPSTREAM_REPORTED` (upstream raporu), `FORK_SYNTHETIC` (bizim sentetik kaynak testi), `NO_REGIONAL_EVIDENCE` (bölgesel kanıt yok). P0 ilk kritik gerçek istemci zinciri; P1 sıradaki ilgili kontrol; P2 sonraki bölge/bağımlılıklar. Kapsam ve payda eksik olduğundan ilerleme yüzdesi üretilmedi.

## Karışan belge kapsamları

- Sabit story.md (26 Aralık) ve changelog Nod-Krai VI–X sunucu yürüyüşünün atlamalarla sona ulaştığını bildirir. Daha eski dev/story-walk.md 602731'de durma ve VII–X'e ulaşılmama kaydı taşır. Yeni raporu upstream'in sonraki beyanı olarak al, eski engel notunu koru; güncel kesinlik için izinli, sürümlü yeni yürüyüş gerekir.
- status.md **149** bozuk World Quest açılmadı diyor. dev/quest-data-gaps.md 7.2 taramasında **470** bozuk World Quest'in **345**'i kapalı, 125'i tutulmuş diyor. Farklı belge kapsamlarından çıkarma/toplama yaparak düzeltme veya bölgesel oran bulma.
- 7.2 taraması: Archon 303 ana (106 sorunlu ana, 1.114 oynanamaz adım); Story 467 ana (102 etkilenmiş, 684 oynanamaz); World 3.118 ana (470 etkilenmiş, 1.826 oynanamaz). Yeni status belgesi 49 Story Key görevini otomatik menü/yürüyüşte, 18 Tribal Chronicles act'i sunucu testinde, 102 Hangout sonunu sunucu testinde bildirir. Bunlar kapsamı sınırlı genel sayılardır.
- Prologue–Sumeru Act V ortak aralığındaki bir gizli oynanamaz adım, her bölgeye bir sorun diye yazılamaz. Sonraki act tarama sayıları bölgesel benzersiz payda değildir, körlemesine toplanmamalı.
- Snezhnaya 7025, 7026, 7027, 7029 ana görevleri Act VI chapter taşısa da o act'in parçası değildir ve act tarafından başlatılmıyor. Tamamlanma/engel uydurulmadı.
- Upstream kesintisiz gerçek hikâye *The Fond Farewell* (Liyue Act III) sonuna kadar. Tamamlandığı bildirilen 18 hikâye/yan görev adı [JSON](REGIONAL_PROGRESS.json) içinde; belge bölge/tür belirtmediği yerde atama yapılmadı.

"""
}
kind_labels={
"en":{"archon":"Archon Quests","story":"Story Quests","world":"World Quests and explicitly scoped world context"},
"tr":{"archon":"Archon görevleri","story":"Karakter hikâyeleri","world":"World Quest'ler ve ayrı etiketli dünya bağlamı"}
}
for lang in ["en","tr"]:
    out=[headers[lang]]
    count_line = ("Evidence inventory: " if lang=="en" else "Kanıt envanteri: ") + f"{summary['regions']} / {summary['categories']} / {summary['evidence_items']}." 
    out.append(count_line + (" Regions / category panels / evidence items (not completed quest counts)." if lang=="en" else " Bölge / kategori paneli / kanıt maddesi (tamamlanmış görev sayısı değil)."))
    out.append("")
    out.append("Status counts: " if lang=="en" else "Durum sayıları: ")
    out.append(", ".join(f"{k}={v}" for k,v in summary["status_counts"].items())+".")
    out.append("")
    for r in b["regions"]:
        out += [f"## {r['name_'+lang]}",""]
        for category,entries in r["categories"].items():
            out += [f"### {kind_labels[lang][category]}","","| Priority | Status / origin | Scope | Source |" if lang=="en" else "| Öncelik | Durum / köken | Kapsam | Kaynak |","|---|---|---|---|"]
            for e in entries:
                body=e["scope_"+lang]
                if e["scope_kind"]=="world_system_context_not_quest_completion":
                    body=("**World-system context (not quest completion):** " if lang=="en" else "**Dünya sistemi bağlamı (görev tamamlaması değil):** ")+body
                if e["scope_kind"]=="world_quest_coverage_gap":
                    body=("**Coverage gap:** " if lang=="en" else "**Kapsam açığı:** ")+body
                if e.get("known_ids"):
                    body += " IDs: " + "; ".join(f"{i['kind']} "+", ".join(map(str,i['values'])) for i in e["known_ids"])+"."
                if e.get("limit_"+lang):
                    body += " "+e["limit_"+lang]
                refs=" ".join(f"[{k}]({b['sources'][k]['url']})" for k in e["references"])
                out.append(f"| {e['priority']} | {e['status']} / {e['origin']} | {body.replace('|','/')} | {refs} |")
            out.append("")
    tail_en="## Next session\n\n[Real-client and opt-in authorized story diagnostic plan](PLAYTEST_NEXT_EN.md). The [machine-readable inventory](REGIONAL_PROGRESS.json) is structurally checked by `validate_board.py` and rendered by `render_board.py`. These tools do not discover quest data or assert actual completion. Never publish unreviewed resources, real saves, identifying logs or a client. No PR opened."
    tail_tr="## Sıradaki oturum\n\n[Gerçek istemci ve izinli/isteğe bağlı hikâye diagnostik planı](PLAYTEST_NEXT_TR.md). [Makine okunur envanter](REGIONAL_PROGRESS.json) `validate_board.py` ile yapısal denetlenir, `render_board.py` ile üretilir. Bu araçlar görev verisi keşfetmez ve gerçek tamamlanma iddiasında bulunmaz. İncelenmemiş oyun kaynaklarını, gerçek kayıtları, kimlikli logları veya istemciyi yayımlama. PR açılmadı."
    out.append(tail_en if lang=="en" else tail_tr)
    (ROOT/f"REGIONAL_PROGRESS_{lang.upper()}.md").write_text("\n".join(out)+"\n",encoding="utf8")
