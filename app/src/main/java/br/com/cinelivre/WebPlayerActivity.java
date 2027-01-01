package br.com.cinelivre;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONTokener;

/** Only trusted, same-site top-level pages are opened in this non-exported activity. */
public final class WebPlayerActivity extends Activity {
    static final String URL="page", NAME="name";
    private static final int DARK=0xff101116, ACCENT=0xffff6177;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private FrameLayout root, content;
    private LinearLayout bar,overlay;
    WebView web;
    boolean tv;
    TextView server,inlineNext;
    private final Runnable conceal=()->{
        if(overlay.hasFocus()&&web!=null)web.requestFocus();
        overlay.setVisibility(View.GONE);
    };
    private void reveal(){
        if(overlay==null||(!wide&&custom==null))return;
        overlay.bringToFront();overlay.setVisibility(View.VISIBLE);
        handler.removeCallbacks(conceal);handler.postDelayed(conceal,5200);
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        boolean result=super.dispatchTouchEvent(e);
        if(e.getActionMasked()==MotionEvent.ACTION_UP)reveal();
        return result;
    }
    private void command(String action,int index){
        if(web!=null)web.evaluateJavascript("window.__cl14&&window.__cl14.command('"+action+"',"+index+")",null);
    }
    private void servers(){
        if(web==null)return;
        web.evaluateJavascript("window.__cl14&&window.__cl14.menu",value->{
            if(web==null||isFinishing())return;
            try{
                org.json.JSONArray data=new org.json.JSONArray(value),names=data.getJSONArray(1);
                if(names.length()==0)throw new Exception();
                String[] labels=new String[Math.min(20,names.length())+1];
                labels[0]="Automático";
                for(int i=1;i<labels.length;i++)labels[i]=names.getString(i-1);
                new AlertDialog.Builder(this).setTitle("Mudar servidor").setSingleChoiceItems(labels,data.optInt(0,-1)+1,(dlg,i)->{
                    dlg.dismiss();hideCustom();command("select",i-1);reveal();
                }).setNegativeButton("Cancelar",null).show();
            }catch(Exception e){
                new AlertDialog.Builder(this).setMessage("O player ainda não informou outras opções. Confira a seleção na página ou tente novamente.").setPositiveButton("Página",(dlg,i)->{hideCustom();wide=false;fullscreen();if(focus)switchMode();}).setNegativeButton("Fechar",null).show();
            }
        });
    }
    private TextView title,mode,info;
    private ProgressBar progress;
    private View custom;
    private WebChromeClient.CustomViewCallback customCallback;
    private boolean focus,wide,failed,userPage;
    TextView nextButton;
    private String episodes;
    private boolean starting,foreground,genreApplied;
    private long lastSkip=-5000;
    private boolean playable(String u){return SiteCatalog.detail(u)&&!SiteCatalog.show(u);}
    private boolean auto(){return getSharedPreferences("library",MODE_PRIVATE).getBoolean("auto",true);}
    private void buttons(String u){
        nextButton.setVisibility(SiteCatalog.series(u)&&!SiteCatalog.show(u)?View.VISIBLE:View.GONE);
        inlineNext.setVisibility(nextButton.getVisibility());
        mode.setText(SiteCatalog.show(u)?"Episódios":focus?"Página":"Coletar");
    }
    private void listEpisodes(){
        web.evaluateJavascript("JSON.stringify(Array.from(document.links).filter(a=>a.origin===location.origin&&((/^[0-9]+$/.test(a.pathname.split('/').filter(Boolean).join('-'))&&/epis[oó]dio *[0-9]|^ *[0-9]+ *$|^ *ep[. ]*[0-9]/i.test(a.textContent+' '+a.title))||a.pathname.startsWith('/episodio/')||a.pathname.startsWith('/episodios/online/'))&&(a.textContent.trim()||a.title)).slice(0,2500).map(a=>[a.href,(a.pathname.match(/-([0-9]+x[0-9]+)-/)?.[1]||'')+'  '+((a.querySelector('h3')||a).textContent.trim()||a.title).slice(0,120)]))",v->{
            if(web==null||isFinishing())return;
            try{
                org.json.JSONArray rows=new org.json.JSONArray((String)new JSONTokener(v).nextValue());
                java.util.LinkedHashMap<String,String> map=new java.util.LinkedHashMap<>();
                for(int i=0;i<rows.length();i++){
                    org.json.JSONArray pair=rows.getJSONArray(i);
                    String url=pair.getString(0);if(SiteCatalog.numeric(url))SiteCatalog.classify(url,false);if(SiteCatalog.episode(url))map.put(url,pair.getString(1));
                }
                if(map.isEmpty()){notifyUser("Selecione o episódio na página.");return;}
                String[] links=map.keySet().toArray(new String[0]);
                new AlertDialog.Builder(this).setTitle("Episódios").setItems(map.values().toArray(new String[0]),(dlg,i)->{starting=true;load(links[i]);}).setNegativeButton("Cancelar",null).show();
            }catch(Exception e){notifyUser("Abra o episódio pela página.");}
        });
    }
    void skip(){
        if(web==null||!SiteCatalog.series(active)||failed)return;
        if(SiteCatalog.show(active)){listEpisodes();return;}
        long now=SystemClock.elapsedRealtime();if(now-lastSkip<1200)return;lastSkip=now;
        if(custom!=null){hideCustom();wide=true;fullscreen();}
        if(SiteCatalog.episode(active)){
            if(followingAnime&&SiteCatalog.numeric(animeNext)){String n=animeNext;SiteCatalog.classify(n,false);starting=true;load(n);return;}
            String old=active;
            web.evaluateJavascript("window.__cl14?window.__cl14.link():''",v->{
                if(web==null||!old.equals(active))return;
                try{
                    String u=(String)new JSONTokener(v).nextValue();
                    if(SiteCatalog.numeric(u))SiteCatalog.classify(u,false);
                    if(SiteCatalog.episode(u)&&SiteCatalog.anime(u)==SiteCatalog.anime(old)&&!u.equals(old)){starting=true;load(u);return;}
                }catch(Exception ignored){}
                notifyUser("Não encontrei outro episódio nesta página.");
            });
        }else web.evaluateJavascript("window.__cl14 && window.__cl14.advance()",null);
    }
    private final Runnable watch=new Runnable(){
        public void run(){
            if(!foreground||web==null)return;
            if(!failed&&SiteCatalog.series(active)&&playable(active)){
                String old=active;
                web.evaluateJavascript("window.__cl14?window.__cl14.poll():0",v->{
                    if(web==null||!foreground||!old.equals(active))return;
                    if("1".equals(v)&&auto())skip();
                    if("2".equals(v))notifyUser("Sem próximo episódio identificado. Confira a temporada no player.");
                });
            }
            handler.postDelayed(this,650);
        }
    };
    private int framing;
    private void fit(){
        if(web==null)return;
        float scale=focus&&framing==1?1.08f:focus&&framing==2?1.18f:1f;
        web.setScaleX(scale);web.setScaleY(scale);
    }
    private void framingMenu(){
        new AlertDialog.Builder(this).setTitle("Enquadramento").setSingleChoiceItems(
            new String[]{"Ajustar à tela","Ampliar 8%","Ampliar 18%"},framing,(dlg,i)->{
                framing=i;dlg.dismiss();fit();
            }).setMessage(null).show();
    }
    private String focusScript,collectScript,start,initialName,active;
    private int navigation;
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView button(String label,Runnable onTap){
        TextView b=new TextView(this);
        b.setText(label);b.setTextSize(14);b.setTypeface(Typeface.DEFAULT_BOLD);b.setTextColor(ACCENT);
        b.setGravity(Gravity.CENTER);b.setPadding(dp(6),0,dp(6),0);b.setMinWidth(dp(46));
        b.setOnClickListener(v->onTap.run());b.setBackgroundResource(android.R.drawable.list_selector_background);
        Remote.focus(b);if(tv)b.setFocusableInTouchMode(true);return b;
    }
    private String read(String file)throws IOException{
        try(InputStream in=getAssets().open(file);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[2048];int n;
            while((n=in.read(buf))>0)out.write(buf,0,n);
            return out.toString(StandardCharsets.UTF_8.name());
        }
    }
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);tv=Device.isTv(this);
        start=getIntent().getStringExtra(URL);initialName=getIntent().getStringExtra(NAME);
        if(!SiteCatalog.owns(start)){finish();return;}
        try{focusScript=read("focus.js");collectScript=read("collect.js");episodes=read("episodes.js");}
        catch(IOException e){finish();return;}
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        root=new FrameLayout(this);root.setBackgroundColor(DARK);root.setFitsSystemWindows(true);
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);root.addView(box,new FrameLayout.LayoutParams(-1,-1));
        bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView close=button("‹",this::finish);close.setTextSize(32);close.setContentDescription("Voltar ao catálogo");
        bar.addView(close,new LinearLayout.LayoutParams(-2,-1));
        title=new TextView(this);title.setTextSize(15);title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setText(initialName);
        bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        nextButton=button("Próximo episódio",this::skip);nextButton.setContentDescription("Próximo episódio");
        inlineNext=button("Próximo episódio",this::skip);bar.addView(inlineNext,new LinearLayout.LayoutParams(-2,-1));
        TextView adjust=button("Ajuste",this::framingMenu);bar.addView(adjust,new LinearLayout.LayoutParams(-2,-1));
        if(tv)bar.addView(button("Cursor",this::cursor),new LinearLayout.LayoutParams(-2,-1));
        mode=button("Página",this::switchMode);bar.addView(mode,new LinearLayout.LayoutParams(-2,-1));
        TextView more=button("⋮",this::options);more.setTextSize(24);more.setContentDescription("Opções de reprodução");
        bar.addView(more,new LinearLayout.LayoutParams(-2,-1));box.addView(bar,new LinearLayout.LayoutParams(-1,dp(50)));
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);
        box.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
        info=button("",()->{if(failed)load(active);else switchMode();});
        info.setTextSize(13);info.setPadding(dp(14),dp(11),dp(14),dp(11));info.setVisibility(View.GONE);box.addView(info,new LinearLayout.LayoutParams(-1,-2));
        content=new FrameLayout(this);box.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        overlay=new LinearLayout(this);overlay.setBackgroundColor(0xdb12141b);overlay.setVisibility(View.GONE);
        server=button("Mudar servidor",this::servers);
        overlay.addView(server,new LinearLayout.LayoutParams(-2,-1));
        overlay.addView(nextButton,new LinearLayout.LayoutParams(-2,-1));
        overlay.addView(button("+30 s",()->command("seek",0)),new LinearLayout.LayoutParams(-2,-1));
        if(tv)overlay.addView(button("Cursor",()->{conceal.run();cursor();}),new LinearLayout.LayoutParams(-2,-1));
        TextView opt=button("⋮",this::options);opt.setTextSize(25);opt.setContentDescription("Mais opções");overlay.addView(opt,new LinearLayout.LayoutParams(-2,-1));
        FrameLayout.LayoutParams op=new FrameLayout.LayoutParams(-2,dp(48),Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        op.topMargin=dp(tv?22:8);root.addView(overlay,op);
        setContentView(root);
        try {web=new WebView(this);}catch(RuntimeException|LinkageError e){
            new AlertDialog.Builder(this).setMessage("TV-02 • O Android não conseguiu iniciar o WebView. Atualize o Android System WebView e reabra o aplicativo.").setOnDismissListener(d->finish()).setPositiveButton("OK",null).show();return;
        }
        content.addView(web,new FrameLayout.LayoutParams(-1,-1));
        web.setBackgroundColor(Color.BLACK);
        try{
        WebSettings s=web.getSettings();
        s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);
        s.setGeolocationEnabled(false);s.setJavaScriptCanOpenWindowsAutomatically(false);s.setSupportMultipleWindows(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setSafeBrowsingEnabled(true);
        s.setUseWideViewPort(false);s.setLoadWithOverviewMode(false);s.setMediaPlaybackRequiresUserGesture(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        web.setDownloadListener((url,agent,disposition,type,length)->notifyUser("Download externo bloqueado."));
        web.setWebChromeClient(new Chrome());web.setWebViewClient(new Pages());
        try{
            if(androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT))
                androidx.webkit.WebViewCompat.addDocumentStartJavaScript(web,episodes,java.util.Collections.singleton("*"));
        }catch(RuntimeException|LinkageError ignored){}
        filterOn=getSharedPreferences("library",MODE_PRIVATE).getBoolean("adFilter",true);
        load(start);
        }catch(RuntimeException|LinkageError err){
            android.util.Log.e("CineLivre","WebView",err);
            new AlertDialog.Builder(this).setMessage("TV-03 • Falha no player. Verifique o Android System WebView da TV.").setPositiveButton("Voltar",null).setOnDismissListener(d->finish()).show();
        }
    }
    private void notifyUser(String m){Toast.makeText(this,m,Toast.LENGTH_SHORT).show();}
    private void load(String url){
        if(!SiteCatalog.owns(url)||web==null)return;
        followingAnime=false;animeNext="";active=url;failed=false;userPage=false;focus=playable(url);buttons(url);fit();info.setVisibility(View.GONE);web.setVisibility(View.VISIBLE);
        title.setText(url.equals(start)?initialName:SiteCatalog.detail(url)?SiteCatalog.label(url):SiteCatalog.brand(url));
        web.getSettings().setMediaPlaybackRequiresUserGesture(!playable(url));wide=focus;fullscreen();web.loadUrl(url);
    }
    private void options(){
        if(web==null)return;
        new AlertDialog.Builder(this).setTitle(SiteCatalog.brand(active)).setItems(new String[]{
            wide?"Sair da tela cheia":"Tela cheia","Recarregar","Abrir página inicial","Voltar ao catálogo",
            (filterOn?"Desativar":"Ativar")+" bloqueio de anúncios • "+blocked.get()+" bloqueios", "Enquadramento", SiteCatalog.series(active)?"Escolher episódio":"Mudar servidor"
        },(d,i)->{
            if(i==0){if(custom!=null){wide=false;hideCustom();}else{wide=!wide;fullscreen();}}
            if(i==5)framingMenu();
            if(i==6){
                if(SiteCatalog.series(active)){if(SiteCatalog.show(start))load(start);else if(SiteCatalog.show(active))listEpisodes();else notifyUser("Abra a série no catálogo para escolher um episódio.");}
                else if(SiteCatalog.series(active)){hideCustom();command("list",0);conceal.run();}
                else servers();
            }
            if(i==1)load(active);
            if(i==2)load(SiteCatalog.anime(active)?SiteCatalog.ANIME:SiteCatalog.HOME);
            if(i==3)finish();
            if(i==4){
                filterOn=!filterOn;
                getSharedPreferences("library",MODE_PRIVATE).edit().putBoolean("adFilter",filterOn).apply();
                notifyUser("Filtro "+(filterOn?"ativado":"desativado")+". Recarregue para aplicar à página inteira.");
            }
        }).show();
    }
    private void fullscreen(){
        boolean full=wide||custom!=null;
        int orientation=tv?0:full?6:-1;
        if(getRequestedOrientation()!=orientation)setRequestedOrientation(orientation);
        if(full){progress.setVisibility(View.GONE);reveal();}else{handler.removeCallbacks(conceal);conceal.run();}
        bar.setVisibility(full?View.GONE:View.VISIBLE);
        root.setFitsSystemWindows(!full);
        if(full)root.setPadding(0,0,0,0);
        WindowManager.LayoutParams lp=getWindow().getAttributes();
        if(Build.VERSION.SDK_INT>=28){lp.layoutInDisplayCutoutMode=full?1:0;getWindow().setAttributes(lp);}
        if(Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller=getWindow().getInsetsController();
            if(controller!=null){
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                if(full)controller.hide(WindowInsets.Type.systemBars());else controller.show(WindowInsets.Type.systemBars());
            }
        }
        root.requestApplyInsets();
        if(web!=null)web.post(()->{if(web!=null){web.requestLayout();fit();if(focus&&custom==null&&!SiteCatalog.numeric(active))locate(navigation,0);}});
        if(Build.VERSION.SDK_INT>=30)return;
        getWindow().getDecorView().setSystemUiVisibility(full?
                View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_STABLE:View.SYSTEM_UI_FLAG_VISIBLE);
    }
    private void hideCustom(){
        if(custom==null)return;
        root.removeView(custom);custom=null;
        WebChromeClient.CustomViewCallback cb=customCallback;customCallback=null;
        if(cb!=null)cb.onCustomViewHidden();
        fullscreen();
    }
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);fullscreen();}
    private void switchMode(){
        if(web==null)return;
        if(failed){load(active);return;}
        if(SiteCatalog.show(active)){listEpisodes();return;}
        if(!SiteCatalog.detail(active)){collect();return;}
        info.setVisibility(View.GONE);navigation++;
        if(focus){
            focus=false;userPage=true;fit();mode.setText("Player");
            web.evaluateJavascript("(function(){document.getElementById('cl-player-layout')?.remove();document.querySelectorAll('[data-cl-target],[data-cl-full]').forEach(n=>{n.removeAttribute('data-cl-full');n.removeAttribute('data-cl-target')});})()",null);
        }else{
            userPage=false;focus=true;fit();mode.setText("Página");locate(navigation,0);
        }
    }
    private void locate(int ticket,int attempt){
        if(ticket!=navigation||web==null||failed||!focus||!SiteCatalog.detail(active)||(!SiteCatalog.owns(web.getUrl())&&!playerStep(web.getUrl())))return;
        web.evaluateJavascript(focusScript,answer->{
            if(ticket!=navigation||web==null||failed||!focus)return;
            if("true".equals(answer)){fit();info.setVisibility(View.GONE);return;}
            if(attempt<16)handler.postDelayed(()->locate(ticket,attempt+1),800);
            else{
                focus=false;wide=false;fullscreen();fit();mode.setText("Player");info.setText("Não localizei o player. Toque aqui para procurar de novo ou use a página abaixo.");info.setVisibility(View.VISIBLE);
            }
        });
    }
    private void collect(){
        if(web==null||!SiteCatalog.owns(web.getUrl()))return;
        final String url=web.getUrl();final int ticket=navigation;
        mode.setEnabled(false);
        web.evaluateJavascript(collectScript,value->{
            mode.setEnabled(true);
            if(ticket!=navigation||web==null)return;
            try{
                Object html=new JSONTokener(value).nextValue();
                if(!(html instanceof String)||((String)html).isEmpty())throw new IOException();
                SourceImporter.Result page=SiteCatalog.parse((String)html,url);
                if(page.entries.length()==0)throw new IOException();
                String data=page.entries.toString();
                if(data.length()>220000){notifyUser("Muitos itens nesta tela. Tente uma pesquisa mais específica.");return;}
                setResult(RESULT_OK,new Intent().putExtra("cards",data).putExtra("next",page.next).putExtra(URL,url));finish();
            }catch(Exception e){notifyUser("Nenhum cartão nesta tela. Vá à lista de filmes ou séries e toque em Coletar.");}
        });
    }
    private void error(String msg){
        failed=true;navigation++;progress.setVisibility(View.GONE);
        web.stopLoading();web.setVisibility(View.INVISIBLE);
        info.setText(msg+"\nToque para tentar novamente.");info.setVisibility(View.VISIBLE);
        if(wide){wide=false;fullscreen();}
    }
    volatile boolean filterOn=true;
    final java.util.concurrent.atomic.AtomicInteger blocked=new java.util.concurrent.atomic.AtomicInteger();
    private boolean followingAnime;
    private String animeNext="";
    private boolean playerStep(String url){
        return followingAnime&&SiteCatalog.numeric(active)&&(SiteCatalog.gate(url)||SiteCatalog.viewer(url));
    }
    private void animeButton(WebView v,String page){
        if(followingAnime||!SiteCatalog.numeric(page)||!page.equals(active)||userPage)return;
        v.evaluateJavascript("(()=>{const a=Array.from(document.querySelectorAll('#player a[href]')).find(x=>/^[/]x2episodio[/]?$/.test(x.pathname));const n=Array.from(document.links).find(x=>/^[/][0-9]+[/]?$/.test(x.pathname)&&/navigate_next|pr[oó]ximo/i.test(x.textContent));return [a?a.href:'',n?n.href:'']})()",value->{
            if(web!=v||followingAnime||!page.equals(active)||userPage||failed)return;
            try{
                org.json.JSONArray links=new org.json.JSONArray(value);
                String dest=links.optString(0),next=links.optString(1);
                if(!SiteCatalog.gate(dest))return;
                animeNext=SiteCatalog.numeric(next)&&!next.equals(page)?next:"";
                followingAnime=true;navigation++;SiteCatalog.classify(page,false);
                v.loadUrl(dest,java.util.Collections.singletonMap("Referer",page));
            }catch(Exception ignored){}
        });
    }
    class Pages extends WebViewClient {
        @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest request){
            if(!filterOn||request.isForMainFrame())return null;
            int rule=AdFilter.rule(request.getUrl().toString(),false);
            if(rule==AdFilter.KEEP)return null;
            boolean tag=rule==AdFilter.EMPTY_VAST;
            blocked.incrementAndGet();
            byte[] body=tag?"<VAST version=\"3.0\"></VAST>".getBytes(StandardCharsets.UTF_8):new byte[0];
            java.util.HashMap<String,String> headers=new java.util.HashMap<>();
            headers.put("Cache-Control","no-store");headers.put("Access-Control-Allow-Origin","*");
            return new WebResourceResponse(tag?"application/xml":"text/plain","UTF-8",tag?200:204,tag?"OK":"No Content",headers,new ByteArrayInputStream(body));
        }
        @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
            String u=r.getUrl().toString();
            if(r.isForMainFrame())return !SiteCatalog.owns(u)&&!playerStep(u);
            String scheme=r.getUrl().getScheme();
            return !("https".equalsIgnoreCase(scheme)||"about:blank".equals(u)||"blob".equalsIgnoreCase(scheme));
        }
        @Override public void onPageStarted(WebView v,String url,Bitmap icon){
            if(playerStep(url)){
                navigation++;focus=wide=true;userPage=false;info.setVisibility(View.GONE);
                v.getSettings().setMediaPlaybackRequiresUserGesture(false);fullscreen();return;
            }
            if(!SiteCatalog.owns(url)){v.stopLoading();return;}
            followingAnime=false;animeNext="";
            navigation++;active=url;failed=false;userPage=false;focus=playable(url);buttons(url);fit();
            wide=focus;v.getSettings().setMediaPlaybackRequiresUserGesture(!focus);fullscreen();mode.setEnabled(true);info.setVisibility(View.GONE);
            title.setText(url.equals(start)?initialName:focus?SiteCatalog.label(url):SiteCatalog.brand(url));
            progress.setVisibility(wide?View.GONE:View.VISIBLE);progress.setProgress(0);
        }
        private void layoutPage(WebView v){
            String current=playerStep(v.getUrl())?active:v.getUrl();
            if(web==null||failed||!playable(current)||userPage||SiteCatalog.gate(v.getUrl()))return;
            active=current;focus=true;mode.setText("Página");locate(++navigation,0);
            v.evaluateJavascript(episodes,null);
            v.evaluateJavascript("window.__cl14&&window.__cl14.start("+filterOn+")",null);
        }
        @Override public void onPageCommitVisible(WebView v,String url){ if(SiteCatalog.numeric(url))animeButton(v,url);else layoutPage(v); }
        @Override public void onPageFinished(WebView v,String url){
            if(web==null||failed)return;
            if(playerStep(v.getUrl())){progress.setVisibility(View.GONE);layoutPage(v);return;}
            if(followingAnime||!SiteCatalog.owns(v.getUrl()))return;
            animeButton(v,v.getUrl());
            progress.setVisibility(View.GONE);
            if(filterOn)v.evaluateJavascript("(function(){if(document.getElementById('cl-clean'))return;let s=document.createElement('style');s.id='cl-clean';s.textContent='ins.adsbygoogle,iframe[id^=google_ads_iframe],.ad-banner,.ad-overlay,.ads-overlay,[data-ad-slot]{display:none!important;pointer-events:none!important}';document.head.appendChild(s);})()",null);
            active=v.getUrl();
            String genre=getIntent().getStringExtra("genre");
            if(!genreApplied&&genre!=null&&active.equals(start)&&!SiteCatalog.anime(active)){
                genreApplied=true;
                v.evaluateJavascript("(()=>{let s=document.querySelector('select[data-vb-filter=genre]');if(!s)return false;s.value="+org.json.JSONObject.quote(genre)+";if(!s.value)return false;s.dispatchEvent(new Event('change',{bubbles:true}));s.scrollIntoView({block:'start'});return true})()",ok->{
                    if("true".equals(ok))notifyUser("Filtro aplicado. Toque em Coletar após carregar os títulos.");
                    else notifyUser("Gênero indisponível nesta seção.");
                });
            }
            if(SiteCatalog.numeric(active)&&!userPage){
                final String page=active;
                v.evaluateJavascript("(()=>{let links=[...document.links].filter(a=>a.origin===location.origin&&/^[/][0-9]+[/]?$/.test(a.pathname));return /todos os epis[oó]dios|lista de epis[oó]dios/i.test(document.title)||(links.filter(a=>/epis[oó]dio *[0-9]/i.test(a.textContent)).length>=2&&!document.querySelector('#player,video')&&!links.some(a=>/navigate_next|pr[oó]ximo/i.test(a.textContent)))})()",ans->{
                    if(web==null||followingAnime||!page.equals(active)||userPage)return;
                    boolean list="true".equals(ans);SiteCatalog.classify(page,list);
                    focus=wide=!list;buttons(page);fullscreen();
                    if(list){navigation++;userPage=true;listEpisodes();}else layoutPage(v);
                });return;
            }
            if(playable(active)&&!userPage){
                v.evaluateJavascript(episodes,null);
                starting=false;v.evaluateJavascript("window.__cl14&&window.__cl14.start("+filterOn+")",null);reveal();
            }
            if(SiteCatalog.show(active)){focus=false;buttons(active);if(!userPage){userPage=true;listEpisodes();}}
            layoutPage(v);
        }
        @Override public void onReceivedError(WebView v,WebResourceRequest request,WebResourceError error){
            if(request.isForMainFrame()&&web!=null)error("Falha ao abrir o site ("+error.getErrorCode()+"). Verifique a conexão e tente novamente.");
        }
        @Override public void onReceivedHttpError(WebView v,WebResourceRequest request,WebResourceResponse response){
            if(request.isForMainFrame()&&web!=null){
                if(response.getStatusCode()==403||response.getStatusCode()==503){
                    info.setText("O site retornou HTTP "+response.getStatusCode()+". Confira a página ou volte ao catálogo.");
                    info.setVisibility(View.VISIBLE);focus=false;userPage=true;wide=false;fullscreen();mode.setText(SiteCatalog.detail(active)?"Player":"Coletar");
                }else error("O site retornou HTTP "+response.getStatusCode()+".");
            }
        }
        @Override public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail detail){
            if(web!=null){web=null;content.removeView(v);v.destroy();}
            notifyUser("O WebView encerrou o player. Abra o título novamente.");finish();return true;
        }
    }
    private final class Chrome extends WebChromeClient {
        @Override public void onProgressChanged(WebView v,int n){progress.setProgress(n);if(n>=100)progress.setVisibility(View.GONE);}
        @Override public void onShowCustomView(View v,CustomViewCallback cb){
            if(custom!=null){cb.onCustomViewHidden();return;}
            custom=v;customCallback=cb;v.setBackgroundColor(Color.BLACK);
            root.addView(v,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));fullscreen();
        }
        @Override public void onHideCustomView(){hideCustom();}
        @Override public void onPermissionRequest(PermissionRequest request){request.deny();}
        @Override public boolean onCreateWindow(WebView v,boolean dialog,boolean gesture,Message msg){return false;}
        @Override public boolean onJsAlert(WebView v,String url,String message,JsResult r){r.cancel();return true;}
        @Override public boolean onJsConfirm(WebView v,String url,String message,JsResult r){r.cancel();return true;}
        @Override public boolean onJsPrompt(WebView v,String url,String m,String val,JsPromptResult r){r.cancel();return true;}
    }
    private View pointer;
    private float cx,cy;
    void cursor(){
        if(web==null)return;
        if(pointer!=null){content.removeView(pointer);pointer=null;web.requestFocus();return;}
        web.requestFocus();
        pointer=new View(this);
        android.graphics.drawable.GradientDrawable dot=new android.graphics.drawable.GradientDrawable();
        dot.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        dot.setColor(0x99ff335d);dot.setStroke(dp(2),Color.WHITE);
        pointer.setBackground(dot);pointer.setElevation(dp(12));
        content.addView(pointer,new FrameLayout.LayoutParams(dp(18),dp(18)));
        cx=content.getWidth()/2f;cy=content.getHeight()/2f;movePointer(0,0);
        notifyUser("Setas movem o cursor. OK seleciona. Voltar sai do cursor.");
    }
    private void movePointer(int dx,int dy){
        if(pointer==null||web==null)return;
        if(cy+dy>content.getHeight()||cy+dy<0)web.scrollBy(0,dy*3);
        cx=Math.max(1,Math.min(content.getWidth()-1,cx+dx));
        cy=Math.max(1,Math.min(content.getHeight()-1,cy+dy));
        pointer.setX(cx-dp(9));pointer.setY(cy-dp(9));
    }
    private void tapAt(long start,int action,float x,float y){
        MotionEvent m=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,x,y,0);
        m.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        try{dispatchTouchEvent(m);}finally{m.recycle();}
    }
    private void pointClick(){
        if(web==null||pointer==null)return;
        int[] at=new int[2];content.getLocationInWindow(at);
        float x=at[0]+cx,y=at[1]+cy;
        if(web.getWidth()<1||web.getHeight()<1)return;
        float nx=0.5f+(cx/web.getWidth()-0.5f)/web.getScaleX();
        float ny=0.5f+(cy/web.getHeight()-0.5f)/web.getScaleY();
        String url=active;
        // Only toggle a bare video under the pointer. Real player controls receive the Android touch.
        String script="(function(){try{let w=window,x="+nx+"*innerWidth,y="+ny+"*innerHeight;"+
                "for(let i=0;i<5;i++){let n=w.document.elementFromPoint(x,y);if(!n)return false;"+
                "let r=n.getBoundingClientRect();if(n.tagName==='IFRAME'){x-=r.left+n.clientLeft;y-=r.top+n.clientTop;w=n.contentWindow;continue;}"+
                "if(n.tagName!=='VIDEO'||r.width<100||r.height<50||(n.controls&&y>r.bottom-60))return false;"+
                "if(n.paused){n.play().catch(()=>{});}else{n.pause();}return true;}}catch(e){}return false;})()";
        web.evaluateJavascript(script,handled->{
            if(web==null||"true".equals(handled)||!url.equals(active))return;
            long now=SystemClock.uptimeMillis();
            tapAt(now,MotionEvent.ACTION_DOWN,x,y);
            handler.postDelayed(()->{if(web!=null)tapAt(now,MotionEvent.ACTION_UP,x,y);},95);
        });
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        int k=e.getKeyCode();
        if(pointer!=null&&web!=null&&custom==null&&((k>=19&&k<=23)||k==KeyEvent.KEYCODE_ENTER)){
            if(e.getAction()==KeyEvent.ACTION_DOWN){
                int step=dp(e.getRepeatCount()>4?23:8);
                if(k==KeyEvent.KEYCODE_DPAD_CENTER||k==KeyEvent.KEYCODE_ENTER){if(e.getRepeatCount()==0)pointClick();}
                else movePointer(k==21?-step:k==22?step:0,k==19?-step:k==20?step:0);
            }
            return true;
        }
        if(tv&&web!=null&&(wide||custom!=null)&&pointer==null){
            if(overlay.hasFocus()&&e.getAction()==KeyEvent.ACTION_DOWN)reveal();
            if(k==KeyEvent.KEYCODE_DPAD_UP||k==KeyEvent.KEYCODE_MENU){
                if(e.getAction()==KeyEvent.ACTION_DOWN){reveal();(nextButton.getVisibility()==View.VISIBLE?nextButton:server).requestFocus();}
                return true;
            }
            if(k==KeyEvent.KEYCODE_DPAD_DOWN&&overlay.hasFocus()){conceal.run();return true;}
            if((k==23||k==66||k==85)&&!overlay.hasFocus()&&custom==null){
                if(e.getAction()==KeyEvent.ACTION_UP)command("toggle",0);
                return true;
            }
        }
        if(tv&&custom==null&&pointer==null&&web!=null&&!wide&&bar.getVisibility()==View.VISIBLE){
            if(k==KeyEvent.KEYCODE_DPAD_UP&&web.hasFocus()&&web.getScrollY()==0){
                if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0)
                    (inlineNext.getVisibility()==View.VISIBLE?inlineNext:mode).requestFocus();
                return true;
            }
            if(k==KeyEvent.KEYCODE_DPAD_DOWN&&bar.hasFocus()){
                if(e.getAction()==KeyEvent.ACTION_DOWN)web.requestFocus();
                return true;
            }
            if((k==KeyEvent.KEYCODE_DPAD_CENTER||k==KeyEvent.KEYCODE_ENTER)&&inlineNext.hasFocus()){
                if(e.getAction()==KeyEvent.ACTION_UP)inlineNext.performClick();
                return true;
            }
        }
        if(tv&&k==KeyEvent.KEYCODE_MEDIA_NEXT&&SiteCatalog.series(active)){
            if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0)skip();return true;
        }
        return super.dispatchKeyEvent(e);
    }
    @Override public boolean onKeyDown(int code,KeyEvent e){
        if(code==KeyEvent.KEYCODE_MEDIA_NEXT&&SiteCatalog.series(active)){if(e.getRepeatCount()==0)skip();return true;}
        if(code==KeyEvent.KEYCODE_MENU){if(wide){wide=false;fullscreen();}else options();return true;}
        if(tv&&code==KeyEvent.KEYCODE_DPAD_UP&&web!=null&&web.hasFocus()&&!wide&&custom==null&&web.getScrollY()==0){
            (inlineNext.getVisibility()==View.VISIBLE?inlineNext:mode).requestFocus();return true;
        }
        return super.onKeyDown(code,e);
    }
    @Override public void onBackPressed(){
        if(custom!=null)hideCustom();
        else if(pointer!=null)cursor();
        else if(wide){wide=false;fullscreen();}
        else if(SiteCatalog.show(start)&&SiteCatalog.episode(active))load(start);
        else if(web!=null&&web.canGoBack()&&!SiteCatalog.detail(start))web.goBack();
        else finish();
    }
    @Override protected void onPause(){foreground=false;handler.removeCallbacks(watch);if(web!=null)web.onPause();super.onPause();}
    @Override protected void onResume(){super.onResume();if(web!=null){web.onResume();foreground=true;handler.post(watch);}}
    @Override protected void onDestroy(){
        navigation++;handler.removeCallbacksAndMessages(null);hideCustom();
        if(web!=null){WebView v=web;web=null;v.stopLoading();v.setWebChromeClient(null);v.setWebViewClient(new WebViewClient());content.removeView(v);v.destroy();}
        super.onDestroy();
    }
}
