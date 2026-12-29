"""Read-only structural quest inventory; no text, narrative, asset content, or inferred regions."""
import argparse
import collections as C
import json
from pathlib import Path

def idnum(x):
    if type(x) is not int or x <= 0:
        raise ValueError("nonpositive_or_invalid_id")
    return x

def inventory(root):
    root=Path(root); mains={}; subs={}; duplicates=[]; empty=C.Counter(); bad=0
    for p in sorted((root/"BinOutput"/"Quest").glob("*.json")):
        try:
            j=json.loads(p.read_text()); mid=idnum(j["id"]); kind=j.get("type") or "UNSPECIFIED"
            rows=[idnum(s["subId"]) for s in j.get("subQuests",[])]
            if mid in mains:
                duplicates.append(mid)
                continue
            mains[mid]=kind
            if not rows: empty[kind]+=1
            for sub in rows: subs.setdefault(sub,[]).append(mid)
        except (OSError,ValueError,KeyError,TypeError): bad+=1
    excel=json.loads((root/"ExcelBinOutput"/"QuestExcelConfigData.json").read_text())
    rows=C.defaultdict(list)
    for x in excel: rows[idnum(x["subId"])].append(idnum(x["mainId"]))
    ch=json.loads((root/"ExcelBinOutput"/"ChapterExcelConfigData.json").read_text())
    both=[x for x in ch if x.get("beginQuestId") and x.get("endQuestId")]
    subtypes=C.Counter(mains[parents[0]] if len(set(parents))==1 else "AMBIGUOUS" for parents in subs.values())
    mismatches=[k for k in sorted(subs.keys() & rows.keys()) if set(subs[k])!=set(rows[k])]
    return {
        "scope":"resource_metadata_only_not_playable_scope_or_completion",
        "unique_main_ids":len(mains),"main_by_declared_type":dict(sorted(C.Counter(mains.values()).items())),
        "unique_sub_ids":len(subs),"sub_rows":sum(map(len,subs.values())),
        "sub_by_parent_declared_type":dict(sorted(subtypes.items())),
        "empty_main_by_declared_type":dict(sorted(empty.items())),
        "duplicate_main_ids":sorted(set(duplicates)),"ambiguous_sub_parent_ids":[k for k,v in sorted(subs.items()) if len(set(v))>1],
        "unreadable_main_files":bad,"excel_rows":len(excel),"excel_unique_sub_ids":len(rows),
        "excel_duplicate_sub_ids":[k for k,v in sorted(rows.items()) if len(v)>1],
        "only_bin_sub_count":len(subs.keys()-rows.keys()),"only_excel_sub_count":len(rows.keys()-subs.keys()),
        "parent_mismatch_sub_ids":mismatches,
        "chapter_rows":len(ch),"chapter_unique_ids":len({x.get("id") for x in ch}),
        "chapter_both_endpoints":len(both),"chapter_both_endpoints_known":sum(x["beginQuestId"] in subs and x["endQuestId"] in subs for x in both),
        "region_mapping":"NOT_VERIFIED","actual_client_verified":"NOT_MEASURED"
    }

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__); p.add_argument("resource_root"); a=p.parse_args()
    print(json.dumps(inventory(a.resource_root),indent=2,sort_keys=True))
