'use strict';
const test=require('node:test'),assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path');
const {JSDOM}=require('jsdom');
const {createAccountWorkspace}=require('../account-workspace');
const {createSharedClipboard}=require('../shared-clipboard');
const source=fs.readFileSync(path.join(__dirname,'../public/connect-improvements.js'),'utf8');
test('clipboard direction blocks disallowed sends and omits incoming content without disabling outgoing sync',async t=>{
  const store=createAccountWorkspace(),applied=[],clipboard=createSharedClipboard({store,apply:async value=>applied.push(value)});t.after(async()=>{await clipboard.close();store.close();});
  store.patch('owner',{'clipboard.preferences':{direction:'fromPC'}});
  await assert.rejects(clipboard.copy('owner',{kind:'text',text:'blocked'}),{status:409});assert.equal(applied.length,0);
  await clipboard.native({id:'1',kind:'text',text:'PC text'});assert.equal((await clipboard.snapshot('owner')).text,'PC text');assert.equal((await clipboard.snapshot('owner')).sendEnabled,false);
  store.patch('owner',{'clipboard.preferences':{direction:'toPC'}});
  await clipboard.copy('owner',{kind:'text',text:'outgoing'});assert.equal(applied.length,1);const state=await clipboard.snapshot('owner');assert.equal(state.enabled,true);assert.equal(state.changed,false);assert.equal(state.text,undefined);
});
test('clearing clipboard history removes search entries only from the requesting account',()=>{
  const store=createAccountWorkspace();try{for(const scope of ['owner','google:other'])store.record(scope,{id:'clip',type:'clipboard',action:'clipboard.copied',label:'Clipboard',text:'privateword'});store.record('owner',{id:'file',type:'file',action:'file.sent',label:'File'});assert.equal(store.clearClipboardHistory('owner'),1);assert.equal(store.list('owner',{query:'privateword'}).events.length,0);assert.equal(store.list('google:other',{query:'privateword'}).events.length,1);assert.equal(store.list('owner').events.length,1);}finally{store.close();}
});
test('connection hub shows all browser transfers, preserves explicit compose and clears account state on sign-out',async t=>{
  const dom=new JSDOM('<main id="main"><section id="ecHome"></section></main><dialog id="workspaceSettings"></dialog><div class="remoteAdvancedView"></div><canvas id="rsc"></canvas>',{url:'http://127.0.0.1',runScripts:'outside-only',pretendToBeVisual:true});t.after(()=>dom.window.close());const w=dom.window;
  w.HTMLDialogElement.prototype.showModal=function(){this.open=true;};w.HTMLDialogElement.prototype.close=function(){this.open=false;};
  w.PCRAuth={signedIn:true,role:'owner',workspaceId:'owner'};w.PCRCanAccess=()=>w.PCRAuth.signedIn;w.rs={on:false};w.PCRAccountWorkspace={ready:true,get:()=>({}),set:()=>{}};w.AbortSignal.timeout=()=>undefined;
  w.fetch=async url=>({ok:true,json:async()=>url==='/api/monitors'?{ok:true,monitors:[{id:'one',name:'Monitor 1',primary:true,width:1920,height:1080}],selected:'one'}:{ok:true,requirePassword:true}});
  w.eval(source);w.document.dispatchEvent(new w.Event('DOMContentLoaded'));await new Promise(r=>setTimeout(r,10));assert.ok(w.PCRConnectHub);assert.equal(w.document.querySelector('#ecHome .connectHub')!==null,true);
  w.dispatchEvent(new w.CustomEvent('pcr:browser-transfers',{detail:Array.from({length:25},(_,i)=>({name:'File '+i,percent:100,state:'complete'}))}));
  [...w.document.querySelectorAll('button')].find(b=>b.textContent==='Transfers').click();const queue=[...w.document.querySelectorAll('dialog')].find(d=>d.textContent.includes('Transfer queue'));assert.equal(queue.querySelectorAll('li').length,25);
  const editor=w.document.querySelector('textarea');editor.value='unsent account text';w.PCRAuth={signedIn:false};w.dispatchEvent(new w.Event('pcr:auth'));assert.equal(editor.value,'');assert.equal(queue.open,false);assert.equal(w.document.querySelector('#ecHome .connectHub').hidden,true);
});
