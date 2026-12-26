(function(){
 if(window.__cl14)return;
 const topLevel=window===window.top;
 const state=window.__cl14={ended:false,missing:false,current:null,playUntil:0};
 const strip=s=>(s||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase().trim();
 const frame=()=>document.querySelector('iframe[data-cl-target]')||Array.from(document.querySelectorAll('iframe')).filter(n=>n.offsetWidth>120&&n.offsetHeight>70).sort((a,b)=>b.offsetWidth*b.offsetHeight-a.offsetWidth*a.offsetHeight)[0];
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
     if(v.tagName==='VIDEO'&&v.ended&&v.currentTime>0&&!v.loop&&v.offsetWidth>100&&v.offsetHeight>50&&!v.closest('aside,ins,.ad,.trailer'))up('end');
   },true);
 }
 listen(document);
 document.addEventListener('click',e=>{
   const a=e.target.closest&&e.target.closest('.card-body li a,.card-body li,[data-episode],.episode-item');
   if(a&&/episodio\s*\d+/i.test(strip(a.textContent)))state.current=a.closest('li')||a;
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
 state.start=()=>{
   state.playUntil=Date.now()+10000;
   let tries=0;
   function attempt(){
      const v=Array.from(document.querySelectorAll('video')).find(n=>n.offsetWidth>100&&n.offsetHeight>50&&!n.closest('ins,aside,.ad,.trailer'));
      if(v){if(v.paused&&!v.ended)v.play().catch(()=>{});if(!v.paused)return;}
      else if(forward('play')&&tries>3)return;
      if(++tries<12)setTimeout(attempt,650);
   }attempt();
 };
 state.advance=advance;
 window.addEventListener('message',e=>{
   const kind=e.data&&e.data.cine14;
   if(!kind)return;
   if(!topLevel&&e.source===parent){if(kind==='next')advance();if(kind==='play'&&Date.now()>state.playUntil)state.start();return;}
   const f=frame();
   if(f&&e.source===f.contentWindow&&(kind==='end'||kind==='miss'))up(kind);
 });
 state.poll=()=>{
   const f=frame();
   try{if(f&&f.contentDocument&&!f.contentWindow.__cl14)listen(f.contentDocument);}catch(e){}
   const result=state.ended?1:state.missing?2:0;state.ended=false;state.missing=false;return result;
 };
 state.link=()=>{
   const a=Array.from(document.links).find(n=>n.origin===location.origin&&/^\/episodio\/[^/]+\/?$/.test(n.pathname)&&n.pathname!==location.pathname&&(/proximo episodio|next episode/.test(strip(n.textContent))||n.rel==='next'||n.querySelector('.icon-chevron-right')));
   return a?a.href:'';
 };
})();