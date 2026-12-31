package org.uncrowned.weather;
import android.content.SharedPreferences;
import android.os.Bundle;
import java.util.ArrayList;
import java.util.Locale;

final class Panel {
    static long interval(SharedPreferences p){
        String value=p.getString("interval","30");
        return ("15".equals(value)?15L:"60".equals(value)?60L:30L)*60000L;
    }
    static void style(SharedPreferences p,Bundle b){
        b.putBoolean("showIcon",p.getBoolean("showIcon",true));
        b.putBoolean("grayIcon","gray".equals(p.getString("palette","blue")));
    }
    static String format(double value){return Long.toString(Math.round(value));}
    static Bundle display(SharedPreferences p,String raw,String icon,long at,long age){
        String[] fields=raw.split(",");
        if(fields.length!=4 || icon.length()<2)return null;
        double f=Double.parseDouble(fields[0]),speed=Double.parseDouble(fields[2]);
        boolean c="C".equals(p.getString("temperature","F"));
        String unit=p.getString("windUnit","mph");
        if("km/h".equals(unit))speed*=1.609344;
        if("m/s".equals(unit))speed*=0.44704;
        String top=format(c?(f-32)*5/9:f)+(c?"°C":"°F")+"   "+icon.substring(1);
        ArrayList<String> info=new ArrayList<>();
        if(p.getBoolean("humidity",true))info.add("Humidity "+fields[1]+"%");
        if(p.getBoolean("wind",true))info.add("Wind "+format(speed)+" "+unit);
        if(p.getBoolean("precip",true))info.add("Precip "+fields[3]);
        if(p.getBoolean("updated",false))info.add("Updated "+new java.text.SimpleDateFormat("h:mm a",Locale.US).format(new java.util.Date(at)));
        Bundle b=new Bundle();style(p,b);
        b.putString("top",top+(age>=interval(p)?"  ·  cached":""));
        b.putString("line",String.join("    ",info));b.putString("icon",icon);
        return b;
    }
}
