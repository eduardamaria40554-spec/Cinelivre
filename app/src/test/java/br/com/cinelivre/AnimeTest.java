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
    assertTrue(SiteCatalog.episode(SiteCatalog.ANIME+"870001"));
    assertFalse(SiteCatalog.owns("https://anitube.biz.evil.example/"));
    assertFalse(SiteCatalog.owns("http://anitube.biz/"));
 }
 @Test public void numericAnitube()throws Exception{
    SourceImporter.Result page=SiteCatalog.parse("<a href='/234893'>Naruto Clássico (Legendado) – Todos os Episódios</a><a href='/701914'>Shingeki no Kyojin – Episódio 70</a>",SiteCatalog.ANIME);
    assertEquals(2,page.entries.length());assertTrue(SiteCatalog.show(SiteCatalog.ANIME+"234893"));
    assertTrue(SiteCatalog.episode(SiteCatalog.ANIME+"701914"));
    assertTrue(SiteCatalog.match("Vingadores: Ultimato","  VINGADORES "));
    assertTrue(SiteCatalog.match("Vingadores: Era de Ultron","ultron Vingadores"));
    assertTrue(SiteCatalog.match("Naruto Clássico","naruto classico"));
 }
}