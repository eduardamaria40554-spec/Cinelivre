package br.com.cinelivre;
import android.app.UiModeManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
final class Device {
    static boolean isTv(Context c){
        Configuration cfg=c.getResources().getConfiguration();
        UiModeManager ui=c.getSystemService(UiModeManager.class);
        PackageManager pm=c.getPackageManager();
        return (ui!=null&&ui.getCurrentModeType()==Configuration.UI_MODE_TYPE_TELEVISION)
            ||(cfg.uiMode&Configuration.UI_MODE_TYPE_MASK)==Configuration.UI_MODE_TYPE_TELEVISION
            ||pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
            ||pm.hasSystemFeature("android.hardware.type.television")
            ||(!pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)&&cfg.navigation==Configuration.NAVIGATION_DPAD);
    }
}
