'use strict';
const test=require('node:test'),assert=require('node:assert/strict'),http=require('node:http'),fs=require('node:fs/promises'),path=require('node:path');
const {createApp}=require('../server'),{createGuestRequests}=require('../guest-requests');
function request(port,route,{method='GET',body,cookie,headers={}}={}){return new Promise((resolve,reject)=>{const req=http.request({hostname:'127.0.0.1',port,path:route,method,headers:{'X-PCR':'1',...cookie&&{Cookie:cookie},...headers}},res=>{let text='';res.on('data',c=>text+=c);res.on('end',()=>resolve({status:res.statusCode,headers:res.headers,json:JSON.parse(text||'{}')}));});req.on('error',reject);if(body)req.write(JSON.stringify(body));req.end();});}
const getCookie=result=>result.headers['set-cookie']?.[0].split(';')[0];
async function fixture(t,options={}){const dir=await fs.mkdtemp(path.join(__dirname,'.transfer-check-'));const app=createApp({port:0,password:'serame',disableAgent:true,disableActions:true,transferDirectory:path.join(dir,'files'),sessionFile:path.join(dir,'sessions.json'),...options});await new Promise(r=>app.server.listen(0,'127.0.0.1',r));const port=app.server.address().port;t.after(async()=>{app.stop();await new Promise(r=>app.server.close(r));if(path.dirname(dir)===__dirname&&path.basename(dir).startsWith('.transfer-check-'))await fs.rm(dir,{recursive:true,force:true});});return {app,dir,port,request:(route,options)=>request(port,route,options),async owner(){return getCookie(await request(port,'/api/pair',{method:'POST',body:{password:'serame',remember:true}}));},async guest(){const r=await request(port,'/api/pair',{method:'POST',body:{password:'guest',remember:true,role:'owner'}});assert.equal(r.status,202);assert.equal(r.json.pending,true);return getCookie(r);}};}
test('guest password creates only a pending request; no app access before owner approval',async t=>{const f=await fixture(t),pending=await f.guest();assert.match(pending,/pc_remote_guest_request=/);for(const route of ['/api/status','/api/files','/api/apps','/api/guest/requests'])assert.equal((await f.request(route,{cookie:pending})).status,401);assert.equal((await f.request('/api/guest/poll',{method:'POST',body:{},cookie:pending})).json.state,'pending');assert.equal((await f.request('/api/guest/poll',{method:'POST',body:{requestId:'forged'}})).json.state,'expired');});
test('only owner can approve; approved request issues a temporary guest session exactly once',async t=>{const f=await fixture(t),pending=await f.guest(),owner=await f.owner();const queue=await f.request('/api/guest/requests',{cookie:owner});assert.equal(queue.json.requests.length,1);const id=queue.json.requests[0].id;assert.equal((await f.request('/api/guest/decide',{method:'POST',body:{id,approve:true},cookie:pending})).status,401);assert.equal((await f.request('/api/guest/decide',{method:'POST',body:{id,approve:true},cookie:owner})).status,200);const granted=await f.request('/api/guest/poll',{method:'POST',body:{},cookie:pending});assert.equal(granted.json.state,'approved');const guest=getCookie(granted);assert.match(guest,/pc_remote_session=/);assert.doesNotMatch(granted.headers['set-cookie'][0],/Max-Age/);const info=await f.request('/api/ping',{cookie:guest});assert.equal(info.json.role,'guest');assert.equal(info.json.paired,true);assert.equal((await f.request('/api/guest/requests',{cookie:guest})).status,403);assert.equal((await f.request('/api/guest/decide',{method:'POST',cookie:guest,body:{id,approve:true}})).status,403);assert.equal((await f.request('/api/guest/poll',{method:'POST',body:{},cookie:pending})).json.state,'expired');const saved=JSON.parse(await fs.readFile(path.join(f.dir,'sessions.json'),'utf8'));assert.equal(saved.length,1);assert.equal(saved[0][1].role,'owner');});
test('owner can deny or revoke a guest and decision endpoints retain origin/header protections',async t=>{const f=await fixture(t),owner=await f.owner(),pending=await f.guest();let id=(await f.request('/api/guest/requests',{cookie:owner})).json.requests[0].id;assert.equal((await f.request('/api/guest/decide',{method:'POST',cookie:owner,body:{id,approve:true},headers:{Origin:'https://wrong.example'}})).status,403);assert.equal((await f.request('/api/guest/decide',{method:'POST',cookie:owner,body:{id,approve:true},headers:{'X-PCR':'0'}})).status,403);await f.request('/api/guest/decide',{method:'POST',cookie:owner,body:{id,approve:false}});assert.equal((await f.request('/api/guest/poll',{method:'POST',body:{},cookie:pending})).json.state,'denied');await f.request('/api/guest/cancel',{method:'POST',body:{},cookie:pending});const next=await f.guest();id=(await f.request('/api/guest/requests',{cookie:owner})).json.requests[0].id;await f.request('/api/guest/decide',{method:'POST',cookie:owner,body:{id,approve:true}});const guest=getCookie(await f.request('/api/guest/poll',{method:'POST',body:{},cookie:next}));assert.equal((await f.request('/api/status',{cookie:guest})).status,200);assert.equal((await f.request('/api/guest/revoke',{method:'POST',cookie:owner,body:{id}})).json.revoked,true);assert.equal((await f.request('/api/status',{cookie:guest})).status,401);});
test('owner sign-in cancels its pending guest request and cannot be replaced by a stale guest approval',async t=>{const f=await fixture(t),pending=await f.guest(),signed=await f.request('/api/pair',{method:'POST',body:{password:'serame'},cookie:pending}),owner=getCookie(signed);assert.equal((await f.request('/api/guest/requests',{cookie:owner})).json.requests.length,0);assert.equal((await f.request('/api/guest/poll',{method:'POST',body:{},cookie:owner+'; '+pending})).json.state,'signed-in');assert.equal((await f.request('/api/ping',{cookie:owner})).json.role,'owner');});
test('guest manager expires requests and rejects missing secrets, duplicate decisions and other IPs',()=>{let now=1000;const g=createGuestRequests({now:()=>now,lifetime:500});const a=g.begin({ip:'a',device:'phone'});assert.equal(g.find('bad','a'),null);assert.equal(g.find(a.secret,'b'),null);assert.equal(g.begin({ip:'a',device:'phone',existingSecret:a.secret}).id,a.id);assert.equal(g.decide(a.id,true),true);assert.equal(g.decide(a.id,false),false);assert.ok(g.consume(a.secret,'a'));assert.equal(g.consume(a.secret,'a'),null);const b=g.begin({ip:'a'});now=1600;assert.equal(g.find(b.secret,'a'),null);assert.deepEqual(g.pending(),[]);});

async function approve(f,owner,permissions){const pending=await f.guest(),queue=await f.request('/api/guest/requests',{cookie:owner}),id=queue.json.requests[0].id;const decision=await f.request('/api/guest/decide',{method:'POST',cookie:owner,body:{id,approve:true,...permissions!==undefined&&{permissions}}});assert.equal(decision.status,200);return {id,cookie:getCookie(await f.request('/api/guest/poll',{method:'POST',cookie:pending,body:{}}))};}

test('only the owner can extend active guest access without changing permissions or issuing another login',async t=>{
  const f=await fixture(t),owner=await f.owner(),guest=await approve(f,owner,{screen:true,voice:true}),body={id:guest.id,minutes:30};const before=(await f.request('/api/session',{cookie:guest.cookie})).json;
  assert.equal((await f.request('/api/guest/extend',{cookie:guest.cookie,method:'POST',body})).status,403);assert.equal((await f.request('/api/guest/extend',{method:'POST',body})).status,401);
  for(const minutes of [0,-1,4,1.5,481,'30'])assert.equal((await f.request('/api/guest/extend',{cookie:owner,method:'POST',body:{...body,minutes}})).status,400);
  assert.equal((await f.request('/api/guest/extend',{cookie:owner,method:'POST',body,headers:{'X-PCR':'0'}})).status,403);assert.equal((await f.request('/api/guest/extend',{cookie:owner,method:'POST',body,headers:{Origin:'https://wrong.example'}})).status,403);
  const extension=await f.request('/api/guest/extend',{cookie:owner,method:'POST',body});assert.equal(extension.status,200);assert.equal(extension.json.until,before.until+30*60000);assert.equal(extension.headers['set-cookie'],undefined);const after=(await f.request('/api/session',{cookie:guest.cookie})).json;assert.deepEqual(after.permissions,before.permissions);assert.equal(after.until,extension.json.until);assert.equal(after.guestId,before.guestId);
  assert.equal((await f.request('/api/guest/extend',{cookie:owner,method:'POST',body:{...body,minutes:480}})).status,400);await f.request('/api/guest/revoke',{cookie:owner,method:'POST',body:{id:guest.id}});assert.equal((await f.request('/api/guest/extend',{cookie:owner,method:'POST',body})).status,409);
});
test('view-only guest sees no private status, host name or history and cannot call unapproved APIs directly',async t=>{
  const f=await fixture(t),owner=await f.owner(),guest=await approve(f,owner);
  assert.equal((await f.request('/api/local-network')).status,401);
  assert.equal((await f.request('/api/local-network',{cookie:guest.cookie})).status,403);
  assert.equal((await f.request('/api/local-network',{cookie:owner,headers:{'X-PCR':'0'}})).status,403);
  const local=await f.request('/api/local-network',{cookie:owner});assert.equal(local.status,200);assert.equal(local.json.port,f.port);assert.equal(local.json.local,true);assert.ok(local.json.addresses.every(item=>/^(10\.|172\.(1[6-9]|2\d|3[01])\.|192\.168\.)/.test(item.address)));
  const info=(await f.request('/api/status',{cookie:guest.cookie})).json;
  assert.equal(info.name,'Shared PC');assert.equal(info.permissions.screen,true);assert.deepEqual(info.log,[]);for(const key of ['cpu','mem','uptime'])assert.equal(Object.hasOwn(info,key),false);
  for(const [route,method,body]of [['/api/files','GET'],['/api/files/download?name=secret.txt','GET'],['/api/files/preview?name=secret.pdf','HEAD'],['/api/files/uploads','POST',{name:'x',size:1}],['/api/files/open-folder','POST',{}],['/api/apps','GET'],['/api/apps/focus','POST',{id:'x'}],['/api/clipboard','GET'],['/api/clipboard','POST',{text:'x'}],['/api/input','POST',{cmds:['mv 1 0']}],['/api/cmd','POST',{action:'shutdown'}],['/api/cmd','POST',{action:'mute'}]])assert.equal((await f.request(route,{cookie:guest.cookie,method,body})).status,403,route);
});
test('selected permissions allow only those features and never reveal the owner activity history',async t=>{
  let clipboard='Private sample';const nativeFeatures={listApps:async()=>({ok:true,apps:[{id:'safe',title:'Approved app'}]}),focusApp:async()=>({ok:true}),close(){}};
  const f=await fixture(t,{nativeFeatures,clipboardProvider:{get:async()=>clipboard,set:async text=>{clipboard=text;}}}),owner=await f.owner();
  const guest=await approve(f,owner,{clipboard:true,status:true,apps:true,download:true});
  assert.equal((await f.request('/api/apps',{cookie:guest.cookie})).status,200);assert.equal((await f.request('/api/clipboard',{cookie:guest.cookie})).json.text,clipboard);
  assert.equal((await f.request('/api/clipboard',{cookie:guest.cookie,method:'POST',body:{text:'Approved guest text'}})).status,200);assert.equal(clipboard,'Approved guest text');
  const info=(await f.request('/api/status',{cookie:guest.cookie})).json;assert.ok(Number.isFinite(info.cpu));assert.deepEqual(info.log,[]);assert.equal(info.permissions.control,true);assert.equal(info.permissions.screen,true);
  const files=await f.request('/api/files',{cookie:guest.cookie});assert.equal(files.status,200);assert.equal(files.json.folder,'Shared transfer folder');assert.equal((await f.request('/api/files/uploads',{cookie:guest.cookie,method:'POST',body:{name:'x',size:1}})).status,403);
  assert.ok((await f.request('/api/status',{cookie:owner})).json.log.some(item=>item.preview==='Approved guest text'));
});
test('upload-only guest can send a file but cannot list or retrieve existing PC transfers',async t=>{
  const f=await fixture(t),owner=await f.owner(),guest=await approve(f,owner,{upload:true});
  assert.equal((await f.request('/api/screen',{cookie:guest.cookie})).status,403);
  const upload=await f.request('/api/files/uploads',{cookie:guest.cookie,method:'POST',body:{name:'empty.txt',size:0}});assert.equal(upload.json.complete,true);
  assert.equal((await f.request('/api/files',{cookie:guest.cookie})).status,403);assert.equal((await f.request('/api/files/download?name=empty.txt',{cookie:guest.cookie})).status,403);
});
test('bad permission payloads never grant access or consume the pending request',async t=>{
  const f=await fixture(t),owner=await f.owner(),pending=await f.guest(),id=(await f.request('/api/guest/requests',{cookie:owner})).json.requests[0].id;
  for(const permissions of [{owner:true},{control:'true'},[],null])assert.equal((await f.request('/api/guest/decide',{cookie:owner,method:'POST',body:{id,approve:true,permissions}})).status,400);
  assert.equal((await f.request('/api/guest/poll',{cookie:pending,method:'POST',body:{}})).json.state,'pending');
});

test('ending all confirmed guests is owner-only, validates ids, closes clients and preserves later guests',async t=>{
  const {WebSocket}=require('ws'),f=await fixture(t),owner=await f.owner(),anotherOwner=await f.owner(),first=await approve(f,owner,{voice:true}),second=await approve(f,owner,{screen:true}),ids=[first.id,second.id],later=await approve(f,owner,{screen:true});
  const socket=new WebSocket('ws://127.0.0.1:'+f.port+'/api/collaboration',{headers:{Origin:'http://127.0.0.1:'+f.port,Cookie:first.cookie}});socket.on('error',()=>{});t.after(()=>socket.terminate());await new Promise((resolve,reject)=>{socket.once('open',resolve);socket.once('error',reject);});
  for(const [cookie,expected]of [[undefined,401],[first.cookie,403]])assert.equal((await f.request('/api/guest/revoke-all',{cookie,method:'POST',body:{ids}})).status,expected);
  assert.equal((await f.request('/api/guest/revoke-all',{cookie:owner,method:'POST',body:{ids},headers:{'X-PCR':'0'}})).status,403);
  assert.equal((await f.request('/api/guest/revoke-all',{cookie:owner,method:'POST',body:{ids},headers:{Origin:'https://wrong.example'}})).status,403);
  for(const bad of [[],['wrong'],ids.concat(ids),Array(51).fill(first.id)])assert.equal((await f.request('/api/guest/revoke-all',{cookie:owner,method:'POST',body:{ids:bad}})).status,400);
  const ended=await f.request('/api/guest/revoke-all',{cookie:owner,method:'POST',body:{ids}});assert.equal(ended.status,200);assert.equal(ended.json.revoked,2);await new Promise(resolve=>{if(socket.readyState!==WebSocket.OPEN)resolve();else socket.once('close',resolve);});
  for(const guest of [first,second])assert.equal((await f.request('/api/session',{cookie:guest.cookie})).status,401);
  for(const cookie of [owner,anotherOwner,later.cookie])assert.equal((await f.request('/api/session',{cookie})).status,200);
});

test('SmartPrint project is limited to the paired owner, including API and staff photos',async t=>{
 const f=await fixture(t)
 assert.equal((await f.request('/smartprint/')).status,401)
 const owner=await f.owner(),pending=await f.guest()
 const list=await f.request('/api/projects',{cookie:owner})
 assert.ok(list.json.projects.some(p=>p.id==='smartprint'&&p.path==='/smartprint/'))
 const id=(await f.request('/api/guest/requests',{cookie:owner})).json.requests[0].id
 await f.request('/api/guest/decide',{method:'POST',body:{id,approve:true},cookie:owner})
 const guest=getCookie(await f.request('/api/guest/poll',{method:'POST',body:{},cookie:pending}))
 for(const route of ['/smartprint/','/smartprint/api','/smartprint/staff/photo.jpg']){
  assert.equal((await f.request(route,{cookie:guest})).status,403)
 }
 assert.equal((await f.request('/smartprint/api',{method:'POST',body:{},cookie:owner})).status,403)
 assert.equal((await f.request('/smartprint/other',{cookie:owner})).status,404)
})
