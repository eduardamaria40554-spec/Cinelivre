package br.com.cinelivre;
import android.content.Context;
import android.view.View;
import android.graphics.drawable.GradientDrawable;
final class Remote {
    static GradientDrawable ring(Context c){
        GradientDrawable g=new GradientDrawable();g.setColor(0x12ffffff);float dp=c.getResources().getDisplayMetrics().density;
        g.setCornerRadius(12*dp);g.setStroke((int)(3*dp),0xffffc861);return g;
    }
    static void focus(View v){
        v.setFocusable(true);
        if(Device.isTv(v.getContext()))v.setOnFocusChangeListener((item,on)->item.setForeground(on?ring(item.getContext()):null));
    }
}