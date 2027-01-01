(function(){
 if(window.__cl14)return;
 const topLevel=window===window.top;
 const state=window.__cl14={ended:false,missing:false,current:null,playUntil:0};
 const strip=s=>(s||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase().trim();
 const frame=()=>Array.from(document.querySelectorAll('iframe[data-cl-target],#player iframe.playerBgx,.player-area iframe,.play iframe,.play-box-iframe iframe,.bd > iframe')).find(n=>n.offsetWidth>120&&n.offsetHeight>70)||Array.from(document.querySelectorAll('iframe')).filter(n=>!n.closest('aside,ins,.ad,.banner')&&n.offsetWidth>120&&n.offsetHeight>70).sort((a,b)=>b.offsetWidth*b.offsetHeight-a.offsetWidth*a.offsetHeight)[0];
 function up(kind){
   if(topLevel){if(kind==='end')state.ended=true;if(kind==='miss')state.missing=true;}
   else parent.postMessage({cine14:kind},'*');
 }
 function forward(kind){
   const f=frame();
   if(f&&f.contentWindow){f.contentWindow.postMessage({cine14:kind},'*');return true;}
   return false;
 }
 function listen(doc){
   if(doc.__clListening)return;doc.__clListening=true;
   doc.addEventListener('ended',e=>{
     const v=e.target;
     if(v.tagName==='VIDEO'&&v.ended&&v.currentTime>0&&!v.loop&&v.offsetWidth>100&&v.offsetHeight>50&&!ad(v)&&!adVideos.has(v))up('end');
   },true);
 }
 state.reframe=()=>(function(){
  const candidates = !window.top || window===window.top ? Array.from(document.querySelectorAll('.bd iframe,video,main iframe,article iframe,iframe')) : Array.from(document.querySelectorAll('.play iframe'));
  let best=null,score=-1;
  for(const n of candidates){
    if(document.querySelector('#player iframe.playerBgx')&&!n.matches('#player iframe.playerBgx'))continue;
    if(document.querySelector('.player-area,.servers-list')&&!n.closest('.player-area'))continue;
    if(n.closest('ins,aside,nav,footer,header,[role="dialog"],.trailer,.banner,.related,.modal')) continue;
    const b=n.getBoundingClientRect(), s=getComputedStyle(n);
    if(b.width<Math.min(145,innerWidth*.45)||b.height<80||s.display==='none'||s.visibility==='hidden') continue;
    const a=(n.matches('.player-area iframe,.bd > iframe,.play-box-iframe iframe,video')?1e8:0)+b.width*b.height;
    if(a>score){score=a;best=n;}
  }
  if(!best)return false;
  let style=document.getElementById('cl-player-layout');
  if(!style){
    style=document.createElement('style');style.id='cl-player-layout';
    style.textContent='html[data-cl-full],body[data-cl-full]{background:black!important;overflow:hidden!important} [data-cl-full]{position:static!important;inset:auto!important;transform:none!important;translate:none!important;scale:none!important;perspective:none!important;filter:none!important;contain:none!important;will-change:auto!important;clip-path:none!important;opacity:1!important;isolation:auto!important;z-index:auto!important;box-sizing:border-box!important;padding:0!important;margin:0!important;border:0!important;width:100%!important;height:100%!important;max-width:none!important;max-height:none!important;min-height:0!important;min-width:0!important;overflow:hidden!important} [data-cl-target]{position:fixed!important;inset:0!important;left:0!important;top:0!important;transform:none!important;margin:0!important;padding:0!important;border:0!important;box-sizing:border-box!important;max-width:none!important;max-height:none!important;min-width:0!important;min-height:0!important;width:100%!important;height:100%!important;object-fit:contain!important;object-position:center!important;display:block!important;z-index:2147483646!important;background:black!important}';
    document.head.appendChild(style);
  }
  for(const n of document.querySelectorAll('[data-cl-target],[data-cl-full]')){n.removeAttribute('data-cl-target');n.removeAttribute('data-cl-full');}
  for(let n=best.parentElement;n;n=n.parentElement)n.setAttribute('data-cl-full','');
  best.setAttribute('data-cl-target','');window.scrollTo(0,0);
  return true;
})();
 listen(document);
 document.addEventListener('click',e=>{
   const a=e.target.closest&&e.target.closest('.card-body li a,.card-body li,[data-episode],.episode-item');
   if(a&&/episodio\s*\d+/i.test(strip(a.textContent))){state.current=a.closest('li')||a; picking=false;setTimeout(()=>{reset();state.start()},350);}
 },true);
 function advance(){
   const list=Array.from(document.querySelectorAll('.card-body li,.episode-item,[data-episode]')).filter(x=>/episodio\s*\d+/.test(strip(x.textContent)));
   const current=state.current||list.find(n=>n.matches('.active,.selected,[aria-current=true]'));
   if(current){
     const same=list.filter(n=>n.parentElement===current.parentElement&&!n.matches('.d-none:not(.d-block)'));
     let i=same.indexOf(current);
     if(i>=0&&same[i+1]){
       let next=same[i+1];state.current=next;
       const back=document.querySelector('.play .btn');
       if(back&&strip(back.textContent)==='voltar'&&back.offsetWidth)back.click();
       setTimeout(()=>{(next.querySelector('a,button')||next).click();state.start();},180);
       return;
     }
     if(i>=0&&i===same.length-1){up('miss');return;}
   }
   const btn=Array.from(document.querySelectorAll('button,[role=button],a')).find(n=>n.offsetWidth&&/^(proximo episodio|next episode)$/.test(strip(n.innerText||n.title))&&!n.matches(':disabled,[aria-disabled=true]'));
   if(btn&&!topLevel){btn.click();state.start();return;}
   if(!forward('next'))up('miss');
 }

 const ad=v=>v.closest('aside,ins,.ad,.trailer,.video-ads,.jw-flag-ads,.vjs-ad-playing,.ad-showing,.ima-ad-container,[data-ad-slot],.preroll,.advertisement,.vast-ad');
 const adVideos=new WeakSet();
 let block=true,enabled=false,done=false,picking=false,started=false,deadline=0,selected=-1,attempted=new Set(),items=[],child=[],last='',childIndex=-1;
 const video=()=>Array.from(document.querySelectorAll('video')).find(v=>v.offsetWidth>100&&v.offsetHeight>50&&!ad(v));
 const send=(obj)=>{const f=frame();if(f&&f.contentWindow)f.contentWindow.postMessage({cine14:'control',...obj},'*')};
 function reset(){deadline=Date.now()+18000;done=false;started=false;selected=-1;items=[];child=[];attempted.clear();last='';}
 function back(){
   const b=Array.from(document.querySelectorAll('.play button')).find(n=>strip(n.textContent)==='voltar');
   if(b)b.click();
 }
 function rank(n){
   const label=strip(n.textContent),q=label.match(/(2160|1440|1080|720|480|360)\s*p?/);
   return (q?Number(q[1]):0)+(/dublado/.test(label)?5:0)-(/camrip|telesync|com anuncios/.test(label)?3000:0);
 }
 function discover(){
   const nodes=Array.from(document.querySelectorAll('#player a.GTTabsLinks,.choose-player button,a.options[href^="#option-"],.servers-list .server:not(.locked):not(.skeleton):not(.disabled):not([aria-disabled=true]),button[data-server],.server-list button')).filter(n=>!n.disabled&&n.textContent.trim()&&!n.closest('ins,aside,.ad')).slice(0,20);
   if(nodes.length)items=nodes;
   return items;
 }
 function publish(){
   const names=items.length?items.map(n=>n.textContent.trim().replace(/\s+/g,' ').slice(0,65)):child;
   state.menu=[items.length?selected:childIndex,names];
   if(!topLevel&&JSON.stringify(state.menu)!==last){last=JSON.stringify(state.menu);parent.postMessage({cine14:'servers',menu:state.menu},'*');}
 }
 function choose(i){
   if(!items[i])return;
   selected=i;attempted.add(i);deadline=Date.now()+18000;done=false;started=false;
   const n=items[i];
   if(n.matches('.choose-player button')&&!n.offsetWidth)back();
   if(n.matches('a.GTTabsLinks,a.options,.servers-list .server'))document.querySelectorAll('[data-cl-target],[data-cl-full]').forEach(x=>{x.removeAttribute('data-cl-target');x.removeAttribute('data-cl-full')});
   if(!n.closest('.GTTabs_curr')&&!n.matches('.selected,.active,[aria-selected=true]'))n.click();
   publish();
   setTimeout(()=>{if(topLevel&&state.reframe)state.reframe();tick()},400);
 }
 function best(){
   const i=items.map((n,i)=>i).filter(i=>!attempted.has(i)).sort((a,b)=>rank(items[b])-rank(items[a]))[0];
   if(i!=null){choose(i);return true}
   return false;
 }
 function signal(kind){
   if(kind==='playing'){done=true;deadline=0;}
   if(kind==='failure'&&items.length&&best())return;
   if(!topLevel)parent.postMessage({cine14:kind},'*');
 }
 document.addEventListener('playing',e=>{
   const v=e.target;if(v.tagName!=='VIDEO')return;
   if(ad(v)){adVideos.add(v);return}
   adVideos.delete(v);if(v===video()){started=true;signal('playing')}
 },true);
 document.addEventListener('error',e=>{if(enabled&&e.target===video()&&!done)signal('failure')},true);
 function command(data){
   if(data.action==='start'){block=!!data.block;if(!enabled)state.start();return}
   if(data.action==='list'&&state.current){picking=true;back();return}
   if(data.action==='select'&&items.length){
     if(Number.isInteger(data.i)&&data.i>=-1&&data.i<items.length){attempted.clear();if(data.i<0)best();else choose(data.i)}
     return;
   }
   const v=video();
   if(data.action==='seek'&&v){if(isFinite(v.duration))v.currentTime=Math.min(v.duration-0.2,v.currentTime+30);return}
   if(data.action==='toggle'&&v){if(v.paused)v.play().catch(()=>{});else v.pause();return}
   send(data);
 }
 state.command=(action,i)=>command({action,i});
 function tick(){
   if(!enabled||document.hidden||!document.body)return;
   if(block){
     if(!document.getElementById('cl16clean')){
       const css=document.createElement('style');css.id='cl16clean';
       css.textContent='.ad-overlay,.ads-overlay,.jw-ad-overlay,.vast-overlay,.ad-banner,ins.adsbygoogle,[data-ad-slot],a[href*="1xbet."],img[src*="1xbet."]{display:none!important}';
       document.head.appendChild(css);
     }
     const skip=document.querySelector('.jw-skip.jw-skippable,.vjs-skip-ads:not([disabled]),.ima-skip-button:not([disabled]),[data-skip-ad]:not([disabled])');
     if(skip&&skip.offsetWidth&&!skip.dataset.clTapped){skip.dataset.clTapped='1';skip.click()}
   }
   if(document.querySelector('video')){
     const ready=Array.from(document.querySelectorAll('button,[role=button],.skip-ad,.skipAd,.skip-button,.vast-skip-button')).find(n=>n.offsetWidth&&n.offsetHeight&&!n.matches(':disabled,.disabled,[aria-disabled=true],[data-cl-tapped]')&&!n.closest('a[href]')&&/^(pular anuncio|pular propaganda|skip ad)$/.test(strip(n.innerText||n.title)));
     if(ready){ready.dataset.clTapped='1';ready.click()}
   }
   if(picking)return;
   if(!topLevel&&!state.current&&!document.querySelector('.play iframe')&&!document.querySelector('.choose-player')){
     const ep=Array.from(document.querySelectorAll('.card-body li a')).find(a=>a.offsetWidth&&/episodio\s*\d+/.test(strip(a.textContent)));
     if(ep){ep.click();return}
   }
   discover();
   if(items.length&&selected<0&&!done)best();
   if(deadline&&Date.now()>deadline&&!done){deadline=0;if(!best())signal('failure')}
   publish();
   const inner=document.querySelector('.play iframe');
   if(inner&&inner.offsetWidth>100&&inner.offsetHeight>60&&!inner.hasAttribute('data-cl-target')&&state.reframe)state.reframe();
   const v=video();
   if(v){
     if(!v.paused&&!v.ended&&v.currentTime>0&&!done)signal('playing');
     if(!started&&!done&&v.paused&&!v.ended&&!v.error&&deadline)v.play().catch(()=>{});
   }else if(frame()){
     const f=frame();
     send({action:'start',block});
     try{
       const doc=f.contentDocument;
       if(doc){
         if(!f.contentWindow.__cl14)listen(doc);
         const media=doc.querySelector('video');
         if(media&&media.offsetWidth>100&&media.offsetHeight>50&&!ad(media)&&!media.error&&!media.ended){
           if(!media.paused&&media.currentTime>0&&!done)signal('playing');
           if(!done&&deadline&&media.paused)media.play().catch(()=>{});
         }
       }
     }catch(ignore){}
   }
 }
 state.start=(filter)=>{
   if(typeof filter==='boolean')block=filter;
   if(!enabled){enabled=true;reset();setInterval(tick,800)}
   tick();
 };
 state.advance=advance;
 window.addEventListener('message',e=>{
   const kind=e.data&&e.data.cine14;
   if(!kind)return;
   if(!topLevel&&e.source===parent){
     if(kind==='next')advance();
     if(kind==='control')command(e.data);
     return;
   }
   const f=frame();
   if(!f||e.source!==f.contentWindow)return;
   if(kind==='end'||kind==='miss')up(kind);
   if(kind==='playing'||kind==='failure')signal(kind);
   if(kind==='servers'&&Array.isArray(e.data.menu)&&Array.isArray(e.data.menu[1])){
     child=e.data.menu[1].slice(0,20).filter(v=>typeof v==='string').map(v=>v.slice(0,65));childIndex=Number(e.data.menu[0])|0;publish();
   }
 });
 state.poll=()=>{
   const f=frame();
   try{if(f&&f.contentDocument&&!f.contentWindow.__cl14)listen(f.contentDocument);}catch(e){}
   const result=state.ended?1:state.missing?2:0;state.ended=false;state.missing=false;return result;
 };
 state.link=()=>{
   if(location.hostname==='allappinc.com'||/^[/][0-9]+[/]?$/.test(location.pathname)){
     const a=Array.from(document.links).find(n=>(n.origin===location.origin||['https://www.anitube.biz','https://anitube.biz'].includes(n.origin))&&/^[/][0-9]+[/]?$/.test(n.pathname)&&n.pathname.split('/').join('')!==location.pathname.split('/').join('')&&!n.matches('.disabled,[aria-disabled=true]')&&(/proximo|navigate_next|next episode/.test(strip(n.textContent+' '+n.title+' '+n.getAttribute('aria-label')))||n.rel==='next'));
     return a?a.href:'';
   }
   if(location.pathname.startsWith('/episodios/online/')){
     const next=Array.from(document.querySelectorAll('.controles a[href],a[rel=next]')).find(n=>n.origin===location.origin&&/^\/episodios\/online\/[^/]+\/?$/.test(n.pathname)&&n.pathname!==location.pathname&&!n.matches('.disabled,[aria-disabled=true]')&&(strip(n.textContent).startsWith('proximo')||n.rel==='next'));
     return next?next.href:'';
   }
   const a=Array.from(document.links).find(n=>n.origin===location.origin&&/^\/episodio\/[^/]+\/?$/.test(n.pathname)&&n.pathname!==location.pathname&&(/proximo episodio|next episode/.test(strip(n.textContent))||n.rel==='next'||n.querySelector('.icon-chevron-right')));
   return a?a.href:'';
 };
})();