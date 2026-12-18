package br.com.cinelivre;
import org.junit.Test;
import static org.junit.Assert.*;

public class SourceImporterTest {
    @Test public void m3uImportsTitlesAndResolvesUrls() throws Exception {
        SourceImporter.Result r=SourceImporter.parse("#EXTM3U\n#EXTINF:-1 group-title=\"A,B\",Filme A\nmovie.mp4\n#EXTINF:-1,Filme B\nhttps://media.example/b.mp4\n#EXTINF:-1,Duplicado\nmovie.mp4\nhttp://example.org/insecure.mp4\n","https://media.example/folder/list.m3u","");
        assertEquals("M3U",r.format);assertEquals(2,r.entries.length());assertEquals(2,r.skipped);
        assertEquals("Filme A",r.entries.getJSONObject(0).getString("title"));
        assertEquals("https://media.example/folder/movie.mp4",r.entries.getJSONObject(0).getString("url"));
    }
    @Test public void hlsSegmentsAreNotCatalogItems() throws Exception {
        SourceImporter.Result r=SourceImporter.parse("#EXTM3U\n#EXT-X-VERSION:3\n#EXT-X-TARGETDURATION:8\n#EXTINF:8,\nseg1.ts\n#EXTINF:8,\nseg2.ts\n","https://media.example/stream.m3u8","Stream");
        assertEquals("HLS (M3U8)",r.format);assertEquals(1,r.entries.length());
        assertEquals("https://media.example/stream.m3u8",r.entries.getJSONObject(0).getString("url"));
    }
    @Test public void jsonObjectsAndEpisodes() throws Exception {
        SourceImporter.Result r=SourceImporter.parse("{\"items\":[{\"title\":\"Episódio\",\"kind\":\"Série\",\"series\":\"A\",\"season\":2,\"episode\":3,\"url\":\"ep.mp4\"},{\"title\":\"Inválido\",\"url\":\"http://media.example/no.mp4\"}]}","https://media.example/catalog.json","");
        assertEquals(1,r.entries.length());assertEquals(1,r.skipped);
        assertEquals(3,r.entries.getJSONObject(0).getInt("episode"));
        assertEquals("https://media.example/ep.mp4",r.entries.getJSONObject(0).getString("url"));
    }
    @Test public void htmlRejectedClearly() throws Exception {
        try{SourceImporter.parse("<html><body>Website</body></html>","https://media.example/","");fail("HTML must be rejected");}
        catch(java.io.IOException e){assertTrue(e.getMessage().contains("HTML"));}
    }
    @Test public void emptyJsonRejected() throws Exception {
        try{SourceImporter.parse("[]","https://media.example/catalog.json","");fail("Empty list must be rejected");}
        catch(java.io.IOException e){assertTrue(e.getMessage().contains("sem títulos válidos"));}
    }
    @Test public void directVideoTitle() throws Exception {
        SourceImporter.Result r=SourceImporter.single("MP4","https://media.example/Big_Buck_Bunny.mp4?token=abc","");
        assertEquals("Big Buck Bunny",r.entries.getJSONObject(0).getString("title"));
    }
}
