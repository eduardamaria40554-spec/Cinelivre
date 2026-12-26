(function(){
    const out=document.createElement('div');
    function add(node,tag,cls,value){
      let n=document.createElement(tag); n.className=cls; n.textContent=(value||'').trim().slice(0,240); node.appendChild(n);return n;
    }
    let count=0;
    for(const a of document.querySelectorAll('a[href]')){
        const href=a.href;
        if(href.length>2400)continue;
        if(/^\/(filme|serie|anime|episodio)\/[^/]+\/?$/i.test(a.pathname)){
            if(count++>=180)break;
            const card=a.closest('article,.result-item,.post,.movie,.item,li')||a;
            const n=add(out,'article','post',''), img=card.querySelector('img'), label=card.querySelector('.entry-title,h2,h3,.title');
            add(n,'h2','entry-title',label?.textContent || a.title || a.textContent.trim() || img?.alt);
            add(n,'span','year',card.querySelector('.year,.date,time')?.textContent);
            if(img){let i=add(n,'img','','');i.dataset.src=(img.dataset.src||img.dataset.lazySrc||img.currentSrc||img.src||'').slice(0,1200);}
            add(n,'a','lnk-blk','').href=href;
        }else if(a.rel==='next'||a.classList.contains('next')||a.classList.contains('page-link')||/^pr[oó]xim[oa]$/i.test(a.innerText.trim())){
            const n=add(out,'a','page-link',a.textContent);n.href=href;if(a.rel==='next')n.rel='next';
        }
    }
    return out.innerHTML.slice(0,520000);
})()
