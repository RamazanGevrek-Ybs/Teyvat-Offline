#!/usr/bin/env python3
import json,pathlib,re,collections,sys
root=pathlib.Path(sys.argv[1]) if len(sys.argv)>1 else pathlib.Path('teyvat-offline')
baseline=pathlib.Path(sys.argv[2]) if len(sys.argv)>2 else pathlib.Path('teyvat-debt-audit/baseline.json')
groups={
'resolved_daily_port':{'DailyTaskLoginSyncTest'},
'source_reviewed_test_port_candidate':{'MapAreaProtocolTest','DecodedPacketLoggerTest','TeamSwitchResponseProtocolTest','PushTipsSchemaTest'},
'opcode_identity_ambiguous':{'MailProtocolTest'},
'upstream_documented_migration_area_risk':{'OfferingRequestTest','ReliquaryProtocolTest','ReliquaryTransactionTest','StygianProtocolTest','BeyondAvatarSystemTest','BeyondHallInitializationTest','BeyondHallSystemTest','BeyondPlayerServicesTest','AdventureRankRequestSchemaTest','PlayerLevelRewardClaimTest','DungeonRestartExecutionTest','TowerTeamRecoveryTest'}
}
summaries=collections.defaultdict(lambda:{'classes':0,'historical_tests':0,'historical_failures':0,'historical_skipped':0})
rows=[]
data=json.loads(baseline.read_text())
for r in data['failed_classes']:
 cls=r['class'].split('.')[-1]
 path=pathlib.Path('src/test/java')/(r['class'].replace('.','/')+'.java')
 text=(root/path).read_text()
 # All these files are pinned, class-level pending73 annotations.
 tagged=bool(re.search(r'@Tag\("pending73"\)\s*(?:(?:final|public|abstract)\s+)*class\s+'+re.escape(cls)+r'\b',text))
 if not tagged:
   raise ValueError(f"No class-level pending73 annotation: {path}")
 # A method-level integration tag is not proof that all methods are integration tests.
 group=next((k for k,v in groups.items() if cls in v),'unresolved_without_case_level_diagnostics')
 x={**r,'source_path':str(path),'class_level_pending73_at_upstream':tagged,'integration_tag_present_in_file':bool(re.search(r'@Tag\("integration"\)',text)),'review_bucket':group}
 rows.append(x)
 s=summaries[group]
 for key,value in [('classes',1),('historical_tests',r['tests']),('historical_failures',r['failures']),('historical_skipped',r['skipped'])]:
   s[key]+=value
assert sum(r['failures'] for r in rows)==data['counts']['failures']
print(json.dumps({'source_upstream':data['upstream'],'baseline_excluded_tags':data['excludeTags'],'upstream_ci_excluded_tags':['integration','pending73'],'baseline_counts':data['counts'],'failed_classes_count':len(rows),'failure_cases_in_pending73_at_upstream':sum(r['failures'] for r in rows if r['class_level_pending73_at_upstream']),'classification_limits':'Class labels and source inspection, not causal proof for every case. Only resolved_daily_port has an existing subsequent Java pass result; candidates need execution. No new game or Java test run by this audit.','review_bucket_summary':summaries,'rows':rows},indent=2))
