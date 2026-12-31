package org.uncrowned.weather;
import android.app.job.*;
import android.content.SharedPreferences;
import android.os.*;
import java.io.*;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.json.*;
public final class Fetch extends JobService {
    private JobParameters pending;
    private static boolean running;
    private static long lastStart=-1;
    private static int revision;
    static void log(String m){android.util.Log.i("CrownWx6",m);}
    static synchronized void invalidate(){revision++;lastStart=-1;}
    public boolean onStartJob(JobParameters params){
        pending=params;
        boolean started=refresh(this,()->{
            if(pending==params){pending=null;jobFinished(params,false);}
        },false);
        if(!started)pending=null;
        return started;
    }
    public boolean onStopJob(JobParameters params){
        if(pending==params)pending=null;
        return false;
    }
    static synchronized boolean refresh(android.content.Context context,Runnable finished,boolean foreground){
        final android.content.Context c=context.getApplicationContext();
        if(running || !DeviceFix.allowed(c))return false;
        final SharedPreferences p=Cache.prefs(c);
        long now=System.currentTimeMillis(),age=now-p.getLong("at",0);
        long elapsed=SystemClock.elapsedRealtime();
        long since=now-p.getLong("attempt",0);
        if(!foreground && ((age>=0 && age<Panel.interval(p)) || (since>=0 && since<600000L)))return false;
        if(lastStart>=0 && elapsed-lastStart<15000L)return false;
        lastStart=elapsed;
        running=true;
        int rev=revision;
        p.edit().putLong("attempt",now).putString("status","Updating weather…").apply();
        log("Starting weather refresh");
        new Thread(()->{
            String stage="Device location";
            String message="Location unavailable";
            String[] data=null;
            try{
                String place=DeviceFix.resolve(c);
                if(place!=null && DeviceFix.allowed(c) && valid(rev)){
                    stage="Weather download";
                    data=read(c,place);
                    message="Weather updated";
                }else message="No usable device location or Wi-Fi match";
            }catch(Exception e){
                message=stage+" failed · "+NetCheck.reason(e);
            }finally{
                synchronized(Fetch.class){
                    running=false;
                    if(revision==rev && DeviceFix.allowed(c)){
                        SharedPreferences.Editor edit=p.edit().putString("status",message);
                        if(data!=null)edit.putString("raw",data[3]).putString("top",data[0]).putString("line",data[1])
                            .putString("icon",data[2]).putLong("at",System.currentTimeMillis());
                        if(!edit.commit())message="Weather cache write failed";
                        log("Result "+message);
                    }else log("Result Location disabled or permission changed");
                }
                if(finished!=null)new Handler(Looper.getMainLooper()).post(finished);
            }
        },"CrownWeatherAuto23").start();
        return true;
    }
    private static synchronized boolean valid(int rev){return revision==rev;}
    static String[] read(android.content.Context c,String place)throws Exception{
        if(place==null || place.isEmpty())throw new IOException();
        String[] pair=place.split(",");
        if(pair.length!=2)throw new IOException();
        String url="https://api.open-meteo.com/v1/forecast?latitude="+pair[0]+"&longitude="+pair[1]
            +"&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code,is_day"
            +"&hourly=precipitation_probability&temperature_unit=fahrenheit&wind_speed_unit=mph"
            +"&timeformat=unixtime&forecast_days=2&timezone=GMT";
        byte[] data;
        try{
            data=Radio.request(url,null);
        }catch(IOException e){
            log("Forecast default route "+NetCheck.reason(e));
            if(!(e instanceof java.net.UnknownHostException || e instanceof java.net.SocketException ||
                 e instanceof java.net.SocketTimeoutException))throw e;
            Thread.sleep(2500);
            android.net.Network active=c.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork();
            if(active==null || !DeviceFix.allowed(c))throw e;
            log("Retry on current Android network");
            data=Radio.request(url,null,active);
        }
        log("Forecast HTTPS 200");
        JSONObject j=new JSONObject(new String(data,"UTF-8"));
        JSONObject cur=j.getJSONObject("current"),h=j.getJSONObject("hourly");
        long now=cur.getLong("time");
        JSONArray times=h.getJSONArray("time"),chances=h.getJSONArray("precipitation_probability");
        int chance=-1;
        for(int i=0;i<times.length();i++){
            long delta=times.getLong(i)-now;
            if(delta>0 && delta<=3600){chance=chances.optInt(i,-1);break;}
        }
        return formatOpen(cur.getInt("weather_code"),cur.getInt("is_day")==1,
            cur.getDouble("temperature_2m"),cur.getInt("relative_humidity_2m"),
            cur.getDouble("wind_speed_10m"),chance);
    }
    static String[] formatOpen(int code,boolean day,double temp,int humidity,double wind,int chance){
        String kind;
        switch(code){
            case 0:kind="Clear";break;
            case 1:case 2:kind="Partly cloudy";break;
            case 3:kind="Cloudy";break;
            case 45:case 48:kind="Fog";break;
            case 51:case 53:case 55:case 61:case 63:case 65:case 80:case 81:case 82:kind="Rain";break;
            case 56:case 57:case 66:case 67:kind="Ice";break;
            case 71:case 73:case 75:case 77:case 85:case 86:kind="Snow";break;
            case 95:case 96:case 99:kind="Storm";break;
            default:kind="Weather";
        }
        String pop=chance>=0 && chance<=100?chance+"%":"—";
        return new String[]{Math.round(temp)+"°F   "+kind,
            "Humidity "+humidity+"%    Wind "+Math.round(wind)+" mph    Precip "+pop,
            (day?"D":"N")+kind,temp+","+humidity+","+wind+","+pop};
    }
}
