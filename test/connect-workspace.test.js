
'use strict';
const test=require('node:test'),assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path'),{JSDOM}=require('jsdom');
const js=fs.readFileSync(path.join(__dirname,'../public/connect-workspace.js'),'utf8');
function fixture(t,query=''){
 const dom=new JSDOM('<div id="pairGate"><form id="pairForm"><input id="pin"></form></div><div id="rs"><header id="screenTools"><button id="existing">Tools</button></header><div id="remoteSwipeDock"><button id="rsKeyboard">Keyboard</button></div></div>',{url:'https://localhost/'+query,runScripts:'outside-only'});
 const w=dom.window;t.after(()=>w.close());return w;
}
function mount(w){w.eval(js);w.document.dispatchEvent(new w.Event('DOMContentLoaded'));}
test('the integrated design mounts without replacing the credential form or existing remote actions',t=>{
 const w=fixture(t),d=w.document,form=d.querySelector('#pairForm'),key=d.querySelector('#rsKeyboard');let called=0;key.addEventListener('click',()=>called++);mount(w);
 assert.equal(d.querySelector('#pairForm'),form);assert.equal(d.querySelector('#rsKeyboard'),key);assert.ok(d.querySelector('#pairGate .cnEntryArt'));assert.equal(d.querySelector('#pin').value,'');key.click();assert.equal(called,1);
});
test('Remote label reflects current ability and does not authorize any control',t=>{
 const w=fixture(t);w.PCRAuth={signedIn:true,role:'guest'};let allowed=false;w.PCRCanAccess=cap=>cap==='control'&&allowed;mount(w);
 const mode=w.document.querySelector('.cnRemoteMode');assert.equal(mode.textContent,'View only');
 allowed=true;w.dispatchEvent(new w.Event('pcr:page'));assert.equal(mode.textContent,'Control available');
 w.PCRAuth={signedIn:false};w.dispatchEvent(new w.Event('pcr:auth'));assert.equal(mode.hidden,true);
});
test('classic query leaves original presentation in place',t=>{
 const w=fixture(t,'?classic=1');mount(w);assert.equal(w.document.querySelector('.cnEntryArt'),null);assert.equal(w.document.documentElement.classList.contains('ecConnectNext'),false);
});
