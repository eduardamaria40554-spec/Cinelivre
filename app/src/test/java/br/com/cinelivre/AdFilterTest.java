package br.com.cinelivre;
import org.junit.Test;
import static org.junit.Assert.*;
public class AdFilterTest {
 @Test public void blockAdRequests(){
   assertEquals(AdFilter.BLOCK,AdFilter.rule("https://a.doubleclick.net/x.js",false));
   assertEquals(AdFilter.BLOCK,AdFilter.rule("https://media.example/ads/intro.mp4",false));
   assertEquals(AdFilter.EMPTY_VAST,AdFilter.rule("https://player.example/vast.xml?id=12",false));
   assertEquals(AdFilter.EMPTY_VAST,AdFilter.rule("https://securepubads.g.doubleclick.net/gampad/ads?id=1",false));
 }
 @Test public void keepMovieAndDocument(){
   assertEquals(0,AdFilter.rule("https://ads.example.org/film",true));
   assertEquals(0,AdFilter.rule("https://video.example/stream/clip.m3u8?ref=ads.example",false));
   assertEquals(0,AdFilter.rule("https://notdoubleclick.net/clip.ts",false));
   assertEquals(0,AdFilter.rule("https://www.pobreflixtv.poker/filmes/online/assistir-grandes-aventuras/",false));
   assertEquals(0,AdFilter.rule("https://animesonlinecc.to/episodio/demo-episodio-1/",false));
 }
}