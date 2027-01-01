package br.com.cinelivre;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import android.text.*;
import android.view.inputmethod.*;
import java.util.concurrent.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    final int BG=0xff101116, PANEL=0xff20222c, FG=0xfff8f8fc, MUTED=0xffa6a8b6, RED=0xffff6177;
    SharedPreferences prefs; final ArrayList<Item> items=new ArrayList<>();
    LinearLayout root; EditText search; String filter="Início"; VideoView video; Item playing;
    boolean ready=false; int resumeAt=0; boolean completed=false;
    final Handler handler=new Handler(Looper.getMainLooper());
    final Runnable checkpoint=new Runnable(){public void run(){savePosition();handler.postDelayed(this,3000);}};
    static class Item {
        ArrayList<Item> parts;
        Item original;
        String title,kind,url,description,series,credit,poster,year; int season,episode;
        Item(JSONObject j){poster=SiteCatalog.safeCover(SiteCatalog.HOME,j.optString("poster"));year=j.optString("year");title=j.optString("title");kind=j.optString("kind","Filme");url=j.optString("url");description=j.optString("description");series=j.optString("series");credit=j.optString("credit");season=j.optInt("season",1);episode=j.optInt("episode",1);}
        JSONObject json()throws JSONException{
            return new JSONObject().put("title",title).put("url",url).put("kind",kind).put("series",series)
                .put("season",season).put("episode",episode).put("description",description).put("credit",credit)
                .put("poster",poster).put("year",year);
        }
        String label(){return kind.equals("Série")&&!series.trim().isEmpty()?series+" · T"+season+" E"+episode+" · "+title:title;}
    }
    boolean recovery;
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        tv=Device.isTv(this);posters=new Posters(tv);
        if(tv)setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        prefs=getSharedPreferences("library",MODE_PRIVATE);
        if(!tv){load();home();openCatalog(SiteCatalog.HOME,"Início");handler.postDelayed(checkpoint,3000);return;}
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        LinearLayout splash=vertical();splash.setBackgroundColor(BG);splash.setGravity(Gravity.CENTER);
        splash.addView(text("CineLivre TV",32,FG,true));gap(splash,12);splash.addView(text("Abrindo catálogo…",17,RED,false));
        setContentView(splash);
        splash.post(()->{
            if(isDestroyed()||isFinishing())return;
            try{
                load();home();
                handler.postDelayed(checkpoint,3000);
                root.post(()->{
                    if(isDestroyed()||isFinishing()||recovery||ticket!=0||!online)return;
                    try{openCatalog(SiteCatalog.HOME,"Início");}
                    catch(RuntimeException|LinkageError e){recover(e);}
                });
            }catch(RuntimeException|LinkageError e){recover(e);}
        });
    }
    @Override public void onTrimMemory(int level){super.onTrimMemory(level);if(level>=10)posters.trim();}
    private void recover(Throwable failure){
        android.util.Log.e("CineLivre","TV startup",failure);
        recovery=true;ticket++;
        LinearLayout box=vertical();box.setGravity(Gravity.CENTER);box.setBackgroundColor(BG);
        box.addView(text("CineLivre TV 2.0",26,FG,true));gap(box,10);
        box.addView(text("O catálogo não iniciou. Você pode abrir uma fonte diretamente.",16,FG,false));
        box.addView(text("TV-01 • "+failure.getClass().getSimpleName()+" • Android "+Build.VERSION.RELEASE,15,MUTED,false));
        gap(box,14);
        Button retry=button("Tentar novamente",this::recreate);box.addView(retry);
        box.addView(button("Pobreflix",()->openWeb(SiteCatalog.HOME,"Pobreflix")));
        box.addView(button("Anitube",()->openWeb(SiteCatalog.ANIME,"Anitube")));
        setContentView(box);retry.requestFocus();
    }
    int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+.5f);}
    GradientDrawable rounded(int color,int rad){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(rad));return d;}
    TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    Button button(String s,Runnable f){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(FG);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(PANEL));b.setOnClickListener(v->f.run());return b;}
    void gap(LinearLayout l,int h){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    void addText(LinearLayout l,String s,int size,int color,boolean bold){l.addView(text(s,size,color,bold));}
    boolean valid(String url){try{URI u=new URI(url);return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null;}catch(Exception e){return false;}}
    void load(){try{String raw=prefs.getString("catalog",null);if(raw==null){raw="["+
        "{\"title\":\"Big Buck Bunny\",\"url\":\"https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4\",\"description\":\"Um coelho gentil enfrenta uma turma de animais travessos.\",\"credit\":\"© 2008 Blender Foundation · CC BY 3.0\"},"+
        "{\"title\":\"Sintel\",\"url\":\"https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4\",\"description\":\"Uma jovem aventureira parte em busca de um dragão.\",\"credit\":\"© Blender Foundation · CC BY 3.0\"},"+
        "{\"title\":\"Elephants Dream\",\"url\":\"https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4\",\"description\":\"Dois personagens exploram um universo mecânico surreal.\",\"credit\":\"© 2006 Blender Foundation / Netherlands Media Art Institute · CC BY\"}]";}
        JSONArray a=new JSONArray(raw);for(int i=0;i<a.length();i++){Item m=new Item(a.getJSONObject(i));if(valid(m.url))items.add(m);}}catch(Exception e){Toast.makeText(this,"Catálogo inválido",Toast.LENGTH_LONG).show();}}
    void persist(){writeItems("catalog",items);}
    String key(Item m){return m.url;}
    boolean favorite(Item m){return prefs.getBoolean("fav:"+key(m),false);}
    int position(Item m){return prefs.getInt("pos:"+key(m),0);}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private final ArrayList<Item> current=new ArrayList<>(), visible=new ArrayList<>();
    private final LinkedHashMap<String,TextView> tabs=new LinkedHashMap<>();
    private final ExecutorService net=Executors.newFixedThreadPool(2);
    private Posters posters;
    boolean tv;
    private final Cards adapter=new Cards();
    GridView grid;
    TextView message,more,tryAgain,source,openSite,section;
    private LinearLayout notice;
    private ProgressBar loading;
    private boolean online=true,quiet=false,busy=false;
    volatile int ticket=0;
    String pageUrl=SiteCatalog.HOME,moreUrl="",retryUrl="",lastQuery="",baseSection="Início";
    private final Runnable sendSearch=()->submitSearch();
    private static final int SITE=80;
    static final String LIBRARY="Minha lista";

    void writeItems(String name,Collection<Item> values){
        try{
            JSONArray a=new JSONArray();for(Item m:values)a.put(m.json());
            prefs.edit().putString(name,a.toString()).apply();
        }catch(JSONException e){toast("Não foi possível salvar a lista.");}
    }
    ArrayList<Item> decode(JSONArray arr){
        ArrayList<Item> out=new ArrayList<>();
        for(int i=0;i<arr.length();i++){
            JSONObject o=arr.optJSONObject(i); if(o==null)continue;
            Item m=new Item(o);if(valid(m.url)&&!m.title.trim().isEmpty())out.add(m);
        }
        return out;
    }
    ArrayList<Item> readItems(String name){
        try{return decode(new JSONArray(prefs.getString(name,"[]")));}catch(Exception ignored){return new ArrayList<>();}
    }
    void remember(Item m){
        if(!SiteCatalog.detail(m.url))return;
        ArrayList<Item> recent=readItems("recent");
        recent.removeIf(x->x.url.equals(m.url));recent.add(0,m);
        while(recent.size()>260)recent.remove(recent.size()-1);
        writeItems("recent",recent);
    }
    void toggle(Item m){
        boolean star=!favorite(m);prefs.edit().putBoolean("fav:"+key(m),star).apply();
        if(SiteCatalog.detail(m.url)){
            ArrayList<Item> favorites=readItems("stars");favorites.removeIf(x->x.url.equals(m.url));
            if(star)favorites.add(0,m.original==null?m:m.original);
            writeItems("stars",favorites);
        }
        if(filter.equals("Favoritos"))refreshLocal();else adapter.notifyDataSetChanged();
    }
    TextView action(String label,int color,Runnable run){
        TextView v=text(label,14,color,true);v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(43));v.setPadding(dp(12),0,dp(12),0);
        v.setBackground(rounded(PANEL,11));v.setClickable(true);v.setFocusable(true);
        v.setOnClickListener(x->run.run());Remote.focus(v);return v;
    }
    LinearLayout topGroup,filterGroup;
    void arrangeHeader(){
        if(topGroup==null)return;
        android.content.res.Configuration cfg=getResources().getConfiguration();
        boolean side=cfg.screenWidthDp>=630&&cfg.screenHeightDp<540;
        for(LinearLayout group:new LinearLayout[]{topGroup,filterGroup}){
            group.setOrientation(side?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
            group.setGravity(Gravity.CENTER_VERTICAL);
            boolean first=group==topGroup;
            for(int i=0;i<2;i++){
                View v=group.getChildAt(i);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(side?0:-1,dp(first?(i==0?53:44):40),side?(first?(i==0?0.85f:1.15f):1f):0);
                if(i==1){if(side)lp.leftMargin=dp(8);else lp.topMargin=dp(6);}
                v.setLayoutParams(lp);
            }
        }
        topGroup.requestLayout();filterGroup.requestLayout();
    }
    @Override public void onConfigurationChanged(android.content.res.Configuration cfg){
        super.onConfigurationChanged(cfg);arrangeHeader();
    }
    void home(){
        root=vertical();root.setBackgroundColor(BG);root.setFitsSystemWindows(true);
        LinearLayout panel=vertical();panel.setPadding(dp(tv?35:15),dp(tv?15:5),dp(tv?35:15),tv?dp(15):0);
        root.addView(panel,new LinearLayout.LayoutParams(-1,-1));setContentView(root);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo=new ImageView(this);logo.setContentDescription(tv?"CineLivre TV":"CineLivre Celular");logo.setImageResource(R.drawable.brand);
        top.addView(logo,new LinearLayout.LayoutParams(dp(37),dp(37)));
        TextView name=text("CineLivre",23,FG,true);name.setLetterSpacing(-.04f);name.setPadding(dp(7),0,0,0);
        top.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        source=action("+ Fonte",RED,this::sources);top.addView(source);
        topGroup=vertical();panel.addView(topGroup,new LinearLayout.LayoutParams(-1,-2));topGroup.addView(top);
        search=new EditText(this);search.setHint("Buscar filmes e séries no site");search.setHintTextColor(MUTED);search.setTextColor(FG);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);search.setSingleLine(true);search.setTextSize(16);
        search.setPadding(dp(15),0,dp(12),0);search.setBackground(rounded(PANEL,14));
        android.graphics.drawable.Drawable glass=getDrawable(android.R.drawable.ic_menu_search);
        if(glass!=null){glass.setTint(MUTED);glass.setBounds(0,0,dp(23),dp(23));search.setCompoundDrawables(glass,null,null,null);search.setCompoundDrawablePadding(dp(9));}
        topGroup.addView(search);gap(panel,8);
        search.setOnEditorActionListener((v,action,e)->{
            if(action==EditorInfo.IME_ACTION_SEARCH||(e!=null&&e.getKeyCode()==KeyEvent.KEYCODE_ENTER)){
                handler.removeCallbacks(sendSearch);submitSearch();hideKeyboard();return true;
            }return false;
        });
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){
                if(quiet)return;handler.removeCallbacks(sendSearch);
                if(!online){render();return;}
                handler.postDelayed(sendSearch,s.length()==0?0:600);
            }
            public void afterTextChanged(Editable s){}
        });
        LinearLayout row=new LinearLayout(this);
        for(String tab:new String[]{"Início","Filmes","Séries","Animes","Salvos"}){
            TextView t=action(tab,FG,()->select(tab));t.setPadding(0,0,0,0);t.setSingleLine();t.setTextSize(tv?16:13);tabs.put(tab,t);
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,-1,1);params.setMarginEnd(dp(4));row.addView(t,params);
        }
        filterGroup=vertical();panel.addView(filterGroup,new LinearLayout.LayoutParams(-1,-2));filterGroup.addView(row);
        filters=new LinearLayout(this);
        genreButton=action("Gêneros ▾",FG,this::pickGenre);
        yearButton=action("Ano ▾",FG,this::pickYear);
        TextView reset=action("Limpar",RED,()->{genre=0;year="";openCatalog(address(baseSection),baseSection);});
        for(TextView v:new TextView[]{genreButton,yearButton,reset}){
            v.setSingleLine();v.setEllipsize(TextUtils.TruncateAt.END);v.setPadding(dp(5),0,dp(5),0);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,v==genreButton?2f:1f);lp.setMarginEnd(dp(4));filters.addView(v,lp);
        }
        filterGroup.addView(filters);arrangeHeader();
        LinearLayout meta=new LinearLayout(this);meta.setGravity(Gravity.CENTER_VERTICAL);
        section=text("Pobreflix",15,FG,true);section.setSingleLine();section.setEllipsize(TextUtils.TruncateAt.END);
        meta.addView(section,new LinearLayout.LayoutParams(0,-2,1));
        TextView refresh=action("Atualizar",RED,this::refresh);refresh.setBackgroundColor(BG);
        refresh.setPadding(dp(8),0,0,0);meta.addView(refresh);panel.addView(meta,new LinearLayout.LayoutParams(-1,dp(39)));
        loading=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);loading.setIndeterminate(true);
        panel.addView(loading,new LinearLayout.LayoutParams(-1,dp(3)));
        notice=vertical();notice.setPadding(dp(10),dp(9),dp(10),dp(9));notice.setBackground(rounded(PANEL,14));
        message=text("",14,FG,false);message.setPadding(dp(4),0,dp(4),dp(4));notice.addView(message);
        LinearLayout controls=new LinearLayout(this);
        tryAgain=action("Tentar de novo",RED,()->loadPage(retryUrl,false));
        openSite=action("Abrir site",FG,()->openWeb(pageUrl,SiteCatalog.brand(pageUrl)));
        controls.addView(tryAgain);controls.addView(openSite);notice.addView(controls);
        notice.setVisibility(View.GONE);panel.addView(notice);
        grid=new GridView(this);grid.setNumColumns(GridView.AUTO_FIT);
        grid.setColumnWidth(dp(tv?158:142));grid.setHorizontalSpacing(dp(12));grid.setVerticalSpacing(dp(16));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);grid.setVerticalScrollBarEnabled(false);
        grid.setClipToPadding(false);grid.setPadding(0,dp(6),0,dp(12));grid.setAdapter(adapter);
        grid.setOnScrollListener(new AbsListView.OnScrollListener(){
            public void onScrollStateChanged(AbsListView v,int state){if(state==SCROLL_STATE_TOUCH_SCROLL)hideKeyboard();}
            public void onScroll(AbsListView v,int first,int count,int total){if(more!=null)showMore(first+count>=total-2);}
        });
        panel.addView(grid,new LinearLayout.LayoutParams(-1,0,1));
        more=action("Carregar mais",RED,()->{if(!busy&&!moreUrl.isEmpty())loadPage(moreUrl,true);});
        more.setVisibility(View.GONE);panel.addView(more,new LinearLayout.LayoutParams(-1,dp(44)));
        panel.setFocusableInTouchMode(true);if(tv){panel.setFocusable(false);search.setFocusableInTouchMode(false);tabs.get("Início").setFocusableInTouchMode(true);tabs.get("Início").requestFocus();
            grid.setSelector(Remote.ring(this));grid.setDrawSelectorOnTop(true);
            grid.setOnItemClickListener((a,v,i,k)->v.performClick());
            grid.setOnItemLongClickListener((a,v,i,k)->v.performLongClick());
        }else panel.requestFocus();
    }
    void showMore(boolean nearEnd){more.setVisibility(nearEnd&&online&&!busy&&!moreUrl.isEmpty()?View.VISIBLE:View.GONE);}
    void hideKeyboard(){
        if(search==null||recovery)return;
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);
        search.clearFocus();
    }
    void setQuery(String s){handler.removeCallbacks(sendSearch);quiet=true;search.setText(s);quiet=false;}
    boolean animeTab(){return "Animes".equals(baseSection);}
    String[] categories(){return animeTab()?Anime.names:Genres.names;}
    int genre;
    String year="";
    LinearLayout filters;
    TextView genreButton,yearButton;
    void pickGenre(){
        hideKeyboard();
        new AlertDialog.Builder(this).setTitle("Gênero").setSingleChoiceItems(categories(),genre,(dialog,i)->{
            dialog.dismiss();genre=i;openCatalog(address(baseSection),baseSection);
        }).setNegativeButton("Cancelar",null).show();
    }
    void pickYear(){
        hideKeyboard();
        TreeSet<String> set=new TreeSet<>(Collections.reverseOrder());
        for(Item item:current)if(!item.year.isEmpty()&&Genres.matches(baseSection,item.url,item.year,""))set.add(item.year);
        if(!year.isEmpty())set.add(year);
        ArrayList<String> years=new ArrayList<>(set);years.add(0,"Todos os anos");
        new AlertDialog.Builder(this).setTitle("Ano nos títulos carregados").setSingleChoiceItems(years.toArray(new String[0]),year.isEmpty()?0:years.indexOf(year),(dialog,i)->{
            dialog.dismiss();year=i==0?"":years.get(i);paintTabs();render();firstCard();
        }).setNegativeButton("Cancelar",null).show();
    }
    void paintTabs(){
        filters.setVisibility(online?View.VISIBLE:View.GONE);
        genreButton.setText((genre==0?"Gêneros":categories()[genre])+" ▾");
        yearButton.setVisibility(animeTab()?View.GONE:View.VISIBLE);
        yearButton.setText((year.isEmpty()?"Ano":year)+" ▾");
        genreButton.setTextColor(genre==0?FG:RED);yearButton.setTextColor(year.isEmpty()?FG:RED);
        for(Map.Entry<String,TextView> e:tabs.entrySet()){
            boolean on=(online?baseSection:"Salvos").equals(e.getKey());TextView t=e.getValue();
            t.setBackground(rounded(on?0xffff6177:PANEL,20));t.setTextColor(on?BG:FG);t.setSelected(on);
        }
    }
    String address(String name){return name.equals("Animes")?Anime.page(genre):Genres.page(name,genre);}
    void select(String tab){
        hideKeyboard();
        if(tab.equals("Salvos")){
            String[] choices={"Favoritos","Histórico",LIBRARY};
            new AlertDialog.Builder(this).setTitle("Salvos").setItems(choices,(d,i)->local(choices[i])).show();return;
        }
        if(tab.equals("Início")||tab.equals("Animes")!=animeTab()){genre=0;year="";}
        if(tab.equals("Início")||tab.equals("Filmes")||tab.equals("Séries")||tab.equals("Animes"))openCatalog(address(tab),tab);
        else local(tab);
    }
    void refresh(){
        if(online&&!lastQuery.isEmpty())lookupTitles(lastQuery);else if(online)loadPage(pageUrl,false);
        else refreshLocal();
    }
    private final LinkedHashMap<String,Item> index=new LinkedHashMap<>();
    private final ExecutorService lookup=Executors.newFixedThreadPool(2);
    private android.webkit.WebView resultsView;
    private void closeResults(){
        if(resultsView!=null){android.webkit.WebView old=resultsView;resultsView=null;old.stopLoading();old.destroy();}
    }
    private void rememberTitles(Collection<Item> list){
        for(Item it:list)if(SiteCatalog.detail(it.url))index.put(it.url,it);
        while(index.size()>900)index.remove(index.keySet().iterator().next());
    }
    void localResults(String q){
        rememberTitles(current);
        rememberTitles(readItems("front"));rememberTitles(readItems("stars"));rememberTitles(readItems("recent"));
        current.clear();
        for(Item it:index.values()){
            if(animeTab()&&!SiteCatalog.anime(it.url))continue;
            if(!animeTab()&&!baseSection.equals("Início")&&SiteCatalog.anime(it.url))continue;
            if(Genres.matches(baseSection,it.url,it.year,"")&&SiteCatalog.match(it.title,q))current.add(it);
        }
        current.sort(Comparator.comparingInt(t->SiteCatalog.fold(t.title).startsWith(SiteCatalog.fold(q))?0:1));
        render();
    }
    private void lookupTitles(String q){
        int id=++ticket;closeResults();
        genre=0;year="";paintTabs();busy=true;loading.setVisibility(View.VISIBLE);moreUrl="";
        String movie=SiteCatalog.query(q),anime=SiteCatalog.ANIME+"?s="+Uri.encode(q);
        pageUrl=retryUrl=animeTab()?anime:movie;
        localResults(q);firstCard();
        String[] urls=baseSection.equals("Início")?new String[]{movie,anime}:new String[]{pageUrl};
        int[] pending={urls.length},failures={0};
        for(String url:urls)lookup.execute(()->{
            if(id!=ticket)return;
            SourceImporter.Result found=null;boolean dynamic=false;
            try{found=SourceImporter.fetch(url,"");dynamic=found.entries.length()==0;}
            catch(Exception ex){dynamic=ex.getMessage()!=null&&ex.getMessage().contains("Coletar");}
            final SourceImporter.Result result=found;final boolean needsPage=dynamic;
            runOnUiThread(()->{
                if(id!=ticket||isDestroyed()||isFinishing())return;
                Runnable complete=()->{
                    if(id!=ticket)return;
                    if(--pending[0]==0){busy=false;loading.setVisibility(View.INVISIBLE);}
                    localResults(q);
                    if(!busy&&visible.isEmpty()&&failures[0]>0){
                        message.setText("Não foi possível consultar todo o catálogo. Tente de novo ou abra a busca no site.");
                        tryAgain.setVisibility(View.VISIBLE);tryAgain.setOnClickListener(v->lookupTitles(q));
                    }
                };
                if(result!=null){
                    rememberTitles(decode(result.entries));
                    if(!result.next.isEmpty()&&(moreUrl.isEmpty()||!SiteCatalog.anime(url)))moreUrl=result.next;
                }
                if(needsPage&&!SiteCatalog.anime(url)){
                    renderSearch(url,id,ok->{if(!ok)failures[0]++;complete.run();});
                }else{if(result==null)failures[0]++;complete.run();}
            });
        });
    }
    private void renderSearch(String url,int id,java.util.function.Consumer<Boolean> end){
        try{
            final android.webkit.WebView v=resultsView=new android.webkit.WebView(this);
            android.webkit.WebSettings cfg=v.getSettings();
            cfg.setAllowFileAccess(false);cfg.setAllowContentAccess(false);cfg.setGeolocationEnabled(false);
            cfg.setJavaScriptEnabled(true);cfg.setDomStorageEnabled(true);cfg.setSupportMultipleWindows(true);
            cfg.setMediaPlaybackRequiresUserGesture(true);cfg.setBlockNetworkImage(true);
            cfg.setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
            StringBuilder b=new StringBuilder();
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(getAssets().open("collect.js"),"UTF-8"))){
                String l;while((l=reader.readLine())!=null)b.append(l).append('\n');
            }
            v.setWebViewClient(new android.webkit.WebViewClient(){
                public boolean shouldOverrideUrlLoading(android.webkit.WebView view,android.webkit.WebResourceRequest req){
                    return !req.isForMainFrame()||!req.getUrl().toString().startsWith(SiteCatalog.HOME+"buscar/");
                }
                public android.webkit.WebResourceResponse shouldInterceptRequest(android.webkit.WebView view,android.webkit.WebResourceRequest req){
                    if(SiteCatalog.owns(req.getUrl().toString())&&!SiteCatalog.anime(req.getUrl().toString()))return null;
                    return new android.webkit.WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
                }
            });
            v.loadUrl(url);
            Runnable probe=()->{
                if(v!=resultsView||ticket!=id)return;
                v.evaluateJavascript(b.toString(),raw->{
                    if(v!=resultsView||ticket!=id)return;
                    try{
                        String html=(String)new JSONTokener(raw).nextValue();
                        SourceImporter.Result r=SiteCatalog.parse(html,url);
                        if(r.entries.length()>0){rememberTitles(decode(r.entries));closeResults();end.accept(true);}
                    }catch(Exception ignored){}
                });
            };
            for(int delay:new int[]{850,2000,4000,7000})handler.postDelayed(probe,delay);
            handler.postDelayed(()->{if(resultsView==v){closeResults();if(ticket==id)end.accept(false);}},8500);
        }catch(Exception|LinkageError err){closeResults();end.accept(false);}
    }
    void submitSearch(){
        String q=search.getText().toString().trim();
        if(!online){render();return;}
        if(!q.isEmpty()){if(q.equals(lastQuery)&&busy)return;lastQuery=q;filter="Busca";lookupTitles(q);return;}
        if(q.equals(lastQuery)&&!current.isEmpty())return;
        lastQuery=q;
        filter=q.isEmpty()?baseSection:"Busca";paintTabs();
        loadPage(address(baseSection),false);
    }
    void openCatalog(String url,String tab){
        if(!online)current.clear();
        online=true;filter=tab;baseSection=tab;lastQuery="";setQuery("");paintTabs();
        search.setHint(genre==0?(animeTab()?"Buscar animes":tab.equals("Início")?"Buscar nas duas fontes":"Buscar filmes e séries"):"Buscar no catálogo inteiro");loadPage(url,false);
    }
    void local(String name){
        ticket++;busy=false;online=false;filter=name;moreUrl="";setQuery("");paintTabs();
        loading.setVisibility(View.INVISIBLE);search.setHint("Buscar em "+name.toLowerCase(Locale.ROOT));
        refreshLocal();firstCard();
    }
    void refreshLocal(){
        current.clear();
        if(filter.equals("Favoritos"))current.addAll(readItems("stars"));
        if(filter.equals("Histórico"))current.addAll(readItems("recent"));
        for(Item i:items){
            if(filter.equals("Favoritos")&&!favorite(i))continue;
            if(filter.equals("Histórico")&&!prefs.getBoolean("seen:"+key(i),false))continue;
            current.add(i);
        }render();
    }
    void combined(String url,int id){
        pageUrl=retryUrl=url;moreUrl="";busy=true;loading.setVisibility(View.VISIBLE);current.clear();
        if(url.equals(SiteCatalog.HOME))current.addAll(readItems("front"));
        render();firstCard();
        final JSONArray[] pages=new JSONArray[2];final int[] done={0};
        final String[] issues={"",""};
        for(int n=0;n<2;n++){
            final int k=n;String target=k==0?url:url.replace(SiteCatalog.HOME+"buscar/?q=",SiteCatalog.ANIME+"?s=").replace(SiteCatalog.HOME,SiteCatalog.ANIME);
            net.execute(()->{
                JSONArray tmp=null;String issue="";
                try{tmp=SourceImporter.fetch(target,"").entries;}
                catch(Exception|LinkageError e){issue=SiteCatalog.brand(target)+" • "+(e.getMessage()==null?"indisponível":e.getMessage());}
                final JSONArray output=tmp;final String err=issue;
                runOnUiThread(()->{
                    if(id!=ticket||isDestroyed()||isFinishing())return;
                    issues[k]=err;pages[k]=output;done[0]++;
                    busy=done[0]<2;
                    if(!busy)loading.setVisibility(View.INVISIBLE);
                    if(pages[0]!=null||pages[1]!=null){
                        LinkedHashMap<String,Item> mix=new LinkedHashMap<>();
                        for(int i=0;i<200;i++)for(JSONArray a:pages){
                            if(a==null||i>=a.length()||a.optJSONObject(i)==null)continue;
                            Item it=new Item(a.optJSONObject(i));
                            if(SiteCatalog.detail(it.url))mix.put(it.url,it);
                        }
                        current.clear();current.addAll(mix.values());
                        if(!busy&&url.equals(SiteCatalog.HOME)&&!current.isEmpty())writeItems("front",current);
                    }
                    render();
                    if(!busy&&(!issues[0].isEmpty()||!issues[1].isEmpty())){
                        int bad=issues[0].isEmpty()?1:0;
                        String u=bad==0?url:url.replace(SiteCatalog.HOME+"buscar/?q=",SiteCatalog.ANIME+"?s=").replace(SiteCatalog.HOME,SiteCatalog.ANIME);
                        if(current.isEmpty()){
                            notice.setVisibility(View.VISIBLE);message.setText((issues[0]+" "+issues[1]).trim());
                            tryAgain.setVisibility(View.VISIBLE);tryAgain.setOnClickListener(v->refresh());
                            openSite.setVisibility(View.VISIBLE);openSite.setOnClickListener(v->openWeb(u,SiteCatalog.brand(u)));
                        }else section.setText("Disponível • "+SiteCatalog.brand(current.get(0).url)+" · "+visible.size());
                    }
                });
            });
        }
    }
    void loadPage(String url,boolean append){
        if(!SiteCatalog.owns(url))return;
        int id=++ticket;closeResults();
        if(!append&&genre>0&&!animeTab()&&!SiteCatalog.anime(url)){busy=false;loading.setVisibility(View.GONE);pageUrl=retryUrl=url;openWeb(url,Genres.names[genre]);return;}
        if(!append&&baseSection.equals("Início")&&genre==0&&(url.equals(SiteCatalog.HOME)||url.startsWith(SiteCatalog.HOME+"buscar/?q="))){
            combined(url,id);return;
        }
        if(!append){
            boolean switching=!url.equals(pageUrl);
            pageUrl=url;moreUrl="";
            if(switching||!online||current.isEmpty()||!SiteCatalog.detail(current.get(0).url)){
                current.clear();
                if(url.equals(SiteCatalog.HOME))current.addAll(readItems("front"));
            }
        }
        busy=true;retryUrl=url;loading.setVisibility(View.VISIBLE);notice.setVisibility(View.GONE);render();if(!append)firstCard();
        net.execute(()->{
            try{
                SourceImporter.Result result=SourceImporter.fetch(url,"");
                if(!SiteCatalog.owns(result.page))throw new IOException("A página não retornou o catálogo esperado.");
                runOnUiThread(()->{if(id==ticket&&!isDestroyed()&&!isFinishing())applyPage(result,append);});
            }catch(Exception|LinkageError e){
                runOnUiThread(()->{
                    if(id!=ticket||isDestroyed()||isFinishing())return;
                    busy=false;loading.setVisibility(View.INVISIBLE);render();
                    String why=e instanceof IOException?e.getMessage():"Não foi possível ler o catálogo.";
                    message.setText((current.isEmpty()?"":"Exibindo os títulos já carregados. ")+why);
                    tryAgain.setOnClickListener(v->loadPage(url,append));
                    openSite.setOnClickListener(v->openWeb(url,SiteCatalog.brand(url)));
                    tryAgain.setVisibility(View.VISIBLE);openSite.setVisibility(View.VISIBLE);notice.setVisibility(View.VISIBLE);
                });
            }
        });
    }
    void applyPage(SourceImporter.Result result,boolean append){
        busy=false;online=true;loading.setVisibility(View.INVISIBLE);notice.setVisibility(View.GONE);
        int first=grid.getFirstVisiblePosition();int y=grid.getChildCount()==0?0:grid.getChildAt(0).getTop();
        LinkedHashMap<String,Item> unique=new LinkedHashMap<>();
        if(append)for(Item m:current)unique.put(m.url,m);
        for(Item m:decode(result.entries))if(SiteCatalog.detail(m.url))unique.put(m.url,m);
        current.clear();current.addAll(unique.values());
        moreUrl=result.next.equals(result.page)?"":result.next;
        if(!append&&result.page.equals(SiteCatalog.HOME)&&!current.isEmpty())writeItems("front",current);
        render();if(!append)firstCard();else if(first>=0&&first<visible.size())grid.setSelectionFromTop(first,y);
    }
    void firstCard(){
        if(grid!=null&&!visible.isEmpty()&&grid.getCount()>0)grid.setSelection(0);
    }
    void render(){
        if(online&&lastQuery.isEmpty())rememberTitles(current);
        visible.clear();String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
        for(Item m:current){
            if(online&&animeTab()&&!SiteCatalog.anime(m.url))continue;
            if(online&&!Genres.matches(baseSection,m.url,m.year,year))continue;
            if(q.isEmpty()||SiteCatalog.match(online?m.title:m.label()+" "+m.description,q))visible.add(m);
        }
        if(online&&!q.isEmpty())groupTitles();
        section.setText((online?lastQuery.isEmpty()?genre==0?baseSection:categories()[genre]:"Resultados":filter)+(busy?"  ·  Carregando…":"  ·  "+visible.size()));
        notice.setVisibility(View.GONE);
        if(visible.isEmpty()&&!busy){
            message.setText(online?(!moreUrl.isEmpty()?"Sem resultados nesta página. Toque em Carregar mais ou limpe os filtros.":"Nenhum título encontrado. Tente outro nome ou limpe os filtros."):filter.equals("Favoritos")?"Toque no coração da capa para salvar um título.":filter.equals("Histórico")?"Os títulos abertos aparecerão aqui.":"Nenhum título encontrado.");
            notice.setVisibility(View.VISIBLE);tryAgain.setVisibility(View.GONE);openSite.setVisibility(online?View.VISIBLE:View.GONE);
            openSite.setOnClickListener(v->openWeb(pageUrl,SiteCatalog.brand(pageUrl)));
        }
        adapter.notifyDataSetChanged();showMore(visible.size()<8);
    }
    private void groupTitles(){
        LinkedHashMap<String,Item> grouped=new LinkedHashMap<>();
        for(Item raw:visible){
            if(!SiteCatalog.series(raw.url)){grouped.put(raw.url,raw);continue;}
            String id=EpisodeIndex.key(raw.title,raw.url);
            Item g=grouped.get(id);
            if(g==null){
                g=new Item(new JSONObject());g.title=EpisodeIndex.title(raw.title,raw.url);
                g.url=raw.url;g.kind=raw.kind;g.year=raw.year;g.poster=raw.poster;
                g.original=raw;g.parts=new ArrayList<>();grouped.put(id,g);
            }
            if(SiteCatalog.show(raw.url)){g.url=raw.url;g.original=raw;}
            if(g.poster.isEmpty()&&!raw.poster.isEmpty())g.poster=raw.poster;
            g.parts.add(raw);
        }
        visible.clear();visible.addAll(grouped.values());
    }
    private void episodesFor(Item group){
        LinkedHashMap<String,EpisodeIndex.Row> seed=new LinkedHashMap<>();
        LinkedHashMap<String,String> sources=new LinkedHashMap<>();
        String key=EpisodeIndex.key(group.title,group.url);
        LinkedHashMap<String,Item> all=new LinkedHashMap<>();
        for(Item i:group.parts)all.put(i.url,i);
        for(Item i:index.values())if(SiteCatalog.series(i.url)&&key.equals(EpisodeIndex.key(i.title,i.url)))all.put(i.url,i);
        for(Item i:all.values()){
            String lang=EpisodeIndex.audio(i.title);
            if(!sources.containsKey(lang)||SiteCatalog.show(i.url))sources.put(lang,i.url);
            EpisodeIndex.Row r=new EpisodeIndex.Row(i.url,i.title,lang);
            if(!SiteCatalog.show(i.url)&&r.number>=0)seed.put(i.url,r);
        }
        LinearLayout box=vertical();box.setPadding(dp(18),dp(6),dp(18),dp(6));
        TextView status=text("Buscando lista completa…",14,MUTED,false);
        box.addView(status);ListView list=new ListView(this);
        box.addView(list,new LinearLayout.LayoutParams(-1,Math.round(getResources().getDisplayMetrics().heightPixels*.51f)));
        ArrayList<EpisodeIndex.Row> rows=new ArrayList<>(EpisodeIndex.sorted(seed));
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<String>());
        list.setAdapter(adapter);
        ArrayList<String> lists=new ArrayList<>();
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(group.title).setView(box)
            .setNegativeButton("Fechar",null).setNeutralButton("Abrir na fonte",(dlg,which)->openWeb(lists.isEmpty()?group.url:lists.get(0),group.title)).create();
        list.setOnItemClickListener((view,child,pos,rowId)->{
            if(pos<0||pos>=rows.size())return;
            EpisodeIndex.Row r=rows.get(pos);dialog.dismiss();
            SiteCatalog.classify(r.url,false);openWeb(r.url,group.title+" · "+r.label);
        });
        dialog.show();
        Runnable update=()->{
            adapter.setNotifyOnChange(false);adapter.clear();
            for(EpisodeIndex.Row r:rows)adapter.add(r.label);
            adapter.notifyDataSetChanged();
            if(tv&&!rows.isEmpty()&&!list.hasFocus())list.requestFocus();
        };
        update.run();
        int[] pending={sources.size()},found={0};
        for(Map.Entry<String,String> entry:sources.entrySet()){
            String url=entry.getValue(),lang=entry.getKey();
            lookup.execute(()->{
                Map<String,EpisodeIndex.Row> added=new LinkedHashMap<>();
                String parent="";
                try{parent=EpisodeIndex.expand(url,lang,added);}catch(Exception ignored){}
                String page=parent;
                runOnUiThread(()->{
                    if(isDestroyed()||isFinishing()||!dialog.isShowing())return;
                    String selected=list.getSelectedItemPosition()>=0&&list.getSelectedItemPosition()<rows.size()?rows.get(list.getSelectedItemPosition()).url:"";
                    if(!page.isEmpty()&&!lists.contains(page))lists.add(page);
                    if(!added.isEmpty()&&!page.isEmpty())found[0]++;
                    seed.putAll(added);rows.clear();rows.addAll(EpisodeIndex.sorted(seed));update.run();
                    if(!selected.isEmpty())for(int i=0;i<rows.size();i++)if(rows.get(i).url.equals(selected)){list.setSelection(i);break;}
                    if(--pending[0]==0){
                        if(rows.isEmpty()){dialog.dismiss();openWeb(lists.isEmpty()?group.url:lists.get(0),group.title);return;}
                        int dub=0,leg=0;
                        for(EpisodeIndex.Row row:rows){if(row.lang.equals("Dublado"))dub++;if(row.lang.equals("Legendado"))leg++;}
                        String total=dub+leg==rows.size()&&dub>0&&leg>0?leg+" legendados · "+dub+" dublados":rows.size()+" opções";
                        status.setText(total+(found[0]<sources.size()?" · Lista parcial. Confira a fonte.":" · Escolha o episódio"));
                    }
                });
            });
        }
    }
    final class Card extends LinearLayout {
        final FrameLayout frame;
        final ImageView pic;
        final TextView heading,sub,star,placeholder,options;
        Card(){
            super(MainActivity.this);setOrientation(VERTICAL);setFocusable(true);setClickable(true);
            frame=new FrameLayout(MainActivity.this){
                @Override protected void onMeasure(int w,int h){
                    int height=Math.round(MeasureSpec.getSize(w)*1.45f);
                    super.onMeasure(w,MeasureSpec.makeMeasureSpec(height,MeasureSpec.EXACTLY));
                }
            };
            frame.setBackground(rounded(PANEL,14));frame.setClipToOutline(true);addView(frame,new LinearLayout.LayoutParams(-1,-2));
            placeholder=text("▶",24,RED,true);placeholder.setGravity(Gravity.CENTER);
            frame.addView(placeholder,new FrameLayout.LayoutParams(-1,-1));
            pic=new ImageView(MainActivity.this);pic.setScaleType(ImageView.ScaleType.CENTER_CROP);frame.addView(pic,new FrameLayout.LayoutParams(-1,-1));
            star=text("♡",23,FG,false);star.setGravity(Gravity.CENTER);star.setBackground(rounded(0xb5101116,22));
            FrameLayout.LayoutParams heart=new FrameLayout.LayoutParams(dp(41),dp(41),Gravity.TOP|Gravity.END);
            heart.setMargins(0,dp(7),dp(7),0);frame.addView(star,heart);
            heading=text("",15,FG,true);heading.setMaxLines(2);heading.setMinLines(2);heading.setEllipsize(TextUtils.TruncateAt.END);
            heading.setPadding(0,dp(7),0,0);addView(heading,new LinearLayout.LayoutParams(-1,-2));
            sub=text("",12,MUTED,false);sub.setSingleLine();addView(sub,new LinearLayout.LayoutParams(-1,-2));
            options=text("⋮",24,FG,true);options.setGravity(Gravity.CENTER);options.setBackground(rounded(0xb5101116,19));options.setContentDescription("Opções do vídeo");
            FrameLayout.LayoutParams menu=new FrameLayout.LayoutParams(dp(38),dp(38),Gravity.BOTTOM|Gravity.END);
            menu.setMargins(0,0,dp(7),dp(7));frame.addView(options,menu);
        }
        void show(Item m){
            heading.setText(m.label());boolean web=SiteCatalog.detail(m.url);
            sub.setText(m.parts!=null?m.kind+"  ·  Ver episódios":(SiteCatalog.anime(m.url)?"Anime":m.kind)+(m.year.isEmpty()?"":"  ·  "+m.year)+(web?"":position(m)>0?"  ·  Continuar":"  ·  Assistir"));
            boolean saved=favorite(m);star.setText(saved?"♥":"♡");star.setTextColor(saved?RED:FG);
            star.setContentDescription((saved?"Remover dos favoritos ":"Favoritar ")+m.label());
            star.setOnClickListener(v->toggle(m));options.setOnClickListener(v->localOptions(m));
            options.setVisibility(web?View.GONE:View.VISIBLE);
            posters.bind(pic,m.poster);setOnClickListener(v->{hideKeyboard();remember(m.original==null?m:m.original);if(m.parts!=null)episodesFor(m);else play(m,false);});
            setOnLongClickListener(v->{if(web)toggle(m);else localOptions(m);return true;});
            setContentDescription("Assistir "+m.label());if(tv){setFocusable(false);setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);setClickable(false);setLongClickable(false);}
        }
    }
    final class Cards extends BaseAdapter {
        @Override public int getCount(){return visible.size();}
        @Override public Item getItem(int index){return index>=0&&index<visible.size()?visible.get(index):null;}
        @Override public long getItemId(int i){Item m=getItem(i);return m==null?AdapterView.INVALID_ROW_ID:m.url.hashCode();}
        @Override public View getView(int pos,View reused,ViewGroup parent){
            Card card=reused instanceof Card?(Card)reused:new Card();Item item=getItem(pos);
            if(item==null){card.setVisibility(View.INVISIBLE);return card;}
            card.setVisibility(View.VISIBLE);card.show(item);return card;
        }
    }
    void localOptions(Item m){
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(m.label());
        b.setItems(new String[]{"Recomeçar","Detalhes","Remover da lista"},(d,which)->{
            if(which==0)play(m,true);
            else if(which==1)new AlertDialog.Builder(this).setTitle(m.label()).setMessage((m.description+"\n"+m.credit).trim().isEmpty()?m.kind:(m.description+"\n"+m.credit).trim()).setPositiveButton("OK",null).show();
            else new AlertDialog.Builder(this).setMessage("Remover este título da lista?").setNegativeButton("Cancelar",null).setPositiveButton("Remover",(a,v)->{
                items.remove(m);persist();refreshLocal();
            }).show();
        }).show();
    }
    void openWeb(String url,String name){
        if(!SiteCatalog.owns(url))return;
        hideKeyboard();
        Intent i=new Intent(this,WebPlayerActivity.class);
        i.putExtra(WebPlayerActivity.URL,url).putExtra(WebPlayerActivity.NAME,name);
        if(genre>0&&!animeTab()&&(url.equals(SiteCatalog.MOVIES)||url.equals(SiteCatalog.SERIES)))i.putExtra("genre",Genres.names[genre]);
        startActivityForResult(i,SITE);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=SITE||recovery)return;
        if(result==RESULT_OK&&data!=null&&SiteCatalog.owns(data.getStringExtra("page"))){
            try{
                JSONArray cards=new JSONArray(data.getStringExtra("cards"));
                pageUrl=data.getStringExtra("page");String next=data.getStringExtra("next");
                ticket++;if(!online||!pageUrl.equals(retryUrl)){genre=0;year="";baseSection=SiteCatalog.anime(pageUrl)?"Animes":"Início";}online=true;filter=baseSection;setQuery("");lastQuery="";paintTabs();
                applyPage(new SourceImporter.Result(SiteCatalog.brand(pageUrl),cards,0,SiteCatalog.owns(next)?next:"",pageUrl),false);
                toast(visible.size()+" títulos coletados");
            }catch(Exception e){toast("Não consegui ler os títulos da página.");}
        }else if(!online)refreshLocal();
    }
    void goToSite(String u,String label){
        if(SiteCatalog.detail(u)){
            String name=label.trim().isEmpty()?SiteCatalog.label(u):label.trim();
            try{remember(new Item(SiteCatalog.card(u,name,"","")));}catch(Exception ignored){}
            openWeb(u,name);
        }else{
            genre=0;year="";String path=SourceImporter.pathOf(u);
            openCatalog(u,SiteCatalog.anime(u)?"Animes":path.startsWith("/filmes")?"Filmes":path.startsWith("/series")?"Séries":"Início");
        }
    }
    void sources(){
        new AlertDialog.Builder(this).setTitle("Fontes e reprodução").setItems(new String[]{
            "Atualizar as duas fontes","Abrir site no app","Importar endereço","Adicionar vídeo ou episódio","Minha lista","Sobre o CineLivre","Pobreflix","Anitube","Avanço automático • "+(prefs.getBoolean("auto",true)?"ativado":"desativado")
        },(d,w)->{
            if(w==0)select("Início");
            if(w==6)openWeb(SiteCatalog.HOME,"Pobreflix");
            if(w==7)select("Animes");
            if(w==8){boolean enabled=!prefs.getBoolean("auto",true);prefs.edit().putBoolean("auto",enabled).apply();toast(enabled?"Avanço automático ativado":"Avanço automático desativado");}
            if(w==1)openWeb(online?pageUrl:SiteCatalog.HOME,SiteCatalog.brand(online?pageUrl:SiteCatalog.HOME));
            if(w==2)importDialog();
            if(w==3)addDialog();
            if(w==4)local(LIBRARY);
            if(w==5)new AlertDialog.Builder(this).setTitle(tv?"CineLivre TV 2.0":"CineLivre 2.0").setMessage(
                "As capas e os títulos são lidos do Pobreflix e do Anitube. A reprodução web usa o player do site e depende dos servidores externos. Use apenas fontes que você tenha autorização para acessar.\n\nOs favoritos e o histórico ficam neste aparelho. Os exemplos de Minha lista são obras da Blender Foundation. Créditos em Detalhes.\n\nstudio.blender.org/films/\ncreativecommons.org/licenses/by/3.0/\n\nAnálise de HTML com jsoup, licença MIT.").setPositiveButton("OK",null).show();
        }).show();
    }
    EditText field(LinearLayout l,String hint){EditText e=new EditText(this);e.setHint(hint);e.setSingleLine(true);l.addView(e);return e;}
    void addDialog(){LinearLayout l=vertical();l.setPadding(dp(20),dp(8),dp(20),0);EditText title=field(l,"Título"),url=field(l,"URL HTTPS do vídeo"),series=field(l,"Nome da série (opcional)"),season=field(l,"Temporada (opcional)"),ep=field(l,"Episódio (opcional)");season.setInputType(2);ep.setInputType(2);CheckBox agree=new CheckBox(this);agree.setText("Tenho autorização para reproduzir esta fonte.");l.addView(agree);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Adicionar vídeo").setView(l).setNegativeButton("Cancelar",null).setPositiveButton("Adicionar",null).create();dialog.setOnShowListener(x->dialog.getButton(-1).setOnClickListener(v->{if(!agree.isChecked()||title.getText().toString().trim().isEmpty()||!valid(SiteCatalog.fixInput(url.getText().toString()))){toast("Informe título, URL HTTPS válida e confirme a autorização.");return;}String u=SiteCatalog.fixInput(url.getText().toString());
            if(SiteCatalog.owns(u)){dialog.dismiss();goToSite(u,title.getText().toString().trim());return;}
            try{JSONObject j=new JSONObject();j.put("title",title.getText().toString().trim());j.put("url",url.getText().toString().trim());j.put("series",series.getText().toString().trim());j.put("kind",series.getText().toString().trim().isEmpty()?"Filme":"Série");j.put("season",number(season));j.put("episode",number(ep));merge(new Item(j));persist();dialog.dismiss();local("Minha lista");}catch(Exception e){toast("Dados inválidos");}}));dialog.show();}
    int number(EditText e){try{return Math.max(1,Integer.parseInt(e.getText().toString()));}catch(Exception x){return 1;}}
    void merge(Item m){for(int i=0;i<items.size();i++)if(items.get(i).url.equals(m.url)){items.set(i,m);return;}items.add(m);}
    boolean importing=false;
    void importDialog(){
        if(importing){toast("Já existe uma importação em andamento.");return;}
        LinearLayout l=vertical();l.setPadding(dp(20),dp(8),dp(20),dp(8));
        addText(l,"Cole a página do Pobreflix, do Anitube ou um link HTTPS de JSON, M3U, M3U8 ou MP4.",14,MUTED,false);
        EditText url=field(l,"https://www.pobreflixtv.poker/");url.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        EditText title=field(l,"Título (opcional, para um vídeo)");
        CheckBox agree=new CheckBox(this);agree.setText("Tenho autorização para acessar esta fonte.");l.addView(agree);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Importar fonte").setView(l).setNegativeButton("Cancelar",null).setPositiveButton("Importar",null).create();
        d.setOnShowListener(x->d.getButton(-1).setOnClickListener(v->{String u=SiteCatalog.fixInput(url.getText().toString());if(!valid(u)||!agree.isChecked()){toast("Confirme a autorização e informe uma URL HTTPS válida.");return;}d.dismiss();String name=title.getText().toString().trim();
        if(SiteCatalog.owns(u))goToSite(u,name);else fetch(u,name);}));d.show();
    }
    void fetch(String u,String title){
        if(importing)return;importing=true;
        ProgressDialog progress=new ProgressDialog(this);progress.setTitle("Importando fonte");progress.setMessage("Verificando formato e disponibilidade…");progress.setCancelable(false);progress.show();
        new Thread(()->{
            try{
                SourceImporter.Result result=SourceImporter.fetch(u,title);
                ArrayList<Item> imported=new ArrayList<>();for(int i=0;i<result.entries.length();i++)imported.add(new Item(result.entries.getJSONObject(i)));
                runOnUiThread(()->{importing=false;if(isFinishing()||isDestroyed())return;progress.dismiss();int added=0,updated=0;HashSet<String> known=new HashSet<>();for(Item m:items)known.add(m.url);
                    for(Item m:imported){if(known.add(m.url))added++;else updated++;merge(m);}
                    persist();local(LIBRARY);
                    new AlertDialog.Builder(this).setTitle("Importação concluída").setMessage("Formato: "+result.format+"\n"+added+" novo(s) título(s)\n"+updated+" atualizado(s)\n"+result.skipped+" ignorado(s)").setPositiveButton("OK",null).show();
                });
            }catch(Exception e){runOnUiThread(()->{importing=false;if(isFinishing()||isDestroyed())return;progress.dismiss();String message=e.getMessage();new AlertDialog.Builder(this).setTitle("Não foi possível importar").setMessage(message==null?"Falha inesperada. Verifique a conexão e o endereço.":message).setPositiveButton("OK",null).setNeutralButton("Tentar outro link",(d,w)->importDialog()).show();});}
        },"CineLivre-Import").start();
    }
    void play(Item m,boolean restart){if(SiteCatalog.detail(m.url)){openWeb(m.url,m.label());return;}if(video!=null)leavePlayer();playing=m;ready=false;completed=false;resumeAt=restart?0:position(m);prefs.edit().putBoolean("seen:"+key(m),true).apply();LinearLayout screen=vertical();screen.setBackgroundColor(Color.BLACK);screen.setFitsSystemWindows(true);LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.addView(button("‹ Voltar",this::leavePlayer));TextView title=text(m.label(),16,FG,true);bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));if(next(m)!=null)bar.addView(button("Próximo",()->play(next(m),true)));if(!tv)bar.addView(button("⛶",()->setRequestedOrientation(getResources().getConfiguration().orientation==2?ActivityInfo.SCREEN_ORIENTATION_PORTRAIT:ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)));screen.addView(bar);FrameLayout frame=new FrameLayout(this);video=new VideoView(this);FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER);frame.addView(video,params);ProgressBar spin=new ProgressBar(this);frame.addView(spin,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.CENTER));screen.addView(frame,new LinearLayout.LayoutParams(-1,0,1));setContentView(screen);
        MediaController mc=new MediaController(this);mc.setAnchorView(frame);video.setMediaController(mc);video.setOnPreparedListener(mp->{ready=true;spin.setVisibility(View.GONE);if(resumeAt>0&&resumeAt<video.getDuration())video.seekTo(resumeAt);video.start();mc.show(3000);});video.setOnErrorListener((mp,a,b)->{ready=false;spin.setVisibility(View.GONE);toast("Não foi possível reproduzir. Verifique a URL, conexão e formato. Código "+a+"/"+b);return true;});video.setOnCompletionListener(mp->{completed=true;prefs.edit().putInt("pos:"+key(m),0).apply();Item next=next(m);if(next!=null&&prefs.getBoolean("auto",true)){play(next,true);return;}if(next!=null)new AlertDialog.Builder(this).setTitle("Próximo episódio").setMessage(next.label()).setNegativeButton("Agora não",null).setPositiveButton("Assistir",(d,w)->play(next,false)).show();});video.setVideoURI(Uri.parse(m.url));}
    Item next(Item m){if(!m.kind.equals("Série")||m.series.trim().isEmpty())return null;Item best=null;for(Item i:items)if(i.kind.equals("Série")&&i.series.equals(m.series)&&(i.season>m.season||(i.season==m.season&&i.episode>m.episode))&&(best==null||i.season<best.season||(i.season==best.season&&i.episode<best.episode)))best=i;return best;}
    void savePosition(){if(video!=null&&playing!=null&&ready&&!completed){int p=video.getCurrentPosition();if(p>=0)prefs.edit().putInt("pos:"+key(playing),p).apply();}}
    void leavePlayer(){savePosition();if(video!=null)video.stopPlayback();video=null;playing=null;ready=false;if(!tv)setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);setContentView(root);render();}
    @Override protected void onPause(){savePosition();if(video!=null&&video.isPlaying())video.pause();super.onPause();}
    @Override protected void onDestroy(){
        ticket++;closeResults();lookup.shutdownNow();handler.removeCallbacksAndMessages(null);posters.close();net.shutdownNow();savePosition();
        if(video!=null)video.stopPlayback();super.onDestroy();
    }
    @Override public void onBackPressed(){
        if(recovery){finish();return;}
        if(video!=null)leavePlayer();
        else if(search.hasFocus()){hideKeyboard();}
        else if(!search.getText().toString().isEmpty()){setQuery("");submitSearch();}
        else if(!online||!pageUrl.equals(SiteCatalog.HOME))select("Início");
        else super.onBackPressed();
    }
}
