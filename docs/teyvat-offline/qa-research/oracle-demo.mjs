// Research-only example: synthetic evidence, never connects to game/server.
// Run: node oracle-demo.mjs
const stages = ["revive.request","scene.notify","scene.ready","scene.init","scene.done","scene.post","avatar.alive","client.movable","save.reopened"];
function verdict(run) {
  if (run.scope !== "isolated-qa" || run.privatePayload || run.publicNetwork || run.fixtureWriteDuringAction) return "INVALID";
  if (run.events.some(e=>e.kind==="crash")) return "FAIL";
  if (run.events.some(e=>e.kind==="admin.complete")) return "INVALID";
  if (run.events.some(e=>e.kind==="timeout")) return "FAIL";
  if (run.events.some(e=>e.kind==="skip")) return "BLOCKED";
  let previous=-1;
  for (const stage of stages) {
    const matches=run.events.filter(e=>e.kind===stage && e.transition===run.transition &&
      (stage.startsWith("client.") ? e.source==="client" : stage.startsWith("save.") ? e.source==="persistence" : e.source==="server"));
    if (!matches.length) return "NOT_VERIFIED";
    const event=matches.find(e=>e.ms>=previous);
    if (!event) return "FAIL";
    previous=event.ms;
  }
  return "PASS_SYNTHETIC";
}
const trace=stages.map((kind,i)=>({kind,transition:"demo-1",ms:i*100,source:kind.startsWith("client.")?"client":kind.startsWith("save.")?"persistence":"server"}));
const base={scope:"isolated-qa",transition:"demo-1",events:trace};
const test=(id,expected,patch)=>({id,expected,actual:verdict({...base,...patch})});
const cases=[
 test("complete","PASS_SYNTHETIC",{}),
 test("loading hang","FAIL",{events:[...trace.slice(0,4),{kind:"timeout"}]}),
 test("server only","NOT_VERIFIED",{events:trace.filter(e=>e.source==="server")}),
 test("no persistence","NOT_VERIFIED",{events:trace.slice(0,-1)}),
 test("skip","BLOCKED",{events:[...trace,{kind:"skip"}]}),
 test("forced completion","INVALID",{events:[...trace,{kind:"admin.complete"}]}),
 test("production scope","INVALID",{scope:"normal-play"}),
 test("fixture mutation","INVALID",{fixtureWriteDuringAction:true}),
 test("different scene correlation","NOT_VERIFIED",{events:trace.map(e=>e.kind==="scene.done"?{...e,transition:"demo-2"}:e)}),
 test("wrong event source","NOT_VERIFIED",{events:trace.map(e=>e.kind==="client.movable"?{...e,source:"server"}:e)}),
 test("out of order","FAIL",{events:trace.map(e=>e.kind==="scene.done"?{...e,ms:50}:e)}),
 test("duplicate scene completion","PASS_SYNTHETIC",{events:[...trace.slice(0,5),trace[4],...trace.slice(5)]}),
 test("crash","FAIL",{events:[...trace,{kind:"crash"}]}),
 test("public network","INVALID",{publicNetwork:true})
];
console.log(JSON.stringify({scope:"synthetic oracle demonstration only",n:cases.length,passed:cases.filter(c=>c.actual===c.expected).length,cases},null,2));
if(cases.some(c=>c.expected!==c.actual)) throw new Error("oracle demo case mismatch");
