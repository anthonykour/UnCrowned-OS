package org.uncrowned.weather;

import android.app.AlertDialog;
import android.content.*;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.preference.*;
import android.provider.Settings;
import android.widget.Toast;
import java.util.Date;

@SuppressWarnings("deprecation")
public final class Setup extends PreferenceActivity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private SharedPreferences prefs;
    private PreferenceScreen screen;
    private PreferenceGroup section;
    private Preference location, weather, refresh;
    private boolean resumed;

    private void group(String title){
        PreferenceCategory cat=new PreferenceCategory(this);
        cat.setTitle(title);screen.addPreference(cat);section=cat;
    }
    private Preference row(String title,String summary,Runnable action){
        Preference p=new Preference(this);p.setTitle(title);p.setSummary(summary);
        if(action==null)p.setSelectable(false);
        else p.setOnPreferenceClickListener(x->{action.run();return true;});
        section.addPreference(p);return p;
    }
    private void toggle(String key,String title,String summary,boolean value){
        SwitchPreference p=new SwitchPreference(this);
        p.setKey(key);p.setDefaultValue(value);p.setTitle(title);
        if(summary!=null)p.setSummary(summary);
        section.addPreference(p);
    }
    private void choose(String key,String title,String[] labels,String[] values){
        ListPreference p=new ListPreference(this);
        p.setTitle(title);p.setDialogTitle(title);p.setKey(key);
        p.setEntries(labels);p.setEntryValues(values);p.setDefaultValue(values[0]);p.setSummary("%s");
        section.addPreference(p);
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        setTitle("AOD Weather");
        if(getActionBar()!=null)getActionBar().setDisplayHomeAsUpEnabled(true);
        getPreferenceManager().setSharedPreferencesName("device_weather");
        prefs=Cache.prefs(this);
        screen=getPreferenceManager().createPreferenceScreen(this);
        section=screen;
        toggle("automatic","Show weather on the always-on display","Update automatically using device location",false);
        group("Weather and location");
        weather=row("Open-Meteo","",null);
        location=row("Automatic location","",()->{
            if(!getSystemService(LocationManager.class).isLocationEnabled())
                startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
            else startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
        });
        refresh=row("Refresh now","Fetch the latest forecast",()->{
            if(!Fetch.refresh(this,null,true))
                Toast.makeText(this,"Already updating or recently refreshed",Toast.LENGTH_SHORT).show();
        });
        choose("interval","Update interval",new String[]{"30 minutes","15 minutes","1 hour"},new String[]{"30","15","60"});
        toggle("retain","Keep last forecast","Show older readings for up to two hours if updates fail",true);
        group("Units");
        choose("temperature","Temperature",new String[]{"Fahrenheit (°F)","Celsius (°C)"},new String[]{"F","C"});
        choose("windUnit","Wind speed",new String[]{"Miles per hour","Kilometers per hour","Meters per second"},new String[]{"mph","km/h","m/s"});
        group("On the display");
        toggle("showIcon","Condition icon",null,true);
        choose("palette","Icon color",new String[]{"Sapphire","Monochrome"},new String[]{"blue","gray"});
        toggle("humidity","Humidity",null,true);
        toggle("wind","Wind speed",null,true);
        toggle("precip","Precipitation probability","Includes rain and snow",true);
        toggle("updated","Last updated time",null,false);
        group("About");
        row("Location privacy","Uses Android location first. On trusted Wi-Fi, enable only if you agree to send the connected router ID to Apple when Android has no fix. Rounded coordinates go to Open-Meteo. Both services see your IP. No manual location is stored.",null);
        row("Weather data by Open-Meteo","open-meteo.com  ·  CC BY 4.0  ·  Rounded and converted for display",()->{
            try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://open-meteo.com/")));}
            catch(ActivityNotFoundException e){Toast.makeText(this,"https://open-meteo.com/",Toast.LENGTH_LONG).show();}
        });
        row("Reset preferences","Keep the weather switch, Android permissions and current forecast",()->new AlertDialog.Builder(this)
            .setTitle("Reset weather preferences?").setMessage("Restore default units, appearance and a 30-minute interval.")
            .setNegativeButton("Cancel",null).setPositiveButton("Reset",(dialog,which)->{
                SharedPreferences.Editor edit=prefs.edit();
                for(String k:new String[]{"interval","retain","temperature","windUnit","showIcon","palette","humidity","wind","precip","updated"})edit.remove(k);
                edit.apply();recreate();
            }).show());
        setPreferenceScreen(screen);
    }
    @Override public boolean onOptionsItemSelected(android.view.MenuItem item){
        if(item.getItemId()==android.R.id.home){finish();return true;}
        return super.onOptionsItemSelected(item);
    }
    private String timestamp(long ms){
        Date d=new Date(ms);
        return android.text.format.DateFormat.getMediumDateFormat(this).format(d)+"  "+android.text.format.DateFormat.getTimeFormat(this).format(d);
    }
    private void update(){
        boolean on=prefs.getBoolean("automatic",false),ok=DeviceFix.allowed(this);
        long at=prefs.getLong("at",0),fix=prefs.getLong("fixAt",prefs.getLong("time",0));
        String state=on?prefs.getString("status","Waiting for forecast"):"Off";
        if(on && at>0)state+="\nLast success  "+timestamp(at);
        weather.setSummary(state);
        location.setSummary(!on?"Weather is off":!getSystemService(LocationManager.class).isLocationEnabled()?"Turn on Android location":
            !ok?"Permissions → Location → Allow all the time, with precise location":fix==0?"Waiting for a fix":
            prefs.getString("fixSource","Wi-Fi estimate")+"  ·  "+timestamp(fix));
        refresh.setEnabled(ok);
        findPreference("palette").setEnabled(prefs.getBoolean("showIcon",true));
    }
    private void sync(){
        if(DeviceFix.allowed(this)){Cache.schedule(this);Fetch.refresh(this,null,false);}
        update();
    }
    @Override public void onResume(){super.onResume();resumed=true;prefs.registerOnSharedPreferenceChangeListener(this);sync();}
    @Override public void onPause(){resumed=false;prefs.unregisterOnSharedPreferenceChangeListener(this);super.onPause();}
    @Override public void onSharedPreferenceChanged(SharedPreferences p,String key){
        if(!resumed || key==null)return;
        if("automatic".equals(key) && !p.getBoolean(key,false)){
            Fetch.invalidate();getSystemService(android.app.job.JobScheduler.class).cancel(21);
            SharedPreferences.Editor edit=p.edit();
            for(String k:new String[]{"time","area","radio","fixAt","fixSource","at","top","line","icon","raw","status","attempt"})edit.remove(k);
            edit.apply();
        }
        if("automatic".equals(key)||"interval".equals(key))sync();
        else update();
    }
}
