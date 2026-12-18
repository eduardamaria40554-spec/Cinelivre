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
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    final int BG=0xff101116, PANEL=0xff20222c, FG=0xfff8f8fc, MUTED=0xffa6a8b6, RED=0xfff05b65;
    SharedPreferences prefs; final ArrayList<Item> items=new ArrayList<>();
    LinearLayout root, results; EditText search; String filter="Início"; VideoView video; Item playing;
    boolean ready=false; int resumeAt=0; boolean completed=false;
    final Handler handler=new Handler(Looper.getMainLooper());
    final Runnable checkpoint=new Runnable(){public void run(){savePosition();handler.postDelayed(this,3000);}};
    static class Item {
        String title,kind,url,description,series,credit; int season,episode;
        Item(JSONObject j){title=j.optString("title");kind=j.optString("kind","Filme");url=j.optString("url");description=j.optString("description");series=j.optString("series");credit=j.optString("credit");season=j.optInt("season",1);episode=j.optInt("episode",1);}
        String label(){return kind.equals("Série")?series+" · T"+season+" E"+episode+" · "+title:title;}
    }
    @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("library",MODE_PRIVATE);load();home();handler.postDelayed(checkpoint,3000);}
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
    void persist(){try{JSONArray a=new JSONArray();for(Item m:items){JSONObject j=new JSONObject();j.put("title",m.title);j.put("kind",m.kind);j.put("url",m.url);j.put("description",m.description);j.put("series",m.series);j.put("credit",m.credit);j.put("season",m.season);j.put("episode",m.episode);a.put(j);}prefs.edit().putString("catalog",a.toString()).apply();}catch(Exception e){toast("Erro ao salvar catálogo");}}
    String key(Item m){return m.url;}
    boolean favorite(Item m){return prefs.getBoolean("fav:"+key(m),false);}
    int position(Item m){return prefs.getInt("pos:"+key(m),0);}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    void home(){root=vertical();root.setBackgroundColor(BG);root.setPadding(dp(16),dp(14),dp(16),dp(8));root.setFitsSystemWindows(true);setContentView(root);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);TextView brand=text("CINE LIVRE",26,RED,true);top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));top.addView(button("+ Fonte",this::sources));root.addView(top);
        search=new EditText(this);search.setSingleLine(true);search.setTextColor(FG);search.setHintTextColor(MUTED);search.setHint("Pesquisar filmes e séries");search.setPadding(dp(13),0,dp(13),0);search.setBackground(rounded(PANEL,12));root.addView(search,new LinearLayout.LayoutParams(-1,dp(48)));gap(root,8);
        HorizontalScrollView hs=new HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);LinearLayout nav=new LinearLayout(this);for(String s:new String[]{"Início","Filmes","Séries","Favoritos","Histórico"}){Button b=button(s,()->{filter=s;render();});nav.addView(b);}hs.addView(nav);root.addView(hs);
        ScrollView scroll=new ScrollView(this);results=vertical();scroll.addView(results);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int c){render();}public void afterTextChanged(Editable e){}});render();}
    void render(){if(results==null)return;results.removeAllViews();gap(results,12);addText(results,filter,24,FG,true);gap(results,8);String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);int count=0;
        for(Item m:items){if(!q.isEmpty()&&!(m.label()+" "+m.description).toLowerCase(Locale.ROOT).contains(q))continue;if(filter.equals("Filmes")&&!m.kind.equals("Filme"))continue;if(filter.equals("Séries")&&!m.kind.equals("Série"))continue;if(filter.equals("Favoritos")&&!favorite(m))continue;if(filter.equals("Histórico")&&!prefs.getBoolean("seen:"+key(m),false))continue;count++;
            LinearLayout c=vertical();c.setPadding(dp(16),dp(14),dp(16),dp(10));c.setBackground(rounded(PANEL,14));addText(c,m.kind.toUpperCase(Locale.ROOT),12,RED,true);gap(c,4);addText(c,m.label(),20,FG,true);if(!m.description.isEmpty())addText(c,m.description,14,MUTED,false);if(!m.credit.isEmpty())addText(c,m.credit,12,MUTED,false);gap(c,8);LinearLayout actions=new LinearLayout(this);actions.addView(button(position(m)>0?"▶ Continuar":"▶ Assistir",()->play(m,false)),new LinearLayout.LayoutParams(0,-2,1));actions.addView(button(favorite(m)?"♥":"♡",()->{prefs.edit().putBoolean("fav:"+key(m),!favorite(m)).apply();render();}));actions.addView(button("⋮",()->new AlertDialog.Builder(this).setTitle(m.label()).setItems(new String[]{"Recomeçar","Remover do catálogo"},(d,w)->{if(w==0)play(m,true);else new AlertDialog.Builder(this).setMessage("Remover este título?").setNegativeButton("Cancelar",null).setPositiveButton("Remover",(a,b)->{items.remove(m);persist();render();}).show();}).show()));c.addView(actions);results.addView(c);gap(results,10);}
        if(count==0)addText(results,"Nenhum título nesta seção. Adicione uma fonte ou altere a pesquisa.",15,MUTED,false);}
    void sources(){new AlertDialog.Builder(this).setTitle("Fontes autorizadas").setItems(new String[]{"Adicionar vídeo MP4 ou HLS","Importar URL de catálogo ou vídeo","Sobre e licenças"},(d,w)->{if(w==0)addDialog();if(w==1)importDialog();if(w==2)new AlertDialog.Builder(this).setTitle("CineLivre 1.1").setMessage("Catálogo inicial: obras abertas da Blender Foundation. Créditos preservados nos filmes. Consulte studio.blender.org/films/ e creativecommons.org/licenses/by/3.0/. Adicione apenas conteúdo que você tenha autorização para reproduzir. Importação por URL: JSON, M3U, M3U8 e MP4. Páginas HTML não são catálogos. Não há integração com GoFilmes.").setPositiveButton("OK",null).show();}).show();}
    EditText field(LinearLayout l,String hint){EditText e=new EditText(this);e.setHint(hint);e.setSingleLine(true);l.addView(e);return e;}
    void addDialog(){LinearLayout l=vertical();l.setPadding(dp(20),dp(8),dp(20),0);EditText title=field(l,"Título"),url=field(l,"URL HTTPS do vídeo"),series=field(l,"Nome da série (opcional)"),season=field(l,"Temporada (opcional)"),ep=field(l,"Episódio (opcional)");season.setInputType(2);ep.setInputType(2);CheckBox agree=new CheckBox(this);agree.setText("Tenho autorização para reproduzir esta fonte.");l.addView(agree);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Adicionar vídeo").setView(l).setNegativeButton("Cancelar",null).setPositiveButton("Adicionar",null).create();dialog.setOnShowListener(x->dialog.getButton(-1).setOnClickListener(v->{if(!agree.isChecked()||title.getText().toString().trim().isEmpty()||!valid(url.getText().toString().trim())){toast("Informe título, URL HTTPS válida e confirme a autorização.");return;}try{JSONObject j=new JSONObject();j.put("title",title.getText().toString().trim());j.put("url",url.getText().toString().trim());j.put("series",series.getText().toString().trim());j.put("kind",series.getText().toString().trim().isEmpty()?"Filme":"Série");j.put("season",number(season));j.put("episode",number(ep));merge(new Item(j));persist();filter="Início";render();dialog.dismiss();}catch(Exception e){toast("Dados inválidos");}}));dialog.show();}
    int number(EditText e){try{return Math.max(1,Integer.parseInt(e.getText().toString()));}catch(Exception x){return 1;}}
    void merge(Item m){for(int i=0;i<items.size();i++)if(items.get(i).url.equals(m.url)){items.set(i,m);return;}items.add(m);}
    boolean importing=false;
    void importDialog(){
        if(importing){toast("Já existe uma importação em andamento.");return;}
        LinearLayout l=vertical();l.setPadding(dp(20),dp(8),dp(20),dp(8));
        addText(l,"Cole um link HTTPS direto de vídeo, playlist ou catálogo JSON.",14,MUTED,false);
        EditText url=field(l,"https://… (JSON, M3U, M3U8 ou MP4)");url.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        EditText title=field(l,"Título (opcional, para um vídeo)");
        CheckBox agree=new CheckBox(this);agree.setText("Tenho autorização para acessar esta fonte.");l.addView(agree);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Importar fonte").setView(l).setNegativeButton("Cancelar",null).setPositiveButton("Importar",null).create();
        d.setOnShowListener(x->d.getButton(-1).setOnClickListener(v->{String u=url.getText().toString().trim();if(!valid(u)||!agree.isChecked()){toast("Confirme a autorização e informe uma URL HTTPS válida.");return;}d.dismiss();fetch(u,title.getText().toString().trim());}));d.show();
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
                    persist();filter="Início";if(playing==null){search.setText("");render();}
                    new AlertDialog.Builder(this).setTitle("Importação concluída").setMessage("Formato: "+result.format+"\n"+added+" novo(s) título(s)\n"+updated+" atualizado(s)\n"+result.skipped+" ignorado(s)").setPositiveButton("OK",null).show();
                });
            }catch(Exception e){runOnUiThread(()->{importing=false;if(isFinishing()||isDestroyed())return;progress.dismiss();String message=e.getMessage();new AlertDialog.Builder(this).setTitle("Não foi possível importar").setMessage(message==null?"Falha inesperada. Verifique a conexão e o endereço.":message).setPositiveButton("OK",null).setNeutralButton("Tentar outro link",(d,w)->importDialog()).show();});}
        },"CineLivre-Import").start();
    }
    void play(Item m,boolean restart){if(video!=null)leavePlayer();playing=m;ready=false;completed=false;resumeAt=restart?0:position(m);prefs.edit().putBoolean("seen:"+key(m),true).apply();LinearLayout screen=vertical();screen.setBackgroundColor(Color.BLACK);screen.setFitsSystemWindows(true);LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.addView(button("‹ Voltar",this::leavePlayer));TextView title=text(m.label(),16,FG,true);bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));bar.addView(button("⛶",()->setRequestedOrientation(getResources().getConfiguration().orientation==2?ActivityInfo.SCREEN_ORIENTATION_PORTRAIT:ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)));screen.addView(bar);FrameLayout frame=new FrameLayout(this);video=new VideoView(this);FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER);frame.addView(video,params);ProgressBar spin=new ProgressBar(this);frame.addView(spin,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.CENTER));screen.addView(frame,new LinearLayout.LayoutParams(-1,0,1));setContentView(screen);
        MediaController mc=new MediaController(this);mc.setAnchorView(frame);video.setMediaController(mc);video.setOnPreparedListener(mp->{ready=true;spin.setVisibility(View.GONE);if(resumeAt>0&&resumeAt<video.getDuration())video.seekTo(resumeAt);video.start();mc.show(3000);});video.setOnErrorListener((mp,a,b)->{ready=false;spin.setVisibility(View.GONE);toast("Não foi possível reproduzir. Verifique a URL, conexão e formato. Código "+a+"/"+b);return true;});video.setOnCompletionListener(mp->{completed=true;prefs.edit().putInt("pos:"+key(m),0).apply();Item next=next(m);if(next!=null)new AlertDialog.Builder(this).setTitle("Próximo episódio").setMessage(next.label()).setNegativeButton("Agora não",null).setPositiveButton("Assistir",(d,w)->play(next,false)).show();});video.setVideoURI(Uri.parse(m.url));}
    Item next(Item m){if(!m.kind.equals("Série"))return null;Item best=null;for(Item i:items)if(i.kind.equals("Série")&&i.series.equals(m.series)&&(i.season>m.season||(i.season==m.season&&i.episode>m.episode))&&(best==null||i.season<best.season||(i.season==best.season&&i.episode<best.episode)))best=i;return best;}
    void savePosition(){if(video!=null&&playing!=null&&ready&&!completed){int p=video.getCurrentPosition();if(p>=0)prefs.edit().putInt("pos:"+key(playing),p).apply();}}
    void leavePlayer(){savePosition();if(video!=null)video.stopPlayback();video=null;playing=null;ready=false;setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);home();}
    @Override protected void onPause(){savePosition();if(video!=null&&video.isPlaying())video.pause();super.onPause();}
    @Override protected void onDestroy(){handler.removeCallbacks(checkpoint);savePosition();if(video!=null)video.stopPlayback();super.onDestroy();}
    @Override public void onBackPressed(){if(video!=null)leavePlayer();else super.onBackPressed();}
}
