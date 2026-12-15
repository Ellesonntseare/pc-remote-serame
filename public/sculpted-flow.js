'use strict';
// Presentation owns no sockets or media players. Existing feature nodes retain
// their event handlers, account permissions, drafts and transfer state.
(()=>{
 function mount(){
  const app=document.querySelector('.app'),home=document.getElementById('spatialHome'),grid=document.querySelector('.heroactions'),remote=document.getElementById('rs');
  if(!app||!home||!grid||window.EllesonFlow)return;
  document.documentElement.classList.add('ecFlow');
  const paths={home:'m3 10 9-7 9 7v10h-6v-7H9v7H3Z',screen:'M3 4h18v13H3ZM8 21h8m-4-4v4',file:'M3 5h7l2 3h9v12H3Z',audio:'M3 14v-3a9 9 0 0 1 18 0v3M3 12h4v8H3Zm18 0h-4v8h4Z',settings:'m9 3-1 3-3 1v4l-2 1 2 2v3l3 1 1 3h6l1-3 3-1v-3l2-2-2-1V7l-3-1-1-3ZM9 12a3 3 0 1 0 6 0 3 3 0 1 0-6 0',controls:'M3 3h7v7H3Zm11 0h7v7h-7ZM3 14h7v7H3Zm11 0h7v7h-7Z',arrow:'M4 12h16m-6-6 6 6-6 6',mouse:'M6 8a6 6 0 0 1 12 0v8a6 6 0 0 1-12 0Zm6-6v7M6 9h12',keyboard:'M2 5h20v14H2ZM6 9h.1m4 0h.1m4 0h.1m4 0h.1M7 15h10',power:'M12 2v10M6 5a9 9 0 1 0 12 0',close:'m6 6 12 12M6 18 18 6',chevron:'m8 10 4 4 4-4',wave:'M3 9v6m4-10v14m5-17v20m5-17v14m4-10v6'};
  const icon=name=>'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="'+(paths[name]||paths.controls)+'"/></svg>';
  const glyphs={
  "home": "<path d=\"M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8\"/><path d=\"M3 10a2 2 0 0 1 .709-1.528l7-6a2 2 0 0 1 2.582 0l7 6A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z\"/>",
  "remote": "<path d=\"M4.9 16.1C1 12.2 1 5.8 4.9 1.9\"/><path d=\"M7.8 4.7a6.14 6.14 0 0 0-.8 7.5\"/><circle cx=\"12\" cy=\"9\" r=\"2\"/><path d=\"M16.2 4.8c2 2 2.26 5.11.8 7.47\"/><path d=\"M19.1 1.9a9.96 9.96 0 0 1 0 14.1\"/><path d=\"M9.5 18h5\"/><path d=\"m8 22 4-11 4 11\"/>",
  "files": "<path d=\"M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z\"/>",
  "controls": "<path d=\"M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.106-3.105c.32-.322.863-.22.983.218a6 6 0 0 1-8.259 7.057l-7.91 7.91a1 1 0 0 1-2.999-3l7.91-7.91a6 6 0 0 1 7.057-8.259c.438.12.54.662.219.984z\"/>",
  "settings": "<path d=\"M9.671 4.136a2.34 2.34 0 0 1 4.659 0 2.34 2.34 0 0 0 3.319 1.915 2.34 2.34 0 0 1 2.33 4.033 2.34 2.34 0 0 0 0 3.831 2.34 2.34 0 0 1-2.33 4.033 2.34 2.34 0 0 0-3.319 1.915 2.34 2.34 0 0 1-4.659 0 2.34 2.34 0 0 0-3.32-1.915 2.34 2.34 0 0 1-2.33-4.033 2.34 2.34 0 0 0 0-3.831A2.34 2.34 0 0 1 6.35 6.051a2.34 2.34 0 0 0 3.319-1.915\"/><circle cx=\"12\" cy=\"12\" r=\"3\"/>",
  "clipboard": "<rect width=\"8\" height=\"4\" x=\"8\" y=\"2\" rx=\"1\" ry=\"1\"/><path d=\"M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2\"/>",
  "audio": "<path d=\"M2 10v3\"/><path d=\"M6 6v11\"/><path d=\"M10 3v18\"/><path d=\"M14 8v7\"/><path d=\"M18 5v13\"/><path d=\"M22 10v3\"/>",
  "camera": "<path d=\"m16 13 5.223 3.482a.5.5 0 0 0 .777-.416V7.87a.5.5 0 0 0-.752-.432L16 10.5\"/><rect x=\"2\" y=\"6\" width=\"14\" height=\"12\" rx=\"2\"/>",
  "guest": "<path d=\"M13 3H4a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-3\"/><path d=\"M8 21h8\"/><path d=\"M12 17v4\"/><path d=\"m17 8 5-5\"/><path d=\"M17 3h5v5\"/>",
  "media": "<path d=\"M5 5a2 2 0 0 1 3.008-1.728l11.997 6.998a2 2 0 0 1 .003 3.458l-12 7A2 2 0 0 1 5 19z\"/>",
  "power": "<path d=\"M12 2v10\"/><path d=\"M18.4 6.6a9 9 0 1 1-12.77.04\"/>",
  "pc": "<rect width=\"20\" height=\"14\" x=\"2\" y=\"3\" rx=\"2\"/><line x1=\"8\" x2=\"16\" y1=\"21\" y2=\"21\"/><line x1=\"12\" x2=\"12\" y1=\"17\" y2=\"21\"/>",
  "arrow": "<path d=\"m9 18 6-6-6-6\"/>",
  "activity": "<path d=\"M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8\"/><path d=\"M3 3v5h5\"/><path d=\"M12 7v5l4 2\"/>",
  "devices": "<path d=\"M18 5a2 2 0 0 1 2 2v8.526a2 2 0 0 0 .212.897l1.068 2.127a1 1 0 0 1-.9 1.45H3.62a1 1 0 0 1-.9-1.45l1.068-2.127A2 2 0 0 0 4 15.526V7a2 2 0 0 1 2-2z\"/><path d=\"M20.054 15.987H3.946\"/>",
  "more": "<path d=\"M12 3v18\"/><path d=\"M3 12h18\"/><rect x=\"3\" y=\"3\" width=\"18\" height=\"18\" rx=\"2\"/>"
};
  const mark=id=>'<svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">'+glyphs[id]+'</svg>';
  const action=(id,label,glyph,extra='')=>'<button type="button" data-ec-go="'+id+'" '+extra+'>'+icon(glyph||id)+'<span>'+label+'</span></button>';
  const controls=document.createElement('dialog');controls.id='ecControlsPage';controls.className='workspacePage ecControlsPage';controls.innerHTML='<header><div><span class="ecEyebrow">YOUR WORKSPACE</span><h2>Controls</h2></div><button type="button" data-close>Back</button></header><div class="ecControlsIntro"><p>Everything, within reach.</p><button type="button" data-ec-dashboard>Connection overview '+icon('arrow')+'</button></div>';
  controls.querySelector('[data-close]').onclick=()=>controls.close();controls.append(grid);document.body.append(controls);
  for(const node of [document.getElementById('homePanels'),document.querySelector('.spatialAllControls .workspaceHomeEmpty')])if(node)controls.append(node);
  const surface=document.createElement('section');surface.id='ecHome';surface.setAttribute('aria-label','Your connected workspace');
  surface.innerHTML='<div class="ecHomeIdentity"><div><span class="ecEyebrow">CONNECTED PC</span><h1 data-ec-name>Your PC</h1><p class="ecConnection" data-ec-connection data-state="checking"><i></i><span>Checking connection</span></p></div>'+action('power','Power','power','class="ecPower" aria-label="PC power controls"')+'</div><div class="ecWorkspaceSculpture"><div class="ecSculptureLines" aria-hidden="true"><svg viewBox="0 0 600 350" preserveAspectRatio="none"><path d="M-30 180C90 26 170 330 370 180S530 0 650 70M-30 200C90 46 170 350 370 200S530 20 650 90M-30 220C90 66 170 370 370 220S530 40 650 110"/></svg></div><span class="ecHomeChapter">01 / YOUR WORKSPACE</span><h2>One connection.<br><em>Every possibility.</em></h2><p class="ecHomeLead">Your PC. Right here.</p><button type="button" class="ecRemoteLaunch" data-ec-go="remote"><span>'+icon('screen')+'<span>Remote screen<small>Continue on your PC</small></span></span><b aria-hidden="true">'+icon('arrow')+'</b></button></div><div class="ecHomeDestinations">'+action('files','Files','file')+action('audio','Audio','audio')+action('controls','Controls','controls')+'</div><div class="ecHomeFoot"><span data-ec-route>Connected to your own PC</span><button type="button" data-ec-go="devices">Devices '+icon('arrow')+'</button></div>';
  home.prepend(surface);
  // Printing is a first-class owner workspace. Keep documents and contacts off Home.
  const printing=document.createElement('section');
  printing.id='printingAdmin';printing.hidden=true;
  printing.setAttribute('aria-label','Printing Admin');
  const sections=[['printJobs','Print jobs'],['control','Printers'],['wa','WhatsApp'],['staffHeader','Staff'],['gmail','Email'],['stats','Server']];
  printing.innerHTML='<button type="button" class="printEntry" data-print-section=""><span class="printIcon"><svg viewBox="0 0 24 24" aria-hidden="true" stroke="currentColor" fill="none" stroke-width="1.8" stroke-linejoin="round"><path d="M6 8V3h12v5M6 18H3V8h18v10h-3M6 14h12v7H6zM16 11h2"/></svg></span><span><small>AKADEMIA HIGH SCHOOL</small><strong>Printing Admin</strong></span><span class="printArrow" aria-hidden="true">'+icon('arrow')+'</span></button><div class="printLinks">'+sections.map(([id,label])=>'<button type="button" data-print-section="'+id+'">'+label+'</button>').join('')+'</div>';
  const printPage=document.createElement('dialog');
  printPage.id='printingAdminPage';
  printPage.innerHTML='<header><button type="button" data-close>Back</button><h2>Akademia Printing Admin</h2></header><div class="printContent"><div role="status"><p></p><button type="button" class="nativePrimary" hidden>Try again</button></div></div>';
  document.body.append(printPage);
  const content=printPage.querySelector('.printContent'),status=content.querySelector('[role=status]'),retry=status.querySelector('button');
  const owner=()=>window.PCRAuth?.signedIn&&window.PCRAuth.role==='owner'&&window.PCRAuth.mainAdmin===true;
  let pending,frame;
  function clearPrinting(){
   pending?.abort();pending=null;
   frame?.remove();frame=null;
  }
  async function openPrinting(section=''){
   if(!owner())return;
   clearPrinting();
   if(!printPage.open)printPage.showModal();
   status.hidden=false;retry.hidden=true;status.querySelector('p').textContent='Opening Akademia Printing Admin…';
   const controller=pending=new AbortController();
   const timeout=setTimeout(()=>controller.abort(),20000);
   try{
    // Load only SmartPrint's own fixed admin template via the owner-checked Hub proxy.
    const r=await fetch('/smartprint/api',{method:'POST',credentials:'same-origin',redirect:'error',signal:controller.signal,
      headers:{'Content-Type':'application/json','X-PCR':'1'},body:JSON.stringify({cmd:'printingAdminView'})});
    if(r.status===401||r.status===403)throw Error('Sign in to Elleson Hub as the owner to manage printing.');
    if(r.status===503)throw Error('SmartPrint is offline. On the Hub PC, double-click Start Akademia Printing on the desktop. Leave the window minimised, then tap Try again.');
    if(!r.ok||!r.headers.get('content-type')?.startsWith('application/json'))throw Error();
    const view=await r.json();
    if(view.view!=='akademia-admin'||typeof view.html!=='string')throw Error('Update Akademia SmartPrint on this PC to open the admin page.');
    if(controller!==pending||!printPage.open||!owner())return;
    frame=document.createElement('iframe');frame.title='Akademia Printing Admin';
    frame.dataset.section=section;
    frame.srcdoc=view.html;
    status.hidden=true;content.append(frame);
   }catch(err){
    if(controller!==pending||!printPage.open)return;
    status.querySelector('p').textContent=err.name==='Error'&&err.message||'Could not load printing. Check the connection to the Hub PC and try again.';
    retry.hidden=false;retry.onclick=()=>openPrinting(section);
   }finally{clearTimeout(timeout);}
  }
  printPage.querySelector('[data-close]').onclick=()=>printPage.close();
  printPage.addEventListener('close',()=>{if(!printPage.open)clearPrinting();});
  printing.addEventListener('click',event=>{
   const button=event.target.closest('button[data-print-section]');
   if(button)openPrinting(button.dataset.printSection);
  });
  window.addEventListener('message',event=>{
   if(frame&&event.source===frame.contentWindow&&event.origin===location.origin&&event.data==='akademia-session-ended'){
    clearPrinting();if(printPage.open)printPage.close();
   }
  });
  const params=new URLSearchParams(location.search);
  let requested=params.get('section')==='printing'||params.get('project')==='smartprint';
  function syncPrinting(){
   printing.hidden=!owner();
   if(printing.hidden){clearPrinting();if(printPage.open)printPage.close();return;}
   if(requested){requested=false;queueMicrotask(()=>openPrinting());}
  }
  window.addEventListener('pcr:auth',syncPrinting);syncPrinting();
  const nav=document.createElement('nav');nav.id='ecNavigation';nav.className='ecNavigation';nav.setAttribute('aria-label','Main pages');
  nav.innerHTML='<svg class="ecNavSurface" viewBox="0 0 600 100" preserveAspectRatio="none" aria-hidden="true"><path d="M1 42C70 -9 104 15 170 27S270 47 330 29S490 12 599 35V99H1Z"/></svg><span class="ecNavCurrent" aria-hidden="true"></span>'+[['home','Home'],['remote','Remote'],['files','Files'],['controls','Tools'],['settings','Settings']].map(([id,label])=>action(id,label).replace(icon(id),mark(id))).join('');app.append(nav);
  const liquid=document.createElement('span');liquid.className='ecNavLiquid';liquid.innerHTML='<svg viewBox="0 0 120 100" preserveAspectRatio="none" aria-hidden="true"><defs><linearGradient id="ecLiquidOrange" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#ff962f" stop-opacity=".82"/><stop offset=".5" stop-color="#f56622" stop-opacity=".5"/><stop offset="1" stop-color="#e74817" stop-opacity=".12"/></linearGradient></defs><path fill="url(#ecLiquidOrange)" d="M0 44C12 56 22 51 31 34C41 12 53 4 65 11C83 20 83 51 101 48C110 46 115 40 120 44V100H0Z"/><path class="ecNavCrest" d="M0 44C12 56 22 51 31 34C41 12 53 4 65 11C83 20 83 51 101 48C110 46 115 40 120 44"/></svg>';
  const ripple=document.createElement('span');ripple.className='ecNavRipple';const navCurrent=nav.querySelector('.ecNavCurrent');navCurrent.append(liquid,ripple);
  let environment='home',lastPage='home',entrance=null,liquidIndex=null,liquidAnimations=[];
  function moveLiquid(index,reduced){
   for(const animation of liquidAnimations)animation.cancel();liquidAnimations=[];
   const previous=liquidIndex;liquidIndex=index;
   if(index===undefined||previous===null||previous===undefined||previous===index||reduced||!liquid.animate)return;
   const direction=index>previous?1:-1;liquid.style.transformOrigin=direction>0?'25% 70%':'75% 70%';
   liquidAnimations.push(navCurrent.animate([{transform:'translateX('+(previous*100)+'%)'},{transform:'translateX('+(index*100)+'%)'}],{duration:680,easing:'cubic-bezier(.22,.75,.25,1)'}));
   liquidAnimations.push(liquid.animate([{transform:'scale(1,1) skewX(0deg)'},{transform:'scale(1.65,.68) skewX('+(-direction*14)+'deg)',offset:.32},{transform:'scale(.9,1.14) skewX('+(direction*6)+'deg)',offset:.72},{transform:'scale(1,1) skewX(0deg)'}],{duration:680,easing:'cubic-bezier(.22,.75,.25,1)'}));
   liquidAnimations.push(ripple.animate([{opacity:0,transform:'scale(.45)'},{opacity:.6,transform:'scale(.8)',offset:.25},{opacity:0,transform:'scale(1.45)'}],{duration:500,delay:220,easing:'ease-out'}));
  }
  const feature=name=>grid.querySelector('[data-dashboard-tile="'+name+'"]');
  function launch(name){const node=feature(name);if(!node||node.hidden||node.classList.contains('hide')||node.dataset.pcrDenied==='true'){window.msg?.('This control is unavailable for this connection.');return false;}node.click();return true;}
  function navigate(destination){
   if(!window.PCRAuth?.signedIn)return;
   const page={remote:'rs',files:'filesDialog',audio:'audioPage',settings:'workspaceSettings',controls:'ecControlsPage'}[destination];
   if(destination==='files'&&document.getElementById('filesTab')?.getAttribute('aria-selected')==='false'&&(window.PCRCanAccess?.('download')||window.PCRCanAccess?.('upload')))document.getElementById('filesTab').click();
   if(page===window.PCRPages?.current)return;
   window.PCRDeviceInput?.haptic?.();
   // Ordinary file browsing, live audio and remote capture stay alive. Only
   // explicit Close/Disconnect runs the feature's teardown.
   window.PCRPages?.park();
   if(destination==='home'){window.PCRMission?.setView('workspace');applyPage('home');return;}
   if(page&&window.PCRPages?.resume(page))return;
   if(destination==='remote'){if(typeof rs!=='undefined'&&rs.on){remote.classList.remove('hide');window.dispatchEvent(new CustomEvent('pcr:page',{detail:{id:'rs'}}));}else launch('screen');}
   else if(destination==='files')launch('file');
   else if(destination==='audio')window.PCRAudioHub?.open();
   else if(destination==='settings')window.PCRWorkspaceSettings?.open();
   else if(destination==='controls')controls.showModal();
   else launch(destination);
  }
  document.addEventListener('click',event=>{const node=event.target.closest('[data-ec-go]');if(node)navigate(node.dataset.ecGo);});
  controls.querySelector('[data-ec-dashboard]').onclick=()=>{controls.close();window.PCRMission?.setView('dashboard');};
  function applyPage(id){
   document.body.style.overflow=id==='rs'?'hidden':'';
   lastPage=id;const mode=id==='home'?'home':['rs','remoteOptions','pcAppsDialog'].includes(id)?'remote':id==='filesDialog'||id==='filePreviewDialog'||id==='imageClipboardDialog'?'files':['audioPage','pcAudioDialog','phoneAudioPage'].includes(id)?'controls':id==='workspaceSettings'||id==='rsSettings'?'settings':'controls';
   environment=mode;document.body.dataset.ecEnvironment=mode;nav.dataset.environment=mode;
   const index={home:0,remote:1,files:2,controls:3,settings:4}[mode];nav.style.setProperty('--ec-nav-index',String(index??0));nav.classList.toggle('ecNavSecondary',index===undefined);
   for(const button of nav.querySelectorAll('button')){const active=button.dataset.ecGo===mode;button.setAttribute('aria-current',active?'page':'false');}
   const page=document.getElementById(id),target=id==='remoteOptions'?page?.querySelector('.remoteOptionsPanel'):page||app;
   if(target&&nav.parentElement!==target)target.append(nav);
   const reduced=matchMedia('(prefers-reduced-motion: reduce)').matches||window.PCRAppearance?.light;
   moveLiquid(index,reduced);
   entrance?.cancel();if(!reduced&&page&&id!=='rs'&&page.animate)entrance=page.querySelector('.pcrPageHeader,header')?.animate([{opacity:.2,transform:'translateY(9px)'},{opacity:1,transform:'translateY(0)'}],{duration:280,easing:'cubic-bezier(.2,.8,.2,1)'});
   if(id==='rs')window.dispatchEvent(new Event('resize'));
  }
  window.addEventListener('pcr:page',event=>applyPage(event.detail?.id||'home'));
  const originalKeyboard=window.rsKb;if(originalKeyboard)window.rsKb=function(...args){if(remote.dataset.pcrParked==='true'){window.PCRPages?.park();window.PCRPages?.resume('rs');}return originalKeyboard.apply(this,args);};
  function homeAvailability(){for(const [id,name]of [['remote','screen'],['files','file'],['audio','audio'],['power','power'],['devices','devices']]){const tile=window.PCRWorkspace?.getTiles().find(item=>item.id===name);for(const button of surface.querySelectorAll('[data-ec-go="'+id+'"]'))button.hidden=!!tile&&(!tile.available||!tile.visible);}for(const [id,permission]of [['remote','screen'],['files','download'],['audio','audio']]){const button=nav.querySelector('[data-ec-go="'+id+'"]');if(button){const allowed=id==='files'?['upload','download','clipboard'].some(p=>window.PCRCanAccess?.(p)):window.PCRCanAccess?.(permission);button.disabled=!allowed;}}}
  function signedIn(){nav.hidden=!window.PCRAuth?.signedIn;homeAvailability();if(!window.PCRAuth?.signedIn)applyPage('home');}
  for(const name of ['pcr:auth','pcr:home-layout','pcr:home-availability'])window.addEventListener(name,signedIn);
  window.addEventListener('pcr:status',event=>{const data=event.detail||{};surface.querySelector('[data-ec-name]').textContent=data.name||'Your PC';surface.querySelector('[data-ec-route]').textContent=data.system?.os||'Connected to your own PC';});
  window.addEventListener('pcr:connection',event=>{const state=event.detail?.state,online=state==='online'||state==='connected';const label=surface.querySelector('[data-ec-connection]');label.dataset.state=state||'checking';label.querySelector('span').textContent=online?'Online and ready':state==='offline'?'PC unavailable — check connection':'Checking connection';});
  // Remote's existing controls become one physical, draggable shelf. Only the
  // handle captures gestures; touches on the PC image/pad keep their meaning.
  const dock=document.getElementById('remoteSwipeDock'),tools=document.getElementById('screenTools');let snap=1,drag=null,dragFrame=0;
  if(dock){
   const handle=document.createElement('button');handle.type='button';handle.className='ecShelfHandle';handle.setAttribute('aria-label','Expand remote controls');handle.innerHTML='<span></span><small>Drag to resize</small>';dock.prepend(handle);
   const mouseActions=document.createElement('div');mouseActions.className='ecMouseActions';mouseActions.innerHTML='<button type="button" data-ec-click="l">'+icon('mouse')+'Left click</button><button type="button" data-ec-click="r">'+icon('mouse')+'Right click</button>';
   // The phone layout hides the desktop key strip. Keep Tab with the visible controls.
   const tabKey=document.createElement('button');
   tabKey.type='button';tabKey.textContent='Tab';tabKey.dataset.remoteKey='9';
   tabKey.setAttribute('aria-label','Send Tab to the PC');
   tabKey.addEventListener('click',()=>{
    if(dock.classList.contains('ecPanelMoving')||!window.rsTypeKey||!rs.on||!rs.m)return;
    if(window.PCRCanAccess&&!window.PCRCanAccess('control'))return;
    if(window.PCRHoldControl&&!window.PCRHoldControl.can('pc'))return;
    void window.rsTypeKey(9);
   });
   mouseActions.append(tabKey);
   function placeMouseActions(){const editor=document.getElementById('typePanel');if(remote.classList.contains('typing')&&editor)editor.prepend(mouseActions);else dock.insertBefore(mouseActions,dock.querySelector('.dockQuickKeys,.remoteSwipeSurfaces')||handle.nextSibling);}
   placeMouseActions();mouseActions.addEventListener('mousedown',event=>event.preventDefault());
   mouseActions.onclick=event=>{const button=event.target.closest('[data-ec-click]');if(button&&dock.classList.contains('ecPanelMoving')){event.preventDefault();return;}if(button&&(!window.PCRCanAccess||window.PCRCanAccess('control'))&&(!window.PCRHoldControl||window.PCRHoldControl.can('pc')))window.qc?.('click '+button.dataset.ecClick);};
   const move=document.createElement('button'),resetPosition=document.createElement('button');move.type=resetPosition.type='button';move.textContent='Move';move.setAttribute('aria-label','Drag to move trackpad; arrow keys move it');move.style.touchAction='none';resetPosition.textContent='Dock';resetPosition.title='Return trackpad to the bottom';mouseActions.append(move,resetPosition);
   let moving=null;
   const canPoint=window.rsCanPoint;if(canPoint)window.rsCanPoint=function(...args){return !dock.classList.contains('ecPanelMoving')&&canPoint.apply(this,args);};
   function placeDock(x,y){const bounds=remote.getBoundingClientRect(),area=dock.parentElement?.id==='remoteControlsSlot'?dock.parentElement.getBoundingClientRect():bounds,rect=dock.getBoundingClientRect();dock.classList.add('ecShelfFloating');dock.style.setProperty('--ec-shelf-x',Math.max(0,Math.min(Math.max(0,area.width-rect.width),x-(area.left-bounds.left)))+'px');dock.style.setProperty('--ec-shelf-y',Math.max(0,Math.min(Math.max(0,area.height-rect.height),y-(area.top-bounds.top)))+'px');}
   function movementMode(enabled){dock.classList.toggle('ecPanelMoving',enabled);move.textContent=enabled?'Done':'Move';move.setAttribute('aria-pressed',String(enabled));move.setAttribute('aria-label',enabled?'Finish moving trackpad':'Move trackpad panel');window.PCRSwipeDock?.release();}
   move.setAttribute('aria-label','Move trackpad panel');move.setAttribute('aria-pressed','false');
   move.onpointerdown=event=>{if(event.button>0)return;event.preventDefault();event.stopPropagation();movementMode(!dock.classList.contains('ecPanelMoving'));};
   move.onclick=event=>{if(event.detail===0)movementMode(!dock.classList.contains('ecPanelMoving'));};
   window.addEventListener('pcr:page',()=>{moving=null;movementMode(false);});
   window.addEventListener('blur',()=>{moving=null;movementMode(false);});
   dock.addEventListener('pointerdown',event=>{if(!dock.classList.contains('ecPanelMoving')||event.target.closest('input,select,textarea')||(event.target.closest('button')&&event.target.closest('button')!==handle&&!event.target.closest('[data-ec-click]'))||event.button>0)return;event.preventDefault();event.stopImmediatePropagation();const rect=dock.getBoundingClientRect(),bounds=remote.getBoundingClientRect();moving={id:event.pointerId,x:event.clientX,y:event.clientY,left:rect.left-bounds.left,top:rect.top-bounds.top};dock.setPointerCapture?.(event.pointerId);},{capture:true});
   dock.addEventListener('pointermove',event=>{if(moving?.id!==event.pointerId)return;event.preventDefault();event.stopImmediatePropagation();placeDock(moving.left+event.clientX-moving.x,moving.top+event.clientY-moving.y);},{capture:true});
   for(const name of ['pointerup','pointercancel','lostpointercapture'])dock.addEventListener(name,event=>{if(moving?.id!==event.pointerId)return;event.preventDefault();event.stopImmediatePropagation();moving=null;},{capture:true});
   for(const name of ['touchstart','touchmove','touchend','touchcancel'])dock.addEventListener(name,event=>{if(dock.classList.contains('ecPanelMoving')&&!event.target.closest('button,input,select,textarea')){event.preventDefault();event.stopPropagation();}},{capture:true,passive:false});
   move.onkeydown=event=>{const delta={ArrowLeft:[-10,0],ArrowRight:[10,0],ArrowUp:[0,-10],ArrowDown:[0,10]}[event.key];if(!delta)return;event.preventDefault();const rect=dock.getBoundingClientRect(),bounds=remote.getBoundingClientRect();placeDock(rect.left-bounds.left+delta[0],rect.top-bounds.top+delta[1]);};
   resetPosition.onclick=()=>{moving=null;movementMode(false);dock.classList.remove('ecShelfFloating');dock.style.removeProperty('--ec-shelf-x');dock.style.removeProperty('--ec-shelf-y');window.PCRRemoteLayout?.schedule();};
   window.addEventListener('resize',()=>{if(dock.classList.contains('ecShelfFloating')){const rect=dock.getBoundingClientRect(),bounds=remote.getBoundingClientRect();placeDock(rect.left-bounds.left,rect.top-bounds.top);}});
   const rail=document.createElement('div');rail.className='ecRemoteRail';rail.setAttribute('role','toolbar');rail.setAttribute('aria-label','Remote screen actions');
   const modes={mouse:['Mouse','mouse'],keyboard:['Keyboard','keyboard'],files:['Files','file'],tools:['Tools','controls']};
   rail.innerHTML='<button type="button" class="ecRailCurrent" aria-controls="ecRailChoices" aria-expanded="false"></button><div id="ecRailChoices" class="ecRailChoices" hidden>'+Object.entries(modes).map(([key,[label,glyph]])=>'<button type="button" data-ec-rail="'+key+'" aria-label="'+label+'">'+icon(glyph)+'</button>').join('')+'</div>';remote.append(rail);
   const current=rail.querySelector('.ecRailCurrent'),choices=rail.querySelector('.ecRailChoices');let mode='mouse',railDrag=null,ignoreClick=false,position=null;
   try{const saved=JSON.parse(localStorage.getItem('elleson_remote_rail_v1'));if(Number.isFinite(saved?.x)&&Number.isFinite(saved?.y))position={x:Math.max(0,Math.min(1,saved.x)),y:Math.max(0,Math.min(1,saved.y))};}catch{}
   function bounds(){
    const rect=remote.getBoundingClientRect(),viewport=window.visualViewport;
    const area={left:Math.max(8,(viewport?.offsetLeft||0)-rect.left+8),top:Math.max(62,(viewport?.offsetTop||0)-rect.top+8),right:Math.min(rect.width,(viewport?.offsetLeft||0)+(viewport?.width||innerWidth)-rect.left)-8,bottom:Math.min(rect.height,(viewport?.offsetTop||0)+(viewport?.height||innerHeight)-rect.top)-8};
    const navigation=remote.querySelector('.ecNavigation')?.getBoundingClientRect();
    if(navigation?.width&&navigation.height){if(navigation.width>navigation.height&&navigation.top>rect.top+rect.height/2)area.bottom=Math.min(area.bottom,navigation.top-rect.top-8);else if(navigation.height>navigation.width){if(navigation.left>rect.left+rect.width/2)area.right=Math.min(area.right,navigation.left-rect.left-8);else area.left=Math.max(area.left,navigation.right-rect.left+8);}}
    return{...area,right:area.right-rail.offsetWidth,bottom:area.bottom-rail.offsetHeight};
   }
   function place(x,y,b=bounds()){if(!remote.clientWidth||!remote.clientHeight)return;const left=Math.max(b.left,Math.min(Math.max(b.left,b.right),x)),top=Math.max(b.top,Math.min(Math.max(b.top,b.bottom),y));rail.style.left=left+'px';rail.style.top=top+'px';rail.style.right='auto';rail.style.bottom='auto';}
   function restore(){if(!remote.clientWidth||!remote.clientHeight)return;const b=bounds();place(position?b.left+position.x*Math.max(0,b.right-b.left):b.right,position?b.top+position.y*Math.max(0,b.bottom-b.top):b.top,b);}
   function remember(){const b=bounds();position={x:(rail.offsetLeft-b.left)/Math.max(1,b.right-b.left),y:(rail.offsetTop-b.top)/Math.max(1,b.bottom-b.top)};try{localStorage.setItem('elleson_remote_rail_v1',JSON.stringify(position));}catch{}}
   function expand(open){choices.hidden=!open;current.setAttribute('aria-expanded',String(open));if(remote.clientWidth)place(rail.offsetLeft,rail.offsetTop);}
   function select(key){mode=key;rail.dataset.mode=key;current.innerHTML=icon(modes[key][1]);current.setAttribute('aria-label',modes[key][0]+' mode. Change mode or drag to move.');current.title=modes[key][0]+' · Tap to change, drag to move';for(const button of choices.children)button.hidden=button.dataset.ecRail===key;if(key==='mouse')setSnap(2);}
   window.PCRRemoteMode={getPosition:()=>position?{...position}:null,setPosition(value){if(!Number.isFinite(value?.x)||!Number.isFinite(value?.y))return;position={x:Math.max(0,Math.min(1,value.x)),y:Math.max(0,Math.min(1,value.y))};try{localStorage.setItem('elleson_remote_rail_v1',JSON.stringify(position));}catch{}restore();},select(key){if(!modes[key])return;choices.querySelector('[data-ec-rail='+key+']')?.click();}};
   current.onclick=()=>{if(ignoreClick){ignoreClick=false;return;}expand(choices.hidden);};
   choices.onclick=event=>{const key=event.target.closest('[data-ec-rail]')?.dataset.ecRail;if(!key)return;select(key);expand(false);if(key==='mouse'){window.rsTypeClose?.();remote.classList.add('fullscreenMouse');setSnap(2);}if(key==='keyboard'){remote.classList.remove('fullscreenMouse');document.getElementById('rsKeyboard')?.click();}if(key==='files')navigate('files');if(key==='tools')document.querySelector('#remoteOptions>summary')?.click();};
   current.onpointerdown=event=>{if(event.button>0)return;ignoreClick=false;railDrag={id:event.pointerId,x:event.clientX,y:event.clientY,left:rail.offsetLeft,top:rail.offsetTop,moved:false};current.setPointerCapture?.(event.pointerId);};
   current.onpointermove=event=>{if(railDrag?.id!==event.pointerId)return;const dx=event.clientX-railDrag.x,dy=event.clientY-railDrag.y;if(Math.hypot(dx,dy)>7)railDrag.moved=true;if(!railDrag.moved)return;event.preventDefault();rail.classList.add('ecRailDragging');place(railDrag.left+dx,railDrag.top+dy);};
   function endRailDrag(event){if(railDrag?.id!==event.pointerId)return;ignoreClick=railDrag.moved;if(railDrag.moved)remember();railDrag=null;rail.classList.remove('ecRailDragging');}
   current.onpointerup=endRailDrag;current.onpointercancel=endRailDrag;current.onlostpointercapture=endRailDrag;
   current.onkeydown=event=>{const directions={ArrowLeft:[-12,0],ArrowRight:[12,0],ArrowUp:[0,-12],ArrowDown:[0,12]};if(directions[event.key]){event.preventDefault();event.stopPropagation();const [x,y]=directions[event.key];place(rail.offsetLeft+x,rail.offsetTop+y);remember();}else if(event.key==='Enter'||event.key===' ')ignoreClick=false;};
   rail.addEventListener('keydown',event=>{if(event.key==='Escape'&&!choices.hidden){event.preventDefault();event.stopPropagation();expand(false);current.focus();}});
   document.addEventListener('pointerdown',event=>{if(!rail.contains(event.target))expand(false);},{passive:true});
   let keyboardOpen=remote.classList.contains('typing');
   new MutationObserver(()=>{
    const show=remote.classList.contains('typing');
    if(show===keyboardOpen)return;
    keyboardOpen=show;
    if(show){movementMode(false);select('keyboard');}else if(mode==='keyboard')select('mouse');
    placeMouseActions();
   }).observe(remote,{attributes:true,attributeFilter:['class']});
   window.addEventListener('pcr:page',event=>{expand(false);if(event.detail?.id==='rs'){select(remote.classList.contains('typing')?'keyboard':'mouse');requestAnimationFrame(restore);}});
   let railFrame=0;
   function scheduleRail(){
    if(!railFrame)railFrame=requestAnimationFrame(()=>{railFrame=0;if(!railDrag)restore();});
   }
   window.addEventListener('resize',scheduleRail);
   window.visualViewport?.addEventListener('resize',scheduleRail);
   window.visualViewport?.addEventListener('scroll',scheduleRail);
   select('mouse');scheduleRail();
   function setSnap(value){snap=Math.max(0,Math.min(2,value));dock.dataset.snap=String(snap);handle.setAttribute('aria-expanded',String(snap===2));handle.setAttribute('aria-label',snap===2?'Collapse remote controls':'Expand remote controls');dock.style.removeProperty('--ec-drag');remote.dataset.ecShelf=String(snap);}
   handle.onclick=()=>{if(!handle.wasDragged)setSnap((snap+1)%3);handle.wasDragged=false;};
   handle.title='Drag to resize the trackpad; click to expand or collapse';
   const surfaces=dock.querySelector('.remoteSwipeSurfaces');
   let padHeight=Math.max(155,Math.min(240,Math.floor(innerHeight*.26)));try{const saved=Number(localStorage.getItem('ec_trackpad_height'));if(Number.isFinite(saved)&&saved>=60)padHeight=Math.min(500,saved);}catch{}
   let padWidth=100;try{const saved=Number(localStorage.getItem('ec_trackpad_width'));if(saved>=40&&saved<=100)padWidth=saved;if(localStorage.getItem('ec_trackpad_sized')==='true')dock.dataset.sizeCustom='true';}catch{}
   const sizeButton=document.createElement('button');sizeButton.type='button';sizeButton.textContent='Size';sizeButton.setAttribute('aria-expanded','false');sizeButton.setAttribute('aria-controls','ecPadSizing');mouseActions.append(sizeButton);
   const sizing=document.createElement('div');sizing.className='ecPadSizing';sizing.id='ecPadSizing';sizing.hidden=true;sizing.innerHTML='<label>Width <output data-pad-width-value></output><input type="range" min="40" max="100" step="1" data-pad-width aria-label="Mouse panel width"></label><label>Height <output data-pad-height-value></output><input type="range" min="60" max="500" step="5" data-pad-height aria-label="Mouse panel height"></label>';dock.append(sizing);
   const widthInput=sizing.querySelector('[data-pad-width]'),heightInput=sizing.querySelector('[data-pad-height]');
   function markSized(){dock.dataset.sizeCustom='true';try{localStorage.setItem('ec_trackpad_sized','true');}catch{}}
   const applyHeight=()=>{const limit=window.PCRRemoteLayout?.maxPadHeight?.()??Math.max(60,innerHeight*.5),height=Math.min(padHeight,limit);dock.style.setProperty('--ec-pad-height',height+'px');dock.style.setProperty('--ec-pad-width',padWidth+'%');widthInput.value=String(padWidth);heightInput.max=String(Math.min(500,Math.max(60,Math.floor(limit))));heightInput.value=String(height);sizing.querySelector('[data-pad-width-value]').value=padWidth+'%';sizing.querySelector('[data-pad-height-value]').value=Math.round(height)+' px';};window.PCRTrackpadSizing={refresh:applyHeight};applyHeight();window.addEventListener('resize',applyHeight);
   function toggleSizing(){movementMode(false);window.rsTypeClose?.();remote.classList.add('fullscreenMouse');setSnap(2);sizing.hidden=!sizing.hidden;sizeButton.setAttribute('aria-expanded',String(!sizing.hidden));if(!sizing.hidden)requestAnimationFrame(()=>sizing.scrollIntoView?.({block:'nearest'}));}
   sizeButton.onpointerdown=event=>{if(event.button>0)return;event.preventDefault();event.stopPropagation();toggleSizing();};
   sizeButton.onclick=event=>{if(event.detail===0)toggleSizing();};
   widthInput.oninput=()=>{padWidth=Math.max(40,Math.min(100,Number(widthInput.value)));markSized();applyHeight();try{localStorage.setItem('ec_trackpad_width',String(padWidth));}catch{}};
   heightInput.oninput=()=>{padHeight=Math.max(60,Math.min(500,Number(heightInput.value)));markSized();applyHeight();try{localStorage.setItem('ec_trackpad_height',String(padHeight));}catch{}};
   handle.onkeydown=event=>{if(event.key!=='ArrowUp'&&event.key!=='ArrowDown')return;event.preventDefault();padHeight=Math.max(60,Math.min(500,padHeight+(event.key==='ArrowUp'?20:-20)));markSized();applyHeight();try{localStorage.setItem('ec_trackpad_height',String(padHeight));}catch{}};
   handle.onpointerdown=event=>{if(event.button>0)return;event.preventDefault();window.PCRSwipeDock?.release();handle.setPointerCapture?.(event.pointerId);drag={id:event.pointerId,y:event.clientY,last:event.clientY,at:performance.now(),velocity:0,dy:0,height:surfaces?.getBoundingClientRect().height||padHeight,expanded:snap===2};dock.classList.add('ecShelfDragging');};
   handle.onpointermove=event=>{if(drag?.id!==event.pointerId)return;event.preventDefault();const now=performance.now();drag.velocity=(event.clientY-drag.last)/Math.max(1,now-drag.at);drag.last=event.clientY;drag.at=now;drag.dy=event.clientY-drag.y;if(!dragFrame)dragFrame=requestAnimationFrame(()=>{dragFrame=0;if(!drag)return;if(drag.expanded){markSized();padHeight=Math.max(60,Math.min(500,drag.height-drag.dy));applyHeight();}else dock.style.setProperty('--ec-drag',Math.max(-220,Math.min(220,drag.dy))+'px');});};
   function release(event){if(drag?.id!==event.pointerId)return;const value=drag;if(dragFrame){cancelAnimationFrame(dragFrame);dragFrame=0;}if(value.expanded){markSized();padHeight=Math.max(60,Math.min(500,value.height-value.dy));applyHeight();try{localStorage.setItem('ec_trackpad_height',String(padHeight));}catch{}}drag=null;dock.classList.remove('ecShelfDragging');handle.wasDragged=Math.abs(value.dy)>6;setSnap(value.expanded?snap:Math.abs(value.dy)>38||Math.abs(value.velocity)>.4?snap+(value.dy<0?1:-1):snap);}
   handle.onpointerup=release;handle.onpointercancel=event=>{if(drag?.id===event.pointerId){drag=null;if(dragFrame){cancelAnimationFrame(dragFrame);dragFrame=0;}dock.classList.remove('ecShelfDragging');setSnap(snap);}};handle.onlostpointercapture=handle.onpointercancel;setSnap(2);
  }
  // Keep the existing Windows Explorer layout and its live file-manager nodes.
  // explorer-workspace owns the tabs, command bar, sidebar and folder contents.
  const audio=document.getElementById('audioPage');if(audio){const sculpture=document.createElement('div');sculpture.className='ecAudioIdentity';sculpture.innerHTML='<div class="ecAudioDisc" aria-hidden="true">'+icon('audio')+'</div><span class="ecEyebrow">SOUND, WITHOUT DISTANCE</span><p>Your sound.<br><em>Where you need it.</em></p><span class="ecAudioState" role="status">Choose an audio route</span>';audio.querySelector('.audioRoutes').before(sculpture);function audioState(event){const state=event.detail?.state||'stopped';audio.dataset.ecAudioState=state;const label=sculpture.querySelector('.ecAudioState');label.textContent=state==='playing'||state==='streaming'?'Audio connected':state==='starting'||state==='connecting'?'Connecting audio…':state==='error'?'Audio needs attention':'Ready when you are';}window.addEventListener('pcr:audio-state',audioState);window.addEventListener('pcr:phone-audio-state',audioState);}
  // Keep the original feature buttons as action and permission owners.
  const start=document.createElement('div');
  start.className='ecStart';
  start.innerHTML=`
    <div class="ecWord"><svg viewBox="0 0 62 30" aria-hidden="true"><path d="M24 4H6V26H24M6 15H20M34 4V26M34 15H54M54 4V26" stroke="currentColor" stroke-width="5" fill="none" stroke-linecap="round"/></svg>Elleson Hub</div>
    <div class="ecTitle">My devices<button data-ec-go="devices">Devices</button></div>
    <button class="ecPC"><img src="/aurora.webp" alt=""><span class="ecLine"><span><strong>Your PC</strong><small><i></i><span>Checking connection</span></small></span>${mark('arrow')}</span></button>
    <button class="ecDevice ecLine" data-ec-go="devices">${mark('devices')}<span>Continue on another device</span>${mark('arrow')}</button>
    <section class="ecRecent"><h2>Recent activity</h2><div></div></section>`;
  start.querySelector('.ecDevice').after(printing);
  surface.prepend(start);
  const pc=start.querySelector('.ecPC');
  pc.onclick=()=>navigate('remote');
  function updatePC(){
    const unavailable=feature('screen')?.classList.contains('hide')||!window.PCRCanAccess?.('screen');
    pc.disabled=unavailable;
    pc.title=unavailable?'Remote screen unavailable':'Open remote screen';
  }
  new MutationObserver(updatePC).observe(feature('screen'),{attributes:true,attributeFilter:['class','hidden']});
  window.addEventListener('pcr:auth',updatePC);
  updatePC();
  const list=document.createElement('div');
  list.className='ecDirectory';
  list.innerHTML=`<div class="ecTitle">Tools<button type="button" aria-label="Search tools">Search</button></div><input type="search" placeholder="Search tools" aria-label="Filter tools" hidden><div class="ecHost">${mark('pc')}<i></i><span>Your PC</span></div><div class="ecRows"></div><div class="ecExtras"></div>`;
  controls.prepend(list);
  const rows=list.querySelector('.ecRows'),extra=list.querySelector('.ecExtras');
  function row(id,title,caption,open){
    const item=document.createElement('button');
    item.type='button';
    item.innerHTML=mark(id)+'<span><strong></strong><small></small></span>'+mark('arrow');
    item.querySelector('strong').textContent=title;
    item.querySelector('small').textContent=caption;
    item.onclick=open;rows.append(item);return item;
  }
  const search=list.querySelector('input');
  list.querySelector('.ecTitle button').onclick=()=>{search.hidden=!search.hidden;search.value='';filterTools();if(!search.hidden)search.focus()};
  function filterTools(){
    const term=search.value.toLowerCase().trim();
    for(const item of [...rows.children,...extra.children]){
      const text=item.textContent.toLowerCase();
      item.classList.toggle('ecNoMatch',!text.includes(term)&&!(term==='share'&&/clipboard|collaborate|sharing|continue on another/.test(text)));
    }
  }
  search.oninput=filterTools;
  const progress=document.createElement('progress');
  progress.max=100;progress.hidden=true;progress.setAttribute('aria-label','File upload');
  nav.querySelector('[data-ec-go="files"]').append(progress);
  window.addEventListener('pcr:upload-progress',e=>{
    progress.hidden=!['sending','uploading','preparing'].includes(e.detail?.state);
    progress.value=Number(e.detail?.percent)||0;
  });
  window.addEventListener('pcr:auth',()=>{progress.hidden=true});
  const clip=row('clipboard','Clipboard','Text, images and links',()=>{
    navigate('files');
    document.getElementById('textTab')?.click();
  });
  const bindings=[];
  function bind(id,title,caption){
    bindings.push([row(id,title,caption,()=>navigate(id)),id]);
  }
  bind('audio','Audio','Stream sound or microphone');
  bind('camera','Camera','Use your phone as a webcam');
  bind('guest','Screen sharing','Share your phone screen');
  const media=document.getElementById('homePanelMedia');
  const playback=row('media','Media controls','Playback and volume',()=>{
    media.open=!media.open;
    if(media.open)media.scrollIntoView({block:'nearest'});
  });
  bind('power','Power','Lock, sleep or restart');
  function refreshDirectory(){
    const allowed=id=>{const n=feature(id);return n&&!n.hidden&&!n.classList.contains('hide')&&n.dataset.pcrDenied!=='true'};
    for(const [button,id] of bindings)button.hidden=!allowed(id);
    clip.hidden=!allowed('file')||!window.PCRCanAccess?.('clipboard');
    playback.hidden=!media||media.hidden||!window.PCRCanAccess?.('media');
    start.querySelector('.ecRecent').hidden=window.PCRAuth?.role!=='owner';
    extra.replaceChildren();
    const originals=[...grid.children,...surface.querySelectorAll('.phoneWorkspaceLaunchers button,.connectHub [data-tools] button,.connectionHealthLink'),document.querySelector('.mcHeaderActions [data-mission-action="account"]')];
    for(const node of originals){
      if(!node||node.hidden||node.classList.contains('hide')||node.dataset.pcrDenied==='true'||['screen','file','devices','audio','send-audio','guest','power','camera'].includes(node.dataset.dashboardTile))continue;
      const proxy=document.createElement('button');
      proxy.textContent=node.querySelector('strong')?.textContent||node.getAttribute('aria-label')||node.textContent;
      proxy.onclick=()=>{window.PCRPages?.park();node.click()};
      extra.append(proxy);
    }
    filterTools();
  }
  window.addEventListener('pcr:page',e=>{if(e.detail?.id==='ecControlsPage')refreshDirectory()});
  window.addEventListener('pcr:auth',()=>{
    start.querySelector('.ecRecent div').replaceChildren();
    start.querySelector('strong').textContent=list.querySelector('.ecHost span').textContent='Your PC';
    refreshDirectory();
  });
  window.addEventListener('pcr:status',e=>{
    const data=e.detail||{};
    start.querySelector('strong').textContent=list.querySelector('.ecHost span').textContent=data.name||'Your PC';
    const recent=start.querySelector('.ecRecent div');
    recent.replaceChildren();
    if(window.PCRAuth?.role!=='owner')return;
    for(const entry of (data.log||[]).slice(0,2)){
      const line=document.createElement('div');
      line.innerHTML=mark('activity')+'<span></span><time></time>';
      line.querySelector('span').textContent=entry.text;
      line.querySelector('time').textContent=new Date(entry.t).toLocaleTimeString([],{hour:'2-digit',minute:'2-digit'});
      recent.append(line);
    }
    if(!recent.children.length)recent.textContent='No recent activity';
  });
  window.addEventListener('pcr:connection',e=>{
    const online=['online','connected'].includes(e.detail?.state);
    start.querySelector('small span').textContent=online?'Connected':e.detail?.state==='offline'?'Offline':'Checking connection';
    for(const el of [start,list])el.classList.toggle('ecLive',online);
  });
  queueMicrotask(refreshDirectory);

  window.EllesonFlow={navigate,get environment(){return environment;},get page(){return lastPage;},icon};window.PCRMission?.setView('workspace');signedIn();applyPage(window.PCRPages?.current||'home');
 }
 if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',mount,{once:true});else mount();
})();
