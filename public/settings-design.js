'use strict';
(() => {
 function mount(){
  const page=document.getElementById('workspaceSettings');if(!page||page.dataset.settingsTabs==='true')return false;
  const nav=page.querySelector('.settingsSectionNav'),groups=[...page.querySelectorAll('[data-settings-section]')];if(page.dataset.organized!=='true'||!nav||groups.length!==4)return false;
  page.dataset.settingsTabs='true';page.classList.add('settingsRedesigned');
  const intro=page.querySelector('.workspaceSettingsIntro'),banner=document.createElement('section');banner.className='suiteSettingsBanner';banner.innerHTML='<div><strong>Preferences &amp; Settings</strong><p>Connection, controls, visual effects and account privacy.</p><span>Device preferences</span></div><label>Search settings<input type="search" placeholder="Find a setting…" aria-label="Search settings"></label>';intro.after(banner);intro.hidden=true;
  const layout=document.createElement('div');layout.className='suiteSettingsLayout';const content=document.createElement('div');content.className='suiteSettingsContent';layout.append(nav,content);for(const group of groups)content.append(group);banner.after(layout);
  const definitions={connection:['Connection & devices','Your PC, devices and sync','◉'],controls:['Controls','Mouse, keyboard and shortcuts','⌘'],appearance:['Appearance','Effects and home layout','✦'],privacy:['Privacy & security','Sign-in and account settings','◇']};
  function adoptCards(){for(const card of page.querySelectorAll(':scope > .workspaceSettingsCard,:scope > .settingsQuietButton')){const section=card.matches('.accountPreferences,.sessionAdmin,.biometricSettings,.clipboardSharingSettings')?'privacy':card.matches('.companionSettings,.settingsQuietButton')?'controls':card.matches('.remoteTransparencySettings,.appearanceSettings')?'appearance':'connection';page.querySelector('[data-settings-section="'+section+'"] .settingsGroupContent').append(card);}}
  adoptCards();new MutationObserver(adoptCards).observe(page,{childList:true});
  function collapseCards(){for(const group of groups)for(const card of group.querySelector('.settingsGroupContent').children){if(card.dataset.settingsAccordion==='true')continue;const heading=card.querySelector('h3,h4');if(!heading)continue;card.dataset.settingsAccordion='true';const details=document.createElement('details'),summary=document.createElement('summary'),body=document.createElement('div');details.dataset.settingsCollapse='';body.className='settingsCollapseBody';summary.append(heading);for(const node of [...card.childNodes])body.append(node);details.append(summary,body);card.append(details);}}
  collapseCards();new MutationObserver(collapseCards).observe(content,{childList:true,subtree:true});
  let selected='connection';const search=banner.querySelector('input');
  function show(section){selected=section;const query=search.value.trim().toLocaleLowerCase();let count=0;
   for(const group of groups){let matches=0;for(const card of group.querySelector('.settingsGroupContent').children){const text=(card.textContent+' '+[...card.querySelectorAll('input,select,button')].map(node=>node.getAttribute('aria-label')||node.getAttribute('placeholder')||'').join(' ')).toLocaleLowerCase();const hit=!query||text.includes(query);card.classList.toggle('settingsFiltered',!hit);if(query&&hit){const details=card.querySelector('[data-settings-collapse]');if(details)details.open=true;}if(hit)matches++;}group.hidden=query?!matches:group.dataset.settingsSection!==section;if(!group.hidden)count+=matches;}
   for(const button of nav.querySelectorAll('button')){if(button.dataset.section===selected)button.setAttribute('aria-current','location');else button.removeAttribute('aria-current');}
   empty.hidden=!query||count>0;if(!query&&page.open)window.dispatchEvent(new CustomEvent('pcr:settings-category',{detail:{section}}));
  }
  const empty=document.createElement('p');empty.className='suiteSettingsEmpty';empty.hidden=true;empty.textContent='No matching settings. Try connection, pointer, keyboard or updates.';content.append(empty);
  for(const button of nav.querySelectorAll('button')){const section=button.dataset.section,[label,detail,glyph]=definitions[section];button.innerHTML='<span class="suiteSettingsGlyph" aria-hidden="true">'+glyph+'</span><span><strong>'+label+'</strong><small>'+detail+'</small></span><b aria-hidden="true">›</b>';button.setAttribute('aria-label',label);button.onclick=()=>{search.value='';show(section);page.scrollTop=0;};}

  const back=document.createElement('button');back.className='hubSettingsBack';back.type='button';back.textContent='‹ All settings';nav.before(back);
  function directory(){search.value='';page.classList.remove('hubDetail','hubSearching');show(selected);page.scrollTop=0;}
  back.onclick=directory;
  const shortcuts=document.createElement('div');shortcuts.className='hubShortcuts';
  const title=document.createElement('h3');title.textContent='Quick settings';shortcuts.append(title);
  for(const [label,selector] of [['Screen & trackpad','[data-settings-section=controls] .workspaceSettingsCard'],['Clipboard sharing','.clipboardSharingSettings'],['Connected devices','.sharedSync'],['Connection health','.connectionHealth']]){
    const b=document.createElement('button');b.type='button';b.textContent=label;
    const find=()=>content.querySelector(selector);
    const check=()=>{const c=find();b.hidden=!c||c.hidden||c.classList.contains('hide')};
    b.onclick=()=>{
      const card=find();if(!card||card.hidden)return;
      const group=card.closest('[data-settings-section]');
      nav.querySelector('[data-section="'+group.dataset.settingsSection+'"]')?.click();
      const details=card.querySelector('details');if(details)details.open=true;
      requestAnimationFrame(()=>card.scrollIntoView({block:'start'}));
    };
    shortcuts.append(b);check();window.addEventListener('pcr:page',check);window.addEventListener('pcr:auth',check);
  }
  nav.after(shortcuts);
  search.placeholder='Search settings';
  nav.addEventListener('click',e=>{if(e.target.closest('[data-section]')){page.classList.remove('hubSearching');page.classList.add('hubDetail');}});
  search.addEventListener('input',()=>{page.classList.remove('hubDetail');page.classList.toggle('hubSearching',!!search.value.trim())});
  search.addEventListener('keydown',e=>{if(e.key==='Escape')page.classList.remove('hubSearching')});
  page.addEventListener('close',()=>page.classList.remove('hubDetail','hubSearching'));
  let scheduled=false;new MutationObserver(()=>{if(scheduled)return;scheduled=true;queueMicrotask(()=>{scheduled=false;const current=nav.querySelector('[aria-current="location"]')?.dataset.section;if(current&&current!==selected){search.value='';show(current);}});}).observe(nav,{attributes:true,subtree:true,attributeFilter:['aria-current']});
  search.oninput=()=>show(selected);search.onkeydown=event=>{if(event.key==='Escape'){search.value='';show(selected);}};page.addEventListener('close',()=>{search.value='';show(selected);});show(selected);return true;
 }
 function start(){if(mount())return;const page=document.getElementById('workspaceSettings');if(!page)return;const observer=new MutationObserver(()=>{if(mount())observer.disconnect();});observer.observe(page,{childList:true,subtree:true,attributes:true,attributeFilter:['data-organized']});}
 if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',start,{once:true});else start();
})();
