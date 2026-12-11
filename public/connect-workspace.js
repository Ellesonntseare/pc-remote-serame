
'use strict';
(()=>{
  if(new URLSearchParams(location.search).get('classic')==='1')return;
  const root=document.documentElement;
  function mount(){
    root.classList.add('ecConnectNext');
    const gate=document.getElementById('pairGate');
    if(gate&&!gate.querySelector('.cnEntryArt')){
      const entry=document.createElement('section');entry.className='cnEntryArt';entry.setAttribute('aria-labelledby','cnEntryTitle');
      entry.innerHTML='<div class="cnKicker">ELLESON HUB / 01</div><div><h2 id="cnEntryTitle">Your devices, in reach.</h2><p>One workspace for your Windows screen, files and connected devices.</p><ul class="cnEntryList"><li>Remote screen</li><li>File transfers</li><li>Device controls</li></ul></div>';
      gate.append(entry);
    }
    const bar=document.getElementById('screenTools'),dock=document.getElementById('remoteSwipeDock');
    if(!bar||bar.querySelector('.cnRemoteMark'))return;
    const mark=document.createElement('div');mark.className='cnRemoteMark';mark.innerHTML='<span class="cnKicker">Connection workspace</span><strong>Remote</strong>';
    const mode=document.createElement('span');mode.className='cnRemoteMode';
    window.addEventListener('pcr:status',e=>{mark.querySelector('strong').textContent=e.detail?.name||'Remote'});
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

// Hub workspaces retain the authenticated controls and their native bridges.
(()=>{
  const byId=id=>document.getElementById(id);
  function button(text,run){
    const b=document.createElement('button');b.type='button';b.textContent=text;b.onclick=run;return b;
  }
  function element(cls,tag='div'){
    const n=document.createElement(tag);n.className=cls;return n;
  }
  function mount(){
    const files=byId('filesDialog'),pane=byId('textPane'),image=byId('imageClipboardDialog');
    const links=byId('deviceLinks'),settings=byId('workspaceSettings');
    if(!files||!pane||!image||!links||!settings||files.dataset.hub)return;
    files.dataset.hub='true';
    const tabs=files.querySelector('.filesTabs'),textTab=byId('textTab'),fileTab=byId('filesTab');
    const imageAction=[...pane.querySelectorAll('button')].find(n=>n.textContent==='Image clipboard');
    const head=element('hubHeading');
    const title=element('hubTitle','strong');
    const more=button('File tools',()=>{
      more.setAttribute('aria-expanded',String(files.classList.toggle('hubExpanded')));
    });
    more.setAttribute('aria-expanded','false');
    const share=button('Text, photos & links',()=>textTab.click());
    const toFiles=button('‹ Files',()=>fileTab.click());
    head.append(toFiles,title,share,more,byId('filesClose'));files.prepend(head);
    const host=element('hubHost');host.textContent='This PC';head.after(host);
    window.addEventListener('pcr:status',e=>{host.textContent=e.detail?.name||'This PC'});
    window.addEventListener('pcr:auth',()=>{host.textContent='This PC'});
    const switcher=element('hubSwitch');
    const textMode=button('Text',()=>select('text'));
    const imageMode=button('Photos',()=>imageAction?.click());
    const linkMode=button('Links',()=>select('link'));
    switcher.append(textMode,imageMode,linkMode);pane.prepend(switcher);
    function select(mode){
      pane.dataset.kind=mode;
      for(const b of [textMode,linkMode])b.setAttribute('aria-pressed',String((b===textMode?'text':'link')===mode));
      pane.scrollTop=files.scrollTop=0;

    }
    function sync(){
      const sharing=!pane.hidden;
      files.classList.toggle('hubSharing',sharing);
      if(sharing)files.scrollTop=0;
      title.textContent=sharing?'Clipboard':'Files';
      more.hidden=sharing;share.hidden=sharing||textTab.hidden||textTab.disabled||!window.PCRCanAccess?.('clipboard');
      toFiles.hidden=!sharing||fileTab.hidden||fileTab.disabled;
      imageMode.hidden=!imageAction||imageAction.hidden;
      linkMode.hidden=links.hidden;
      const label=imageMode.hidden
        ? (linkMode.hidden?'Text clipboard':'Text & links')
        : (linkMode.hidden?'Text & photos':'Text, photos & links');
      share.textContent=textTab.textContent=label;
      host.hidden=sharing;
    }
    new MutationObserver(sync).observe(pane,{attributes:true,attributeFilter:['hidden']});
    const watch=new MutationObserver(sync);
    for(const node of [fileTab,textTab,imageAction,links])if(node)watch.observe(node,{attributes:true,attributeFilter:['hidden','disabled']});
    window.addEventListener('pcr:auth',sync);select('text');sync();
    textTab.addEventListener('click',()=>{select('text');sync()});
    fileTab.addEventListener('click',sync);
    if(imageAction)imageAction.classList.add('hubImageAction');
    image.querySelector('h2').textContent='Clipboard';
    image.setAttribute('aria-label','Image clipboard');
    const send=byId('clipboardSend'),get=byId('clipboardGet');
    send.textContent='Send to PC';get.textContent='Get from PC';
    byId('clipboardPaste').textContent='Paste';byId('clipboardCopy').textContent='Copy';
    byId('filesNote').placeholder='Type or paste text here';
    byId('filesNote').setAttribute('aria-label','Clipboard text');
    const extras=element('hubDisclosure','details');
    extras.innerHTML='<summary>History & more</summary>';
    for(const node of pane.querySelectorAll('.textFileExtras,.clipboardHistory,.accountHistoryOpen'))extras.append(node);
    pane.append(extras);
    const history=element('hubDisclosure','details');history.innerHTML='<summary>Link inbox</summary>';
    for(const node of links.querySelectorAll('.deviceLinksInboxHeading,.deviceLinksHint,.deviceLinksInbox'))history.append(node);
    links.append(history);
    links.querySelector('[data-link-clipboard]').textContent='Get from PC';
    links.querySelector('[data-link-paste]').textContent='Paste';
    // Keep the link inbox action labelled according to the signed-in role.
    const imgTabs=element('hubSwitch'),back=mode=>{image.close();select(mode);};
    const selected=button('Photos',()=>{});selected.setAttribute('aria-pressed','true');
    imgTabs.append(button('Text',()=>back('text')),selected,button('Links',()=>back('link')));
    image.querySelector('header').after(imgTabs);
    const imageButtons=image.querySelector('.imageActions');
    const choose=image.querySelector('[data-choose]'),copy=image.querySelector('[data-copy-image]');
    image.querySelector('[data-get]').textContent='Get from PC';
    copy.textContent='Copy';
    const imageLocal=element('clipboardLocal');
    const paste=button('Paste',async()=>{
      const status=image.querySelector('[data-status]');
      try{
        const token=image.dataset.pasteToken=String(performance.now());
        const items=await navigator.clipboard.read();
        for(const item of items){
          const type=item.types.find(t=>['image/png','image/jpeg','image/webp'].includes(t));
          if(!type)continue;
          const blob=await item.getType(type);
          if(image.open&&image.dataset.pasteToken===token)image.dispatchEvent(new CustomEvent('hub:paste-image',{detail:blob}));
          return;
        }
        status.textContent='No image found. Choose an image instead.';
      }catch{status.textContent='Paste is unavailable here. Choose an image instead.';}
    });
    image.addEventListener('close',()=>delete image.dataset.pasteToken);
    imageLocal.append(paste,copy);imageButtons.after(imageLocal);
    image.querySelector('.imagePreview').append(choose);
    imageLocal.after(image.querySelector('[data-save]'));
    const img=image.querySelector('img');
    image.querySelector('.imagePreview span').textContent='Paste or choose an image';
    function updateImage(){choose.textContent=img.hidden?'Choose image':'Change image';copy.disabled=img.hidden;}
    new MutationObserver(updateImage).observe(img,{attributes:true,attributeFilter:['hidden']});updateImage();
    const manager=files.querySelector('.fileManager');
    if(manager){
      const actions=element('hubFileActions');
      const create=manager.querySelector('[data-new]');
      const add=button('＋ New folder',()=>{create?.click();const input=manager.querySelector('.fmNewFolder input');input?.scrollIntoView?.({block:'center'});input?.focus()});
      const upload=button('↑ Send to PC',()=>byId('filesChoose').click());
      actions.append(upload,add);
      const pc=manager.querySelector('[data-pc-files]');
      pc.append(actions);
      // Keep location selection available when the explorer status bar is collapsed.
      const devices=manager.querySelector('.fmLocations');
      if(devices)manager.prepend(devices);
      create?.setAttribute('aria-label','New folder');
      function permissions(){
        upload.hidden=!window.PCRCanAccess?.('upload')||byId('filesChoose').hidden;
        add.hidden=!create||create.hidden||!window.PCRCanAccess?.('upload');add.disabled=!!create?.disabled;
      }
      const check=new MutationObserver(permissions);
      for(const node of [create,byId('filesChoose')])if(node)check.observe(node,{attributes:true,attributeFilter:['hidden','disabled']});
      window.addEventListener('pcr:auth',permissions);window.addEventListener('pcr:page',permissions);permissions();
    }
    const dock=byId('remoteSwipeDock');
    if(dock){
      const strip=element('hubRemoteTools');
      const option=()=>byId('remoteOptions')?.querySelector('summary')?.click();
      const controls=[
        ['Keyboard','M2 5H22V19H2ZM6 10h.1M10 10h.1M14 10h.1M18 10h.1M8 15h8',()=>byId('rsKeyboard')?.click()],
        ['PC apps','M3 3h7v7H3ZM14 3h7v7h-7ZM3 14h7v7H3ZM14 14h7v7h-7Z',()=>byId('pcAppsButton')?.click()],
        ['Monitor','M2 4H22V17H2ZM12 17v4M8 21h8',()=>{option();requestAnimationFrame(()=>{const select=document.querySelector('.connectMonitor select');select?.scrollIntoView({block:'center'});select?.focus()})}],
        ['Options','M4 12h1M12 12h1M20 12h1',option]
      ];
      for(const [label,path,fn]of controls){
        const b=button(label,fn);
        b.insertAdjacentHTML('afterbegin','<svg viewBox="0 0 24 24" aria-hidden="true"><path d="'+path+'"/></svg>');
        strip.append(b);
      }
      function refresh(){
        strip.children[0].hidden=!window.PCRCanAccess?.('control');
        strip.children[1].hidden=!window.PCRCanAccess?.('apps')||!byId('pcAppsButton');
        strip.children[2].hidden=!window.PCRCanAccess?.('screen');
      }
      window.addEventListener('pcr:auth',refresh);window.addEventListener('pcr:page',refresh);refresh();
      dock.querySelector('.ecShelfHandle')?.after(strip);
      const actions=dock.querySelector('.ecMouseActions');
      if(actions){
        const adjust=button('Position',()=>{adjust.setAttribute('aria-expanded',String(dock.classList.toggle('hubAdjust')));window.dispatchEvent(new Event('resize'))});
        adjust.className='hubAdjustButton';adjust.setAttribute('aria-expanded','false');actions.append(adjust);
      }
    }

  }
  if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',mount,{once:true});else mount();
})();
