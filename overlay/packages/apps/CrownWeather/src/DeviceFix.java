package org.uncrowned.weather;
import android.content.Context;
import android.location.*;
import android.os.CancellationSignal;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

final class DeviceFix {
    static final String COARSE=android.Manifest.permission.ACCESS_COARSE_LOCATION;
    static final String BACKGROUND=android.Manifest.permission.ACCESS_BACKGROUND_LOCATION;
    static boolean allowed(Context c){
        return Cache.prefs(c).getBoolean("automatic",false) && c.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==0 && c.checkSelfPermission(COARSE)==0 && c.checkSelfPermission(BACKGROUND)==0
            && c.getSystemService(LocationManager.class).isLocationEnabled();
    }
    static boolean usable(Location l,long limit){
        if(l==null || !l.hasAccuracy() || !(l.getAccuracy()<=30000)
            || !(Math.abs(l.getLatitude())<=90 && Math.abs(l.getLongitude())<=180))return false;
        long age=l.getElapsedRealtimeAgeMillis();
        return age>=0 && age<limit;
    }

    @SuppressWarnings("deprecation")
    static String radio(Context c){
        android.net.wifi.WifiInfo w=c.getApplicationContext().getSystemService(android.net.wifi.WifiManager.class).getConnectionInfo();
        if(w==null || w.getSupplicantState()!=android.net.wifi.SupplicantState.COMPLETED)return null;
        String s=w.getSSID(),m=w.getBSSID();
        if(s==null || s.length()<=2 || !s.startsWith("\"") || !s.endsWith("\"") ||
           s.toLowerCase(Locale.US).contains("_nomap") || m==null)return null;
        m=m.toLowerCase(Locale.US);
        if(!m.matches("([a-f0-9]{2}:){5}[a-f0-9]{2}") || m.equals("02:00:00:00:00:00") ||
           m.equals("00:00:00:00:00:00") || (Integer.parseInt(m.substring(0,2),16)&1)!=0)return null;
        return m;
    }
    static String resolve(Context c)throws Exception{
        if(!allowed(c))return null;
        LocationManager lm=c.getSystemService(LocationManager.class);
        Location recent=null;
        for(String name:lm.getProviders(true)){
            try{
                Location l=lm.getLastKnownLocation(name);
                if(usable(l,900000) && (recent==null || l.getElapsedRealtimeNanos()>recent.getElapsedRealtimeNanos()))recent=l;
            }catch(IllegalArgumentException|SecurityException ignored){}
        }
        if(recent!=null){
            Cache.prefs(c).edit().putString("fixSource","Android location").putLong("fixAt",recent.getTime()).apply();
            return String.format(Locale.US,"%.2f,%.2f",recent.getLatitude(),recent.getLongitude());
        }
        String mac=radio(c);
        if(mac==null){Fetch.log("Connected Wi-Fi ID unavailable or excluded");return null;}
        if(!allowed(c) || Thread.currentThread().isInterrupted())return null;
        android.content.SharedPreferences p=Cache.prefs(c);
        long age=System.currentTimeMillis()-p.getLong("time",0);
        String key=android.util.Base64.encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(mac.getBytes("US-ASCII")),2);
        if(age>=0 && age<86400000 && key.equals(p.getString("radio","")))return p.getString("area",null);
        Fetch.log("Requesting connected Wi-Fi estimate");
        long[] loc=Radio.decode(Radio.request("https://gs-loc.apple.com/clls/wloc",Radio.packet(mac)),mac);
        if(loc==null){Fetch.log("No matching Wi-Fi estimate");return null;}
        if( !allowed(c) || !mac.equals(radio(c)) || Thread.currentThread().isInterrupted())return null;
        String area=String.format(Locale.US,"%.2f,%.2f",loc[1]/1e8,loc[2]/1e8);
        p.edit().putString("fixSource","Wi-Fi estimate").putLong("fixAt",System.currentTimeMillis()).putString("area",area).putString("radio",key).putLong("time",System.currentTimeMillis()).apply();
        return area;
    }
}
