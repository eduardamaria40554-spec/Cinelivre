(function(){
  const candidates = Array.from(document.querySelectorAll('.bd iframe,video,main iframe,article iframe,iframe'));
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
})()