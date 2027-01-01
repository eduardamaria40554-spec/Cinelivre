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
}