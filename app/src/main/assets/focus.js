(function(){
    const nodes = document.querySelectorAll('.bd > iframe, main iframe, article iframe, .bd iframe, video, iframe');
    let best = null, score = -1;
    for(const node of nodes){
        if(node.closest('ins,aside,nav,footer,header,[role="dialog"],.trailer,.banner,.related,.modal')) continue;
        const box = node.getBoundingClientRect(), cs = getComputedStyle(node);
        if(box.width < Math.min(190,innerWidth*0.55) || box.height < 145 ||
           cs.visibility === 'hidden' || cs.display === 'none' || box.width < 1) continue;
        const area = box.width * box.height * (node.matches('.bd > iframe,video')?3:1);
        if(area > score){ score=area; best=node; }
    }
    if(!best) return false;
    let style=document.getElementById('cl-player-layout');
    if(!style){
      style=document.createElement('style');
      style.id='cl-player-layout';
      style.textContent='html,body{margin:0!important;padding:0!important;overflow:hidden!important;background:#08090d!important} [data-cl-full]:not(body):not(html){transform:none!important;filter:none!important;perspective:none!important;contain:none!important;overflow:visible!important;opacity:1!important} [data-cl-target]{position:fixed!important;top:0!important;left:0!important;margin:0!important;padding:0!important;display:block!important;visibility:visible!important;z-index:2147483646!important;width:100vw!important;max-width:none!important;height:100vh!important;min-height:0!important;max-height:none!important;border:none!important;background:#08090d!important}';
      document.head.appendChild(style);
    }
    for(const n of document.querySelectorAll('[data-cl-target],[data-cl-full]')){n.removeAttribute('data-cl-target');n.removeAttribute('data-cl-full');}
    for(let parent=best.parentElement;parent;parent=parent.parentElement)parent.setAttribute('data-cl-full','');
    best.setAttribute('data-cl-target','');
    return true;
})()
