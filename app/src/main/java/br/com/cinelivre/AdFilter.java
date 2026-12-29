package br.com.cinelivre;

import java.net.URI;
import java.util.Locale;
import java.util.HashSet;
import java.util.Arrays;
import java.util.Set;
import java.util.regex.Pattern;

/** No network lookup, cookies or request data leave the device. */
final class AdFilter {
    static final int KEEP=0, BLOCK=1, EMPTY_VAST=2;
    private static final Set<String> networks=new HashSet<>(Arrays.asList(
        "doubleclick.net","googlesyndication.com","googleadservices.com","googletagservices.com",
        "securepubads.g.doubleclick.net","adsystem.com","amazon-adsystem.com","adnxs.com",
        "adsterra.com","adsterra.net","popads.net","popcash.net","exoclick.com","exosrv.com",
        "propellerads.com","onclickads.net","onclickperformance.com","onclkds.com","adform.net",
        "adservice.google.com","adservice.google.com.br","trafficjunky.net","trafficfactory.biz",
        "adroll.com","criteo.com","criteo.net","outbrain.com","taboola.com","revcontent.com",
        "mgid.com","ad-delivery.net","ad.plus","adskeeper.com","adskeeper.co.uk","hilltopads.net",
        "hilltopads.com","monetag.com","vungle.com","pubmatic.com","rubiconproject.com",
        "smartadserver.com","openx.net","adsrvr.org","ads-twitter.com","ads.yahoo.com",
        "adserver.com","adsterra-cdn.com","bidvertiser.com","adkernel.com","bidswitch.net",
        "juicyads.com","a-ads.com","popunder.net","adpushup.com","clickadu.com","ad-maven.com",
        "ad-maven.net","srv224.com","1xbet.com","1xbet.bet","1xbet.com.br","imasdk.googleapis.com","adtech.de","adsafeprotected.com"
    ));
    private static final Pattern TAG=Pattern.compile("/(?:vast|vmap|vasttag|vastads|ads-vast|vastxml|vpaid|adtag|preroll|pre-roll|midroll|postroll)(?:[./_-]|$)");
    private static final Pattern PATH=Pattern.compile("/(?:ads|advertising|anuncios|publicidade|banners/ads|video-ads|adserver|popunder|popupads|adsbygoogle|popads)(?:/|[.](?:js|xml|php|json|html|mp4)$|$)");
    static int rule(String url,boolean main){
        if(main||url==null||url.length()>16000)return KEEP;
        try{
            URI u=URI.create(url);
            if(!"https".equalsIgnoreCase(u.getScheme())&&!"http".equalsIgnoreCase(u.getScheme()))return KEEP;
            String host=u.getHost().toLowerCase(Locale.ROOT).replaceFirst("[.]$","");
            String path=u.getPath().toLowerCase(Locale.ROOT);
            if(u.getQuery()!=null&&u.getQuery().toLowerCase(Locale.ROOT).matches(".*(?:^|&)(?:format|output|type)=(?:xml_)?(?:vast[0-9]*|vmap|preroll)(?:&.*)?"))return EMPTY_VAST;
            if(TAG.matcher(path).find()&&!path.endsWith(".js")){
                if(path.endsWith(".mp4")||path.endsWith(".m3u8")||path.endsWith(".ts"))return BLOCK;
                return EMPTY_VAST;
            }
            if(path.contains("/gampad/ads")&&host.endsWith(".doubleclick.net"))return EMPTY_VAST;
            if(PATH.matcher(path).find()||host.startsWith("ads.")||host.startsWith("adserver.")||host.startsWith("popunder."))return BLOCK;
            while(host.contains(".")){
                if(networks.contains(host))return path.contains("/gampad/ads")?EMPTY_VAST:BLOCK;
                host=host.substring(host.indexOf('.')+1);
            }
        }catch(RuntimeException ignored){}
        return KEEP;
    }
}