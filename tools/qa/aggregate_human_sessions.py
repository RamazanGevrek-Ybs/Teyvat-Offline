#!/usr/bin/env python3
"""Read-only aggregate of local QA diagnostics. Outputs only safe counts/quest IDs."""
import argparse
from collections import Counter
from datetime import datetime
import json
from pathlib import Path
import re
from statistics import median

ID = re.compile(r"[a-f0-9]{32}")
Q = re.compile(r"^(\S+) uid=\d+ (start|finish|fail) main=(\d+) sub=(\d+)$")
E = re.compile(r"^(\S+) session=([a-f0-9]{32}) seq=(\d+) kind=(\w+) scene=(-?\d+) load=(-?\d+) a=(-?\d+) b=(-?\d+) c=(-?\d+)$")
QUESTS = ("quest_start", "quest_finish", "quest_fail")
# Pinned 7.3 PacketOpcodes / QuestContent enums, not inferred from names.
PACKETS = {179:"NpcTalkRsp",2019:"CutSceneEndNotify",2159:"PostEnterSceneRsp",2297:"CutSceneBeginNotify",3146:"AddQuestContentProgressRsp",4095:"EnterSceneReadyRsp",4107:"EnterSceneDoneReq",4492:"EnterSceneReadyReq",8167:"EnterSceneDoneRsp",20658:"AddQuestContentProgressReq",21559:"PostEnterSceneReq",23579:"CutSceneFinishNotify",24530:"PlayerEnterDungeonRsp",26297:"NpcTalkReq",26399:"PlayerEnterDungeonReq",26449:"SceneInitFinishRsp",27561:"_AddQuestContentProgressBatchReq",28255:"PlayerEnterSceneNotify",29298:"SelectWorktopOptionReq",29835:"SceneInitFinishReq"}
QUEUED = {2:"COMPLETE_TALK",4:"FINISH_PLOT",7:"CLEAR_GROUP_MONSTER",9:"ENTER_DUNGEON",17:"ENTER_ROOM",20:"LUA_NOTIFY",22:"COMPLETE_ANY_TALK",24:"ADD_QUEST_PROGRESS",149:"LEAVE_SCENE",155:"GADGET_STATE_CHANGE",177:"PRESENT_AT_SPECIFIC_SCENE"}
EXPECTED = [("packet_in",4492),("packet_out",4095),("packet_in",29835),("packet_out",26449),("packet_in",4107),("packet_out",8167),("packet_in",21559),("packet_out",2159)]
def time(x):
    return datetime.fromisoformat(x.replace("Z", "+00:00"))
def read_jsonl(path):
    if not path.is_file(): return []
    if path.stat().st_size > 16 * 1024 * 1024: raise ValueError("log exceeds bounded size")
    return [json.loads(line) for line in path.read_text().splitlines() if line.strip()]
def read_json(path):
    return json.loads(path.read_text()) if path.is_file() else {}
def ids(rows, kind):
    return sorted({int(x["sub"]) for x in rows if x.get("kind")==kind})
def pairs(rows, kind):
    return {(int(x["main"]),int(x["sub"])) for x in rows if x.get("kind")==kind}
def scene_sequences(rows):
    trace = sorted((x for x in rows if "seq" in x), key=lambda x:x["seq"])
    seq = [x["seq"] for x in trace]
    chunks=[]
    for x in trace:
        if x["kind"]=="scene_begin": chunks.append([x])
        elif chunks: chunks[-1].append(x)
    elapsed=[]; complete=0; ordered=0
    for segment in chunks:
        wire=[x for x in segment if x["kind"]=="scene_native_wire"]
        posts=[x for x in segment if x["kind"]=="scene_native_post"]
        if len(posts)!=1: continue
        complete+=1
        cursor=0
        for x in segment:
            if cursor<len(EXPECTED) and (x["kind"],x.get("a"))==EXPECTED[cursor]:
                cursor+=1
        if ([x["a"] for x in wire]==[0,1,2] and len({x["b"] for x in wire})==1
            and all(x.get("c",0)!=0 for x in wire) and wire[-1]["seq"]<posts[0]["seq"]
            and cursor==len(EXPECTED)):
            ordered+=1
            elapsed.append((time(posts[0]["time"])-time(segment[0]["time"])).total_seconds())
    return {"trace_rows":len(trace),"duplicate_sequence":len(seq)-len(set(seq)),
            "sequence_gaps":max(seq)-min(seq)+1-len(set(seq)) if seq else 0,
            "begins":len(chunks),"native_posts":complete,"full_ordered_epochs":ordered,
            "begin_to_post_s":({"min":round(min(elapsed),3),"median":round(median(elapsed),3),
                               "max":round(max(elapsed),3)} if elapsed else None)}
def aggregate(root, early=None):
    sessions=[]; rows_all=[]; by_session={}; speed_all=Counter()
    for p in root.glob("**/diagnostics/events.jsonl"):
        sid=p.parent.parent.name
        if not ID.fullmatch(sid): continue
        rows=read_jsonl(p)
        if not rows: continue
        if sid in by_session: raise ValueError("duplicate session directory")
        if any(x.get("session")!=sid for x in rows): raise ValueError("mismatched session")
        by_session[sid]=rows; rows_all.extend(rows)
        summary=read_json(p.parent/"session-summary.json")
        counts=Counter(x["kind"] for x in rows)
        if summary and counts != Counter(summary.get("event_counts",{})): raise ValueError("summary mismatch")
        speeds=Counter((str(x.get("requested","unknown")),str(x.get("result","unknown"))) for x in read_jsonl(p.parent/"speed-requests.jsonl"))
        speed_all.update(speeds)
        grants=Counter(x.get("kind","unknown") for x in read_jsonl(p.parent/"qa-manual-actions.jsonl"))
        tele=[x for x in rows if x["kind"]=="telemetry"]
        start=min(time(x["time"]) for x in rows)
        last=max(time(x["time"]) for x in rows)
        sessions.append((start,sid,{
            "seconds_observed":round((last-start).total_seconds(),3),
            "event_counts":dict(counts),
            "quest_ids":{k.removeprefix("quest_"):ids(rows,k) for k in QUESTS},
            "unique_main_sub_pairs":{k.removeprefix("quest_"):len(pairs(rows,k)) for k in QUESTS},
            "main_count":{k.removeprefix("quest_"):len({m for m,_ in pairs(rows,k)}) for k in QUESTS},
            "scene_sequence":scene_sequences(rows),
            "speed_provenance":summary.get("speed","summary_absent"),
            "speed_request_counts":{"|".join(k):v for k,v in sorted(speeds.items())},
            "artificial_grant_observed":bool(grants),
            "manual_action_counts":dict(grants),
            "cpu_temp_max_c":max((x["cpu_temp_c"] for x in tele if "cpu_temp_c" in x),default=None),
            "available_ram_min_mib":min((x["MemAvailable_MiB"] for x in tele if "MemAvailable_MiB" in x),default=None),
            "summary_present":bool(summary),
            "server_trace_dropped":summary.get("server_trace_dropped"),
            "reader_truncation_events":summary.get("reader_truncation_events"),
            "automatic_suspect_count":len(summary.get("automatic_suspect_reports",[]))
        }))
    # Compare raw evidence without adding it to canonical session counts.
    raw_events={sid:set() for sid in by_session}; raw_event_rows=0; raw_quest=Counter()
    for p in root.glob("**/qa-event-trace.log"):
        for line in p.read_text().splitlines():
            m=E.fullmatch(line)
            if not m: continue
            raw_event_rows+=1
            if m[2] in raw_events:
                # Compare exact numeric field tuple internally. No tokens are emitted.
                raw_events[m[2]].add((int(m[3]),m[4],*(int(m[i]) for i in range(5,10))))
    for p in root.glob("**/quest-trace.log"):
        for line in p.read_text().splitlines():
            m=Q.fullmatch(line)
            if m: raw_quest[(time(m[1]),"quest_"+m[2],int(m[3]),int(m[4]))]+=1
    matches=0; raw_only=0; canonical_only=0
    for sid,rows in by_session.items():
        canonical={(x["seq"],x["kind"],*(x[k] for k in ("scene","load","a","b","c"))) for x in rows if "seq" in x}
        matches+=len(canonical & raw_events[sid])
        raw_only+=len(raw_events[sid]-canonical)
        canonical_only+=len(canonical-raw_events[sid])
    canonical_quest=Counter((time(x["time"]),x["kind"],int(x["main"]),int(x["sub"])) for x in rows_all if x["kind"] in QUESTS)
    result={"schema":"teyvat-human-qa-aggregate/v1","session_count":len(sessions),
            "sessions":[{"session_alias":f"S{i:02d}",**x[2]} for i,x in enumerate(sorted(sessions),1)],
            "all_sessions":{"event_counts":dict(Counter(x["kind"] for x in rows_all)),
                            "unique_quest_ids":{k.removeprefix("quest_"):ids(rows_all,k) for k in QUESTS},
                            "unique_main_sub_pairs":{k.removeprefix("quest_"):len(pairs(rows_all,k)) for k in QUESTS},
                            "unique_main_count":{k.removeprefix("quest_"):len({m for m,_ in pairs(rows_all,k)}) for k in QUESTS},
                            "speed_request_counts":{"|".join(k):v for k,v in sorted(speed_all.items())},
                            "queued_types":dict(Counter(QUEUED.get(x["a"],"UNKNOWN") for x in rows_all if x["kind"]=="quest_queued")),
                            "packet_direction_names":dict(Counter(x["kind"]+"|"+PACKETS.get(x["a"],"UNKNOWN") for x in rows_all if x["kind"] in ("packet_in","packet_out"))),
                            "dungeon_result_counts":dict(Counter(str(x["c"]) for x in rows_all if x["kind"]=="dungeon_result")),
                            "npc_unique_talk_ids_count":len({x["a"] for x in rows_all if x["kind"]=="npc_talk"}),
                            "native_post_scene_count":len({x["scene"] for x in rows_all if x["kind"]=="scene_native_post"})},
            "raw_reconciliation":{"raw_event_rows":raw_event_rows,"exact_numeric_event_matches":matches,
                                  "raw_only_event_keys":raw_only,"canonical_only_event_keys":canonical_only,
                                  "raw_quest_rows":sum(raw_quest.values()),"canonical_quest_rows":sum(canonical_quest.values()),
                                  "exact_quest_multiset_matches":sum((raw_quest & canonical_quest).values()),
                                  "raw_only_quest_rows":sum((raw_quest-canonical_quest).values()),
                                  "canonical_only_quest_rows":sum((canonical_quest-raw_quest).values())}}
    if early and early.is_file():
        q=[m for l in early.read_text().splitlines() if (m:=Q.fullmatch(l))]
        early_pairs={(int(m[3]),int(m[4])) for m in q if m[2]=="start"}
        result["earlier_unsegmented_quest_trace"]={"counts":dict(Counter(m[2] for m in q)),"unique_start_pairs":len(early_pairs),"overlap_human_start_pairs":len(early_pairs & pairs(rows_all,"quest_start")),"union_start_pairs":len(early_pairs | pairs(rows_all,"quest_start")),"not_in_human_session_totals":True}
    return result

if __name__=="__main__":
    ap=argparse.ArgumentParser()
    ap.add_argument("root",type=Path)
    ap.add_argument("--early-quest-trace",type=Path)
    args=ap.parse_args()
    print(json.dumps(aggregate(args.root,args.early_quest_trace),ensure_ascii=False,sort_keys=True,indent=2))
