package org.uncrowned.controls;
import android.app.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.wifi.WifiManager;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

public class Main extends Activity {
 static final int BG=0xff090e16,CARD=0xff172334,INK=0xffedf4ff,MUTED=0xffaabbd0,BLUE=0xffa5d2ff;
 static final int[] ACC={BLUE,BLUE,0xffffcc91,0xff8be6cf,0xffc9afff};
 LinearLayout root;TextView[] status=new TextView[5],power=new TextView[5];SeekBar[] bar=new SeekBar[3];
 volatile boolean setup;boolean drag,scanning;ScheduledFuture<?> tick;
 List<Lan.Device> options=new ArrayList<>();
 Spinner[] slots=new Spinner[5];CheckBox[] checks=new CheckBox[5];EditText email,password,ips;TextView feedback,save,scan;
 final Runnable listener=()->runOnUiThread(this::render);
 int dp(int i){return Math.round(i*getResources().getDisplayMetrics().density);}
 GradientDrawable shape(int color,int radius){GradientDrawable r=new GradientDrawable();r.setCornerRadius(dp(radius));r.setColor(color);return r;}
 LinearLayout box(boolean horizontal){LinearLayout l=new LinearLayout(this);l.setOrientation(horizontal?0:1);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void put(LinearLayout p,View v,int w,int h,float weight,int margin){
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h,weight);
  lp.setMargins(dp(margin),dp(margin),dp(margin),dp(margin));p.addView(v,lp);
 }
 TextView txt(String s,int size,int color){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
 TextView button(String s,View.OnClickListener cb){
  TextView v=txt(s,16,BLUE);v.setBackground(shape(0xff243650,28));v.setGravity(Gravity.CENTER);v.setPadding(dp(14),0,dp(14),0);v.setOnClickListener(cb);v.setFocusable(true);v.setMinHeight(dp(46));return v;
 }
 void startPage(boolean config){
  setup=config;root=box(false);root.setPadding(dp(22),dp(12),dp(22),dp(14));root.setBackgroundColor(BG);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(root);setContentView(scroll);
  LinearLayout header=box(true);put(root,header,-1,56,0,4);
  put(header,button("‹  Back",v->{if(!scanning)onBackPressed();}),-2,46,0,4);put(header,txt(config?"Manage lights":"Bedroom",24,INK),0,-2,1,8);
  put(header,txt("Smart Controls",14,MUTED),-2,-2,0,10);
  put(header,button(config?"Cancel":"Manage lights",v->{if(scanning)return;if(config)home();else settings();}),-2,46,0,0);
 }
 protected void onCreate(Bundle b){
  super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  Hub.init(this);Hub.worker.execute(()->runOnUiThread(()->{if(!isDestroyed()){if(Hub.prefs.contains("ip1"))home();else settings();}}));
 }
 protected void onStart(){super.onStart();Hub.listeners.add(listener);tick=Hub.timer.scheduleWithFixedDelay(()->{if(!setup)Hub.refresh();},1,12,TimeUnit.SECONDS);}
 protected void onStop(){Hub.listeners.remove(listener);if(tick!=null)tick.cancel(false);super.onStop();}
 public void onBackPressed(){if(scanning)return;if(setup&&Hub.prefs.contains("ip1"))home();else super.onBackPressed();}
 void home(){
  startPage(false);drag=false;
  
  for(int i=1;i<=3;i+=2){LinearLayout row=box(true);put(root,row,-1,148,1,0);put(row,card(i),0,-1,1,6);put(row,card(i+1),0,-1,1,6);}
  put(root,card(0),-1,78,0,6);
  LinearLayout foot=box(true);put(root,foot,-1,48,0,4);put(foot,txt("Local Wi-Fi   ·   Manage favorites in Device controls",14,MUTED),0,-2,1,4);
  put(foot,button("Refresh",v->Hub.refresh()),-2,46,0,0);render();Hub.refresh();
 }
 LinearLayout card(int i){
  LinearLayout c=box(false);c.setBackground(shape(i==0?0xff28476d:CARD,22));c.setPadding(dp(18),dp(6),dp(18),dp(6));
  LinearLayout row=box(true),labels=box(false);put(c,row,-1,65,0,0);put(row,labels,0,-2,1,0);
  TextView title=txt(Hub.titles[i],i==0?23:20,INK);title.setTypeface(Typeface.DEFAULT_BOLD);put(labels,title,-1,-2,0,0);
  status[i]=txt("Connecting",15,MUTED);put(labels,status[i],-1,-2,0,0);
  power[i]=button("…",v->change(i,!Hub.states[i].on,0,0,-1));power[i].setContentDescription("Toggle "+Hub.titles[i]);put(row,power[i],104,48,0,0);
  if(i==1||i==2){
   LinearLayout sub=box(true);put(c,sub,-1,48,0,0);
   SeekBar b=bar[i]=new SeekBar(this);b.setMin(1);b.setMax(100);b.setContentDescription(Hub.titles[i]+" brightness");
   b.setThumbTintList(android.content.res.ColorStateList.valueOf(ACC[i]));b.setProgressTintList(android.content.res.ColorStateList.valueOf(ACC[i]));
   b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
    public void onStartTrackingTouch(SeekBar s){drag=true;}
    public void onProgressChanged(SeekBar s,int n,boolean user){if(user){status[i].setText("Brightness "+n+"%");if(!drag)change(i,true,n,0,-1);}}
    public void onStopTrackingTouch(SeekBar s){drag=false;change(i,true,s.getProgress(),0,-1);}
   });put(sub,b,0,46,1,0);
   put(sub,button("Color",v->new AlertDialog.Builder(this).setTitle(Hub.titles[i]).setItems(new String[]{"Warm white","Soft white","Sky blue","Rose","Lilac","Mint"},(dialog,n)->change(i,true,Hub.states[i].level,n==0?2700:n==1?4000:0,new int[]{-1,-1,205,342,268,162}[n])).show()),-2,44,0,0);
  }else if(i>0)put(c,txt("Smart plug      •      Tapo P125M",14,MUTED),-1,42,0,0);
  return c;
 }
 void change(int i,boolean on,int lvl,int k,int hue){
  power[i].setEnabled(false);status[i].setText("Updating…");
  Hub.worker.execute(()->{if(!Hub.run(i,on,lvl,k,hue))runOnUiThread(()->Toast.makeText(this,"Some changes were not confirmed. Check device status.",Toast.LENGTH_SHORT).show());});
 }
 void render(){
  if(setup||root==null||!Hub.ready||drag)return;Hub.State[] now=Hub.states;
  for(int i=0;i<=4;i++){
   Hub.State s=now[i];status[i].setText(s.label);power[i].setEnabled(s.online);
   power[i].setText(s.online?s.on?"Turn off":"Turn on":"—");power[i].setBackground(shape(s.on?ACC[i]:0xff304159,26));power[i].setTextColor(s.on?BG:INK);
   if(i==1||i==2){bar[i].setProgress(s.level);bar[i].setEnabled(s.online);}
  }
 }
 EditText field(String hint,int input){
  EditText v=new EditText(this);v.setHint(hint);v.setSingleLine(true);v.setTextSize(16);v.setInputType(input);v.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);return v;
 }
 void settings(){
  startPage(true);root.setGravity(Gravity.TOP);scanning=false;
  put(root,txt("TP-Link login   ·   Leave both fields blank to keep the saved login.",15,MUTED),-1,-2,0,6);
  LinearLayout login=box(true);put(root,login,-1,56,0,0);
  String suffix=Hub.auth==null?"":" (saved)";
  email=field("TP-Link email"+suffix,33);password=field("Password"+suffix,129);ips=field("Plug IPs (optional)",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  put(login,email,0,50,1,4);put(login,password,0,50,1,4);put(login,ips,0,50,1,4);
  List<String> addr=new ArrayList<>();for(int i=3;i<=4;i++)if(Hub.devices[i]!=null)addr.add(Hub.devices[i].ip);ips.setText(String.join(", ",addr));
  LinearLayout actions=box(true);put(root,actions,-1,58,0,0);
  scan=button("Find lights",v->search());put(actions,scan,-2,48,0,4);
  feedback=txt("All Lights membership is separate from Quick Settings favorites.",14,MUTED);put(actions,feedback,0,-2,1,6);
  save=button("Save",v->save());put(actions,save,-2,48,0,4);
  for(int i=1;i<5;i++){
   LinearLayout row=box(true);row.setBackground(shape(CARD,14));put(root,row,-1,58,0,4);
   put(row,txt("  "+Hub.titles[i],17,INK),180,-2,0,2);slots[i]=new Spinner(this);put(row,slots[i],0,52,1,2);
   checks[i]=new CheckBox(this);checks[i].setText("All Lights");checks[i].setChecked(Hub.group[i]);put(row,checks[i],-2,-2,0,6);
  }
  put(root,txt("Saved login material is encrypted with Android Keystore. Clear app storage to forget all devices and login data.",13,MUTED),-1,-2,0,5);
  populate(new ArrayList<>());
 }
 List<List<Lan.Device>> choices=new ArrayList<>();
 void populate(List<Lan.Device> found){
  options=found;choices.clear();choices.add(null);
  for(int i=1;i<=4;i++){
   List<Lan.Device> ls=new ArrayList<>();choices.add(ls);ls.add(null);List<String> labels=new ArrayList<>();labels.add("Unassigned");int pos=0;
   Lan.Device old=Hub.devices[i];
   for(Lan.Device d:found)if(d.lamp==(i<=2)){
    if(old!=null&&old.id.equals(d.id))pos=ls.size();
    ls.add(d);labels.add(d.name+"   •   "+d.ip+"   ·   "+d.id.substring(8));
   }
   if(old!=null&&pos==0){pos=ls.size();ls.add(old);labels.add("Saved   •   "+old.ip+"   ·   "+old.id.substring(8));}
   slots[i].setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,labels));slots[i].setSelection(pos);
  }
 }
 void save(){
  Set<String> used=new HashSet<>();Lan.Device[] mapped=new Lan.Device[5];boolean[] enabled=new boolean[5];
  for(int i=1;i<=4;i++){
   Lan.Device d=mapped[i]=choices.get(i).get(slots[i].getSelectedItemPosition());enabled[i]=checks[i].isChecked();
   if(d!=null&&!used.add(d.id)){feedback.setText("Assign each device only once.");return;}
  }
  if(used.isEmpty()){feedback.setText("Find lights and select at least one device.");return;}
  save.setEnabled(false);Hub.worker.execute(()->{Hub.set(mapped,enabled);runOnUiThread(this::home);});
 }
 void search(){
  if(scanning)return;String user=email.getText().toString().trim(),pw=password.getText().toString(),manual=ips.getText().toString().trim();password.setText("");
  if(!manual.isEmpty())for(String ip:manual.split("[,; ]+"))if(!Lan.local(ip)){feedback.setText("Use private IPv4 addresses separated by commas.");return;}
  scanning=true;save.setEnabled(false);scan.setEnabled(false);feedback.setText("Finding bulbs and plugs…");View page=root;
  Hub.worker.execute(()->{
   List<Lan.Device> found=new ArrayList<>();StringBuilder note=new StringBuilder();
   try{
    byte[] candidate=Hub.candidate(user,pw);Map<String,Boolean> hosts=new TreeMap<>();
    WifiManager.MulticastLock lock=null;
    try{WifiManager wifi=getApplicationContext().getSystemService(WifiManager.class);lock=wifi.createMulticastLock("lights");lock.acquire();}catch(Exception ignored){}
    try{hosts.putAll(Lan.discover());}catch(Exception ex){note.append("Broadcast unavailable. ");}finally{if(lock!=null&&lock.isHeld())lock.release();}
    for(Lan.Device d:Hub.devices)if(d!=null)hosts.putIfAbsent(d.ip,d.lamp);
    if(!manual.isEmpty())for(String ip:manual.split("[,; ]+"))hosts.putIfAbsent(ip,false);
    List<Future<Lan.Device>> tasks=new ArrayList<>();
    for(Map.Entry<String,Boolean> entry:hosts.entrySet()){
     if(tasks.size()>=16)break;
     Lan.Device d=new Lan.Device(entry.getKey(),entry.getValue());
     tasks.add(Hub.pool.submit(()->{d.read(candidate);return d;}));
    }
    for(Future<Lan.Device> f:tasks)try{found.add(f.get());}catch(ExecutionException ex){if(note.length()<50)note.append(Hub.error((Exception)ex.getCause())).append("  ");}
    if(candidate!=Hub.auth){
     boolean ok=false;for(Lan.Device d:found)if(!d.lamp)ok=true;
     if(ok)Hub.login(user,pw);else note.append("Login unchanged. No verified plug.");
    }
   }catch(Exception ex){note.append(Hub.error(ex));}
   runOnUiThread(()->{if(root!=page)return;populate(found);save.setEnabled(true);scan.setEnabled(true);scanning=false;email.setText("");feedback.setText(found.size()+" found. "+(note.length()>0?note:"Choose each matching device below."));});
  });
 }
}
