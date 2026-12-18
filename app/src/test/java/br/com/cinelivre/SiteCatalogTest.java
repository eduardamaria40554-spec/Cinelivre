package br.com.cinelivre;

import org.junit.Test;
import static org.junit.Assert.*;

public final class SiteCatalogTest {
    private static final String SAMPLE =
        "<html><nav><a href='/filmes'>Filmes</a></nav><ul><li><article class='post dfx fcl movies'>"+
        "<h2 class='entry-title'>Luz &amp; Mar</h2><span class='vote'>TMDB 7</span>"+
        "<img loading='lazy' src='//image.tmdb.org/t/p/w500/demo.jpg' alt='Image Luz e Mar'>"+
        "<span class='year'>2026</span><a class='lnk-blk' href='/filme/assistir-luz-e-mar-online/'></a>"+
        "</article></li></ul><article><h2 class='entry-title'>Ilhas</h2><img data-src='/capa.jpg'>"+
        "<a href='https://gofilmes.skin/serie/assistir-ilhas-online/'></a></article>"+
        "<a href='/filme/assistir-luz-e-mar-online/?ref=duplicate'>Outro</a>"+
        "<a href='/filmes/page/2/'>PRÓXIMO</a></html>";

    @Test public void acceptsTheOriginalHomeAddress()throws Exception{
        SourceImporter.Result r=SourceImporter.parse(SAMPLE,"https://gofilmes.skin/","");
        assertEquals(2,r.entries.length());assertEquals(1,r.skipped);
        assertEquals("Luz & Mar",r.entries.getJSONObject(0).getString("title"));
        assertEquals("2026",r.entries.getJSONObject(0).getString("year"));
        assertEquals("https://image.tmdb.org/t/p/w342/demo.jpg",r.entries.getJSONObject(0).getString("poster"));
        assertEquals("https://gofilmes.skin/filme/assistir-luz-e-mar-online/",r.entries.getJSONObject(0).getString("url"));
        assertEquals("Série",r.entries.getJSONObject(1).getString("kind"));
        assertEquals("https://gofilmes.skin/capa.jpg",r.entries.getJSONObject(1).getString("poster"));
        assertEquals("https://gofilmes.skin/filmes/page/2/",r.next);
    }
    @Test public void rejectsUntrustedNavigationAndCovers()throws Exception{
        assertFalse(SiteCatalog.owns("https://gofilmes.skin.outro.example/"));
        assertFalse(SiteCatalog.owns("https://gofilmes.skin@outro.example/"));
        assertFalse(SiteCatalog.owns("https://a@gofilmes.skin/"));
        assertFalse(SiteCatalog.owns("http://gofilmes.skin/"));
        assertFalse(SiteCatalog.owns("javascript:doSomething()"));
        assertFalse(SiteCatalog.owns("https://gofilmes.skin:8070/"));
        assertEquals("",SiteCatalog.safeCover(SiteCatalog.HOME,"https://image.tmdb.org.outro.example/t/p/w342/p.jpg"));
        assertTrue(SiteCatalog.owns("https://www.gofilmes.skin/"));
        assertTrue(SiteCatalog.owns(SiteCatalog.fixInput(" gofilmes.skin ")));
        String html="<a href='https://other.example/filme/invalido/'>Ignorar</a>"+SAMPLE;
        assertEquals(2,SiteCatalog.parse(html,SiteCatalog.HOME).entries.length());
    }
    @Test public void ignoresSuggestionsOnDetails()throws Exception{
        String url=SiteCatalog.HOME+"serie/assistir-ilhas-online/";
        SourceImporter.Result r=SourceImporter.parse("<article><h1>Ilhas</h1></article>"+SAMPLE,url,"");
        assertEquals(1,r.entries.length());assertEquals("Ilhas",r.entries.getJSONObject(0).getString("title"));
        assertEquals("Série",r.entries.getJSONObject(0).getString("kind"));
        assertTrue(SiteCatalog.detail(url));
        assertFalse(SiteCatalog.detail(SiteCatalog.MOVIES));
    }
    @Test public void paginationAndSearch()throws Exception{
        assertEquals("https://gofilmes.skin/?s=a%C3%A7%C3%A3o+%26+mar",SiteCatalog.query(" ação & mar "));
        String html="<a class='page-link' href='/filmes/page/1/'>1</a><a class='page-link' href='/filmes/page/3/'>3</a>"+
            "<a href='/filme/filme-do-dia/'>Filme do dia</a>";
        assertEquals(SiteCatalog.MOVIES+"page/3/",SiteCatalog.parse(html,SiteCatalog.MOVIES+"page/2/").next);
    }
    @Test public void noResultsSeparateFromFailure()throws Exception{
        assertEquals(0,SiteCatalog.parse("<h1>Nenhum resultado</h1>",SiteCatalog.query("xyz")).entries.length());
        try{SiteCatalog.parse("<div>Indisponível</div>",SiteCatalog.HOME);fail("Unexpected HTML");}
        catch(java.io.IOException e){assertTrue(e.getMessage().contains("Coletar"));}
    }
    @Test public void onlySiteDetailsOpenInWebPlayer(){
        assertTrue(SiteCatalog.detail("https://gofilmes.skin/filme/assistir-teste-online/"));
        assertFalse(SiteCatalog.detail("https://gofilmes.skin/series/"));
        assertFalse(SiteCatalog.detail("https://other.example/serie/video/"));
        assertFalse(SiteCatalog.detail("https://cdn.example/v.mp4"));
    }
}
