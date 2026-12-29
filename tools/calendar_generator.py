#!/usr/bin/env python3
"""Private calendar from verified upstream banner rows. Public stdout contains aggregate counts only."""
import argparse, collections, copy, datetime as dt, hashlib, json, os, pathlib, random
PERIOD=21*86400; COUNT=18
EXPECTED_SOURCE_SHA="dfbf3365281e00e4aef593457f1c0aff759c8cd2200b71e36696fabd669ed02a"
TYPES={"EVENT","CHARACTER","CHARACTER2","WEAPON"}
def digest(b):return hashlib.sha256(b).hexdigest()
def require(cond,msg):
    if not cond:raise ValueError(msg)
def canonical(x):return (json.dumps(x,ensure_ascii=False,sort_keys=True,separators=(",",":"))+"\n").encode()
def parse_anchor(v):
    t=dt.datetime.fromisoformat(v.replace("Z","+00:00"))
    require(t.tzinfo is not None,"anchor must include timezone")
    n=int(t.timestamp());require(0<n and n+COUNT*PERIOD<2**31,"anchor outside 32-bit banner epoch")
    return n
def phase_rows(rows):
    base=[r for r in rows if r["bannerType"] not in TYPES]
    grouped=collections.defaultdict(list)
    for r in rows:
        if r["bannerType"] in TYPES:
            require(type(r.get("beginTime")) is int and type(r.get("endTime")) is int,"invalid date row")
            grouped[r["beginTime"]].append(r)
    require(len({r["scheduleId"] for r in rows})==len(rows),"duplicate scheduleId in source")
    candidates=[]
    for k,v in sorted(grouped.items()):
        c=[r for r in v if r["bannerType"] in {"CHARACTER","CHARACTER2","EVENT"}]
        w=[r for r in v if r["bannerType"]=="WEAPON"]
        # Preserve an entire paired historical phase, never synthesize mismatched art or rateups.
        if not c or len(w)!=1:continue
        if any(not x.get("rateUpItems5") or not x.get("rateUpItems4") or not x.get("prefabPath") for x in v):continue
        candidates.append((k,v))
    return base,candidates
def sets(phase):
    v=phase[1];c=[r for r in v if r["bannerType"]!="WEAPON"];w=[r for r in v if r["bannerType"]=="WEAPON"]
    return tuple(set(y for x in group for y in x[f"rateUpItems{rarity}"]) for group in (c,w) for rarity in (5,4))
def quality(selection):
    counters=[collections.Counter() for _ in range(4)]
    adjacent=0
    prev=None
    for p in selection:
        s=sets(p)
        for i,ids in enumerate(s):counters[i].update(ids)
        if prev:adjacent+=len(prev[0]&s[0])+len(prev[2]&s[2])
        prev=s
    # Maximizing 5-star breadth in both categories is symmetric; then reduce repeats.
    # Four-star rotation diversity is secondary; no user favorite, name, or popularity signal.
    c5,c4,w5,w4=counters
    score=(len(c5)+len(w5),min(len(c5),len(w5)), -max(max(c5.values()),max(w5.values())),
           -sum(v*(v-1)//2 for t in (c5,w5) for v in t.values()),len(c4)+len(w4),
           -max(max(c4.values()),max(w4.values())),-adjacent)
    return score,counters,adjacent
def choose(candidates):
    require(len(candidates)>=COUNT,"insufficient verified paired phases")
    metrics={p[0]:sets(p) for p in candidates};best=None
    # Fixed source-hash seed; not a favorite preference. Randomized tie-breaks are deterministic.
    rng=random.Random(int(EXPECTED_SOURCE_SHA[:16],16))
    for trial in range(160):
        selected=[];left=list(candidates);counts=[collections.Counter() for _ in range(4)];prev=None
        while len(selected)<COUNT:
            def rank(p):
                s=metrics[p[0]]
                fresh=[sum(i not in counts[k] for i in ids) for k,ids in enumerate(s)]
                penalty=sum(counts[k][i] for k in (0,2) for i in s[k])
                near=0 if prev is None else len(prev[0]&s[0])+len(prev[2]&s[2])
                return (fresh[0]+fresh[2],min(fresh[0],fresh[2]),-penalty,fresh[1]+fresh[3],-near,rng.random())
            p=max(left,key=rank);left.remove(p);selected.append(p);prev=metrics[p[0]]
            for k,ids in enumerate(prev):counts[k].update(ids)
        q=quality(selected)[0]
        if best is None or q>best[0]:best=q,selected
    return best[1]
def build(source,anchor):
    require(digest(source)==EXPECTED_SOURCE_SHA,"source not exact pinned upstream table")
    rows=json.loads(source);static,candidates=phase_rows(rows);selected=choose(candidates)
    out=copy.deepcopy(static);windows=[]
    for i,(origin,phase) in enumerate(selected):
        begin=anchor+i*PERIOD;end=begin+PERIOD-1
        for row in phase:
            new=copy.deepcopy(row);new["beginTime"]=begin;new["endTime"]=end;out.append(new)
        windows.append({"index":i+1,"begin":begin,"end":end,"character_schedule_ids":[x["scheduleId"] for x in phase if x["bannerType"]!="WEAPON"],"weapon_schedule_ids":[x["scheduleId"] for x in phase if x["bannerType"]=="WEAPON"]})
    verify(rows,out,anchor)
    _,counters,adjacent=quality(selected)
    stats={"periods":COUNT,"days":COUNT*21,"eligible_paired_phases":len(candidates),"static_rows":len(static),
           "event_rows":len(out)-len(static),"unique_featured_character5":len(counters[0]),"unique_featured_weapon5":len(counters[2]),
           "unique_featured_character4":len(counters[1]),"unique_featured_weapon4":len(counters[3]),
           "max_featured_character5_repeats":max(counters[0].values()),"max_featured_weapon5_repeats":max(counters[2].values()),
           "max_featured_character4_repeats":max(counters[1].values()),"max_featured_weapon4_repeats":max(counters[3].values()),"adjacent_featured5_overlap":adjacent}
    return out,windows,stats
def verify(source,generated,anchor):
    byid={r["scheduleId"]:r for r in source};seen=set();groups=collections.defaultdict(list)
    for r in generated:
        sid=r["scheduleId"];require(sid in byid and sid not in seen,"unexpected or duplicated source schedule ID");seen.add(sid)
        old=byid[sid]
        if r["bannerType"] not in TYPES:require(r==old,"modified static banner");continue
        diff={k for k in set(old)|set(r) if old.get(k)!=r.get(k)}
        require(diff<={"beginTime","endTime"},"changed odds/items/prefabs/source metadata")
        groups[r["beginTime"]].append(r)
    require(len(groups)==COUNT,"wrong phase count")
    for i,(begin,rows) in enumerate(sorted(groups.items())):
        require(begin==anchor+i*PERIOD,"gap/overlap")
        require(all(r["endTime"]==begin+PERIOD-1 for r in rows),"wrong duration")
        require(sum(r["bannerType"]=="WEAPON" for r in rows)==1 and any(r["bannerType"]!="WEAPON" for r in rows),"missing category")
        original={byid[r["scheduleId"]]["beginTime"] for r in rows}
        require(len(original)==1,"mismatched authored phases")
        require({r["scheduleId"] for r in source if r.get("beginTime") in original and r["bannerType"] in TYPES}=={r["scheduleId"] for r in rows},"dropped source phase row")
    require({r["scheduleId"] for r in generated if r["bannerType"] not in TYPES}=={r["scheduleId"] for r in source if r["bannerType"] not in TYPES},"static rows omitted")
def write_new(path,b):
    fd=os.open(path,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
    with os.fdopen(fd,"wb") as f:f.write(b);f.flush();os.fsync(f.fileno())
    require(path.read_bytes()==b,"readback mismatch")
def main():
    p=argparse.ArgumentParser();p.add_argument("source",type=pathlib.Path);p.add_argument("private_dir",type=pathlib.Path);p.add_argument("--anchor",required=True,help="verified first-account start UTC; immutable after activation");a=p.parse_args()
    source=a.source.read_bytes();anchor=parse_anchor(a.anchor)
    banners,windows,stats=build(source,anchor)
    a.private_dir.mkdir(mode=0o700,exist_ok=False)
    table=canonical(banners);calendar=canonical({"schema":"teyvat-private-calendar/v1","anchor":anchor,"period_seconds":PERIOD,"periods":windows,"source_sha256":EXPECTED_SOURCE_SHA})
    manifest={"schema":"teyvat-private-banner-manifest/v1","anchor":anchor,"expires_exclusive":anchor+COUNT*PERIOD,"source_sha256":EXPECTED_SOURCE_SHA,"table_sha256":digest(table),"calendar_sha256":digest(calendar),"stats":stats,"rotation":{"enabled":False,"mode":"absolute_dates_external_table","weaponBanners":True}}
    write_new(a.private_dir/"Banners.private.json",table);write_new(a.private_dir/"calendar.private.json",calendar);write_new(a.private_dir/"manifest.json",canonical(manifest))
    print(json.dumps(manifest,indent=2))
if __name__=="__main__":main()
