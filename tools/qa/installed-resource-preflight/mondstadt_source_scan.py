import pathlib,json,re,collections,math,itertools,hashlib
import sys
root=pathlib.Path(sys.argv[1]).resolve(); d=root/'ExcelBinOutput'; s=root/'Scripts/Scene/3'
def read(n):return json.loads((d/(n+'ExcelConfigData.json')).read_text())
tasks=read('DailyTask'); levels=read('DailyTaskLevel'); rewards={r.get('ID'):r for r in read('DailyTaskReward')}; preview={r.get('id'):r for r in read('RewardPreview')}
items=set()
for name in ('Material','Weapon','Reliquary','HomeWorldFurniture','TpsWeapon'):
 for r in read(name):items.add(r.get('id'))
level=next((r for r in levels if r.get('minPlayerLevel',999)<=12<=r.get('maxPlayerLevel',-1)),None)
def payable(i):
 r=preview.get(i)
 if not r:return False
 n=0
 for e in r.get('previewItems',[]):
  ident=e.get('id',0); raw=e.get('count')
  if not ident or raw is None or str(raw)=='':continue
  try:
   raw=str(raw).split(';')[-1]; count=math.ceil(float(raw)) if '.' in raw else int(raw)
  except (ValueError,OverflowError):return False
  if count<0 or count>0 and ident not in items:return False
  if count>0:n+=1
 return n>0
def table(txt,name):
 m=re.search(r'\b'+name+r'\s*=\s*\{',txt)
 if not m:return None
 start=m.end()-1; depth=0
 for j in range(start,len(txt)):
  if txt[j]=='{':depth+=1
  elif txt[j]=='}':
   depth-=1
   if depth==0:return txt[start+1:j]
 return None
def entries(t):
 if t is None:return []
 out=[];depth=0
 for j,c in enumerate(t):
  if c=='{':
   if depth==0:start=j
   depth+=1
  elif c=='}':
   depth-=1
   if depth==0:out.append(t[start+1:j])
 return out
def readscript(p):
 return re.sub(r'--[^\n]*','',p.read_text(errors='replace')) if p.is_file() and p.stat().st_size<=262144 else ''
def ints(t):
 if t is None or re.search(r'[^\s\d,]',t):return None
 return [int(x) for x in re.findall(r'\d+',t)]
def keyint(txt,key):
 m=re.search(r'\b'+key+r'\s*=\s*(\d+)',txt); return int(m.group(1)) if m else None
scene=readscript(s/'scene3.lua'); blocks=set(ints(table(scene,'blocks')) or [])
counts=collections.Counter(); candidates=[]; structured=[]
for r in tasks:
 if r.get('cityId')!=1:continue
 counts['city_rows']+=1
 if not(r.get('type')=='DAILY_TASK_SCENE' and r.get('finishType')=='DAILY_FINISH_MONSTER_NUM' and r.get('finishProgress',0)>0 and r.get('taskRewardId',0)>0 and len(r.get('newGroupVec',[]))==1):continue
 counts['single_group_combat_rows']+=1
 g=r['newGroupVec'][0]; b=(g//1000)%10000
 gp=s/f'scene3_group{g}.lua'; bp=s/f'scene3_block{b}.lua'
 gt=readscript(gp);bt=readscript(bp)
 if not gt or not bt or b not in blocks:continue
 counts['scene_registered_block_and_scripts_present']+=1
 if not re.search(r'\bid\s*=\s*'+str(g)+r'\b',bt):continue
 counts['block_group_id_present']+=1
 vec=rewards.get(r['taskRewardId'],{}).get('dropVec',[])
 idx=level.get('ID',0)-1 if level else -1
 if not (0<=idx<len(vec) and payable(vec[idx].get('previewRewardId')) and payable(level.get('scorePreviewRewardId'))):continue
 counts['payable_rank12_task_and_score_metadata']+=1
 init=table(gt,'init_config'); suite_id=keyint(init or '','suite')
 suites=entries(table(gt,'suites')); monsters=entries(table(gt,'monsters'))
 if not suite_id or not 1<=suite_id<=len(suites):continue
 initial=ints(table(suites[suite_id-1],'monsters'))
 actual=[keyint(x,'config_id') for x in monsters if keyint(x,'monster_id')]
 if initial is None or not set(initial)<=set(actual) or len(initial)!=len(set(initial)):continue
 counts['parsed_initial_suite_and_monster_config']+=1
 if len(initial)!=r['finishProgress']:continue
 counts['initial_count_matches_required']+=1
 # exclude explicit tide/extra-suite/monster-kill scripts or dynamic monster spawn; static evidence only
 if re.search(r'MonsterTide|AutoMonsterTide|CreateMonster|KillEntity|AddExtraGroupSuite|RefreshGroup|EVENT_ANY_MONSTER_DIE',gt,re.I):continue
 counts['simple_no_explicit_dynamic_wave_or_death_script']+=1
 if re.search(r'\brand_suite\s*=\s*true',init or ''):continue
 counts['deterministic_initial_suite']+=1
 candidates.append({'task_id':r.get('id',r.get('ID')),'group_id':g,'finish_progress':r['finishProgress'],'initial_monster_configs':len(initial),'group_sha256':hashlib.sha256(gp.read_bytes()).hexdigest()})
print(json.dumps({'counts':dict(counts),'rank12_bonus_metadata_payable':bool(level and payable(level.get('scorePreviewRewardId'))),'scene_block_count':len(blocks),'candidate_count':len(candidates),'candidates':sorted(candidates,key=lambda x:(x['finish_progress'],x['task_id']))},separators=(',',':')))
