package br.com.cinelivre;
import org.junit.Test;
import static org.junit.Assert.*;
public class GenresTest {
    @Test public void routes(){
        assertEquals(Genres.names.length,Genres.slugs.length);
        for(int i=0;i<Genres.names.length;i++)for(String t:new String[]{"Início","Filmes","Séries"})assertTrue(SiteCatalog.owns(Genres.page(t,i)));
        assertEquals(SiteCatalog.HOME+"category/aventura/",Genres.page("Filmes",1));
        assertEquals(SiteCatalog.HOME+"category/action-adventure/",Genres.page("Séries",1));
    }
    @Test public void combine(){
        String a=SiteCatalog.HOME+"filme/a/",b=SiteCatalog.HOME+"serie/b/";
        assertTrue(Genres.matches("Filmes",a,"2025","2025"));
        assertFalse(Genres.matches("Filmes",b,"2025","2025"));
        assertFalse(Genres.matches("Séries",a,"2024",""));
        assertFalse(Genres.matches("Séries",b,"2024","2023"));
        assertTrue(Genres.matches("Séries",b,"2024",""));
    }
}