package org.uncrowned.controls;
import android.content.*;
import android.security.keystore.*;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.util.*;
import java.util.concurrent.*;
import java.io.IOException;
final class Hub{
 static final String[] titles={"All Lights","Bedroom Light","Bedside Table","Fishtank","Lighthouse"};
 static final ExecutorService worker=Executors.newSingleThreadExecutor(),pool=Executors.newFixedThreadPool(4);
 static final ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();
 static final List<Runnable> listeners=new CopyOnWriteArrayList<>();
 static final Lan.Device[] devices=new Lan.Device[5];
 static final String[] errors=new String[5];
 static final boolean[] group=new boolean[5];
 static SharedPreferences prefs;static byte[] auth;static volatile boolean ready;
 static volatile State[] states=new State[5];
 static final class State{
  final boolean online,on;final String label;final int level;
  State(boolean a,boolean b,String t,int l){online=a;on=b;label=t;level=l;}
 }
 static SecretKey key()throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias("tp24"))return (SecretKey)ks.getKey("tp24",null);
  KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
  g.init(new KeyGenParameterSpec.Builder("tp24",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());return g.generateKey();
 }
 static byte[] candidate(String user,String pw)throws Exception{
  if(user.isEmpty()&&pw.isEmpty())return auth;
  Lan.check(!user.isEmpty()&&!pw.isEmpty(),"Enter both login fields");
  return Lan.auth(user,pw);
 }
 static void login(String email,String password)throws Exception{
  if(email.isEmpty()&&password.isEmpty())return;
  Lan.check(!email.isEmpty()&&!password.isEmpty(),"Enter both login fields");
  byte[] a=Lan.auth(email,password);Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());
  Base64.Encoder enc=Base64.getEncoder();
  prefs.edit().putString("sealed",enc.encodeToString(c.doFinal(a))).putString("iv",enc.encodeToString(c.getIV())).apply();auth=a;
 }
 static synchronized void init(Context ctx){
  if(prefs!=null)return;
  prefs=ctx.getSharedPreferences("local",0);
  worker.execute(()->{
   if(prefs.contains("sealed"))try{
    Base64.Decoder dec=Base64.getDecoder();Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
    c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,dec.decode(prefs.getString("iv",""))));auth=c.doFinal(dec.decode(prefs.getString("sealed","")));
   }catch(Exception ignored){}
   for(int i=1;i<=4;i++){
    String ip=prefs.getString("ip"+i,"");group[i]=prefs.getBoolean("group"+i,true);
    if(!ip.isEmpty()){devices[i]=new Lan.Device(ip,i<3);devices[i].id=prefs.getString("id"+i,"");errors[i]="Connecting";}
   }
   publish();ready=true;
  });
 }
 static void publish(){
  State[] r=new State[5];int online=0,on=0,total=0;
  for(int i=1;i<=4;i++){
   Lan.Device d=devices[i];boolean ok=d!=null&&errors[i]==null;
   r[i]=new State(ok,ok&&d.on,d==null?"Unassigned":!ok?errors[i]:!d.on?"Off":i<3?"On · "+d.level+"%":"On",ok?d.level:0);
   if(d!=null&&group[i]){total++;if(ok){online++;if(d.on)on++;}}
  }
  r[0]=new State(online>0,on>0,total==0?"Select lights in setup":on+" of "+total+" on"+(online<total?" · "+(total-online)+" offline":""),0);
  states=r;for(Runnable r1:listeners)r1.run();
 }
 static String error(Exception e){
  if(e.getClass()==IOException.class&&e.getMessage()!=null&&e.getMessage().length()<40)return e.getMessage();
  return "Offline · "+e.getClass().getSimpleName().replace("Exception","");
 }
 static boolean run(int index,boolean power,int level,int temp,int hue){
  List<Callable<Boolean>> jobs=new ArrayList<>();
  for(int j=1;j<=4;j++){
   final int i=j;Lan.Device d=devices[i];if(d==null||index>0&&index!=i||index==0&&!group[i])continue;
   jobs.add(()->{
    try{if(index<0)d.read(auth);else d.change(auth,power,level,temp,hue);errors[i]=null;return true;}
    catch(Exception e){errors[i]=error(e);return false;}
   });
  }
  boolean ok=!jobs.isEmpty();
  try{for(Future<Boolean> f:pool.invokeAll(jobs))ok&=f.get();}catch(Exception e){ok=false;}
  publish();return ok;
 }
 static final java.util.concurrent.atomic.AtomicBoolean reading=new java.util.concurrent.atomic.AtomicBoolean();
 static long nextSearch;
 static void reconnect(){
  long now=android.os.SystemClock.elapsedRealtime();
  if(now<nextSearch)return;
  boolean missing=false;
  for(int i=1;i<=4;i++)if(devices[i]!=null&&errors[i]!=null)missing=true;
  if(!missing)return;
  nextSearch=now+120000;
  try{
   Map<String,Boolean> hints=Lan.discover();
   int tried=0;
   for(Map.Entry<String,Boolean> item:hints.entrySet()){
    boolean needed=false;
    for(int i=1;i<=4;i++)if(errors[i]!=null&&devices[i]!=null&&devices[i].lamp==item.getValue()&&!devices[i].ip.equals(item.getKey()))needed=true;
    if(!needed||tried++>=6)continue;
    Lan.Device d=new Lan.Device(item.getKey(),item.getValue());
    try{d.read(auth);}catch(Exception ignored){continue;}
    for(int i=1;i<=4;i++){
     Lan.Device prev=devices[i];
     if(prev!=null&&errors[i]!=null&&prev.lamp==d.lamp&&prev.id.equals(d.id)){
      devices[i]=d;errors[i]=null;prefs.edit().putString("ip"+i,d.ip).apply();
     }
    }
   }
   publish();
  }catch(Exception ignored){}
 }
 static void refresh(){if(reading.compareAndSet(false,true))worker.execute(()->{try{run(-1,false,0,0,-1);reconnect();}finally{reading.set(false);}});}
 static void set(Lan.Device[] mapped,boolean[] included){
  SharedPreferences.Editor edit=prefs.edit();
  for(int i=1;i<=4;i++){
   Lan.Device d=devices[i]=mapped[i];group[i]=included[i];errors[i]="Connecting";
   edit.putString("ip"+i,d==null?"":d.ip).putString("id"+i,d==null?"":d.id).putBoolean("group"+i,group[i]);
  }
  edit.apply();publish();refresh();
 }
}
