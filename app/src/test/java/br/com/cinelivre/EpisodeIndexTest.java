package br.com.cinelivre;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
import org.jsoup.Jsoup;
public class EpisodeIndexTest {
 @Test public void group(){
    String a=SiteCatalog.ANIME+"123456";
    assertEquals("Zatch Bell",EpisodeIndex.title("Zatch Bell Dublado – Episódio 52 – Meu amado",a));
    assertEquals("Zatch Bell",EpisodeIndex.title("Zatch Bell – Episódio 150 – Batalha Decisiva",a));
    assertEquals("Zatch Bell",EpisodeIndex.title("Zatch Bell (Legendado) - Ep. 03",a));
    assertEquals("Teste",EpisodeIndex.title("Teste – 2ª Temporada – Episódio 04",a));
    assertEquals("Teste",EpisodeIndex.title("Teste S02E04",a));
    assertEquals("Filme 2",EpisodeIndex.title("Filme 2",SiteCatalog.MOVIES+"online/filme-2/"));
 }
 @Test public void fullList(){
    String a=SiteCatalog.ANIME+"112222";
    assertEquals(SiteCatalog.ANIME+"234893",EpisodeIndex.parent(Jsoup.parse("<a href='/234893'>library_books Lista Completa</a>"),a));
    Map<String,EpisodeIndex.Row> rows=new LinkedHashMap<>();
    StringBuilder b=new StringBuilder("<title>Zatch Bell Dublado – Todos os Episódios</title>");
    for(int i=150;i>=1;i--)b.append("<a href='/").append(i+180000).append("'>Zatch Bell Dublado – Episódio ").append(i).append("</a>");
    EpisodeIndex.read(Jsoup.parse(b.toString()),a,"",rows);
    List<EpisodeIndex.Row> out=EpisodeIndex.sorted(rows);
    assertEquals(150,out.size());assertEquals(1,out.get(0).number);assertEquals(150,out.get(149).number);assertEquals("Dublado",out.get(0).lang);
 }
 @Test public void series(){
    String root=SiteCatalog.SERIES+"online/ilha-dublado-100/";
    Map<String,EpisodeIndex.Row> rows=new LinkedHashMap<>();
    EpisodeIndex.read(Jsoup.parse("<a href='/episodios/online/ilha-2x1-dublado-21/'>Episódio 1</a><a href='/episodios/online/ilha-1x10-dublado-10/'>Episódio 10</a>"),root,"",rows);
    assertEquals(2,rows.size());assertEquals(10,EpisodeIndex.sorted(rows).get(0).number);
 }
 @Test public void category()throws Exception{
    String home=SiteCatalog.ANIME,cat=home+"categoria/animes-legendados/585",ep=home+"570098";
    Map<String,String> pages=new HashMap<>();
    pages.put(ep,"<a href='"+cat+"'>library_books LISTA COMPLETA</a>");
    pages.put(cat,"<title>Zatch Bell</title><a href='"+cat+"/page/7'>7</a><a href='/570247'>Zatch Bell – Episódio 150</a>");
    pages.put(cat+"/page/7","<title>Zatch Bell</title><a href='/23856'>Zatch Bell – Todos os Episódios</a><a href='/570098'>Zatch Bell – Episódio 01</a>");
    StringBuilder full=new StringBuilder("<div class='AniPageContainerLista'>");
    for(int i=1;i<=150;i++)full.append("<a href='/").append(570097+i).append("'>Zatch Bell – Episódio ").append(i).append("</a>");
    pages.put(home+"23856",full.toString());
    Map<String,EpisodeIndex.Row> out=new LinkedHashMap<>();
    assertEquals(home+"23856",EpisodeIndex.expand(ep,"",out,pages::get));
    assertEquals(150,out.size());assertEquals("Legendado",out.get(ep).lang);
    out.clear();pages.remove(home+"23856");
    EpisodeIndex.expand(ep,"",out,pages::get);assertEquals(2,out.size());
 }
 @Test public void imagesAndLinks()throws Exception{
    String img="https://anitube.biz/wp-content/uploads/2022/08/zatch-bell.jpg";
    String card="<a href='/570423'><div class='thumb'><img src='"+img+"'></div><div class='title'>Zatch Bell – Episódio 150</div></a>";
    assertEquals(img,SiteCatalog.parse(card,SiteCatalog.ANIME+"?s=zatch").entries.getJSONObject(0).getString("poster"));
    assertTrue(SiteCatalog.viewer("https://allappinc.com/episodio/?view=a"));
    assertFalse(SiteCatalog.viewer("https://allappinc.com.example.org/episodio/?view=a"));
    assertFalse(SiteCatalog.viewer("https://allappinc.com/ad/?view=a"));
 }
}
