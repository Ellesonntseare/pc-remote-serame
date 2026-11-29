'use strict';
const test=require('node:test'),assert=require('node:assert/strict');
const {createApp}=require('../server');
test('monitor selection requires pairing and validates the selected display',async t=>{
 const monitors=[{id:'primary',name:'Monitor 1',primary:true,width:1920,height:1080},{id:'left',name:'Monitor 2',primary:false,x:-1280,y:0,width:1280,height:1024}];
 const app=createApp({pin:'12345678',port:0,disableAgent:true,disableActions:true,monitorCatalog:async()=>monitors});await new Promise(r=>app.server.listen(0,'127.0.0.1',r));t.after(()=>new Promise(r=>{app.server.closeAllConnections();app.server.close(r);}));const base='http://127.0.0.1:'+app.server.address().port;
 assert.equal((await fetch(base+'/api/monitors',{headers:{'X-PCR':'1'}})).status,401);
 const paired=await fetch(base+'/api/pair',{method:'POST',headers:{'X-PCR':'1','Content-Type':'application/json'},body:JSON.stringify({pin:'12345678'})});const headers={'X-PCR':'1',Cookie:paired.headers.get('set-cookie').split(';')[0],'Content-Type':'application/json'};
 let result=await fetch(base+'/api/monitors',{headers});assert.equal((await result.json()).selected,'primary');
 result=await fetch(base+'/api/monitors',{method:'POST',headers,body:JSON.stringify({id:'missing'})});assert.equal(result.status,409);
 result=await fetch(base+'/api/monitors',{method:'POST',headers,body:JSON.stringify({id:'left'})});const value=await result.json();assert.equal(value.selected,'left');assert.equal(value.compatibility,true);
 result=await fetch(base+'/api/monitors',{method:'POST',headers:{...headers,'X-PCR':'wrong'},body:JSON.stringify({id:'primary'})});assert.equal(result.status,403);
});
