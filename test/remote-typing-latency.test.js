'use strict';
const test=require('node:test'),assert=require('node:assert/strict'),vm=require('node:vm');
const html=require('node:fs').readFileSync(require('node:path').join(__dirname,'../index.html'),'utf8');
function fixture(){
  const input={value:''},live={sent:'',keys:[],timer:null,generation:0},timers=new Map(),requests=[];
  let id=0;
  const ctx={live,liveTyping:true,rs:{on:true,m:{}},composing:false,typeBusy:false,qb:0,qq:[],mouseDrag:false,g:null,
    $:()=>input,rsTypeStatus(){},flush(){},liveEdit:(from,to)=>({from,to}),encodeInputCommand:(_,text)=>text,
    setTimeout(fn,ms){timers.set(++id,{fn,ms});return id},clearTimeout(key){timers.delete(key)},
    typingRequest(cmds){return new Promise(resolve=>requests.push({cmds,resolve}))}};
  vm.runInNewContext(html.slice(html.indexOf('function rsScheduleLive()'),html.indexOf('async function typingRequest('))+
    html.slice(html.indexOf('async function rsDrainLive()'),html.indexOf("$('typeText').addEventListener('compositionstart'")),ctx);
  return {ctx,input,live,timers,requests,fire(){const timer=timers.get(live.timer);timers.delete(live.timer);return timer.fn()}};
}
test('continuous remote typing keeps the first send deadline and waits for acknowledgement',async()=>{
  const f=fixture();
  f.input.value='h';f.ctx.rsScheduleLive();const first=f.live.timer;
  for(const value of ['he','hel','hell','hello']){f.input.value=value;f.ctx.rsScheduleLive();}
  assert.equal(f.live.timer,first);assert.equal(f.timers.size,1);assert.ok(f.timers.get(first).ms<=16);
  const pending=f.fire();f.input.value='hello!';f.ctx.rsScheduleLive();
  assert.equal(f.requests.length,1);assert.equal(f.timers.size,0);
  f.requests[0].resolve();await pending;
  const next=f.fire();assert.deepEqual(JSON.parse(f.requests[1].cmds[0]),{from:'hello',to:'hello!'});
  f.requests[1].resolve();await next;assert.equal(f.timers.size,0);
});
test('remote Backspace stays ordered and the pending timer cannot send during composition',async()=>{
  const f=fixture();f.live.keys.push({value:'',key:8,resolve(){}});
  f.ctx.rsScheduleLive();f.ctx.composing=true;await f.fire();assert.equal(f.requests.length,0);
  f.ctx.composing=false;f.ctx.rsScheduleLive();const pending=f.fire();
  assert.deepEqual([...f.requests[0].cmds],['key 8']);
  f.requests[0].resolve();await pending;assert.equal(f.live.keys.length,0);
});
