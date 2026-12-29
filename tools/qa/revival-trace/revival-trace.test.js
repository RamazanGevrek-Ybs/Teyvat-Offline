'use strict';
const fs=require('node:fs');
const {parseTrace, STEPS, main}=require('./revival-trace.js');
const fixture=fs.readFileSync(__dirname+'/fixtures/live-sanitized-filtered.log','utf8');
const standard={scope:'single-qa-session',coverage:'complete-whitelist',provenance:'synthetic',maxSeconds:30};
const proto=(step,t=0)=>'2026-12-29T00:00:'+String(t).padStart(2,'0')+'Z <INFO:emu.grasscutter.net.packet.DecodedPacketLogger> '+step[0]+': '+step[1]+' ('+step[2]+')';
const trace=(steps=STEPS)=>steps.map((x,i)=>proto(x,i)).join('\n');
function check(a,b,msg='') { if(JSON.stringify(a)!==JSON.stringify(b)) throw new Error(msg+' expected '+JSON.stringify(b)+' got '+JSON.stringify(a)); }
function checkReason(report,reason) { if(!report.sessions.some(s=>s.reasons.includes(reason)) && !report.errors.some(e=>e.reason===reason)) throw new Error('missing reason '+reason); }
const cases=[];
function test(name,fn){cases.push([name,fn]);}
test('ordered synthetic complete',()=>{const r=parseTrace(trace(),standard);check(r.overall,'PASS_SERVER_HANDSHAKE');check(r.sessions[0].elapsedSeconds,9);check(r.actualGuiAcceptance,'NOT_INFERRED');check(r.actualPersistence,'NOT_INFERRED');});
test('real filtered excerpt 2 attempts conservatively incomplete',()=>{const r=parseTrace(fixture,{...standard,coverage:'filtered-excerpt',provenance:'sanitized-live-excerpt'});check(r.overall,'INCOMPLETE_EVIDENCE');check(r.parsedRevivalAttempts,2);check(r.sessions.map(s=>s.elapsedSeconds),[3,2]);check(r.sessions.map(s=>s.toleratedDoneRetries),[1,1]);check(r.sessions.map(s=>s.missing),[['SceneInitFinishReq','SceneInitFinishRsp'],['SceneInitFinishReq','SceneInitFinishRsp']]);});
test('same excerpt cannot be strict pass even if misdeclared full',()=>{check(parseTrace(fixture,{...standard,provenance:'sanitized-live-excerpt'}).overall,'FAIL_TRACE');});
test('complete filtered never promoted',()=>{check(parseTrace(trace(),{...standard,coverage:'filtered-excerpt'}).overall,'INCOMPLETE_EVIDENCE');});
test('unknown session scope never promoted',()=>{const r=parseTrace(trace(),{...standard,scope:'unspecified'});check(r.overall,'INCOMPLETE_EVIDENCE');checkReason(r,'UNSPECIFIED_SESSION_SCOPE');});
test('unknown provenance never promoted',()=>{const r=parseTrace(trace(),{...standard,provenance:'unspecified'});check(r.overall,'INCOMPLETE_EVIDENCE');checkReason(r,'UNSPECIFIED_PROVENANCE');});
test('empty input incomplete',()=>check(parseTrace('',standard).overall,'INCOMPLETE_EVIDENCE'));
test('no revival with orphan scene entry',()=>{const r=parseTrace(trace(STEPS.slice(1)),standard);check(r.overall,'FAIL_TRACE');checkReason(r,'UNCORRELATED_SCENE_PACKETS');});
test('missing init request fails full stream',()=>{const r=parseTrace(trace(STEPS.filter((_,i)=>i!==4)),standard);check(r.overall,'FAIL_TRACE');checkReason(r,'MISSING_OR_OUT_OF_ORDER_STEP');});
test('missing post response without sufficient observation incomplete',()=>{const r=parseTrace(trace(STEPS.slice(0,-1)),standard);check(r.overall,'INCOMPLETE_EVIDENCE');check(r.sessions[0].missing,['PostEnterSceneRsp']);});
test('missing post response after full observation deadline fails',()=>{const r=parseTrace(trace(STEPS.slice(0,-1)),{...standard,observationEnd:'2026-12-29T00:00:31Z'});check(r.overall,'FAIL_TRACE');checkReason(r,'TIMEOUT');});
test('full but late handshake timeout',()=>{const s=trace().replace('00:00:09Z','00:00:31Z');const r=parseTrace(s,standard);check(r.overall,'FAIL_TRACE');checkReason(r,'TIMEOUT');});
test('duplicate complete Done pair before Post tolerated',()=>{const r=parseTrace(trace([...STEPS.slice(0,8),STEPS[6],STEPS[7],...STEPS.slice(8)]),standard);check(r.overall,'PASS_SERVER_HANDSHAKE');check(r.sessions[0].toleratedDoneRetries,1);});
test('unpaired Done retry fails',()=>{const r=parseTrace(trace([...STEPS.slice(0,8),STEPS[6],...STEPS.slice(8)]),standard);check(r.overall,'FAIL_TRACE');checkReason(r,'UNANSWERED_DONE_RETRY');});
test('unexpected duplicate Ready fails',()=>{const r=parseTrace(trace([...STEPS.slice(0,4),STEPS[2],...STEPS.slice(4)]),standard);check(r.overall,'FAIL_TRACE');checkReason(r,'UNEXPECTED_DUPLICATE_OR_ORDER');});
test('out-of-order Done before Init fails',()=>{const r=parseTrace(trace([...STEPS.slice(0,4),...STEPS.slice(6,8),...STEPS.slice(4,6),...STEPS.slice(8)]),standard);check(r.overall,'FAIL_TRACE');checkReason(r,'MISSING_OR_OUT_OF_ORDER_STEP');});
test('wrong packet direction fails',()=>{const r=parseTrace(trace().replace('SEND: PlayerEnterSceneNotify','RECV: PlayerEnterSceneNotify'),standard);check(r.overall,'FAIL_TRACE');checkReason(r,'WRONG_DIRECTION');});
test('wrong opcode fails (synthetic mismatch only)',()=>{const r=parseTrace(trace().replace('WorldPlayerReviveReq (343)','WorldPlayerReviveReq (28255)'),standard);check(r.overall,'FAIL_TRACE');checkReason(r,'OPCODE_MISMATCH');});
test('overlap cannot allocate attempts confidently',()=>{const r=parseTrace(trace([...STEPS.slice(0,3),...STEPS]),standard);check(r.overall,'FAIL_TRACE');check(r.parsedRevivalAttempts,2);check(r.sessions.map(s=>s.status),['FAIL_TRACE','FAIL_TRACE']);checkReason(r,'OVERLAPPING_REVIVAL');});
test('malformed packet log cannot pass',()=>{const r=parseTrace(trace().replace('SceneInitFinishReq (29835)','SceneInitFinishReq broken'),standard);check(r.overall,'FAIL_TRACE');checkReason(r,'MALFORMED_PACKET_LINE');});
test('nonmonotonic timestamps fail',()=>{const r=parseTrace(trace().replace('00:00:04Z','00:00:01Z'),standard);check(r.overall,'FAIL_TRACE');checkReason(r,'NONMONOTONIC_TIMESTAMP');});
test('invalid calendar timestamp fails',()=>{const r=parseTrace(trace().replace('2026-12-29T00:00:00Z','2026-02-30T00:00:00Z'),standard);check(r.overall,'FAIL_TRACE');checkReason(r,'INVALID_TIMESTAMP');});
test('observation end before recorded events fails',()=>{const r=parseTrace(trace(),{...standard,observationEnd:'2026-12-29T00:00:03Z'});check(r.overall,'FAIL_TRACE');checkReason(r,'EVENT_AFTER_OBSERVATION_END');});
test('unknown optional packet ignored, malformed relevant still not ignored',()=>{const s=trace().split('\n');s.splice(3,0,proto(['SEND','EnterScenePeerNotify',9390],2));const r=parseTrace(s.join('\n'),standard);check(r.overall,'PASS_SERVER_HANDSHAKE');check(r.ignoredLines,1);});
test('extra scene traffic after handshake fails closed',()=>{const r=parseTrace(trace()+'\n'+proto(STEPS[1],10),standard);check(r.overall,'FAIL_TRACE');checkReason(r,'UNCORRELATED_SCENE_PACKETS');});
test('multiple nonoverlapping full attempts pass',()=>{const a=STEPS.map((x,i)=>proto(x,i));const b=STEPS.map((x,i)=>proto(x,i+20));const r=parseTrace([...a,...b].join('\n'),standard);check(r.overall,'PASS_SERVER_HANDSHAKE');check(r.parsedRevivalAttempts,2);});
test('CLI logic on real excerpt returns 2, evidence remains incomplete',()=>{const before=console.log;let captured='';console.log=(s)=>{captured+=s;};try{const code=main(['--file',__dirname+'/fixtures/live-sanitized-filtered.log','--scope','single-qa-session','--coverage','filtered-excerpt','--provenance','sanitized-live-excerpt']);check(code,2);check(JSON.parse(captured).overall,'INCOMPLETE_EVIDENCE');}finally{console.log=before;}});
test('unknown CLI argument throws',()=>{let rejected=false;try{main(['--wrong','x']);}catch(e){rejected=true;}check(rejected,true);});
test('invalid maxSeconds rejects',()=>{let rejected=false;try{parseTrace(trace(),{...standard,maxSeconds:0});}catch(e){rejected=true;}check(rejected,true);});
function run() {
  const results=[];
  for(const [name,fn] of cases) {
    try {fn();results.push({name,status:'PASS'});}
    catch(error){results.push({name,status:'FAIL',error:String(error.message)});}
  }
  const summary={passed:results.filter(r=>r.status==='PASS').length,total:results.length,results};
  return summary;
}
module.exports={run};
if(typeof require==='function' && require.main===module){
  const summary=run();console.log(JSON.stringify(summary,null,2));process.exitCode=summary.passed===summary.total ? 0 : 1;
}
