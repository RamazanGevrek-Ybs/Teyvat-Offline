#!/usr/bin/env node
'use strict';

// QA-02: offline, evidence-only parser; no server, network or game access.
// Times retain the server's literal Z-formatted timestamps; wall-clock calibration is not inferred. No packet numbers or session IDs are inferred.
const STEPS = Object.freeze([
  ['RECV', 'WorldPlayerReviveReq', 343],
  ['SEND', 'PlayerEnterSceneNotify', 28255],
  ['RECV', 'EnterSceneReadyReq', 4492],
  ['SEND', 'EnterSceneReadyRsp', 4095],
  ['RECV', 'SceneInitFinishReq', 29835],
  ['SEND', 'SceneInitFinishRsp', 26449],
  ['RECV', 'EnterSceneDoneReq', 4107],
  ['SEND', 'EnterSceneDoneRsp', 8167],
  ['RECV', 'PostEnterSceneReq', 21559],
  ['SEND', 'PostEnterSceneRsp', 2159],
]);
const BY_NAME = new Map(STEPS.map(([direction, name, opcode], i) => [name, {direction, opcode, i}]));
const ISO_SECOND = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}Z$/;
const LINE = /^([^ ]+) <INFO:emu\.grasscutter\.net\.packet\.DecodedPacketLogger> (SEND|RECV): ([A-Za-z][A-Za-z0-9]*) \(([0-9]+)\)(?: via Handler[A-Za-z0-9]+)?$/;

function timestamp(s) {
  if (!ISO_SECOND.test(s)) return null;
  const ms = Date.parse(s);
  return Number.isFinite(ms) && new Date(ms).toISOString().replace('.000Z','Z') === s ? ms : null;
}
function parseTrace(trace, options={}) {
  const {scope='unspecified', coverage='filtered-excerpt', provenance='unspecified',
    maxSeconds=30, observationEnd=null} = options;
  if (typeof trace !== 'string') throw new TypeError('trace must be text');
  if (!['single-qa-session','unspecified'].includes(scope)) throw new Error('invalid scope');
  if (!['complete-whitelist','filtered-excerpt'].includes(coverage)) throw new Error('invalid coverage');
  if (!['synthetic','sanitized-live-excerpt','unspecified'].includes(provenance)) throw new Error('invalid provenance');
  if (!Number.isInteger(maxSeconds) || maxSeconds < 1 || maxSeconds > 3600) throw new Error('invalid maxSeconds');
  const end = observationEnd === null ? null : timestamp(observationEnd);
  if (observationEnd !== null && end === null) throw new Error('invalid observationEnd (UTC whole second required)');
  let current = null, previous = null, orphan = 0, ignored = 0;
  const sessions = [], errors = [];
  const complete = coverage === 'complete-whitelist';
  const knownScope = scope === 'single-qa-session';
  const knownProvenance = provenance !== 'unspecified';
  function mark(s, reason) { if (!s.reasons.includes(reason)) s.reasons.push(reason); }
  function create(time, line) {
    return {startMs:time, startLine:line, next:1, seen:[0], lastMs:time,
      lastStep:0, duplicates:0, missing:[], reasons:[], pendingDoneRetry:false};
  }
  function finish(s, stopMs, forcedReason=null) {
    if (forcedReason) mark(s, forcedReason);
    if (s.pendingDoneRetry) mark(s,'UNANSWERED_DONE_RETRY');
    const missing = [...new Set([...s.missing, ...STEPS.slice(s.next).map(x=>x[1])])];
    const seconds = (s.lastMs-s.startMs)/1000;
    const timedOut = s.lastStep !== STEPS.length-1 && stopMs !== null && (stopMs-s.startMs)/1000 > maxSeconds;
    if (timedOut && complete) mark(s,'TIMEOUT');
    if (s.lastStep===STEPS.length-1 && seconds>maxSeconds) mark(s,'TIMEOUT');
    if (missing.length && complete && s.lastStep===STEPS.length-1) mark(s,'MISSING_STEP');
    if (!knownScope) mark(s,'UNSPECIFIED_SESSION_SCOPE');
    if (!knownProvenance) mark(s,'UNSPECIFIED_PROVENANCE');
    // Filtered input cannot establish strict PASS, even if all required names happen to be present.
    if (!complete) mark(s,'FILTERED_EXCERPT');
    let status;
    const defectReasons=s.reasons.filter(r=>!['FILTERED_EXCERPT','UNSPECIFIED_SESSION_SCOPE','UNSPECIFIED_PROVENANCE'].includes(r));
    if (defectReasons.length) status='FAIL_TRACE';
    else if (!complete || !knownScope || !knownProvenance || missing.length) status='INCOMPLETE_EVIDENCE';
    else if (s.lastStep!==STEPS.length-1) status='INCOMPLETE_EVIDENCE';
    else status='PASS_SERVER_HANDSHAKE';
    sessions.push({start:new Date(s.startMs).toISOString().replace('.000Z','Z'),
      lastObserved:new Date(s.lastMs).toISOString().replace('.000Z','Z'), elapsedSeconds:seconds,
      startLine:s.startLine, status, observed: s.seen.map(i=>STEPS[i][1]),
      missing, toleratedDoneRetries:s.duplicates, reasons:s.reasons});
  }
  const lines=trace.split(/\r?\n/);
  // Single stream must be time-ordered; don't sort away evidence of malformed ordering.
  for (let n=0;n<lines.length;n++) {
    const line=lines[n], number=n+1;
    if (!line.trim() || line.startsWith('#')) continue;
    const m=LINE.exec(line);
    if (!m) {
      if (/DecodedPacketLogger>|WorldPlayerReviveReq|PlayerEnterSceneNotify|EnterSceneReady(?:Req|Rsp)|SceneInitFinish(?:Req|Rsp)|EnterSceneDone(?:Req|Rsp)|PostEnterScene(?:Req|Rsp)/.test(line)) {
        errors.push({line:number,reason:'MALFORMED_PACKET_LINE'});
        if(current) mark(current,'MALFORMED_PACKET_LINE');
      } else ignored++;
      continue;
    }
    const [, rawTime, dir, name, code]=m;
    const time=timestamp(rawTime);
    if(time===null || (previous!==null && time<previous)) {
      const reason=time===null?'INVALID_TIMESTAMP':'NONMONOTONIC_TIMESTAMP';
      errors.push({line:number,reason}); if(current) mark(current,reason);
      continue;
    }
    previous=time;
    if(end!==null && time>end) {
      errors.push({line:number,reason:'EVENT_AFTER_OBSERVATION_END'});
      if(current) mark(current,'EVENT_AFTER_OBSERVATION_END');
      continue;
    }
    const step=BY_NAME.get(name);
    if (!step) {ignored++; continue;}
    if (step.direction!==dir || step.opcode!==Number(code)) {
      const reason=step.direction!==dir?'WRONG_DIRECTION':'OPCODE_MISMATCH';
      errors.push({line:number,reason}); if(current) mark(current,reason);
      continue;
    }
    const idx=step.i;
    if(idx===0) {
      if(current) {
        // A second revival before the first completes is ambiguous: neither may pass.
        mark(current,'OVERLAPPING_REVIVAL'); finish(current,time);
        current=create(time,number); mark(current,'OVERLAPPING_REVIVAL');
      } else current=create(time,number);
      continue;
    }
    if(!current) {
      // Normal teleports and unframed scene traffic cannot be correlated to any revival.
      orphan++; continue;
    }
    // Exactly one or more complete repeated Done Req/Rsp pairs can be tolerated before Post.
    // This matches observed 7.3 logs; single unpaired or out-of-order retries fail closed.
    if(current.next===8 && idx===6 && !current.pendingDoneRetry) {
      current.pendingDoneRetry=true; current.lastMs=time; continue;
    }
    if(current.next===8 && idx===7 && current.pendingDoneRetry) {
      current.pendingDoneRetry=false; current.duplicates++; current.lastMs=time; continue;
    }
    if(current.pendingDoneRetry) {
      mark(current,'UNANSWERED_DONE_RETRY'); current.pendingDoneRetry=false;
    }
    if(idx < current.next) {
      mark(current,'UNEXPECTED_DUPLICATE_OR_ORDER'); current.lastMs=time; continue;
    }
    if(idx > current.next) {
      current.missing.push(...STEPS.slice(current.next,idx).map(x=>x[1]));
      if(complete) mark(current,'MISSING_OR_OUT_OF_ORDER_STEP');
    }
    current.seen.push(idx);
    current.next=idx+1; current.lastStep=idx; current.lastMs=time;
    if(idx===STEPS.length-1) {finish(current,time); current=null;}
  }
  if(current) finish(current,end ?? previous);
  // Unattributed required-scene packets inside observation can be ordinary teleports OR
  // overlapping sessions. Caller must crop a single revival QA window before strict PASS.
  if(orphan) errors.push({reason:'UNCORRELATED_SCENE_PACKETS',count:orphan});
  // Fail closed globally: a malformed/uncorrelated stream invalidates isolated certificates.
  if(errors.length) for(const s of sessions) {
    if(!s.reasons.includes('STREAM_INVALID')) s.reasons.push('STREAM_INVALID');
    s.status='FAIL_TRACE';
  }
  return {
    scope,coverage,provenance,maxSeconds, observationEnd,
    overall: errors.length || sessions.some(s=>s.status==='FAIL_TRACE') ? 'FAIL_TRACE'
      : sessions.length && sessions.every(s=>s.status==='PASS_SERVER_HANDSHAKE') ? 'PASS_SERVER_HANDSHAKE'
      : 'INCOMPLETE_EVIDENCE',
    parsedRevivalAttempts:sessions.length, orphanScenePackets:orphan, ignoredLines:ignored,
    errors, sessions,
    actualGuiAcceptance:'NOT_INFERRED', actualPersistence:'NOT_INFERRED',
    note:'A complete server handshake is not proof of visual scene loading, control, death type, health or save persistence.'
  };
}

function main(argv) {
  const fs=require('node:fs');
  if(argv.includes('--help')) {console.log('node revival-trace.js --file PATH [--scope single-qa-session] [--coverage complete-whitelist|filtered-excerpt] [--provenance synthetic|sanitized-live-excerpt] [--max-seconds 30] [--observation-end 2026-12-29T14:24:35Z]'); return 0;}
  const flags={'--file':'file','--scope':'scope','--coverage':'coverage','--provenance':'provenance','--max-seconds':'maxSeconds','--observation-end':'observationEnd'};
  const options={};
  for(let i=0;i<argv.length;i+=2){
    const key=flags[argv[i]];
    if(!key || argv[i+1]===undefined || Object.hasOwn(options,key)) throw new Error('unknown, missing or duplicate CLI argument: '+argv[i]);
    options[key]=key==='maxSeconds' ? Number(argv[i+1]) : argv[i+1];
  }
  if(!options.file) throw new Error('--file is required');
  const report=parseTrace(fs.readFileSync(options.file,'utf8'),options);
  console.log(JSON.stringify(report,null,2));
  return report.overall==='PASS_SERVER_HANDSHAKE' ? 0 : report.overall==='FAIL_TRACE' ? 1 : 2;
}
if (typeof require==='function' && require.main===module) {
  try {process.exitCode=main(process.argv.slice(2));}
  catch(e){console.error(e.message);process.exitCode=3;}
}
module.exports={parseTrace,STEPS,main};
