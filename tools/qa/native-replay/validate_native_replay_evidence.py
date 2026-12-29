#!/usr/bin/env python3
"""Evidence ledger checks; not a native game replay or packet generator."""
import argparse, json
from pathlib import Path

def validate(data):
    if data.get("schema")!="teyvat-native-replay-evidence/v1":
        raise ValueError("schema")
    sessions=data["sessions"]
    if len(sessions)!=2 or len({s["alias"] for s in sessions})!=2:
        raise ValueError("sessions")
    for s in sessions:
        for key in ("finish_events","unique_finish","scene_begins","scene_posts"):
            if type(s[key]) is not int or s[key]<0:raise ValueError("count")
        if s["unique_finish"]>s["finish_events"] or s["scene_posts"]>s["scene_begins"]:
            raise ValueError("count exceeds source")
        if s["full_ordered_scene_epochs"] is not None and not 0<=s["full_ordered_scene_epochs"]<=s["scene_posts"]:
            raise ValueError("ordered count")
        if s["raw_packet_order_available"] is not False:raise ValueError("raw order unavailable")
        if s["assisted"] is not True or s["speed_context"]!="mixed":raise ValueError("provenance")
    if data["cross_session_unique_union"] is not None or data["latest_storywalk_crosswalk"] is not None:
        raise ValueError("new roster unavailable; union/crosswalk must be unknown")
    if sessions[1]["complete_id_list_available"] is not False or sessions[1]["full_ordered_scene_epochs"] is not None:
        raise ValueError("new aggregate only")
    cases=data["cases"]; by={c["id"]:c for c in cases}
    if len(by)!=len(cases) or len(by)!=8:raise ValueError("case set")
    if any(c.get("raw_request_payload") is not None for c in cases):
        raise ValueError("payload not published")
    for cid in ("gift201210","gift201216"):
        c=by[cid]
        if c["observed"]!="NATIVE_FINISH_EVENT" or c["natural_acquisition_proven"] is not False or c["grant_is_completion"] is not False:
            raise ValueError("gift provenance")
        if c["required_count"]!=1 or c["qa_grant_count"]!=1:raise ValueError("gift count")
    retry=by["retry201207"]
    if retry["raw_plot_token"] is not None or retry["cause"]!="UNKNOWN":
        raise ValueError("retry token/cause not captured")
    c=by["clock201306"]
    if c["production_bug_proven"] is not False or c["observed"]!="NATIVE_FIXTURE_CORRECTION":
        raise ValueError("clock correction not production defect")
    if not c["from_hour"]*60 <= c["accepted_new_minutes"]%1440 < c["to_hour_exclusive"]*60:
        raise ValueError("clock window")
    speed=by["speed1x5x"]
    if speed["measured_speed_factor"] is not None or speed["clean_unassisted_run"] is not False or speed["cinematic_acceleration_universal"] is not False:
        raise ValueError("speed unsupported claim")
    r=by["respawn"]
    if r["filtered_coverage"]!="INCOMPLETE_EVIDENCE" or r["full_handshake_proven_from_excerpt"] is not False or r["persistence_proven"] is not False:
        raise ValueError("filtered revival is incomplete")
    for cid in ("fence201309","escort201309"):
        if by[cid]["whole_quest_completion"] is not None:raise ValueError("whole quest unresolved")
    p=data["selected_java_tests"]
    for key in ("pristine","current"):
        row=p[key]
        if row["passed"]+row["failed"]+row["skipped"]!=row["found"]:raise ValueError("test counts")
    if data["production_files_modified"]!=0 or data["no_native_runtime_this_turn"] is not True:
        raise ValueError("scope")
    return {"status":"PASS_EVIDENCE_LEDGER","scope":"SANITIZED_SUMMARY_VALIDATION_ONLY","sessions":len(sessions),"cases":len(cases),"latest_crosswalk":"UNAVAILABLE"}

if __name__=="__main__":
    p=argparse.ArgumentParser();p.add_argument("manifest",type=Path);a=p.parse_args()
    print(json.dumps(validate(json.loads(a.manifest.read_text())),indent=2))
