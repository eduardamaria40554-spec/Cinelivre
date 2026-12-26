package br.com.cinelivre;
import org.junit.Test;
import static org.junit.Assert.*;
public class AnimeTest {
 @Test public void parsesAnime() throws Exception{
    SourceImporter.Result r=SiteCatalog.parse("<article class='item'><a href='anime/demo/'><img src='wp-content/a.jpg'></a><h3><a href='anime/demo/'>Demo Todos os Episodios Online</a></h3></article>",SiteCatalog.ANIME);
    assertEquals(1,r.entries.length());assertEquals("Demo",r.entries.getJSONObject(0).getString("title"));
    assertEquals(SiteCatalog.ANIME+"wp-content/a.jpg",r.entries.getJSONObject(0).getString("poster"));
    assertEquals(Anime.names.length,Anime.path.length);
 }
 @Test public void routing(){
    assertTrue(SiteCatalog.show(SiteCatalog.ANIME+"anime/demo/"));
    assertFalse(SiteCatalog.show(Anime.page(0)));
    assertTrue(SiteCatalog.episode(SiteCatalog.ANIME+"episodio/demo-episodio-1/"));
    assertFalse(SiteCatalog.owns("https://animesonlinecc.to.evil.example/"));
    assertFalse(SiteCatalog.owns("http://animesonlinecc.to/"));
 }
}