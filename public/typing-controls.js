'use strict';
(()=>{
 function mount(){
  const screen=document.getElementById('rs'),view=document.getElementById('rsv'),panel=document.getElementById('typePanel'),input=document.getElementById('typeText');
  if(!screen||!view||!panel||!input||window.PCRTypingControls)return;
  screen.classList.add('directTyping');
  input.setAttribute('aria-label','Type directly on your PC');
  for(const child of panel.children)if(child!==input)child.hidden=true;
  let serial=0,checking=false,pointerCheck=null,dispatchingTap=false,lastField=null,phoneSelection=null;
  let away=false,pendingResume=null;
  const select=document.createElement('button'),notice=document.createElement('span');
  select.type='button';select.id='selectRemoteText';select.textContent='Select all';
  select.setAttribute('aria-label','Select all text typed on this phone');
  notice.id='remoteResumeNotice';notice.setAttribute('role','status');
  panel.append(select,notice);
  select.addEventListener('mousedown',event=>event.preventDefault());
  select.addEventListener('click',()=>{
   if(!open()||!permitted()||!input.value)return;
   focusKeyboard();input.setSelectionRange(0,input.value.length);
  });
  function showEditor(visible){
   if(panel.classList.contains('resumeText')===visible)return;
   panel.classList.toggle('resumeText',visible);
   window.PCRRemoteLayout?.schedule();
  }
  // Keep Windows selection commands separate from the phone's live text.
  // Each navigation command ends the old local suffix before the next key.
  const tools=document.createElement('div');
  tools.id='pcEditTools';tools.setAttribute('role','group');tools.setAttribute('aria-label','Edit existing PC text');
  function tool(label,description,action){
   const button=document.createElement('button');
   button.type='button';button.textContent=label;button.title=description;button.setAttribute('aria-label',description);
   button.addEventListener('mousedown',event=>event.preventDefault());
   button.addEventListener('click',()=>{
    if(!open()||!connected()||!permitted()||document.hidden||checking||composing)return;
    action();
   });
   tools.append(button);return button;
  }
  const editPC=tool('Edit PC text','Edit existing PC text',()=>void editExisting());
  function navigate(command){
   if(live.paused)return;
   void rsQueueRemoteCommand(command);
   phoneSelection=null;showEditor(false);focusKeyboard();
  }
  for(const [label,description,command] of [
   ['←','Move PC cursor left','key 37'],['→','Move PC cursor right','key 39'],
   ['Select word','Select the word to the left on PC','combo 17,16,37'],
   ['⇧←','Extend PC selection left','combo 16,37'],['⇧→','Extend PC selection right','combo 16,39'],
   ['Del','Delete selection or next character on PC','key 46']
  ])tool(label,description,()=>navigate(command));
  panel.append(tools);
  const dialog=document.createElement('dialog');
  dialog.id='pcFieldEditor';dialog.setAttribute('aria-labelledby','pcFieldLabel');
  dialog.innerHTML='<header><strong id="pcFieldLabel">Edit PC text</strong><button type="button" data-select>Select all</button></header>'+
   '<textarea maxlength="16000" aria-label="Existing PC text" dir="auto" autocomplete="off" autocorrect="off" spellcheck="false"></textarea>'+
   '<p role="status"></p><footer><button type="button" data-cancel>Cancel</button><button type="button" data-apply>Apply</button></footer>';
  document.body.append(dialog);
  const draft=dialog.querySelector('textarea'),status=dialog.querySelector('p'),apply=dialog.querySelector('[data-apply]');
  let editor=null;
  const owner=()=>window.PCRAuth?.signedIn&&window.PCRAuth?.mainAdmin===true;
  function discardEditor(){
   if(!editor)return;
   editor.abort.abort();editor=null;
   draft.value='';status.textContent='';
   if(dialog.open)dialog.close();
  }
  function validEditor(item){
   return editor===item&&item.screen===rs.m&&connected()&&!document.hidden&&owner()&&permitted();
  }
  async function fieldRequest(item,action){
   const body={action,streamId:item.screen.streamId,fieldId:item.fieldId};
   if(action==='apply')Object.assign(body,{revision:item.revision,text:draft.value});
   const data=await api('/api/field-editor',{method:'POST',body:JSON.stringify(body),signal:item.abort.signal});
   if(!data.ok)throw Error(data.error||'Use the cursor buttons to edit on the PC.');
   return data;
  }
  function updateApply(){
   apply.disabled=!editor?.revision||draft.readOnly||draft.value===editor.original;
  }
  async function editExisting(){
   if(!owner()||editor||typeBusy||qb||qq.length||rsTypingDirty()||live.paused)return;
   const item=editor={screen:rs.m,fieldId:lastField?.id,abort:new AbortController()};
   window.rsTypeClose();
   draft.value='';draft.readOnly=true;apply.disabled=true;
   status.textContent='Checking the active PC field…';
   dialog.querySelector('strong').textContent='Edit PC text';dialog.showModal();
   try{
    if(!item.fieldId)item.fieldId=field(await typingRequest(['focuscurrent']),null)?.id;
    if(!validEditor(item))return;
    if(!item.fieldId)throw Error('Tap an editable field on the PC or use the cursor and selection buttons.');
    const result=await fieldRequest(item,'read');
    if(!validEditor(item))return;
    if(typeof result.text!=='string'||!result.revision)throw Error('This field cannot be opened.');
    item.revision=result.revision;item.original=result.text;
    dialog.querySelector('strong').textContent=({selection:'Edit PC selection',line:'Edit PC line'})[result.scope]||'Edit PC text';
    draft.value=result.text;draft.readOnly=false;
    status.textContent='Changes go to the PC when you tap Apply.';
    draft.focus({preventScroll:true});window.PCRDeviceInput?.focusKeyboard?.(draft);
   }catch(error){if(editor===item)status.textContent=error.message;}
   finally{if(editor===item&&!validEditor(item))discardEditor();}
  }
  dialog.querySelector('[data-select]').onclick=()=>{draft.focus();draft.select();};
  dialog.querySelector('[data-cancel]').onclick=()=>{
   const restore=editor&&validEditor(editor);
   discardEditor();
   if(restore)window.rsKb({fieldChecked:true});
  };
  dialog.addEventListener('close',()=>{if(!dialog.open)discardEditor();});
  draft.addEventListener('input',updateApply);
  apply.onclick=async()=>{
   const item=editor;
   if(!item||apply.disabled||!validEditor(item))return;
   draft.readOnly=true;apply.disabled=true;status.textContent='Applying…';
   try{
    await fieldRequest(item,'apply');
    if(!validEditor(item))return;
    discardEditor();rsResetTypingContext(false);
    window.msg?.('PC text updated');
   }catch(error){
    if(editor!==item)return;
    status.textContent=error.message;item.revision=null;draft.readOnly=false;
   }
  };
  const badge=document.createElement('span');badge.id='remoteTypingState';badge.className='remoteTypingState';badge.setAttribute('role','status');
  const selectPC=document.createElement('button');
  selectPC.type='button';selectPC.id='selectPCText';selectPC.dataset.remoteKey='select-all';
  selectPC.textContent='Select all on PC';selectPC.hidden=true;
  selectPC.addEventListener('mousedown',event=>event.preventDefault());
  selectPC.addEventListener('click',()=>{
   if(!open()||!connected()||!permitted()||checking||live.paused||composing||document.hidden)return;
   // An explicit Windows selection also starts a new local baseline. The next
   // edit replaces that selection without backspacing through earlier text.
   navigate('combo 17,65');
  });
  document.querySelector('.screenConnectionGroup')?.append(badge,selectPC);
  const permitted=()=> (!window.PCRCanAccess||window.PCRCanAccess('control'))&&(!window.PCRHoldControl||window.PCRHoldControl.can('pc'));
  const connected=()=>rs.on&&!!rs.m&&!screen.classList.contains('hide')&&screen.dataset.pcrParked!=='true';
  const open=()=>!panel.classList.contains('hide')&&!input.readOnly;
  function updateState(){
   if(editor&&!validEditor(editor))discardEditor();
   editPC.hidden=!owner();
   const active=open()&&connected()&&permitted()&&!live.paused;
   const state=checking?'waiting':active?'active':'paused';
   const message=!open()||active?'':checking?'Checking the PC field…':
    !connected()?'Connecting to PC…':'Typing paused. Tap the original text field on the PC screen.';
   if(notice.textContent!==message){notice.textContent=message;window.PCRRemoteLayout?.schedule();}
   if(badge.dataset.state===state)return;
   badge.dataset.state=state;
   badge.textContent=checking?'Checking field':'';
   badge.hidden=!checking;
   selectPC.hidden=state!=='active';
  }
  function focusKeyboard(){if(!open())return;if(document.activeElement!==input)input.focus({preventScroll:true});window.PCRDeviceInput?.focusKeyboard?.(input);updateState();}
  function coordinates(point){const box=window.PCRScreenTools?.imageBox?.()||window.box?.();if(!box||![box.x,box.y,box.w,box.h].every(Number.isFinite)||box.w<=0||box.h<=0||point.x<box.x||point.x>box.x+box.w||point.y<box.y||point.y>box.y+box.h)return null;return{x:Math.round((point.x-box.x)/box.w*(rs.m.w-1)),y:Math.round((point.y-box.y)/box.h*(rs.m.h-1))};}
  function cancelTap(){clearTimeout(pointerCheck);pointerCheck=null;serial++;pendingResume=null;if(checking){checking=false;updateState();}}
  function saveDraft(text){if(text&&text!==live.sent)window.PCRAccountWorkspace?.set('drafts.compose',text);}
  function remembered(){return !!input.value&&input.value===live.sent&&!typeBusy&&!composing&&!live.keys.length;}
  function field(result,point){
   return result?.editable===true&&/^[a-f0-9]{32}$/.test(result.fieldId||'')?{id:result.fieldId,point}:null;
  }
  function sameField(result){return !!lastField&&result?.editable===true&&result.fieldId===lastField.id;}
  async function rememberManualField(){
   if(!connected()||!open()||document.hidden||!permitted()||lastField||live.paused||input.value)return;
   const metadata=rs.m,generation=live.generation;
   try{
    const result=await typingRequest(['focuscurrent']);
    if(!lastField&&connected()&&open()&&permitted()&&!document.hidden&&metadata===rs.m&&generation===live.generation)
     lastField=field(result,null);
   }catch{} // Direct typing can still work in applications without a field ID.
  }
  // The Keyboard shortcut can run before the first screen packet. A focus
  // query never clicks, sends old text or advances the Windows caret.
  function resumeKeyboard(){
   if(!open()||!permitted()||document.hidden||!lastField||!remembered()||checking)return;
   pendingResume={field:lastField,generation:live.generation,baseline:live.sent};
   screenReady();
  }
  async function verifyResume(){
   const resume=pendingResume,metadata=rs.m,point=resume.field.point;
   checking=true;updateState();
   let result;
   try{result=await typingRequest([point?'focus '+point.x+' '+point.y:'focuscurrent']);}
   catch{} // Keep the text selectable if Windows cannot verify the field.
   if(pendingResume!==resume)return;
   pendingResume=null;checking=false;
   if(resume.field===lastField&&sameField(result)&&metadata===rs.m&&resume.generation===live.generation&&
      open()&&connected()&&permitted()&&!document.hidden&&live.sent===resume.baseline){
    live.paused=false;away=false;rsTypeStatus('Typing on PC');
    // Phone input may arrive while the screen connects. Only changes made
    // since this specific, acknowledged snapshot can be sent after verification.
    if(input.value!==resume.baseline)rsScheduleLive();
   }
   updateState();
  }
  function screenReady(){
   if(pendingResume){
    if(!checking&&connected()&&open()&&permitted()&&!document.hidden)void verifyResume();
   }
   else if(open()&&!lastField)void rememberManualField();
   updateState();
  }
  function beginTyping(result,position,resuming){
   if(!resuming){saveDraft(input.value);rsResetTypingContext(false);}
   liveTyping=true;live.paused=false;away=false;pendingResume=null;
   lastField=field(result,position);
   window.rsKb({fieldChecked:true});if(position)window.PCRScreenTools?.focusPoint?.(position);else if(result.fieldBounds){const b=result.fieldBounds;window.PCRScreenTools?.focusPoint?.({x:b.x+b.width/2,y:b.y+b.height/2});}
   rsTypeStatus('Typing on PC');updateState();
  }
  async function tap(point,alreadyClicked=false){
   if(!permitted()||!connected())return false;const position=point?coordinates(point):null;if(point&&!position)return false;
   if(typeBusy||composing||rsTypingDirty())return false;
   const metadata=rs.m,current=++serial,command=position?'focus '+position.x+' '+position.y:'focuscurrent';
   checking=true;updateState();
   // Reopening the same field preserves the phone IME baseline and selection.
   const aiming=position&&moveCaret;moveCaret=false;
   if(!aiming&&!alreadyClicked&&!open()&&lastField&&liveTyping&&remembered()){
    const generation=live.generation;
    let focused;
    try{focused=await typingRequest([command]);}catch{if(current===serial){checking=false;updateState();}return false;}
    if(current!==serial)return false;
    if(!connected()||document.hidden||!permitted()||rs.m!==metadata||generation!==live.generation||!remembered()){
     checking=false;updateState();return false;
    }
    if(sameField(focused)){checking=false;beginTyping(focused,position,true);return true;}
   }
   window.PCRPointerSafety?.release?.();
   if(!alreadyClicked&&position){dispatchingTap=true;try{qc('abs '+position.x+' '+position.y);qc('click l');}finally{dispatchingTap=false;}}
   // The ordered socket delivers the preceding click before the focus query.
   // Windows already waits for the target to handle that click. Keep the HTTP fallback.
   if(!window.PCRInputTransport?.isOpen)await new Promise(resolve=>setTimeout(resolve,120));
   const deadline=performance.now()+4500;
   while(current===serial&&connected()&&!document.hidden&&(qb||qq.length)&&performance.now()<deadline)await new Promise(resolve=>setTimeout(resolve,16));
   if(current!==serial||!connected()||document.hidden)return false;
   if(qb||qq.length){checking=false;updateState();return false;}
   let result;
   try{for(let attempt=0;attempt<4;attempt++){result=await typingRequest([command]);if(typeof result?.editable==='boolean'||current!==serial||!connected()||document.hidden)break;await new Promise(resolve=>setTimeout(resolve,150));}}
   catch{if(current===serial){checking=false;updateState();}return false;}
   if(current!==serial)return false;checking=false;
   if(!result||!connected()||rs.m!==metadata||!permitted()){updateState();return false;}
   if(result.editable===true)beginTyping(result,position,false);else updateState();return true;
  }
  function afterPointer(command){if(dispatchingTap||!['click l','up l','dbl'].includes(command))return;
   // Hardware typing stays on the remote canvas. Do not steal its focus for
   // the hidden phone editor after every desktop click.
   if(window.matchMedia?.('(any-pointer: fine)').matches){document.getElementById('rsc')?.focus({preventScroll:true});return;}
   clearTimeout(pointerCheck);pointerCheck=setTimeout(()=>{pointerCheck=null;void tap(null,true);},100);}
  const nativeKb=window.rsKb,nativeClose=window.rsTypeClose;
  let moveCaret=false;
  // A tap while typing is a deliberate caret move, even in the same field.
  // Capture it before the global pointer handler dismisses the keyboard.
  window.addEventListener('pointerdown',event=>{moveCaret=open()&&view.contains(event.target);},true);
  if(typeof nativeClose==='function')window.rsTypeClose=function(...args){
   if(open()){
    cancelTap();
    phoneSelection={value:input.value,start:input.selectionStart,end:input.selectionEnd,direction:input.selectionDirection};
   }
   return nativeClose.apply(this,args);
  };
  if(typeof nativeKb==='function')window.rsKb=function(...args){
   if(!permitted())return;
   const reopening=!open(),verify=reopening&&!!input.value&&(away||live.paused);
   if(reopening){
    cancelTap();
    showEditor(!!input.value);
    if(verify&&remembered())live.paused=true;
    if(!input.value&&!live.sent&&!typeBusy&&!live.keys.length){live.paused=false;away=false;}
   }
   liveTyping=true;
   const result=nativeKb.apply(this,args);focusKeyboard();
   if(reopening&&phoneSelection?.value===input.value)input.setSelectionRange(phoneSelection.start,phoneSelection.end,phoneSelection.direction);
   if(verify&&live.paused)void resumeKeyboard();
   else if(reopening&&!args[0]?.fieldChecked)void rememberManualField();
   return result;
  };
  input.addEventListener('beforeinput',event=>{
   if(pendingResume)return;
   if(live.paused&&panel.classList.contains('resumeText')){event.preventDefault();return;}
   cancelTap();
  });
  input.addEventListener('compositionstart',()=>{if(!pendingResume)cancelTap();});
  window.addEventListener('pcr:typing-reset',()=>{
   if(pendingResume)cancelTap();
   lastField=null;phoneSelection=null;away=false;showEditor(false);
  });
  function leave(){discardEditor();cancelTap();away=true;}
  window.addEventListener('pcr:page',event=>{if(event.detail?.id!=='rs')leave();});
  window.addEventListener('pcr:auth',()=>{
   discardEditor();cancelTap();updateState();
   if(!window.PCRAuth?.signedIn){
    if(open())window.rsTypeClose();
    rsResetTypingContext(false);
   }
  });
  window.addEventListener('pcr:hold-release',()=>{cancelTap();if(!permitted())discardEditor();});
  document.addEventListener('visibilitychange',()=>{
   if(document.hidden)leave();
   else if(open()&&live.paused&&input.value){showEditor(true);void resumeKeyboard();}
  });
  new MutationObserver(updateState).observe(panel,{attributes:true,attributeFilter:['class']});
  window.PCRTypingControls={tap,afterPointer,updateState,screenReady,get choosing(){return false;}};updateState();
 }
 if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',mount,{once:true});else mount();
})();
