"""Synthetic, offline, deterministic autonomous QA; no real game or external controls."""
from __future__ import annotations
import argparse
import hashlib
import json
import math
import random
import struct
import zlib
from collections import deque
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Callable

W, H, TILE = 9, 7, 8
PHASES = ("move", "npc", "combat", "escort", "puzzle", "done")
DIRECTIONS = {"N": (0, -1), "E": (1, 0), "S": (0, 1), "W": (-1, 0)}
ACTIONS = frozenset((*DIRECTIONS, "INTERACT", "WAIT"))
COLORS = {"floor": (35, 40, 50), "wall": (110, 110, 110),
          "player": (30, 180, 220), "target": (220, 150, 25),
          "off": (15, 15, 15), "on": (60, 230, 90)}
PHASE_COLORS = tuple((190, 30 + i * 30, 140) for i in range(len(PHASES)))
REMAINING_MAX = 5
FAULTS = ("move_stuck", "escort_stuck", "unreachable", "missing_target",
          "corrupt_image", "corrupt_structured", "stale_frame", "unknown_phase")
Point = tuple[int, int]

class ObservationError(ValueError):
    pass

def canonical(value) -> bytes:
    return json.dumps(value, ensure_ascii=False, sort_keys=True,
                      separators=(",", ":"), allow_nan=False).encode("utf-8")

def sha(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()

def inside(p: Point) -> bool:
    return 0 <= p[0] < W and 0 <= p[1] < H

def adjacent(a: Point, b: Point) -> bool:
    return abs(a[0]-b[0])+abs(a[1]-b[1]) <= 1

@dataclass(frozen=True)
class Observation:
    seq: int
    phase: str
    player: Point
    target: Point | None
    walls: tuple[Point, ...]
    remaining: int
    def progress(self):
        return self.phase, self.player, self.target, self.remaining

@dataclass(frozen=True)
class ImageFrame:
    seq: int
    width: int
    height: int
    rgb: bytes

def validate(obs: Observation) -> Observation:
    if type(obs.seq) is not int or obs.seq < 0 or obs.phase not in PHASES:
        raise ObservationError("unknown_phase_or_sequence")
    if type(obs.remaining) is not int or not 0 <= obs.remaining <= REMAINING_MAX:
        raise ObservationError("invalid_counter")
    if not inside(obs.player) or obs.player in obs.walls:
        raise ObservationError("invalid_player")
    if len(set(obs.walls)) != len(obs.walls) or any(not inside(p) for p in obs.walls):
        raise ObservationError("invalid_walls")
    if obs.phase == "done":
        if obs.remaining != 0 or obs.target is not None:
            raise ObservationError("invalid_terminal")
    elif (obs.target is None or not inside(obs.target) or obs.target in obs.walls
          or obs.target == obs.player or obs.remaining == 0):
        raise ObservationError("missing_or_invalid_target")
    return obs

def point(raw) -> Point:
    if not isinstance(raw, (list, tuple)) or len(raw) != 2 or any(type(k) is not int for k in raw):
        raise ObservationError("invalid_coordinate")
    return raw[0], raw[1]

class StructuredObserver:
    def decode(self, raw: dict) -> Observation:
        if not isinstance(raw, dict) or set(raw) != {"seq","phase","player","target","walls","remaining"}:
            raise ObservationError("structured_schema")
        if type(raw["phase"]) is not str or not isinstance(raw["walls"], (list, tuple)):
            raise ObservationError("structured_types")
        return validate(Observation(raw["seq"], raw["phase"], point(raw["player"]),
            None if raw["target"] is None else point(raw["target"]),
            tuple(sorted(point(p) for p in raw["walls"])), raw["remaining"]))

class ImageObserver:
    """Decodes only pixels plus frame sequence; no world, labels, OCR model or structured state."""
    def decode(self, frame: ImageFrame) -> Observation:
        if not isinstance(frame, ImageFrame) or frame.width != W*TILE or frame.height != (H+1)*TILE:
            raise ObservationError("image_size")
        if not isinstance(frame.rgb, bytes) or len(frame.rgb) != frame.width*frame.height*3:
            raise ObservationError("image_length")
        def cell(x,y):
            i=(y*TILE*frame.width+x*TILE)*3
            c=tuple(frame.rgb[i:i+3])
            # Fail closed on even one unexpected pixel in the synthetic cell.
            for dy in range(TILE):
                start=((y*TILE+dy)*frame.width+x*TILE)*3
                if frame.rgb[start:start+TILE*3] != bytes(c)*TILE:
                    raise ObservationError("nonuniform_cell")
            return c
        header=cell(0,0)
        if header not in PHASE_COLORS:
            raise ObservationError("unknown_phase_pixel")
        phase=PHASES[PHASE_COLORS.index(header)]
        gauge=[cell(i,0) for i in range(1,REMAINING_MAX+1)]
        if any(c not in (COLORS["on"], COLORS["off"]) for c in gauge):
            raise ObservationError("invalid_gauge")
        count=gauge.count(COLORS["on"])
        if gauge != [COLORS["on"]]*count+[COLORS["off"]]*(REMAINING_MAX-count):
            raise ObservationError("noncontiguous_gauge")
        if any(cell(i,0) != COLORS["off"] for i in range(REMAINING_MAX+1,W)):
            raise ObservationError("invalid_hud")
        players,targets,walls=[],[],[]
        for y in range(H):
            for x in range(W):
                c=cell(x,y+1)
                if c==COLORS["player"]:players.append((x,y))
                elif c==COLORS["target"]:targets.append((x,y))
                elif c==COLORS["wall"]:walls.append((x,y))
                elif c!=COLORS["floor"]:raise ObservationError("unknown_tile")
        if len(players)!=1 or len(targets)>1:
            raise ObservationError("ambiguous_entity")
        return validate(Observation(frame.seq,phase,players[0],
            targets[0] if targets else None,tuple(sorted(walls)),count))

def render(obs: Observation) -> ImageFrame:
    """Synthetic scene renderer, no external image data."""
    grid=[[COLORS["floor"] for _ in range(W)] for _ in range(H+1)]
    grid[0]=[COLORS["off"]]*W
    grid[0][0]=PHASE_COLORS[PHASES.index(obs.phase)]
    for i in range(obs.remaining):grid[0][i+1]=COLORS["on"]
    for x,y in obs.walls:grid[y+1][x]=COLORS["wall"]
    if obs.target is not None:grid[obs.target[1]+1][obs.target[0]]=COLORS["target"]
    grid[obs.player[1]+1][obs.player[0]]=COLORS["player"]
    raw=bytearray()
    for row in grid:
        line=b"".join(bytes(c)*TILE for c in row)
        raw.extend(line*TILE)
    return ImageFrame(obs.seq,W*TILE,(H+1)*TILE,bytes(raw))

def png(frame: ImageFrame) -> bytes:
    def chunk(name,data):
        return struct.pack(">I",len(data))+name+data+struct.pack(">I",zlib.crc32(name+data)&0xffffffff)
    stride=frame.width*3
    scan=b"".join(b"\x00"+frame.rgb[i:i+stride] for i in range(0,len(frame.rgb),stride))
    return (b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",frame.width,frame.height,8,2,0,0,0))
            +chunk(b"IDAT",zlib.compress(scan,9))+chunk(b"IEND",b""))

class SyntheticWorld:
    """Deterministic finite tasks. Never launches or connects to another program."""
    def __init__(self, seed: int, fault: str | None=None):
        if type(seed) is not int or fault not in (None,*FAULTS):raise ValueError("invalid_scenario")
        self.seed,self.fault,self.rng=seed,fault,random.Random(seed)
        self.phase_index,self.seq=0,0
        self.actions=[]
        self._reset_stage()
    def _reset_stage(self):
        self.phase=PHASES[self.phase_index]
        self.player=(0,self.rng.randrange(H))
        self.target=(W-1,self.rng.randrange(H)) if self.phase!="done" else None
        # Sparse central obstacles leave a clear perimeter; deterministic seed variation.
        self.walls={(self.rng.randrange(2,W-2),self.rng.randrange(1,H-1)) for _ in range(5)}
        self.remaining={"move":1,"npc":2,"combat":3,"escort":4,"puzzle":3,"done":0}[self.phase]
        if self.fault=="unreachable" and self.phase=="move":
            self.walls.update((W//2,y) for y in range(H))
        if self.fault=="missing_target" and self.phase=="move":self.target=None
    def _visible(self):
        return Observation(self.seq,self.phase,self.player,self.target,tuple(sorted(self.walls)),self.remaining)
    def observe_structured(self):
        raw=asdict(self._visible())
        if self.fault=="corrupt_structured":raw["remaining"]="not_an_integer"
        if self.fault=="unknown_phase":raw["phase"]="unknown"
        if self.fault=="stale_frame" and self.seq>0:raw["seq"]=0
        return raw
    def observe_image(self):
        frame=render(self._visible())
        if self.fault in ("corrupt_image","unknown_phase"):
            pixels=bytearray(frame.rgb);pixels[0:3]=b"\x01\x02\x03"
            frame=ImageFrame(frame.seq,frame.width,frame.height,bytes(pixels))
        if self.fault=="stale_frame" and self.seq>0:
            frame=ImageFrame(0,frame.width,frame.height,frame.rgb)
        return frame
    def step(self, action: str):
        if action not in ACTIONS:raise ValueError("unknown_action")
        if self.phase=="done":raise ValueError("terminal_action")
        before=self._visible().progress()
        if action in DIRECTIONS and not (self.phase=="move" and self.fault=="move_stuck"):
            dx,dy=DIRECTIONS[action]; nxt=(self.player[0]+dx,self.player[1]+dy)
            if inside(nxt) and nxt not in self.walls and nxt!=self.target:self.player=nxt
        elif action=="INTERACT" and self.target is not None and adjacent(self.player,self.target):
            if not (self.phase=="escort" and self.fault=="escort_stuck"):
                self.remaining-=1
                if self.remaining==0:
                    self.phase_index+=1;self._reset_stage()
                elif self.phase=="escort":
                    # Actual synthetic target movement; player must follow, not skip.
                    x,y=self.target;nxt=(x,y+1) if y+1<H else (x,y-1)
                    if nxt!=self.player and nxt not in self.walls:self.target=nxt
        self.seq+=1;self.actions.append(action)
        return {"accepted":True,"changed":before!=self._visible().progress()}

class MovementAdapter:
    def choose(self,o:Observation)->str|None:
        if o.target is None:return None
        q=deque([(o.player,None)]);seen={o.player}
        while q:
            p,first=q.popleft()
            if adjacent(p,o.target):return first or "INTERACT"
            for action,(dx,dy) in DIRECTIONS.items():
                nxt=(p[0]+dx,p[1]+dy)
                if inside(nxt) and nxt not in o.walls and nxt != o.target and nxt not in seen:
                    seen.add(nxt);q.append((nxt,first or action))
        return None

class NpcAdapter(MovementAdapter): pass
class CombatAdapter(MovementAdapter): pass
class EscortAdapter(MovementAdapter): pass
class PuzzleAdapter(MovementAdapter): pass
ADAPTERS={"move":MovementAdapter(),"npc":NpcAdapter(),"combat":CombatAdapter(),
          "escort":EscortAdapter(),"puzzle":PuzzleAdapter()}

@dataclass(frozen=True)
class Limits:
    max_steps:int=100
    stuck_limit:int=3
    max_retries:int=2
    screenshots:int=2
    def __post_init__(self):
        if any(type(x) is not int for x in (self.max_steps,self.stuck_limit,self.max_retries,self.screenshots)):
            raise ValueError("noninteger_limits")
        if not (1<=self.max_steps<=1000 and 1<=self.stuck_limit<=20 and
                0<=self.max_retries<=5 and 0<=self.screenshots<=4):
            raise ValueError("invalid_limits")

class Bot:
    """The planner sees only normalized observations supplied by the selected adapter."""
    def __init__(self, limits=Limits()):
        self.limits=limits
    def run(self, observe:Callable, decode:Callable, step:Callable, screenshot:Callable, folder:Path):
        folder.mkdir(parents=True,exist_ok=False)
        events=[];last_seq=-1;last_progress=None;unchanged=0;retries=0;steps=0
        result="FAIL";reason="step_budget";last_phase="unknown";shots=[]
        last_frame=None
        for _ in range(self.limits.max_steps+1):
            try:
                raw=observe()
                if isinstance(raw,ImageFrame):last_frame=raw
                obs=decode(raw)
            except Exception as exc:
                reason="observation_invalid";break
            if obs.seq<=last_seq:reason="stale_observation";break
            # Only valid adjacent phase transitions; no jump/skip/done fabrication.
            phase_i=PHASES.index(obs.phase)
            if last_phase=="unknown":
                if phase_i!=0:reason="unexpected_initial_phase";break
            elif phase_i not in (PHASES.index(last_phase),PHASES.index(last_phase)+1):
                reason="phase_jump";break
            last_seq,last_phase=obs.seq,obs.phase
            if obs.phase=="done":
                result,reason="PASS","all_phases_observed";break
            if steps>=self.limits.max_steps:break
            fingerprint=obs.progress()
            unchanged=unchanged+1 if fingerprint==last_progress else 0
            last_progress=fingerprint
            if unchanged>=self.limits.stuck_limit:
                if retries>=self.limits.max_retries:reason="stuck_retry_limit";break
                retries+=1;unchanged=0;action="WAIT"
            else:
                action=ADAPTERS[obs.phase].choose(obs)
                if action is None:reason="no_reachable_target";break
            if action not in ACTIONS:reason="invalid_planner_action";break
            try:
                outcome=step(action)
                if not isinstance(outcome,dict) or type(outcome.get("accepted")) is not bool or type(outcome.get("changed")) is not bool:
                    reason="action_response_invalid";break
            except Exception:
                reason="action_rejected";break
            steps+=1
            events.append({"seq":obs.seq,"phase":obs.phase,"action":action,
                           "observation_sha256":sha(canonical(asdict(obs))),
                           "accepted":outcome["accepted"],"changed":outcome["changed"],"retry_count":retries})
            if not outcome["accepted"]:reason="action_rejected";break
        # Capture only at terminal/failure, never external desktop; bounded scope.
        if self.limits.screenshots:
            try:
                frame=last_frame if last_frame is not None and result!="PASS" else screenshot()
                if isinstance(frame,ImageFrame) and frame.width==W*TILE and frame.height==(H+1)*TILE and len(frame.rgb)==frame.width*frame.height*3:
                    name="terminal.png" if result=="PASS" else "failure.png"
                    data=png(frame);(folder/name).write_bytes(data);shots.append({"file":name,"sha256":sha(data)})
            except Exception:pass
        summary={"status":result,"reason":reason,"steps":steps,"retries":retries,
                 "last_phase":last_phase,"screenshots":shots}
        events.append({"summary":summary})
        (folder/"events.jsonl").write_bytes(b"".join(canonical(e)+b"\n" for e in events))
        (folder/"summary.json").write_bytes(canonical(summary)+b"\n")
        return summary

def run_episode(seed:int,mode:str,folder:Path,fault=None,limits=Limits()):
    world=SyntheticWorld(seed,fault)
    if mode=="image":observer,decode=world.observe_image,ImageObserver().decode
    elif mode=="structured":observer,decode=world.observe_structured,StructuredObserver().decode
    else:raise ValueError("unknown_observer")
    return Bot(limits).run(observer,decode,world.step,world.observe_image,folder)

def run_suite(root:Path):
    root.mkdir(parents=True,exist_ok=False)
    rows=[]
    for seed in (11,29,47,83):
        for mode in ("image","structured"):
            name=f"positive-{seed}-{mode}"
            rows.append({"id":name,"expected":"PASS",**run_episode(seed,mode,root/name)})
    for fault,mode in (("move_stuck","image"),("escort_stuck","structured"),("unreachable","image"),
        ("missing_target","structured"),("corrupt_image","image"),("corrupt_structured","structured"),
        ("stale_frame","image"),("unknown_phase","structured")):
        name=f"negative-{fault}-{mode}"
        rows.append({"id":name,"expected":"FAIL",**run_episode(11,mode,root/name,fault)})
    result={"synthetic_only":True,"seeded_cases":len(rows),
            "expected_outcomes":sum(r["status"]==r["expected"] for r in rows),"rows":rows}
    (root/"suite.json").write_bytes(canonical(result)+b"\n")
    return result

def main():
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument("--output",type=Path,required=True)
    args=parser.parse_args();r=run_suite(args.output);print(json.dumps(r,indent=2,ensure_ascii=False))
    if r["expected_outcomes"]!=r["seeded_cases"]:raise SystemExit(1)

if __name__=="__main__":
    main()
