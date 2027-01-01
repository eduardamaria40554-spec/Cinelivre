package br.com.cinelivre;

import org.json.JSONArray;
import org.json.JSONObject;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.util.HashSet;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parser for visible public title cards. Players stay inside their original pages. */
final class SiteCatalog {
    static final String ANIME="https://www.anitube.biz/";
    static boolean anime(String url){return owns(url)&&URI.create(url).getHost().toLowerCase(Locale.ROOT).endsWith("anitube.biz");}
    static final java.util.Set<String> shows=java.util.concurrent.ConcurrentHashMap.newKeySet();
    static boolean numeric(String url){return anime(url)&&SourceImporter.pathOf(url).matches("/[0-9]{1,12}/?");}
    static void classify(String url,boolean list){
        if(!numeric(url))return;
        String id=SourceImporter.pathOf(url).replace("/","");
        if(list)shows.add(id);else shows.remove(id);
    }
    static boolean show(String url){if(numeric(url))return shows.contains(SourceImporter.pathOf(url).replace("/",""));return owns(url)&&SourceImporter.pathOf(url).matches(anime(url)?"/anime/[^/]+/?":"/series/online/[^/]+/?");}
    static boolean episode(String url){if(numeric(url))return !show(url);return owns(url)&&SourceImporter.pathOf(url).matches(anime(url)?"/episodio/[^/]+/?":"/episodios/online/[^/]+/?");}
    static String brand(String u){return anime(u)?"Anitube":"Pobreflix";}
    static final String HOME = "https://www.pobreflixtv.poker/";
    static final String MOVIES = HOME + "filmes/";
    static final String SERIES = HOME + "series/";
    private static final Pattern DETAIL = Pattern.compile("^/(filmes|series|episodios)/online/[^/]+/?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern PAGE = Pattern.compile("/page/(\\d+)(?:/|$)");
    private static final Pattern YEAR = Pattern.compile("\\b(?:19|20)\\d{2}\\b");
    static String plain(String q){
        return java.text.Normalizer.normalize(clean(q),java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+","");
    }
    static String fold(String q){return plain(q).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+"," ").trim();}
    static boolean match(String title,String q){
        String t=fold(title);
        for(String part:fold(q).split(" "))if(!t.contains(part))return false;
        return true;
    }
    static String query(String q) {
        try {return HOME+"buscar/?q="+URLEncoder.encode(plain(q),"UTF-8");}
        catch(Exception e){throw new IllegalArgumentException("Busca inválida");}
    }
    static boolean owns(String url) {
        try {
            URI u = new URI(url);
            if(!"https".equalsIgnoreCase(u.getScheme()) || u.getUserInfo()!=null ||
               (u.getPort()!=-1 && u.getPort()!=443) || url.indexOf('\\')>=0) return false;
            return "anitube.biz".equalsIgnoreCase(u.getHost())||"www.anitube.biz".equalsIgnoreCase(u.getHost())||"pobreflixtv.poker".equalsIgnoreCase(u.getHost()) || "www.pobreflixtv.poker".equalsIgnoreCase(u.getHost());
        } catch(Exception e){return false;}
    }
    static String fixInput(String s){
        String x=s.trim();
        if(x.matches("(?i)^(www[.])?anitube[.]biz([/?].*)?$"))x="https://"+x;
        if(anime(x))return SourceImporter.pathOf(x).equals("/.")?ANIME:x;
        if(x.matches("(?i)^(www\\.)?pobreflixtv[.]poker([/?].*)?$"))x="https://"+x;
        if(owns(x)&&SourceImporter.pathOf(x).isEmpty()&&x.indexOf('?')<0)return HOME;
        return x;
    }
    static boolean detail(String url){return anime(url)?show(url)||episode(url):owns(url)&&DETAIL.matcher(SourceImporter.pathOf(url)).matches();}
    static boolean category(String u){return anime(u)&&SourceImporter.pathOf(u).matches("/categoria/[^/]+/[^/]+(?:/page/[0-9]+)?/?");}
    static boolean listOrDetail(String u){return category(u)||detail(u);}
    static boolean gate(String u){return anime(u)&&SourceImporter.pathOf(u).matches("/x2episodio/?")&&u.matches(".*[?&]id=[^&#]+.*");}
    static boolean viewer(String url){
        try{
            URI u=new URI(url);
            return "https".equalsIgnoreCase(u.getScheme())&&"allappinc.com".equalsIgnoreCase(u.getHost())&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)
                &&u.getRawPath().matches("/episodio/?")&&u.getRawQuery()!=null&&u.getRawQuery().matches("(?:.*&)?view=[^&]+.*");
        }catch(Exception e){return false;}
    }
    static boolean series(String url){return anime(url)?detail(url):show(url)||episode(url);}
    static String clean(String value) {return value.replaceAll("\\s+"," ").trim();}
    static String limited(String s,int count){return s.length()<=count?s:s.substring(0,count);}
    static String label(String url){
        String path = SourceImporter.pathOf(url).replaceFirst("/$","");
        if(!anime(url))path=path.replaceFirst("-(dublado|legendado|dual)-[0-9]+$","");
        String s=path.substring(path.lastIndexOf('/')+1).replaceFirst("^assistir-","").replaceFirst("-online$","").replace('-',' ').trim();
        if(s.isEmpty())return "Pobreflix";
        return s.substring(0,1).toUpperCase(Locale.ROOT)+s.substring(1);
    }
    static String safeCover(String base,String value){
        if(value==null||value.trim().isEmpty()||value.length()>1400)return "";
        String src=value.trim().replace(" ","%20");
        if(src.startsWith("http://anitube.biz/")||src.startsWith("http://www.anitube.biz/"))src="https"+src.substring(4);
        String url=SourceImporter.resolve(base,src);
        try{
            URI u=new URI(url);
            if(owns(url))return url;
            if("image.tmdb.org".equalsIgnoreCase(u.getHost())&&(u.getPort()==443||u.getPort()==-1)&&u.getPath().startsWith("/t/p/"))
                return url.replace("/t/p/original/","/t/p/w342/").replace("/t/p/w500/","/t/p/w342/");
        }catch(Exception ignored){}
        return "";
    }
    static String cover(Element card,String base){
        for(Element img:card.select(".thumb img, img, picture source")){
            for(String attr:new String[]{"data-src","data-lazy-src","data-original","data-lazy","data-srcset","srcset","src"}){
                String raw=img.attr(attr);if(attr.endsWith("srcset"))raw=raw.trim().split("[ ,]",2)[0];
                String url=safeCover(base,raw);
                if(!url.isEmpty())return url;
            }
        }
        return "";
    }
    static String text(Element card,String selector){
        Element el=card.selectFirst(selector);
        return el==null?"":clean(el.text());
    }
    static JSONObject card(String url,String title,String cover,String date)throws Exception{
        JSONObject item=SourceImporter.entry(url,limited(title.isEmpty()?label(url):title,240));
        item.put("kind",anime(url)?"Anime":series(url)?"Série":"Filme").put("poster",cover);
        Matcher year=YEAR.matcher(date);
        if(year.find())item.put("year",year.group());
        return item;
    }
    private static int page(String url) {
        Matcher m=PAGE.matcher(SourceImporter.pathOf(url));
        if(m.find())try{return Integer.parseInt(m.group(1));}catch(NumberFormatException ignored){}
        return 1;
    }
    static SourceImporter.Result parse(String html,String base)throws Exception{
        if(!owns(base))throw new IOException("Este site HTML não é compatível. Use o endereço do Pobreflix ou uma fonte de vídeo direta.");
        Document doc=Jsoup.parse(html,base);
        boolean hasShows=anime(base)&&doc.selectFirst("article a[href*=\"anime/\"]")!=null;
        JSONArray items=new JSONArray();
        HashSet<String> seen=new HashSet<>();
        if(detail(base)) {
            String title=text(doc,"h1.entry-title, article h1, h1");
            Element hero=doc.selectFirst("article");
            items.put(card(base,title,hero==null?"":cover(hero,base),hero==null?"":text(hero,".year,.date")));
            return new SourceImporter.Result(brand(base),items,0,"",base);
        }
        int duplicates=0;
        if(!anime(base))doc.select("a.coolButton").remove();
        else doc.select("nav,footer").remove();
        for(Element link:doc.select("a[href]")){
            String dest=SourceImporter.resolve(base,link.attr("href"));
            if(anime(base)&&!anime(dest)||!anime(base)&&anime(dest))continue;
            if(anime(base)&&!SourceImporter.pathOf(base).startsWith("/episodio/")&&!show(dest)&&hasShows)continue;
            if(!detail(dest)||dest.length()>2400)continue;
            dest=dest.split("[?#]",2)[0];
            String key=SourceImporter.pathOf(dest).replaceFirst("/$","");
            if(!seen.add(key)){duplicates++;continue;}
            Element container=(link.hasClass("block")||numeric(dest)&&!link.text().trim().isEmpty()&&link.selectFirst("img")!=null)?link:link.closest("article, .result-item, .post, .movie, .item, li");
            if(container==null)container=link;
            String title=text(container,".entry-title, h2, h3, .title");
            if(numeric(dest)&&!link.text().trim().isEmpty())title=clean(link.text());
            if(title.isEmpty())title=clean(link.attr("title"));
            if(title.isEmpty())title=clean(link.text());
            Element image=container.selectFirst("img[alt]");
            if(title.isEmpty()&&image!=null)title=clean(image.attr("alt")).replaceFirst("(?i)^image\\s+","");
            if(numeric(dest)){
                String hint=fold(title+" "+link.attr("title"));
                if(hint.contains("todos os episodios")||hint.contains("lista de episodios"))classify(dest,true);
            }
            if(anime(base))title=title.replaceFirst("(?i) *[–—-]? *todos os epis[oó]dios.*$","").replaceFirst("(?i) +todos os epis[oó]dios( online)?$","");
            items.put(card(dest,title,cover(container,base),text(container,".year, .date, time, .info p")));
            if(items.length()>=200)break;
        }
        String next="";
        for(Element link:doc.select("a[href]")){
            String dest=SourceImporter.resolve(base,link.attr("href"));
            if(!owns(dest)||anime(dest)!=anime(base)||dest.equals(base)||detail(dest))continue;
            String txt=link.text().trim().toLowerCase(Locale.ROOT);
            if(link.hasClass("arrow_pag")&&page(dest)==page(base)+1||link.attr("rel").equalsIgnoreCase("next")||link.hasClass("next")||txt.equals("próximo")||txt.equals("próxima")||txt.equals("proximo")||txt.equals("next")){
                next=dest;break;
            }
            if(next.isEmpty()&&page(dest)==page(base)+1&&(anime(base)||link.hasClass("page-link")||link.hasAttr("data-page")))next=dest;
        }
        if(items.length()==0){
            String t=doc.text().toLowerCase(Locale.ROOT);
            if(t.contains("nenhum resultado")||t.contains("nada encontrado")||t.contains("nenhum título")||t.contains("no results")||t.contains("não encontrado")||t.contains("não encontramos"))
                return new SourceImporter.Result(brand(base),items,0,"",base);
            throw new IOException("A página abriu, mas não encontrei os cartões do catálogo. Abra o site no app para conferir e toque em “Coletar”.");
        }
        return new SourceImporter.Result(brand(base),items,duplicates,next,base);
    }
}
