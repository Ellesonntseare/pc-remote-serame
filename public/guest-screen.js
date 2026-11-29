'use strict';
(() => {
  const button=document.createElement('button');button.type='button';button.className='quick wide guestScreenHome';button.hidden=true;button.setAttribute('aria-haspopup','dialog');document.querySelector('.heroactions').append(button);
  const phoneControlButton=document.createElement('button');phoneControlButton.type='button';phoneControlButton.className='quick wide phoneControlHome';phoneControlButton.textContent='Phone control';phoneControlButton.hidden=true;phoneControlButton.setAttribute('aria-haspopup','dialog');button.after(phoneControlButton);
  const dialog=document.createElement('dialog');dialog.id='guestScreenDialog';dialog.setAttribute('aria-labelledby','guestScreenTitle');
  dialog.innerHTML='<header class="guestScreenHead"><div><span class="guestEyebrow">A SHARED VIEW</span><h2 id="guestScreenTitle">Guest screens</h2></div><button type="button" data-close aria-label="Close shared screen">✕</button></header><p class="guestScreenHint"></p><div class="guestScreenSelect"><label for="guestScreenSelect">Sharing now</label><select id="guestScreenSelect" aria-label="Choose guest screen"></select></div><div class="guestScreenStage"><video muted playsinline hidden></video><img alt="Guest shared screen" hidden><canvas aria-label="Shared screen annotation surface"></canvas><div class="guestScreenEmpty">A little space to see things together.</div></div><div class="guestScreenTools"><div class="guestDrawTools" role="group" aria-label="Annotation tool"><button type="button" data-tool="laser" aria-pressed="true">◉ Laser</button><button type="button" data-tool="pen" aria-pressed="false">✎ Draw</button><button type="button" data-clear>Clear</button></div><button type="button" data-share class="guestShareStart">Share my screen ↗</button><button type="button" data-stop hidden>Stop sharing</button></div><p class="guestScreenStatus" role="status" aria-live="polite"></p>';
  document.body.append(dialog);
  const q=selector=>dialog.querySelector(selector),video=q('video'),image=q('img'),canvas=q('canvas'),stage=q('.guestScreenStage'),ctx=canvas.getContext('2d'),select=q('select'),empty=q('.guestScreenEmpty'),status=q('.guestScreenStatus');
  const controls=document.createElement('section');controls.className='phoneControlTools';controls.hidden=true;
  controls.innerHTML='<div class="phoneControlHead"><button type="button" data-request-control>Request phone control</button><span data-control-status role="status">View only</span></div><div data-phone-actions hidden><div class="phoneNavigation"><button type="button" data-phone-key="back">← Back</button><button type="button" data-phone-key="home">⌂ Home</button><button type="button" data-phone-key="recents">▣ Recent apps</button></div><div class="phoneText"><input type="text" maxlength="2000" placeholder="Text for the selected phone field" aria-label="Text for the selected phone field" autocomplete="off"><button type="button" data-phone-text>Set text</button></div><small>Tap or drag the live screen. Right-click for a long press. Set text replaces the selected field.</small></div><button type="button" data-phone-stop hidden>Stop control</button>';
  q('.guestScreenTools').after(controls);
  const receiveFolder=document.createElement('button');receiveFolder.type='button';receiveFolder.className='phoneReceiveFolder';receiveFolder.textContent='Choose incoming-files folder';receiveFolder.hidden=typeof window.PCRAndroid?.postMessage!=='function';receiveFolder.onclick=()=>window.PCRAndroid?.postMessage(JSON.stringify({type:'phone-receive-folder'}));q('.guestScreenHint').after(receiveFolder);
  const controlTool=document.createElement('button');controlTool.type='button';controlTool.dataset.tool='control';controlTool.setAttribute('aria-pressed','false');controlTool.textContent='↖ Control';controlTool.hidden=true;q('.guestDrawTools').prepend(controlTool);
  const viewerMenu=document.createElement('button');
  viewerMenu.type='button';viewerMenu.className='phoneViewerMenu';viewerMenu.textContent='⋯';
  viewerMenu.setAttribute('aria-label','A24 viewer controls');viewerMenu.setAttribute('aria-expanded','false');
  viewerMenu.hidden=true;dialog.append(viewerMenu);
  const resetZoom=document.createElement('button');
  resetZoom.type='button';resetZoom.className='phoneViewerReset';resetZoom.textContent='Fit screen';resetZoom.hidden=true;
  q('.guestScreenSelect').after(resetZoom);
  const viewerOptions=document.createElement('div');
  viewerOptions.className='phoneViewerPanel';
  dialog.append(viewerOptions);
  const optionElements=[q('.guestScreenHead'),q('.guestScreenHint'),q('.guestScreenSelect'),resetZoom,controls,status];
  const optionSlots=optionElements.map(element=>{
    const slot=document.createComment('Phone viewer');
    element.before(slot);
    return slot;
  });
  const zoom={scale:1,x:0,y:0};
  const fingers=new Map();
  let pinch=null,pinchSequence=false;
  const fullViewer=()=>dialog.classList.contains('phoneViewerLive');
  function showViewerMenu(open){
    dialog.classList.toggle('phoneViewerOptions',open);
    viewerMenu.setAttribute('aria-expanded',String(open));
  }
  viewerMenu.onclick=()=>showViewerMenu(!dialog.classList.contains('phoneViewerOptions'));
  resetZoom.onclick=()=>{Object.assign(zoom,{scale:1,x:0,y:0});draw();showViewerMenu(false);};
  function syncFullViewer(){
    const live=dialog.open&&dialog.classList.contains('androidPhoneViewer')&&!!watching&&!image.hidden;
    if(live===fullViewer())return;
    dialog.classList.toggle('phoneViewerLive',live);
    if(live)viewerOptions.append(...optionElements);
    else optionElements.forEach((element,index)=>optionSlots[index].after(element));
    viewerMenu.hidden=!live;resetZoom.hidden=!live;
    const closeButton=q('[data-close]');
    const closeLabel=live?'Close phone viewer':'Back to previous page';
    closeButton.setAttribute('aria-label',closeLabel);
    closeButton.title=closeLabel;
    const closeText=closeButton.querySelector('span');
    if(closeText)closeText.textContent=live?'Close viewer':'Back';
    showViewerMenu(live&&!control.canControl);
    if(!live){Object.assign(zoom,{scale:1,x:0,y:0});fingers.clear();pinch=null;pinchSequence=false;image.style.cssText='';}
    nativeSend({type:'remote-fullscreen',enabled:live});
  }
  let control={state:'off',supported:false,canControl:false},capture=null,displayedGeneration=0,controlSeq=0,controlPending=null,controlTimeout=null,controlTouch=null,mouse=null,input=null,preferredShare='',resumeAttempted='',reconnectTimer=null,reconnectAttempt=0;
  const resumeProofs=new Map();let clientKey='';try{clientKey=sessionStorage.getItem('pcr_phone_client')||'';}catch{}
  if(!/^[a-f0-9]{32}$/.test(clientKey)){clientKey=Array.from(crypto.getRandomValues(new Uint8Array(16)),n=>n.toString(16).padStart(2,'0')).join('');try{sessionStorage.setItem('pcr_phone_client',clientKey);}catch{}}
  function requestControl(resume=false){const proof=resumeProofs.get(watching);send({type:'control-request',clientKey,...resume&&proof?.until>Date.now()&&{resumeProof:proof.value}});}
  function maybeResume(){const proof=resumeProofs.get(watching);if(owner&&watching&&proof?.until>Date.now()&&resumeAttempted!==watching&&control.supported&&!control.canControl&&control.state!=='pending'&&capture?.generation===displayedGeneration){resumeAttempted=watching;requestControl(true);}}
  const mouseButton=document.createElement('button');mouseButton.type='button';mouseButton.dataset.pcMouse='';mouseButton.textContent='Use PC mouse';mouseButton.setAttribute('aria-pressed','false');q('.phoneNavigation').prepend(mouseButton);canvas.tabIndex=0;
  function controlUI(){window.dispatchEvent(new CustomEvent('pcr:phone-control-state',{detail:{state:control.state||'off',canControl:control.canControl===true}}));
    controls.hidden=owner?!watching||!control.supported:!nativeSharing||control.state!=='active';
    q('[data-request-control]').hidden=!owner;q('[data-phone-stop]').hidden=owner||control.state!=='active';
    q('[data-request-control]').disabled=control.state==='pending';q('[data-request-control]').textContent=control.canControl?'Stop phone control':'Request phone control';
    q('[data-phone-actions]').hidden=!owner||!control.canControl;controlTool.hidden=!owner||!control.canControl;
    q('[data-control-status]').textContent=control.state==='pending'?'Waiting for approval on the phone':control.canControl?'Phone control active':control.state==='active'?'Phone control active':'View only';
    for(const item of controls.querySelectorAll('[data-phone-key],[data-phone-text]'))item.disabled=!!controlPending;
    mouseButton.hidden=!owner||!control.canControl;mouseButton.title=control.mouseSupported?'Capture your mouse; press Escape to release':'Install the latest APK for mouse mode';
    mouse?.refresh();
    input?.refresh();
    if(!control.canControl&&tool==='control'){tool='laser';for(const item of dialog.querySelectorAll('[data-tool]'))item.setAttribute('aria-pressed',String(item.dataset.tool==='laser'));}
  }
  function resetControl(clearCapture=true){input?.stop();mouse?.release();clearTimeout(controlTimeout);controlTimeout=null;controlPending=null;controlTouch=null;control={state:'off',supported:false,canControl:false};if(clearCapture){capture=null;displayedGeneration=0;}controlUI();}
  function sendPointer(command){
    if(!owner||!watching||!control.canControl||!control.mouseSupported||!control.id||!capture||capture.generation!==displayedGeneration)return;
    send({type:'pointer',id:control.id,seq:++controlSeq,generation:capture.generation,command});
  }
  function sendControl(command,desktop=false){if(!desktop&&window.PCRHoldControl&&!window.PCRHoldControl.can('phone'))return false;
    if(!owner||!watching||!control.canControl||!control.id||!capture||capture.generation!==displayedGeneration||controlPending)return false;
    const seq=++controlSeq;controlPending=seq;send({type:'control',id:control.id,seq,generation:capture.generation,command});controlUI();
    controlTimeout=setTimeout(()=>{if(controlPending===seq){send({type:'control-stop'});resetControl(false);status.textContent='Phone action timed out. Request control again; actions are never replayed.';}},6500);
    return true;
  }
  window.addEventListener('pcr:hold-release',event=>{if(event.detail.scope==='phone')controlTouch=null;});
  q('[data-request-control]').addEventListener('click',()=>{resumeProofs.delete(watching);if(control.canControl){send({type:'control-stop'});resetControl(false);}else{requestControl();q('[data-control-status]').textContent='Sending control request…';}});
  q('[data-phone-stop]').addEventListener('click',()=>{nativeSend({type:'control-stop'});resetControl();});
  for(const item of controls.querySelectorAll('[data-phone-key]'))item.addEventListener('click',()=>sendControl({action:item.dataset.phoneKey}));
  q('[data-phone-text]').addEventListener('click',()=>sendControl({action:'text',text:controls.querySelector('input').value}));
  let socket=null,stream=null,timer=null,owner=false,watching=null,shares=[],marks=[],laser=null,tool='laser',dragging=false,lastPoint=null,lastSent=0,frameUrl=null,frameGeneration=0,dimensions=null,epoch=0,starting=false,sending=false,account='',pendingBlob=null,decoding=false,laserTimer=null,nativePending=false,nativeSharing=false;
  const nativeAvailable=()=>typeof window.PCRAndroid?.postMessage==='function';
  const phoneSharingDisabled=()=>nativeAvailable()&&window.PCRNativeCapabilities?.phoneScreenSharing===false;
  const nativeSend=value=>{try{window.PCRAndroid?.postMessage(JSON.stringify(value));}catch{}};
  const send=value=>{if(nativeSharing&&value.type==='mark'){nativeSend(value);return;}if(socket?.readyState===WebSocket.OPEN&&socket.bufferedAmount<512*1024)socket.send(JSON.stringify(value));};
  if(nativeAvailable())window.PCRAndroid.onmessage=event=>{
    if(!window.PCRAuth?.signedIn||(!nativePending&&!nativeSharing))return;
    let value;try{value=JSON.parse(event.data);}catch{return;}
    if(value.type==='sharing'){nativePending=false;nativeSharing=true;starting=false;q('[data-share]').hidden=true;q('[data-stop]').hidden=false;status.textContent='Your entire phone screen is live. You can go back, go Home, or open another app while sharing. To end it, tap Stop sharing or use the Elleson Connect notification.';}
    else if(value.type==='frame'&&nativeSharing&&typeof value.data==='string'&&value.data.length<=1400000&&/^[A-Za-z0-9+/]+=*$/.test(value.data)&&Number.isInteger(value.width)&&Number.isInteger(value.height)&&value.width>0&&value.height>0&&value.width<=1920&&value.height<=1920){dimensions={width:value.width,height:value.height};image.src='data:image/jpeg;base64,'+value.data;image.hidden=false;empty.hidden=true;draw();}
    else if(value.type==='mark'&&nativeSharing)applyMark(value);
    else if(value.type==='reconnecting'&&nativeSharing)status.textContent=value.message;
    else if(value.type==='file-transfer')status.textContent=value.message;
    else if(value.type==='control-state'&&nativeSharing){control={...value,canControl:false};controlUI();}
    else if(value.type==='stopped'){nativePending=false;nativeSharing=false;stop(value.message||'Phone screen sharing stopped.');}
  };
  function wipe(){marks=[];laser=null;draw();}
  function hideFrame(){frameGeneration++;pendingBlob=null;image.hidden=true;image.removeAttribute('src');if(frameUrl){URL.revokeObjectURL(frameUrl);frameUrl=null;}dimensions=null;empty.hidden=false;syncFullViewer();wipe();}
  function decodeFrame(){
    if(decoding||!pendingBlob||!owner||!watching)return;const blob=pendingBlob;pendingBlob=null;decoding=true;const generation=frameGeneration,current=socket,url=URL.createObjectURL(blob),decoded=new Image();
    const captureVersion=capture?.generation||0;
    const done=()=>{decoding=false;decodeFrame();};decoded.onload=()=>{if(generation!==frameGeneration||socket!==current){URL.revokeObjectURL(url);done();return;}if(frameUrl)URL.revokeObjectURL(frameUrl);frameUrl=url;image.src=url;image.hidden=false;empty.hidden=true;dimensions={width:decoded.naturalWidth,height:decoded.naturalHeight};displayedGeneration=captureVersion;syncFullViewer();draw();controlUI();maybeResume();done();};decoded.onerror=()=>{URL.revokeObjectURL(url);done();};decoded.src=url;
  }
  function stop(message='Screen sharing is off.'){
    if(owner&&control.canControl)send({type:'control-stop'});resetControl();
    if(nativePending||nativeSharing)nativeSend({type:'stop'});nativePending=false;nativeSharing=false;
    starting=false;clearTimeout(timer);timer=null;send({type:'stop'});const previous=stream;stream=null;for(const track of previous?.getTracks()||[])track.stop();video.srcObject=null;video.hidden=true;sending=false;q('[data-share]').disabled=false;q('[data-share]').hidden=owner;q('[data-stop]').hidden=true;hideFrame();status.textContent=message;
  }
  function connect(){
    if(socket?.readyState===WebSocket.OPEN)return Promise.resolve();
    if(socket?.readyState===WebSocket.CONNECTING)return new Promise((resolve,reject)=>{socket.addEventListener('open',resolve,{once:true});socket.addEventListener('error',reject,{once:true});});
    const current=socket=new WebSocket((location.protocol==='https:'?'wss:':'ws:')+'//'+location.host+'/api/guest-screen');current.binaryType='blob';
    current.onmessage=event=>{
      if(socket!==current)return;
      if(event.data instanceof Blob){if(!owner||!watching)return;pendingBlob=event.data;decodeFrame();return;}
      let value;try{value=JSON.parse(event.data);}catch{return;}
      if(value.type==='shares'&&owner){shares=value.shares||[];renderShares();}
      else if(value.type==='watching'){watching=preferredShare=value.id;capture=value.capture||null;marks=value.marks||[];laser=null;status.textContent='Live phone screen · click a field and type with your PC keyboard.';draw();}
      else if(value.type==='capture'){if(control.advancedInput)input?.rotate();else mouse?.release();capture=value;hideFrame();controlUI();}
      else if(value.type==='control-state'){const activated=!control.canControl&&value.canControl;control=value;if(value.resumeProof&&watching)resumeProofs.set(watching,{value:value.resumeProof,until:value.whileSharing===true?Infinity:Date.now()+(value.expiresIn||600000)});if(value.state!=='active'){input?.stop();mouse?.release();clearTimeout(controlTimeout);controlPending=null;}if(activated){if(fullViewer())showViewerMenu(false);controlSeq=0;tool='control';for(const item of dialog.querySelectorAll('[data-tool]'))item.setAttribute('aria-pressed',String(item.dataset.tool==='control'));}controlUI();if(value.message)status.textContent=value.message;}
      else if(value.type==='control-result'&&value.seq===controlPending){clearTimeout(controlTimeout);controlPending=null;input?.result(value.ok);controlUI();if(!value.ok)status.textContent=value.message||'The phone could not perform that action.';}
      else if(value.type==='desktop-state')input?.desktopState(value);
      else if(value.type==='desktop-input')input?.native(value.event);
      else if(value.type==='desktop-transfer')status.textContent=value.message;
      else if(value.type==='stopped'){if(!value.reconnect)resumeProofs.delete(watching);watching=null;resumeAttempted='';resetControl();hideFrame();status.textContent=value.reconnect?'Phone disconnected · waiting to reconnect…':'The phone stopped sharing.';}
      else if(value.type==='mark')applyMark(value);
    };
    current.addEventListener('open',()=>{reconnectAttempt=0;});
    current.onclose=()=>{if(socket!==current)return;socket=null;resetControl();if(stream||starting)stop('Sharing disconnected. Start again to reconnect.');if(owner){shares=[];watching=null;resumeAttempted='';renderShares();hideFrame();status.textContent='Connection interrupted · reconnecting…';clearTimeout(reconnectTimer);const version=epoch;reconnectTimer=setTimeout(()=>{if(version===epoch&&owner&&dialog.open&&window.PCRAuth?.signedIn)void connect().then(renderShares).catch(()=>{});},Math.min(15000,500*2**Math.min(reconnectAttempt++,5)));}};
    return new Promise((resolve,reject)=>{current.addEventListener('open',resolve,{once:true});current.addEventListener('error',()=>reject(Error('Could not connect to screen sharing.')),{once:true});});
  }
  function renderShares(){
    select.replaceChildren();for(const [index,share]of shares.entries()){const option=document.createElement('option');option.value=share.id;option.textContent=share.device||'Shared device '+(index+1);select.append(option);}select.disabled=!shares.length;
    if(watching&&shares.some(share=>share.id===watching))select.value=watching;
    else if(shares.length&&dialog.open){watching=(shares.find(share=>share.id===preferredShare)||shares[0]).id;hideFrame();send({type:'watch',id:watching});}
    else{watching=null;hideFrame();}
    if(!nativeAvailable())button.textContent='Phone control'+(shares.length?' · '+shares.length:'');
    if(!shares.length&&owner)status.textContent=nativeAvailable()?'On the Galaxy A24, open PC mouse on phone and approve Entire screen.':'On your phone, tap PC mouse on phone and approve Entire screen. Request control here, approve it on the phone, then press Android Home to use other phone apps.';
  }
  select.addEventListener('change',()=>{resumeProofs.delete(watching);resetControl();watching=preferredShare=select.value;resumeAttempted='';hideFrame();send({type:'watch',id:watching});});
  async function start(){
    if(phoneSharingDisabled()){status.textContent='Phone screen sharing requires the optional Elleson Connect Phone Access app.';return;}
    if(starting||stream||nativeSharing||owner)return;const version=epoch;starting=true;q('[data-share]').disabled=true;
    if(nativeAvailable()){nativePending=true;q('[data-stop]').hidden=false;status.textContent='Approve sharing your entire phone screen in Android’s prompt. If asked, choose Entire screen.';nativeSend({type:'start'});return;}
    if(!navigator.mediaDevices?.getDisplayMedia){starting=false;q('[data-share]').disabled=false;status.textContent='Open the Android app to share your phone.';return;}
    let chosen;
    try{
      chosen=await navigator.mediaDevices.getDisplayMedia({video:{frameRate:{ideal:10,max:12}},audio:false});
      if(version!==epoch||!starting){for(const track of chosen.getTracks())track.stop();return;}
      await connect();if(version!==epoch||!starting)throw Error('Sharing cancelled.');
      stream=chosen;video.srcObject=chosen;await video.play();if(version!==epoch||!starting)throw Error('Sharing cancelled.');
      starting=false;video.hidden=false;empty.hidden=true;image.hidden=true;dimensions={width:video.videoWidth,height:video.videoHeight};send({type:'start'});wipe();
      q('[data-share]').hidden=true;q('[data-stop]').hidden=false;status.textContent='Sharing with Serame · no microphone or PC control. Close this panel to stop.';
      for(const track of chosen.getVideoTracks())track.addEventListener('ended',()=>{if(stream===chosen)stop('You stopped screen sharing.');},{once:true});
      const capture=document.createElement('canvas'),captureCtx=capture.getContext('2d',{alpha:false});
      const frame=()=>{if(stream!==chosen)return;timer=setTimeout(frame,110);if(sending||socket?.readyState!==WebSocket.OPEN||socket.bufferedAmount>256*1024||video.readyState<2)return;
        const scale=Math.min(1,1280/video.videoWidth,720/video.videoHeight);capture.width=Math.max(1,Math.round(video.videoWidth*scale));capture.height=Math.max(1,Math.round(video.videoHeight*scale));captureCtx.drawImage(video,0,0,capture.width,capture.height);dimensions={width:video.videoWidth,height:video.videoHeight};sending=true;
        capture.toBlob(blob=>{sending=false;if(stream===chosen&&socket?.readyState===WebSocket.OPEN&&blob&&blob.size<=1024*1024&&socket.bufferedAmount<256*1024)socket.send(blob);},'image/jpeg',.68);
      };frame();
    }catch(error){for(const track of chosen?.getTracks()||[])track.stop();if(version===epoch)stop(error.name==='NotAllowedError'?'Screen sharing was cancelled.':error.message||'Screen sharing is unavailable.');}
  }
  function bounds(){
    if(!dimensions)return null;
    const width=stage.clientWidth,height=stage.clientHeight;
    const scale=Math.min(width/dimensions.width,height/dimensions.height)*(fullViewer()?zoom.scale:1);
    const w=dimensions.width*scale,h=dimensions.height*scale;
    const limitX=Math.max(0,(w-width)/2),limitY=Math.max(0,(h-height)/2);
    zoom.x=Math.max(-limitX,Math.min(limitX,zoom.x));
    zoom.y=Math.max(-limitY,Math.min(limitY,zoom.y));
    return {x:(width-w)/2+zoom.x,y:(height-h)/2+zoom.y,w,h};
  }
  function draw(){
    clearTimeout(laserTimer);laserTimer=null;
    const dpr=Math.min(devicePixelRatio||1,2),width=stage.clientWidth,height=stage.clientHeight;if(canvas.width!==Math.round(width*dpr)||canvas.height!==Math.round(height*dpr)){canvas.width=Math.round(width*dpr);canvas.height=Math.round(height*dpr);}ctx.setTransform(dpr,0,0,dpr,0,0);ctx.clearRect(0,0,width,height);const rect=bounds();if(!rect)return;
    if(fullViewer())Object.assign(image.style,{left:rect.x+'px',top:rect.y+'px',width:rect.w+'px',height:rect.h+'px'});
    ctx.lineCap='round';ctx.lineJoin='round';ctx.lineWidth=3;
    for(const mark of marks){ctx.strokeStyle=mark.color||'#66e6bc';ctx.beginPath();for(let i=0;i<mark.points.length;i++){const p=mark.points[i],x=rect.x+p.x*rect.w,y=rect.y+p.y*rect.h;i?ctx.lineTo(x,y):ctx.moveTo(x,y);}ctx.stroke();}
    if(laser&&Date.now()-laser.at<1100){const p=laser.points.at(-1),x=rect.x+p.x*rect.w,y=rect.y+p.y*rect.h;ctx.shadowBlur=15;ctx.shadowColor=laser.color;ctx.fillStyle=laser.color;ctx.beginPath();ctx.arc(x,y,6,0,Math.PI*2);ctx.fill();ctx.shadowBlur=0;laserTimer=setTimeout(draw,100);}
  }
  function applyMark(mark){if(mark.tool==='clear')marks=[];else if(mark.tool==='pen'){marks.push(mark);marks=marks.slice(-160);}else laser={...mark,at:Date.now()};draw();}
  function point(event){const rect=bounds();if(!rect)return null;const box=canvas.getBoundingClientRect(),x=(event.clientX-box.left-rect.x)/rect.w,y=(event.clientY-box.top-rect.y)/rect.h;return x>=0&&x<=1&&y>=0&&y<=1?{x,y}:null;}
  mouse=window.PCRPhoneMouse.create({canvas,button:mouseButton,ready:()=>owner&&tool==='control'&&control.canControl&&control.mouseSupported,point,sendPointer,sendGesture:sendControl,busy:()=>!!controlPending,status:message=>{status.textContent=message;},onRelease:()=>{controlTouch=null;}});
  // Two fingers move the local viewport. A single finger uses the remote input path.
  function pinchGeometry(){
    const [first,second]=fingers.values(),box=stage.getBoundingClientRect();
    return {x:(first.x+second.x)/2-box.left,y:(first.y+second.y)/2-box.top,
      distance:Math.max(1,Math.hypot(second.x-first.x,second.y-first.y))};
  }
  for(const type of ['pointerdown','pointermove','pointerup','pointercancel','lostpointercapture']){
    canvas.addEventListener(type,event=>{
      if(!fullViewer()||event.pointerType!=='touch')return;
      const id=event.pointerId,position={x:event.clientX,y:event.clientY};
      if(type==='pointerdown'){
        fingers.set(id,position);
        if(fingers.size===2&&dimensions){
          const rect=bounds(),center=pinchGeometry();
          pinch={...center,scale:zoom.scale,u:(center.x-rect.x)/rect.w,v:(center.y-rect.y)/rect.h,w:rect.w,h:rect.h};
          pinchSequence=true;controlTouch=null;input?.cancel();
        }
        if(pinchSequence)canvas.setPointerCapture?.(id);
      }else if(type==='pointermove'){
        if(!fingers.has(id))return;
        fingers.set(id,position);
        if(pinch&&fingers.size>=2){
          const center=pinchGeometry();
          zoom.scale=Math.max(1,Math.min(4,pinch.scale*center.distance/pinch.distance));
          const ratio=zoom.scale/pinch.scale;
          zoom.x=center.x-stage.clientWidth/2+(.5-pinch.u)*pinch.w*ratio;
          zoom.y=center.y-stage.clientHeight/2+(.5-pinch.v)*pinch.h*ratio;
          draw();
        }
      }else{
        if(!fingers.delete(id))return;
        if(fingers.size<2)pinch=null;
      }
      if(pinchSequence){
        if(!fingers.size)pinchSequence=false;
        if(event.cancelable)event.preventDefault();
        event.stopImmediatePropagation();
      }
    },true);
  }
  input=window.PCRPhoneInput.create({canvas,controls,mouse,ready:()=>owner&&tool==='control'&&control.canControl&&control.advancedInput&&capture?.generation===displayedGeneration,busy:()=>!!controlPending,send:sendControl,sendPointer,sendDesktop:send,state:()=>control,point:event=>mouse.point(event),status:message=>{status.textContent=message;},upload:async files=>{const target=shares.find(share=>share.id===watching)?.deviceId,version=epoch;try{await window.PCRPhoneDrop.send(files,target,{status:message=>{status.textContent=message;},active:()=>version===epoch&&window.PCRAuth?.signedIn&&owner});}catch(error){status.textContent=error.message;}}});
  function mark(event,force=false){const p=point(event);if(!p||!(owner?watching:stream||nativeSharing))return;const now=Date.now();if(!force&&now-lastSent<35)return;lastSent=now;const value={type:'mark',tool,points:tool==='pen'&&lastPoint?[lastPoint,p]:[p,p],color:owner?'#66e6bc':'#82b7ff'};lastPoint=p;applyMark(value);send(value);}
  canvas.addEventListener('pointerdown',event=>{
    if(tool==='control'&&window.PCRHoldControl&&!window.PCRHoldControl.can('phone')){event.preventDefault();event.stopImmediatePropagation();return;}
    if(tool!=='control'||control.advancedInput)return;event.preventDefault();event.stopImmediatePropagation();const p=mouse.point(event);if(!p||!control.canControl||controlPending||capture?.generation!==displayedGeneration)return;
    controlTouch={point:p,at:performance.now(),button:event.button,id:event.pointerId};if(!mouse.locked)canvas.setPointerCapture(event.pointerId);
  },true);
  canvas.addEventListener('pointermove',event=>{if(tool==='control'){event.preventDefault();event.stopImmediatePropagation();}},true);
  canvas.addEventListener('pointerup',event=>{
    if(tool!=='control'||control.advancedInput)return;event.preventDefault();event.stopImmediatePropagation();const start=controlTouch;controlTouch=null;const p=mouse.point(event);if(!start||start.id!==event.pointerId||!p)return;
    const elapsed=performance.now()-start.at;
    if(Math.hypot(p.x-start.point.x,p.y-start.point.y)>.015)sendControl({action:'swipe',points:[start.point,p],duration:Math.max(100,Math.min(1500,Math.round(elapsed)))});
    else sendControl({action:start.button===2||elapsed>500?'longpress':'tap',points:[p]});
  },true);
  canvas.addEventListener('contextmenu',event=>{if(tool==='control')event.preventDefault();});canvas.addEventListener('pointercancel',()=>{controlTouch=null;});
  canvas.addEventListener('pointerdown',event=>{if(event.button!==0)return;dragging=true;lastPoint=null;canvas.setPointerCapture(event.pointerId);mark(event,true);});canvas.addEventListener('pointermove',event=>{if(dragging)mark(event);});const end=event=>{if(dragging)mark(event,true);dragging=false;lastPoint=null;};canvas.addEventListener('pointerup',end);canvas.addEventListener('pointercancel',()=>{dragging=false;lastPoint=null;});
  for(const item of dialog.querySelectorAll('[data-tool]'))item.addEventListener('click',()=>{mouse?.release();tool=item.dataset.tool;for(const other of dialog.querySelectorAll('[data-tool]'))other.setAttribute('aria-pressed',String(other===item));controlUI();});
  q('[data-clear]').addEventListener('click',()=>{const value={type:'mark',tool:'clear'};applyMark(value);send(value);});q('[data-share]').addEventListener('click',start);q('[data-stop]').addEventListener('click',()=>stop('You stopped screen sharing.'));q('[data-close]').addEventListener('click',()=>dialog.close());
  function openDialog(viewing){
    owner=viewing;
    dialog.classList.toggle('androidPhoneViewer',owner&&nativeAvailable());
    q('h2').textContent=owner?'Phone control':nativeAvailable()?'PC mouse on phone':'Share your screen';
    q('.guestScreenHint').textContent=owner?(nativeAvailable()?'Choose the sharing phone and request control. After approval, Android Back goes back on that phone.':'Control your phone with the mouse. Right-click to long-press; use the wheel to scroll.'):nativeAvailable()?'Approve Entire screen and accept control on this phone. Press Android Home to use your other apps. Stop sharing from the Elleson Connect notification.':'Choose a screen or window to share.';
    q('.guestScreenSelect').hidden=!owner;q('[data-share]').hidden=owner;
    dialog.showModal();draw();
    if(owner)void connect().then(renderShares).catch(error=>{status.textContent=error.message;});
    else if(nativeAvailable()&&!nativeSharing)void start();
  }
  window.PCRPhoneSharing={
    back(){
      if(!nativeAvailable()||!owner||!dialog.open)return false;
      if(control.canControl)sendControl({action:'back'});
      else if(fullViewer())showViewerMenu(true);
      return true;
    },
    get publishing(){return nativeSharing;}
  };
  button.addEventListener('click',()=>openDialog(!nativeAvailable()&&window.PCRAuth?.role==='owner'));
  phoneControlButton.addEventListener('click',()=>openDialog(true));
  dialog.addEventListener('close',()=>{clearTimeout(reconnectTimer);window.PCRHoldControl?.release();if(!owner){if(!nativeSharing)stop();}else{resumeProofs.delete(watching);send({type:'watch',id:''});watching=null;resetControl();hideFrame();if(nativeAvailable()){owner=false;const previous=socket;socket=null;previous?.close();}}});
  new ResizeObserver(draw).observe(stage);window.addEventListener('pagehide',()=>{stop();socket?.close();});
  function authChanged(){const auth=window.PCRAuth||{},next=auth.signedIn?(auth.role==='owner'?'owner':'guest:'+auth.guestId):'';const identity=JSON.stringify([next,nativeAvailable()]);
    if(identity===account){
      button.hidden=!auth.signedIn||phoneSharingDisabled();
      return;
    }
    account=identity;epoch++;clearTimeout(reconnectTimer);resumeProofs.clear();stop();socket?.close();socket=null;dialog.close();shares=[];watching=null;owner=auth.role==='owner'&&!nativeAvailable();button.hidden=!auth.signedIn||phoneSharingDisabled();
    q('h2').textContent=owner?'Phone control':nativeAvailable()?'PC mouse on phone':'Share your screen';q('.guestScreenHint').textContent=owner?'Control your phone with the mouse. Right-click to long-press; use the wheel to scroll.':nativeAvailable()?'Share your Entire screen, then open Phone control on your PC and approve control. Press Android Home: your PC mouse and keyboard keep working in other phone apps. Stop from the Elleson Connect notification.':'Choose a screen or window to share.';q('.guestScreenSelect').hidden=!owner;q('[data-share]').hidden=owner;
    q('[data-share]').textContent=nativeAvailable()?'Share phone screen':'Share my screen';q('.guestEyebrow').textContent='YOUR DEVICES';
    button.textContent=owner?'Phone control':nativeAvailable()?'PC mouse on phone':'Share my screen';if(owner&&auth.signedIn)void connect().catch(()=>{});
    phoneControlButton.hidden=!auth.signedIn||auth.role!=='owner'||!nativeAvailable();
    if(owner&&auth.signedIn&&new URLSearchParams(location.search).get('phone-control')==='1')button.click();
  }
  window.addEventListener('pcr:auth',authChanged);window.addEventListener('pcr:native-ready',authChanged);authChanged();
})();
