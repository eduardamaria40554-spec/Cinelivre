package br.com.cinelivre;

import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class SourceImporter {
    static final int MAX_BYTES = 4 * 1024 * 1024, MAX_ITEMS = 1000;
    static final class Result {
        final String format; final JSONArray entries; final int skipped;
        final String next, page;
        Result(String format, JSONArray entries, int skipped){this(format,entries,skipped,"","");}
        Result(String format, JSONArray entries, int skipped, String next, String page){
            this.format=format;this.entries=entries;this.skipped=skipped;this.next=next;this.page=page;
        }
    }
    static boolean valid(String value){
        try { URI u=new URI(value); return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null; }
        catch(Exception e){return false;}
    }
    static String resolve(String base,String path){
        try{String value=new URI(base).resolve(path.trim()).toString();return valid(value)?value:"";}catch(Exception e){return "";}
    }
    static String titleFrom(String u){
        try{String p=new URI(u).getPath();String s=p==null?"":p.substring(p.lastIndexOf('/')+1);s=s.replaceFirst("(?i)\\.(mp4|m3u8|m3u)$","").replace('_',' ');return s.trim().isEmpty()?"Vídeo importado":s;}catch(Exception e){return "Vídeo importado";}
    }
    static String pathOf(String u){try{String p=new URI(u).getPath();return p==null?"":p.toLowerCase(Locale.ROOT);}catch(Exception e){return "";}}
    static JSONObject entry(String u,String title)throws JSONException{
        return new JSONObject().put("title",title.trim().isEmpty()?titleFrom(u):title.trim()).put("url",u).put("kind","Filme");
    }
    static Result single(String format,String u,String title)throws JSONException{
        return new Result(format,new JSONArray().put(entry(u,title)),0);
    }
    static String htmlError(){
        return "Este site HTML não é compatível. Cole o endereço do Pobreflix ou Anitube ou um link direto de catálogo ou vídeo.";
    }
    static Result fetch(String source,String title)throws Exception {return fetch(source,title,null);}
    static String episodePage(String url)throws Exception{
        if(!SiteCatalog.listOrDetail(url))throw new IOException("Página inválida");
        StringBuilder html=new StringBuilder();
        fetch(url,"",html);
        return html.toString();
    }
    private static Result fetch(String source,String title,StringBuilder html)throws Exception {
        if(!valid(source))throw new IOException("O endereço precisa ser HTTPS válido.");
        HttpURLConnection c=null; String current=source;long deadline=System.currentTimeMillis()+45000;
        try {
            for(int redirects=0;;redirects++){
                if(System.currentTimeMillis()>deadline)throw new IOException("O servidor demorou demais para responder.");
                c=(HttpURLConnection)new URL(current).openConnection();
                c.setInstanceFollowRedirects(false);c.setConnectTimeout(10000);c.setReadTimeout(10000);
                c.setRequestProperty("Accept",SiteCatalog.owns(current)?"text/html,application/xhtml+xml":"application/json, application/vnd.apple.mpegurl, application/x-mpegURL, video/mp4, */*;q=0.5");
                if(SiteCatalog.owns(current))c.setRequestProperty("Accept-Language","pt-BR,pt;q=0.9");
                int code=c.getResponseCode();
                if(code==301||code==302||code==303||code==307||code==308){
                    String loc=c.getHeaderField("Location");String next=loc==null?"":resolve(current,loc);c.disconnect();c=null;
                    if(redirects>=5||next.isEmpty()||(SiteCatalog.owns(current)&&!SiteCatalog.owns(next)))throw new IOException("Redirecionamento inválido ou não HTTPS.");
                    current=next;continue;
                }
                if(code!=200&&code!=206){
                    if(code==401||code==403)throw new IOException("HTTP "+code+": acesso negado. Verifique a autorização da fonte.");
                    if(code==404)throw new IOException("HTTP 404: endereço não encontrado.");
                    throw new IOException("O servidor respondeu HTTP "+code+".");
                }
                break;
            }
            String ct=Objects.toString(c.getContentType(),"").toLowerCase(Locale.ROOT);
            if((ct.contains("text/html")||ct.contains("application/xhtml"))&&!SiteCatalog.owns(current))throw new IOException(htmlError());
            if(ct.contains("video/mp4"))return single("MP4",current,title);
            try(InputStream in=c.getInputStream()){
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                byte[] first=new byte[512];int n=0;
                while(n<first.length){if(System.currentTimeMillis()>deadline)throw new IOException("Tempo limite excedido.");int k=in.read(first,n,first.length-n);if(k<0)break;n+=k;if(n>=12&&first[4]=='f'&&first[5]=='t'&&first[6]=='y'&&first[7]=='p')return single("MP4",current,title);}
                String prefix=new String(first,0,n,StandardCharsets.UTF_8).replace("\uFEFF","").trim();
                if(prefix.startsWith("<")&&!SiteCatalog.owns(current))throw new IOException(htmlError());
                if(pathOf(current).endsWith(".mp4")&&!prefix.startsWith("[")&&!prefix.startsWith("{")&&!prefix.startsWith("#EXTM3U")&&!ct.contains("text/")&&!ct.contains("json"))throw new IOException("O endereço termina em MP4, mas o servidor não retornou um vídeo MP4 reconhecível.");
                out.write(first,0,n);byte[] buffer=new byte[8192];int k;
                while((k=in.read(buffer))!=-1){if(System.currentTimeMillis()>deadline)throw new IOException("Tempo limite excedido.");if(out.size()+k>MAX_BYTES)throw new IOException("Catálogo excede 4 MB. Divida a lista em partes menores.");out.write(buffer,0,k);}
                String content=new String(out.toByteArray(),StandardCharsets.UTF_8);
                if(html!=null){
                    if(!SiteCatalog.listOrDetail(current)||SiteCatalog.anime(current)!=SiteCatalog.anime(source))throw new IOException("Página inválida");
                    html.append(content);return null;
                }
                return parse(content,current,title);
            }
        }catch(SocketTimeoutException e){throw new IOException("Tempo limite: o servidor não respondeu. Tente novamente ou verifique a URL.");}
        catch(UnknownHostException e){throw new IOException("Não foi possível localizar o servidor. Verifique o domínio e a conexão.");}
        catch(javax.net.ssl.SSLException e){throw new IOException("Falha na conexão segura HTTPS. Verifique o certificado do servidor.");}
        finally{if(c!=null)c.disconnect();}
    }
    static Result parse(String raw,String base,String title)throws Exception{
        raw=raw.replace("\uFEFF","").trim();
        if(raw.isEmpty())throw new IOException("A fonte retornou uma resposta vazia.");
        if(raw.startsWith("<"))return SiteCatalog.parse(raw,base);
        if(raw.startsWith("#EXTM3U")){
            // HLS is one stream. Segment and rendition URIs are not separate movies.
            if(raw.contains("#EXT-X-"))return single("HLS (M3U8)",base,title);
            JSONArray entries=new JSONArray();int skipped=0;String pending="";
            HashSet<String> seen=new HashSet<>();
            for(String line:raw.split("\\r?\\n")){
                line=line.trim();if(line.isEmpty())continue;
                if(line.startsWith("#EXTINF:")){pending=m3uTitle(line);continue;}
                if(line.startsWith("#"))continue;
                String url=resolve(base,line);
                if(url.isEmpty()||!seen.add(url)){skipped++;pending="";continue;}
                if(entries.length()>=MAX_ITEMS)throw new IOException("A lista tem mais de 1000 títulos. Divida em listas menores.");
                entries.put(entry(url,pending));pending="";
            }
            if(entries.length()==0)throw new IOException("Playlist M3U sem endereços HTTPS válidos.");
            return new Result("M3U",entries,skipped);
        }
        if(raw.startsWith("[")||raw.startsWith("{")){
            JSONArray src;
            try{
                Object v=new JSONTokener(raw).nextValue();
                if(v instanceof JSONArray)src=(JSONArray)v;
                else if(v instanceof JSONObject){
                    JSONObject obj=(JSONObject)v;src=null;
                    for(String key:new String[]{"items","catalog","videos","results"})if(obj.optJSONArray(key)!=null){src=obj.optJSONArray(key);break;}
                    if(src==null&&obj.has("url"))src=new JSONArray().put(obj);
                    if(src==null)throw new IOException("JSON sem lista de vídeos. Use uma lista ou um objeto com items, catalog, videos ou results.");
                }else throw new IOException("Formato JSON incompatível.");
            }catch(JSONException e){throw new IOException("Arquivo JSON inválido. Verifique a estrutura do catálogo.");}
            JSONArray entries=new JSONArray();HashSet<String> seen=new HashSet<>();int skipped=0;
            for(int i=0;i<src.length();i++){
                JSONObject obj=src.optJSONObject(i);if(obj==null){skipped++;continue;}
                String value=obj.optString("url","").trim();
                String url=value.isEmpty()?"":resolve(base,value);
                String name=obj.optString("title","").trim(),kind=obj.optString("kind","Filme");
                if(url.isEmpty()||name.isEmpty()||!(kind.equals("Filme")||kind.equals("Série"))||!seen.add(url)){skipped++;continue;}
                if(entries.length()>=MAX_ITEMS)throw new IOException("O catálogo tem mais de 1000 títulos. Divida em arquivos menores.");
                obj.put("url",url);obj.put("title",name);obj.put("kind",kind);entries.put(obj);
            }
            if(entries.length()==0)throw new IOException("JSON sem títulos válidos. Cada item precisa de title e url HTTPS.");
            return new Result("JSON",entries,skipped);
        }
        throw new IOException("Formato não reconhecido. Use JSON, M3U, HLS/M3U8 ou um vídeo MP4 direto.");
    }
    static String m3uTitle(String line){
        boolean quote=false;for(int i=0;i<line.length();i++){char ch=line.charAt(i);if(ch=='"')quote=!quote;else if(ch==','&&!quote)return line.substring(i+1).trim();}return "";
    }
}
