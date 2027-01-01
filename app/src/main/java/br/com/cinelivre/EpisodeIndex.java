package br.com.cinelivre;

import java.util.*;
import java.util.regex.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.*;

final class EpisodeIndex {
    private static final Pattern EP=Pattern.compile("(?iu)(?:^|[\\s:–—|\\-\\[(])(?:epis[oó]dio|episode|ep\\.?|cap[ií]tulo)\\s*[:#.-]?\\s*(\\d+)(?:[.,](\\d+))?\\b");
    private static final Pattern SE=Pattern.compile("(?iu)\\b(?:[st]\\s*)?(\\d+)\\s*(?:x|e)\\s*(\\d+)\\b");
    private static final Pattern SEASON=Pattern.compile("(?iu)(?:temporada\\s*(\\d+)|(\\d+)\\s*[ªºa]?\\s*temporada)");
    private static final Pattern AUDIO=Pattern.compile("(?iu)\\s*[-–—|:]?\\s*[\\[(]?(?:dublad[oa]|legendad[oa]|dub|leg|dual [aá]udio|pt-br)[\\])]?\\s*$");
    static String title(String raw,String url){
        String name=SiteCatalog.clean(raw);
        if(!SiteCatalog.series(url))return name;
        int cut=name.length();
        for(Pattern p:new Pattern[]{EP,SE,SEASON}){
            Matcher m=p.matcher(name);
            if(m.find()&&m.start()>0)cut=Math.min(cut,m.start());
        }
        name=name.substring(0,cut).replaceFirst("(?iu)\\s*(?:todos os episodios|todos os episódios|lista de episódios).*$","");
        name=name.replaceFirst("[\\s–—|:\\-\\[(]+$","");
        Matcher a=AUDIO.matcher(name);
        if(a.find()&&a.start()>0&&!Character.isLetterOrDigit(name.charAt(a.start()-1)))name=name.substring(0,a.start());
        else name=name.replaceFirst("(?iu)[\\s–—|:\\-]+[\\[(]?(?:dublad[oa]|legendad[oa]|dub|leg|dual [aá]udio|pt-br)[\\])]?$","");
        name=name.replaceFirst("[\\s–—|:\\-]+$","").trim();
        if((name.isEmpty()||EP.matcher(name).lookingAt()||SE.matcher(name).lookingAt())&&!SiteCatalog.anime(url)){
            String path=SourceImporter.pathOf(url).replaceFirst("^/episodios/online/","").replaceFirst("-\\d+x\\d+.*$","").replace('-',' ');
            if(!path.isEmpty())name=Character.toUpperCase(path.charAt(0))+path.substring(1);
        }
        return name.isEmpty()?raw:name;
    }
    static String key(String raw,String url){
        return SiteCatalog.brand(url)+"|"+SiteCatalog.fold(title(raw,url));
    }
    static String audio(String raw){
        String s=SiteCatalog.fold(raw);
        if(s.matches(".*\\b(dublado|dub|dublada)\\b.*"))return "Dublado";
        if(s.matches(".*\\b(legendado|leg|legendada)\\b.*"))return "Legendado";
        return "";
    }
    static final class Row {
        final String url,lang,label;
        final int season,number;
        Row(String url,String name,String fallback){
            this.url=url;
            String audio=audio(name);
            lang=audio.isEmpty()?fallback:audio;
            Matcher se=SE.matcher(SiteCatalog.anime(url)?name:SourceImporter.pathOf(url));
            Matcher ep=EP.matcher(name),sn=SEASON.matcher(name);
            int t=0,n=-1;String frac="";
            if(se.find()){t=num(se.group(1));n=num(se.group(2));}
            else if(ep.find()){n=num(ep.group(1));if(ep.group(2)!=null)frac="."+ep.group(2);}
            else if(name.trim().matches("[0-9]{1,6}"))n=num(name.trim());
            if(t==0&&sn.find())t=num(sn.group(1)==null?sn.group(2):sn.group(1));
            number=n;season=t;
            label=(t>0?"T"+t+"  ·  ":"")+(n>=0?"Episódio "+n+frac:name)+(lang.isEmpty()?"":"  ·  "+lang);
        }
        static int num(String s){try{return Integer.parseInt(s);}catch(Exception e){return -1;}}
    }
    static String parent(Document doc,String url){
        for(Element a:doc.select("a[href]")){
            String dest=SourceImporter.resolve(url,a.attr("href")).split("[?#]",2)[0];
            if(!SiteCatalog.listOrDetail(dest)||SiteCatalog.anime(url)!=SiteCatalog.anime(dest)||dest.equals(url))continue;
            String label=SiteCatalog.fold(a.text()+" "+a.attr("title")+" "+a.attr("aria-label"));
            if(SiteCatalog.category(dest)&&label.contains("lista completa"))return dest;
            if(label.contains("lista completa")||label.contains("todos os episodios")||label.contains("lista de episodios")||(!SiteCatalog.anime(url)&&SiteCatalog.show(dest)&&a.closest(".controles")!=null))return dest;
        }
        return "";
    }
    static int read(Document doc,String url,String lang,Map<String,Row> rows){
        int count=0;
        String hint=audio(doc.title());if(!hint.isEmpty())lang=hint;
        boolean scoped=doc.selectFirst(".AniPageContainerLista a[href]")!=null;
        for(Element a:doc.select(scoped?".AniPageContainerLista a[href]":"a[href]")){
            String dest=SourceImporter.resolve(url,a.attr("href")).split("[?#]",2)[0];
            if(dest.equals(url)||!SiteCatalog.detail(dest)||SiteCatalog.anime(url)!=SiteCatalog.anime(dest))continue;
            if(!SiteCatalog.anime(dest)&&!SiteCatalog.episode(dest))continue;
            if(a.closest("nav,footer,aside,.related,.recommendations")!=null)continue;
            String label=SiteCatalog.clean(a.selectFirst(".title")==null?a.text():a.selectFirst(".title").text());
            if(label.isEmpty()||(!EP.matcher(label).find()&&!a.attr("title").isEmpty()))label=a.attr("title");
            label=label.replaceFirst("(?i)^assistir +","");
            Row row=new Row(dest,label,lang);
            if(row.number<0)continue;
            if(!scoped&&SiteCatalog.anime(dest)&&EP.matcher(label).find()){
                String base=title(label,dest);
                if(!base.equals(label)&&!SiteCatalog.fold(doc.title()).contains(SiteCatalog.fold(base))&&!doc.title().isEmpty())continue;
            }
            rows.put(dest,row);count++;
            if(count>=3500)break;
        }
        return count;
    }
    static List<Row> sorted(Map<String,Row> rows){
        ArrayList<Row> out=new ArrayList<>(rows.values());
        out.sort(Comparator.comparingInt((Row r)->r.season).thenComparingInt(r->r.number).thenComparing(r->r.lang));
        return out;
    }
    interface Pages {String get(String url)throws Exception;}
    static String expand(String url,String lang,Map<String,Row> rows)throws Exception{
        return expand(url,lang,rows,SourceImporter::episodePage);
    }
    static String expand(String url,String lang,Map<String,Row> rows,Pages pages)throws Exception{
        Document doc=Jsoup.parse(pages.get(url),url);
        String list=doc.selectFirst(".AniPageContainerLista a")==null?parent(doc,url):"";
        if(SiteCatalog.category(list)){
            String root=SourceImporter.pathOf(list).replaceFirst("(/page/[0-9]+)?/?$","");
            if(root.contains("animes-legendados"))lang="Legendado";
            if(root.contains("animes-dublados"))lang="Dublado";
            TreeMap<Integer,String> queue=new TreeMap<>();
            Set<Integer> seen=new HashSet<>();queue.put(1,list);
            boolean partial=false;
            while(!queue.isEmpty()&&seen.size()<160){
                Map.Entry<Integer,String> page=queue.pollLastEntry();
                if(!seen.add(page.getKey()))continue;
                String addr=page.getValue();
                Document cat;
                try{cat=Jsoup.parse(pages.get(addr),addr);}catch(Exception e){partial=true;continue;}
                read(cat,addr,lang,rows);
                for(Element a:cat.select("a[href]")){
                    String u=SourceImporter.resolve(addr,a.attr("href")).split("[?#]",2)[0];
                    if(SiteCatalog.category(u)){
                        String p=SourceImporter.pathOf(u).replaceFirst("/$","");
                        if(p.startsWith(root+"/page/")){
                            int n=Row.num(p.substring(p.lastIndexOf('/')+1));
                            if(n>1&&!seen.contains(n))queue.put(n,u);
                        }
                    }else if(SiteCatalog.numeric(u)&&SiteCatalog.fold(a.text()+" "+a.attr("title")).contains("todos os episodios")){
                        String name=title(a.text().replaceFirst("(?i)^assistir +",""),u);
                        if(!name.isEmpty()&&!SiteCatalog.fold(cat.title()).contains(SiteCatalog.fold(name))&&!cat.title().isEmpty())continue;
                        try{
                            Document full=Jsoup.parse(pages.get(u),u);
                            Map<String,Row> complete=new LinkedHashMap<>();
                            if(read(full,u,lang,complete)>0&&complete.keySet().containsAll(rows.keySet())){
                                rows.putAll(complete);SiteCatalog.classify(u,true);return u;
                            }
                        }catch(Exception ignored){}
                    }
                }
            }
            return partial||!queue.isEmpty()||rows.isEmpty()?"":list;
        }
        if(!list.isEmpty()){
            url=list;doc=Jsoup.parse(pages.get(list),list);
        }else if(SiteCatalog.numeric(url)&&doc.selectFirst("#player")!=null&&doc.selectFirst(".AniPageContainerLista")==null)return "";
        int n=read(doc,url,lang,rows);
        if(n>0){SiteCatalog.classify(url,true);return url;}
        return "";
    }
}
