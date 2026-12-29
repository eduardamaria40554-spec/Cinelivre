package br.com.cinelivre;

import android.graphics.*;
import android.os.*;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;

final class Posters {
    private final LruCache<String,Bitmap> cache;
    private final boolean tv;
    private final ExecutorService pool;
    Posters(boolean tv){this.tv=tv;cache=new LruCache<String,Bitmap>((tv?5:12)*1024*1024){
        @Override protected int sizeOf(String key,Bitmap image){return image.getByteCount();}
    };
    pool=Executors.newFixedThreadPool(tv?1:4);
    }
    private final Handler ui=new Handler(Looper.getMainLooper());
    private volatile boolean closed;
    void bind(ImageView target,String url){
        target.setTag(url);target.setImageDrawable(null);
        if(url==null||url.isEmpty()||closed)return;
        Bitmap cached=cache.get(url);
        if(cached!=null){target.setImageBitmap(cached);return;}
        pool.execute(()->{
            if(closed||!url.equals(target.getTag()))return;
            Bitmap img=cache.get(url);
            if(img==null)try{img=download(url);}catch(OutOfMemoryError e){cache.evictAll();return;}
            if(img==null||closed)return;
            cache.put(url,img);
            final Bitmap loaded=img;
            ui.post(()->{if(!closed&&url.equals(target.getTag()))target.setImageBitmap(loaded);});
        });
    }
    private Bitmap download(String url){
        HttpURLConnection c=null;
        try{
            if(!url.equals(SiteCatalog.safeCover(SiteCatalog.HOME,url)))return null;
            c=(HttpURLConnection)new URL(url).openConnection();c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(7000);c.setReadTimeout(9000);
            if(c.getResponseCode()!=200)return null;
            try(InputStream in=c.getInputStream();ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
                byte[] b=new byte[8192];int n;
                while((n=in.read(b))!=-1){if(bytes.size()+n>2800000||closed)return null;bytes.write(b,0,n);}
                byte[] data=bytes.toByteArray();BitmapFactory.Options bounds=new BitmapFactory.Options();
                bounds.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,bounds);
                if(bounds.outWidth<=0||bounds.outHeight<=0||bounds.outHeight>9000||bounds.outWidth>9000)return null;
                BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=1;if(tv)opts.inPreferredConfig=Bitmap.Config.RGB_565;
                while(bounds.outWidth/opts.inSampleSize>600||bounds.outHeight/opts.inSampleSize>900)opts.inSampleSize*=2;
                return BitmapFactory.decodeByteArray(data,0,data.length,opts);
            }
        }catch(Exception ignored){return null;}finally{if(c!=null)c.disconnect();}
    }
    void trim(){cache.evictAll();}
    void close(){closed=true;pool.shutdownNow();ui.removeCallbacksAndMessages(null);cache.evictAll();}
}
