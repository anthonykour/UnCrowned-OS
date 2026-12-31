package org.uncrowned.weather;
import android.app.job.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
public final class Cache extends ContentProvider {

    static SharedPreferences prefs(Context c){return c.getSharedPreferences("device_weather",0);}
    static void schedule(Context c){
        try{
            JobScheduler js=c.getSystemService(JobScheduler.class);
            if(!DeviceFix.allowed(c))return;
            JobInfo job=js.getPendingJob(21);
            if(job!=null && job.isPeriodic() && job.isPersisted() && job.getIntervalMillis()==Panel.interval(prefs(c)))return;
            int result=js.schedule(new JobInfo.Builder(21,new ComponentName(c,Fetch.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(Panel.interval(prefs(c))).setPersisted(true).build());
            if(result!=JobScheduler.RESULT_SUCCESS)Fetch.log("Periodic scheduling refused");
        }catch(RuntimeException e){Fetch.log("Periodic scheduling failed "+e.getClass().getSimpleName());}
    }
    public boolean onCreate(){return true;}
    public Bundle call(String method,String arg,Bundle extras){
        getContext().enforceCallingOrSelfPermission("android.permission.DEVICE_POWER","System access only");
        if(!"read".equals(method))return null;
        long identity=android.os.Binder.clearCallingIdentity();
        try{
            Bundle b=cached();
            if(b.containsKey("top"))Fetch.log(b.getBoolean("placeholder")?
                "AOD requested placeholders":"AOD requested saved weather");
            return b;
        }catch(RuntimeException e){
            Fetch.log("Cache read failed "+e.getClass().getSimpleName());
            return placeholder("Weather unavailable");
        }finally{android.os.Binder.restoreCallingIdentity(identity);}
    }
    private Bundle placeholder(String state){
        Bundle b=new Bundle();
        b.putBoolean("placeholder",true);
        SharedPreferences p=prefs(getContext());
        Panel.style(p,b);
        b.putString("top","--°"+p.getString("temperature","F")+"   "+state);
        java.util.ArrayList<String> labels=new java.util.ArrayList<>();
        if(p.getBoolean("humidity",true))labels.add("Humidity --%");
        if(p.getBoolean("wind",true))labels.add("Wind -- "+p.getString("windUnit","mph"));
        if(p.getBoolean("precip",true))labels.add("Precip --%");
        b.putString("line",String.join("    ",labels));
        int hour=java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        b.putString("icon",hour>=6 && hour<18?"DUnknown":"NUnknown");
        return b;
    }
    private Bundle cached(){
        Context c=getContext();
        SharedPreferences p=prefs(c);
        if(!p.getBoolean("automatic",false)){
            Bundle off=new Bundle();off.putBoolean("disabled",true);return off;
        }
        if(!DeviceFix.allowed(c))return placeholder("Location unavailable");
        try{
            schedule(c);
            Fetch.refresh(c,null,false);
        }catch(RuntimeException e){Fetch.log("Refresh deferred "+e.getClass().getSimpleName());}
        long age=System.currentTimeMillis()-p.getLong("at",0);
        String top=p.getString("top",""),line=p.getString("line",""),icon=p.getString("icon","");
        if(age>=0 && age<(p.getBoolean("retain",true)?7200000L:Panel.interval(p)) && !top.isEmpty()){
            String raw=p.getString("raw","");
            if(!raw.isEmpty()){
                try{
                    Bundle panel=Panel.display(p,raw,icon,p.getLong("at",0),age);
                    if(panel!=null)return panel;
                }catch(NumberFormatException ignored){}
            }
            // Migrate the English v6 cache without waiting for a network connection.
            try{
                String[] t=line.trim().split(" +");
                if(t.length==7){
                    String migrated=top.split("°")[0]+","+t[1].replace("%","")+","+t[3]+","+t[6];
                    Bundle panel=Panel.display(p,migrated,icon,p.getLong("at",0),age);
                    if(panel!=null)return panel;
                }
            }catch(RuntimeException ignored){}

            Bundle b=new Bundle();
            Panel.style(p,b);b.putString("top",top+(age>=1800000?"  ·  cached":""));
            b.putString("line",line);
            b.putString("icon",icon.length()>=2?icon:"DUnknown");
            return b;
        }
        String status=p.getString("status","");
        return placeholder(status.startsWith("Updating")?"Updating…":"Weather unavailable");
    }
    public String getType(Uri u){return null;}
    public Cursor query(Uri u,String[] a,String s,String[] b,String order){return null;}
    public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    public int update(Uri u,ContentValues v,String s,String[] b){throw new UnsupportedOperationException();}
    public int delete(Uri u,String s,String[] b){throw new UnsupportedOperationException();}
}
