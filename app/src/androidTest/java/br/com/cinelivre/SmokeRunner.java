package br.com.cinelivre;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.webkit.WebView;
import android.widget.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.json.JSONArray;

/** A controlled iframe fixture is used for media. No third-party title is played by the test. */
public final class SmokeRunner extends Instrumentation {
    private static final String CLIP="GkXfo59ChoEBQveBAULygQRC84EIQoKEd2VibUKHgQJChYECGFOAZwEAAAAAAAeQEU2bdLpNu4tTq4QVSalmU6yBoU27i1OrhBZUrmtTrIHWTbuMU6uEElTDZ1OsggEjTbuMU6uEHFO7a1Osggd67AEAAAAAAABZAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAVSalmsCrXsYMPQkBNgIxMYXZmNjEuNy4xMDNXQYxMYXZmNjEuNy4xMDNEiYhAp3AAAAAAABZUrmvIrgEAAAAAAAA/14EBc8WIobUnoLYS4pWcgQAitZyDdW5kiIEAhoVWX1ZQOIOBASPjg4QE95DV4JCwgaC6gWCagQJVsIRVuYEBElTDZ/tzc59jwIBnyJlFo4dFTkNPREVSRIeMTGF2ZjYxLjcuMTAzc3PWY8CLY8WIobUnoLYS4pVnyKFFo4dFTkNPREVSRIeUTGF2YzYxLjE5LjEwMSBsaWJ2cHhnyKFFo4hEVVJBVElPTkSHkzAwOjAwOjAzLjAwMDAwMDAwMAAfQ7Z1RdHngQCjQY6BAACAsBQAnQEqoABgAABHCIWFiIWEiAICAp01C/gP5PfwHoDnr8B/E38AecZ0F7jftB75v4D+QH8B0AX4D+Lf8B9gH8AeoB/gP5AfwHhA///0/+kB///oV/wHeAf6z/AfwB8AH/gfwH2Af4CI8vJBv1opfmk7xApgujZDSaIDlzEvzMJxspKmePBkGWwdHl3+hn0qXu2YJvBGsCGDSPFJ+eNh9yIxOo1bUb6shfD69XOcAP7/8Pl3/7OmLlI4BT3jMupm1smbwMUBn0ozeEAAHxkDNMgEWAkTLXzc54Fab9j7dSVgv8X/uFTaDjkvmZdW/DY8RnFf8GwQpEnx9hSHNYj7LIZMCx/pQxESCXj8hdcfv34LOlx35MCONjtD9gqq+4nfR9kKjZAAFcPACQIHAABEpJg8TI1PSOLqUDBcLA9THp8whQ6OvsDqJwAPcEwAAM8gPIlSKMftPlYF0KxiMqKnM5RKop2nPtO7LF2+AktylQuAM/7gDvJPYqRHKMKaUyETvF/cB+Qbna94AKOggQBTADECAAEQEAAYABkAL/QAHaB3w0pwACT6AARkwACjooEApwBxAgABEBAAGAAZAC8n6B1/3ZTgYwUAACT6AARkwACjooEA+gBxAgABEBAAGAAZAC8n6B1/3ZTgYwUAACT6AARkwACjooEBTQBxAgABEBAAGAAZAC8n6B1/3ZTgYwUAACT6AARkwACjooEBoQBxAgABEBAAGAAZAC8n6B1/3ZTgYwUAACT6AARkwACjooEB9ABxAgABEBAAGAAZAC8n6B1/3ZTgYwUAACT6AARkwACjoYECRwBRAgABEBAUYABkALyfoHX/dlOBjBQAJPoABGTAAKOigQKbAHECAAEQEAAYABkALxAYHX/dleBjRQAAJPoABGTAAKOigQLuAHECAAEQEAAYABkALxAYHX/dleBjRQAAJPoABGTAAKOigQNBAHECAAEQEAAYABkALxAYHX/dleBjRQAAJPoABGTAAKOigQOVAHECAAEQEAAYABkALxAYHX/dleBjRQAAJPoABGTAAKOigQPoAHECAAEQEAAYABkALxAYHX/dleBjRQAAJPoABGTAAKOigQQ7AHECAAEQEAAYABkALxAYHX/dleBjRQAAJPoABGTAAKOigQSPAHECAAEQEAAYABkALxAYHX/dleBjRQAAJPoABGTAAKOigQTiAHECAAEQEAAYABkALxAYHX/dleBjRQAAJPoABGTAAKOigQU1AHECAAEQEAAYABkALxAYHX/dleBjRQAAJPoABGTAAKOigQWJAHECAAEQEAAYABkALxAYHX/dleBjRQAAJPoABGTAAKOhgQXcAFECAAEQEBRgAGQAvEBgdf92V4GNFAAk+gAEZMAAo5iBBi8AEQIAARAQABgAGFgv9AAIgIEAAACjmIEGgwARAgABEBAAGAAYWC/0AAiAgQAAAKOYgQbWABECAAEQEAAYABhYL/QACICBAAAAo5iBBykAEQIAARAQABgAGFgv9AAIgIEAAACjmIEHfQARAgABEBAAGAAYWC/0AAiAgQAAAKOYgQfQABECAAEQEAAYABhYL/QACICBAAAAo5iBCCMAEQIAARAQABgAGFgv9AAIgIEAAACjmIEIdwARAgABEBAAGAAYWC/0AAiAgQAAAKOYgQjKABECAAEQEAAYABhYL/QACICBAAAAo5iBCR0AEQIAARAQABgAGFgv9AAIgIEAAACjl4EJcQDxAQABEBAUYABhYL/QACICBAAAo5iBCcQAEQIAARAQABgAGFgv9AAIgIEAAACjmIEKFwARAgABEBAAGAAYWC/0AAiAgQAAAKOYgQprABECAAEQEAAYABhYL/QACICBAAAAo5iBCr4AEQIAARAQABgAGFgv9AAIgIEAAACjmIELEQARAgABEBAAGAAYWC/0AAiAgQAAAKOYgQtlABECAAEQEAAYABhYL/QACICBAAAAHFO7a5G7j7OBALeK94EB8YIBo/CBAw==";
    @Override public void onCreate(Bundle arguments){super.onCreate(arguments);start();}
    private String evaluate(WebView web,String expression)throws Exception{
        CountDownLatch latch=new CountDownLatch(1);AtomicReference<String> result=new AtomicReference<>();
        runOnMainSync(()->web.evaluateJavascript(expression,v->{result.set(v);latch.countDown();}));
        if(!latch.await(6,TimeUnit.SECONDS))throw new Exception("WebView did not answer");
        return result.get();
    }
    private boolean eventually(WebView web,String expression,int seconds)throws Exception{
        long end=SystemClock.elapsedRealtime()+1000L*seconds;
        do {if("true".equals(evaluate(web,expression)))return true;SystemClock.sleep(260);}
        while(SystemClock.elapsedRealtime()<end);
        return false;
    }
    private GridView findGrid(View v){
        if(v instanceof GridView)return (GridView)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){
            GridView candidate=findGrid(g.getChildAt(i));if(candidate!=null)return candidate;
        }}return null;
    }
    private String diagnostics(View v){
        if(v.getVisibility()!=View.VISIBLE)return "";
        if(v instanceof TextView){String label=((TextView)v).getText().toString();return label.length()>30?label:"";}
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++){String x=diagnostics(group.getChildAt(i));if(!x.isEmpty())return x;}
        }
        return "";
    }
    private void tap(WebView web){
        int[] loc=new int[4];runOnMainSync(()->{web.getLocationOnScreen(loc);loc[2]=web.getWidth();loc[3]=web.getHeight();});
        float x=loc[0]+loc[2]*.5f,y=loc[1]+loc[3]*.5f;
        long t=SystemClock.uptimeMillis();
        sendPointerSync(MotionEvent.obtain(t,t,MotionEvent.ACTION_DOWN,x,y,0));SystemClock.sleep(75);
        sendPointerSync(MotionEvent.obtain(t,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,x,y,0));
    }
    void stage(String name){Bundle b=new Bundle();b.putString("stage",name);sendStatus(1,b);}
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            stage("catalog");MainActivity home=(MainActivity)startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            waitForIdleSync();
            final AtomicInteger count=new AtomicInteger();
            final AtomicReference<MainActivity.Item> movie=new AtomicReference<>();
            for(int k=0;k<12;k++){
                runOnMainSync(()->{
                    GridView g=findGrid(home.getWindow().getDecorView());
                    if(g==null)return;
                    count.set(g.getCount());
                    if(g.getCount()>0)movie.set((MainActivity.Item)g.getItemAtPosition(0));
                });
                if(count.get()>0)break;
                SystemClock.sleep(450);
            }
            result.putInt("live_cards",count.get());
            if(movie.get()!=null&&!SiteCatalog.detail(movie.get().url))throw new Exception("No site card");
            if(count.get()==0){
                runOnMainSync(()->result.putString("network_status",diagnostics(home.getWindow().getDecorView())));
                SourceImporter.Result fixture=SiteCatalog.parse("<article><h2>Exemplo</h2><a href='/filmes/online/assistir-teste-online/'></a></article>",SiteCatalog.HOME);
                runOnMainSync(()->{home.ticket++;home.applyPage(fixture,false);});waitForIdleSync();
            }
            runOnMainSync(()->home.ticket++);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            runOnMainSync(()->{
                try{
                    if(home.genreButton.getWidth()<1||home.yearButton.getWidth()<1)throw new Exception("Missing filter controls");
                    String data="<article><h2>Um</h2><span class='year'>2024</span><a href='/filmes/online/um/'></a></article><article><h2>Dois</h2><span class='year'>2026</span><a href='/series/online/dois/'></a></article>";
                    SourceImporter.Result demo=SiteCatalog.parse(data,SiteCatalog.MOVIES);
                    home.baseSection="Filmes";home.genre=1;home.year="2024";home.applyPage(demo,false);
                    if(home.grid.getCount()!=1||!((MainActivity.Item)home.grid.getItemAtPosition(0)).title.equals("Um"))throw new Exception("Film filter");
                    home.baseSection="Séries";home.year="2026";home.render();
                    if(home.grid.getCount()!=1||!((MainActivity.Item)home.grid.getItemAtPosition(0)).title.equals("Dois"))throw new Exception("TV filter");
                    home.year="2024";home.render();
                    if(home.grid.getCount()!=0)throw new Exception("Year filter");
                    home.firstCard();
                    if(home.grid.getAdapter().getItemId(0)!=AdapterView.INVALID_ROW_ID)throw new Exception("Empty grid selection");
                    if(home.recovery)throw new Exception("TV startup exception");
                    result.putString("empty","EMPTY_OK");
                    home.baseSection="Filmes";home.year="";home.genre=0;
                    home.applyPage(SiteCatalog.parse("<a class='block' href='/filmes/online/demo-101/'><div class='info'><h3>Os Vingadores</h3><p>2012</p></div></a>",SiteCatalog.MOVIES),false);
                    home.applyPage(SiteCatalog.parse("<a class='block' href='/filmes/online/demo-102/'><div class='info'><h3>Vingadores: Ultimato</h3></div></a>",SiteCatalog.MOVIES),false);
                    home.applyPage(demo,false);home.setQuery("vingadores");home.localResults("vingadores");
                    boolean original=false,endgame=false;
                    for(int n=0;n<home.grid.getCount();n++){
                        MainActivity.Item hit=(MainActivity.Item)home.grid.getItemAtPosition(n);
                        if(!SiteCatalog.match(hit.title,"vingadores")||SiteCatalog.series(hit.url))throw new Exception("Unrelated search result");
                        original|=hit.title.equals("Os Vingadores");
                        endgame|=hit.title.equals("Vingadores: Ultimato");
                    }
                    result.putInt("matches",home.grid.getCount());
                    if(!original||!endgame)throw new Exception("Missing expected title in "+home.grid.getCount()+" hits");
                    result.putString("search","VINGADORES_OK");
                    home.baseSection="Animes";home.setQuery("zatch");home.lastQuery="zatch";
                    StringBuilder cards=new StringBuilder();
                    for(int n=1;n<=20;n++)cards.append("<a href='/").append(890000+n).append("'>Zatch Bell").append(n%2==0?" Dublado":"").append(" – Episódio ").append(n).append(" – Exemplo</a>");
                    home.applyPage(SiteCatalog.parse(cards.toString(),SiteCatalog.ANIME),false);
                    if(home.grid.getCount()!=1)throw new Exception("Grouped anime count "+home.grid.getCount());
                    MainActivity.Item group=(MainActivity.Item)home.grid.getItemAtPosition(0);
                    if(!group.title.equals("Zatch Bell")||group.parts.size()!=20)throw new Exception("Group title or size "+group.title);
                    result.putString("group","20_TO_1_OK");
                    home.setQuery("");home.lastQuery="";
                }catch(Throwable e){failure.set(e);}
            });
            if(failure.get()!=null)throw failure.get();
            result.putString("filters","FILTERS_OK");
            final String page=movie.get()==null?SiteCatalog.HOME:movie.get().url;
            stage("open");WebPlayerActivity screen=(WebPlayerActivity)startActivitySync(new Intent(getTargetContext(),WebPlayerActivity.class)
                    .putExtra("page",page).putExtra("name","Teste").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            WebView web=screen.web;
            if(web==null)throw new Exception("WebView unavailable");
            if(movie.get()!=null){
                boolean actual=eventually(web,"!!document.querySelector('iframe[data-cl-target],video[data-cl-target]')",15);
                result.putBoolean("live_embedded_player",actual);
                result.putString("page_status",evaluate(web,"[document.readyState,document.querySelectorAll('iframe').length,document.querySelectorAll('.bd > iframe').length,!!document.querySelector('.bd>iframe[data-cl-target]')]"));
            }
            stage("fixture");runOnMainSync(()->web.stopLoading());
            SystemClock.sleep(450);
            int before=screen.blocked.get();
            String fixture="<html><head><meta name='viewport' content='width=device-width, initial-scale=1'></head><body>"+
                "<img src='https://ads.example.test/banner.png'><script>fetch('https://player.example.test/vast.xml').then(r=>r.text()).then(x=>document.body.dataset.vast=x.includes('VAST')?'ok':'bad')</script><div class='bd' style='margin:24px;padding:16px;transform:translate(8px,16px);max-width:75%;overflow:hidden'><p>Amostra local</p><iframe allowfullscreen style='width:100%;height:400px' "+
                "srcdoc=\"<body style='margin:0;background:black'><video muted loop playsinline style='width:100vw;height:100vh' onclick='this.play()' src='data:video/webm;base64,"+CLIP+"'></video></body>\"></iframe></div></body></html>";
            runOnMainSync(()->{
                web.stopLoading();
                String url=SiteCatalog.HOME+"filmes/online/assistir-teste-online/";
                web.setWebViewClient(screen.new Pages(){
                    @Override public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view,android.webkit.WebResourceRequest request){
                        if(url.equals(request.getUrl().toString()))return new android.webkit.WebResourceResponse("text/html","UTF-8",new java.io.ByteArrayInputStream(fixture.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                        return super.shouldInterceptRequest(view,request);
                    }
                });
                web.loadUrl(url);
            });
            String probe="document.querySelector('iframe[data-cl-target]')?.contentDocument?.querySelector('video')";
            if(!eventually(web,"!!("+probe+")",12))throw new Exception("No focused fixture player: "+evaluate(web,"[document.readyState, location.pathname, document.querySelectorAll('iframe').length, !!document.querySelector('[data-cl-target]'), !!document.querySelector('iframe')?.contentDocument, document.querySelector('iframe')?.getBoundingClientRect()?.width]"));
            if(!eventually(web,"("+probe+")?.readyState>=1",10))throw new Exception("Video metadata failed");
            String fits="(function(){var r=document.querySelector('iframe').getBoundingClientRect();return Math.abs(r.x)<2&&Math.abs(r.y)<2&&Math.abs(r.width-innerWidth)<2&&Math.abs(r.height-innerHeight)<2;})()";
            if(!eventually(web,fits,4))throw new Exception("Frame does not fit "+evaluate(web,"[document.querySelector('iframe').getBoundingClientRect(),innerWidth,innerHeight]"));
            result.putString("frame","FIT_OK");
            if(!eventually(web,"document.body.dataset.vast==='ok'",5)||screen.blocked.get()-before<2)throw new Exception("Ad filter failed");
            result.putString("adFilter","BLOCK_OK");
            SystemClock.sleep(650);

            if(!eventually(web,"("+probe+")?.currentTime>0.1 && !("+probe+").paused",8))
                throw new Exception("No progress on fixture "+evaluate(web,"[("+probe+").readyState,("+probe+").error?.code,("+probe+").paused,document.hidden,window.__cl14?.menu,document.querySelector('iframe')?.contentWindow?.__cl14?.menu,location.pathname]"));
            result.putString("media","PLAYBACK_OK");
            if(screen.getRequestedOrientation()!=(home.tv?0:6))throw new Exception("Auto orientation");
            if(!eventually(web,"innerWidth>innerHeight && "+fits,10))throw new Exception("Landscape fit failed");
            result.putString("landscape","FIT_OK");
            result.putBoolean("television",home.tv);
            evaluate(web,"document.body.insertAdjacentHTML('beforeend',\"<div class='choose-player'><button>720p</button><button>1080p</button></div>\");document.querySelectorAll('.choose-player button').forEach(b=>b.onclick=()=>document.title=b.textContent);window.__cl14.command('select',-1)");
            if(!eventually(web,"window.__cl14.menu[1].length===2",5))throw new Exception("Server options missing");
            evaluate(web,"window.__cl14.command('select',-1)");
            if(!eventually(web,"document.title==='1080p'",3))throw new Exception("Auto rank");
            evaluate(web,"window.__cl14.command('select',0)");
            if(!eventually(web,"document.title==='720p'",3))throw new Exception("Override");
            result.putString("servers","AUTO_MANUAL_OK");
            stage("anime");String viewer="https://allappinc.com/episodio/?view=controlled";String first=SiteCatalog.ANIME+"870001";
            String second=SiteCatalog.ANIME+"870002";
            String third=SiteCatalog.ANIME+"870003";
            runOnMainSync(()->{
                web.setWebViewClient(screen.new Pages(){
                    @Override public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view,android.webkit.WebResourceRequest request){
                        String u=request.getUrl().toString();
                        if(u.equals(first)||SiteCatalog.gate(u)||u.equals(viewer)||u.equals(second)||u.equals(third)){
                            String link=u.equals(first)?second:u.equals(second)?third:"";
                            String body=fixture.replace("muted loop","muted").replace("</body></html>",(link.isEmpty()?"":"<a href='"+link+"'>Próximo navigate_next</a>")+"</body></html>");
                            if(u.equals(first))body="<div id='player'><a href='/x2episodio/?id=local'>Abrir vídeo</a></div><a href='"+second+"'>Próximo navigate_next</a>";
                            if(SiteCatalog.gate(u))body="<script>location.replace('"+viewer+"')</script>";
                            if(u.equals(viewer))body=fixture.replace("class='bd'","id='player'").replace("<iframe allowfullscreen","<iframe class='playerBgx' allowfullscreen");
                            return new android.webkit.WebResourceResponse("text/html","UTF-8",new java.io.ByteArrayInputStream(body.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                        }
                        return super.shouldInterceptRequest(view,request);
                    }
                });
                web.loadUrl(first);
            });
            if(!eventually(web,"location.href==='"+viewer+"'&&("+probe+")?.currentTime>0.1&&!!window.__cl14",18))throw new Exception("No episode 1");
            SystemClock.sleep(900);
            if(home.tv){
                runOnMainSync(()->web.requestFocus());waitForIdleSync();
                sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_UP);waitForIdleSync();
                AtomicBoolean focused=new AtomicBoolean();
                runOnMainSync(()->focused.set(screen.nextButton.hasFocus()));
                if(!focused.get())throw new Exception("TV focus unavailable");
                result.putString("focus","UP_OK");sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER);
            }
            else runOnMainSync(()->screen.nextButton.performClick());
            if(!eventually(web,"location.href==='"+second+"'&&!!("+probe+")",9))throw new Exception("Next button failed "+evaluate(web,"[location.href,window.__cl14?.link()]"));
            result.putString("manual","NEXT_OK");
            if(!eventually(web,"location.href==='"+third+"'",18))throw new Exception("Auto next failed "+evaluate(web,"[location.href,("+probe+")?.currentTime,("+probe+")?.ended,("+probe+")?.paused]"));
            result.putString("automatic","AUTO_OK");
            stage("series");String show=SiteCatalog.HOME+"episodios/online/demo-1x1-dublado-101/";
            String next=SiteCatalog.HOME+"episodios/online/demo-1x2-dublado-102/";
            String last=SiteCatalog.HOME+"episodios/online/demo-1x3-dublado-103/";
            runOnMainSync(()->{
                web.setWebViewClient(screen.new Pages(){
                    @Override public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view,android.webkit.WebResourceRequest request){
                        String u=request.getUrl().toString();
                        if(u.equals(show)||u.equals(next)||u.equals(last)){
                            String link=u.equals(show)?next:u.equals(next)?last:"";
                            String body=fixture.replace("class='bd'","class='player-area'").replace("</body></html>","<div class='controles'><a href='"+link+"'> PRÓXIMO </a></div><div class='servers-list'><div class='server locked'>Indisponível</div><div class='server'>Teste</div></div></body></html>");
                            if(u.equals(next))body=body.replace("muted loop","muted");
                            return new android.webkit.WebResourceResponse("text/html","UTF-8",new java.io.ByteArrayInputStream(body.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                        }
                        return super.shouldInterceptRequest(view,request);
                    }
                });web.loadUrl(show);
            });
            if(!eventually(web,"location.href==='"+show+"'&&!!document.querySelector('[data-cl-target]')&&window.__cl14.menu[1].length===1&&window.__cl14.link()==='"+next+"'",12))throw new Exception("Pobreflix player missing");
            SystemClock.sleep(1500);runOnMainSync(()->screen.nextButton.performClick());
            if(!eventually(web,"location.href==='"+next+"'",7))throw new Exception("Pobreflix next button failed");
            if(!eventually(web,"location.href==='"+last+"'",18))throw new Exception("Pobreflix auto failed");
            result.putString("series","POBREFLIX_NEXT_AUTO_OK");
            runOnMainSync(screen::finish);waitForIdleSync();
            result.putString("summary","CINELIVRE_SMOKE_OK");
            finish(Activity.RESULT_OK,result);
        }catch(Throwable t){
            result.putString("error",android.util.Log.getStackTraceString(t));
            finish(Activity.RESULT_CANCELED,result);
        }
    }
}
