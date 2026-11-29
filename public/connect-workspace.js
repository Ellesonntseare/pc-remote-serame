
'use strict';
(()=>{
  if(new URLSearchParams(location.search).get('classic')==='1')return;
  const root=document.documentElement;
  function mount(){
    root.classList.add('ecConnectNext');
    const gate=document.getElementById('pairGate');
    if(gate&&!gate.querySelector('.cnEntryArt')){
      const entry=document.createElement('section');entry.className='cnEntryArt';entry.setAttribute('aria-labelledby','cnEntryTitle');
      entry.innerHTML='<div class="cnKicker">ELLESON CONNECT / 01</div><div><h2 id="cnEntryTitle">Your devices, in reach.</h2><p>One workspace for your Windows screen, files and connected devices.</p><ul class="cnEntryList"><li>Remote screen</li><li>File transfers</li><li>Device controls</li></ul></div>';
      gate.append(entry);
    }
    const bar=document.getElementById('screenTools'),dock=document.getElementById('remoteSwipeDock');
    if(!bar||bar.querySelector('.cnRemoteMark'))return;
    const mark=document.createElement('div');mark.className='cnRemoteMark';mark.innerHTML='<span class="cnKicker">Connection workspace</span><strong>Remote</strong>';
    const mode=document.createElement('span');mode.className='cnRemoteMode';
    bar.prepend(mark);bar.append(mode);
    if(dock){const title=document.createElement('h2');title.className='cnKicker cnDockTitle';title.textContent='Session controls';dock.prepend(title);}
    function update(){
      const auth=window.PCRAuth;if(!auth?.signedIn){mode.hidden=true;return;}
      const canControl=typeof window.PCRCanAccess==='function'?window.PCRCanAccess('control'):auth.role==='owner';mode.hidden=false;mode.dataset.viewOnly=String(!canControl);mode.textContent=canControl?'Control available':'View only';
    }
    window.addEventListener('pcr:auth',update);window.addEventListener('pcr:page',update);update();window.PCRRemoteLayout?.schedule();
  }
  if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',mount,{once:true});else mount();
})();
