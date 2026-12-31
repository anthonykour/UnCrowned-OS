package org.uncrowned.controls;
import java.io.*;
import java.net.*;
import java.nio.*;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import org.json.*;

final class Lan {
 static final String QUERY="{\"system\":{\"get_sysinfo\":{}}}", LIGHT="smartlife.iot.smartbulb.lightingservice";
 static byte[] bytes(String s){return s.getBytes(java.nio.charset.StandardCharsets.UTF_8);}
 static void check(boolean ok,String msg)throws IOException{if(!ok)throw new IOException(msg);}
 static boolean local(String ip){
  if(!ip.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"))return false;
  try{return InetAddress.getByName(ip).isSiteLocalAddress()&&InetAddress.getByName(ip).getHostAddress().equals(ip);}
  catch(Exception ex){return false;}
 }
 static byte[] hash(String algo,byte[]... chunks)throws Exception{
  MessageDigest m=MessageDigest.getInstance(algo);for(byte[] a:chunks)m.update(a);return m.digest();
 }
 static byte[] sha(byte[]... v)throws Exception{return hash("SHA-256",v);}
 static byte[] auth(String user,String pass)throws Exception{return sha(hash("SHA-1",bytes(user)),hash("SHA-1",bytes(pass)));}
 static byte[] legacy(byte[] data,boolean read){
  int k=171;
  for(int i=0;i<data.length;i++){int a=data[i];data[i]=(byte)(a^k);k=read?a:data[i];}
  return data;
 }
 static JSONObject bulb(String ip,String msg)throws Exception{
  check(local(ip),"LAN address required");
  try(Socket s=new Socket(Proxy.NO_PROXY)){
   s.connect(new InetSocketAddress(ip,9999),1500);s.setSoTimeout(2300);
   byte[] payload=legacy(bytes(msg),false);
   DataOutputStream o=new DataOutputStream(s.getOutputStream());o.writeInt(payload.length);o.write(payload);o.flush();
   DataInputStream in=new DataInputStream(s.getInputStream());int n=in.readInt();check(n>0&&n<65536,"Invalid response");
   byte[] b=new byte[n];in.readFully(b);return new JSONObject(new String(legacy(b,true),"UTF-8"));
  }
 }
 static class Plug {
  final String ip;String cookie;byte[] key,iv,sign;int seq;
  Plug(String ip){this.ip=ip;}
  byte[] post(String path,byte[] data)throws Exception{
   check(local(ip),"LAN address required");
   HttpURLConnection c=(HttpURLConnection)new URL("http://"+ip+"/app/"+path).openConnection(Proxy.NO_PROXY);
   c.setInstanceFollowRedirects(false);c.setUseCaches(false);c.setDoOutput(true);c.setConnectTimeout(1600);c.setReadTimeout(2600);
   c.setRequestMethod("POST");c.setFixedLengthStreamingMode(data.length);c.setRequestProperty("Content-Type","application/octet-stream");
   if(cookie!=null)c.setRequestProperty("Cookie",cookie);
   try{
    try(OutputStream out=c.getOutputStream()){out.write(data);}
    int status=c.getResponseCode();check(status==200,"HTTP "+status);
    for(Map.Entry<String,List<String>> h:c.getHeaderFields().entrySet())if("Set-Cookie".equalsIgnoreCase(h.getKey()))
     for(String v:h.getValue())if(v.startsWith("TP_SESSIONID="))cookie=v.split(";")[0];
    ByteArrayOutputStream buf=new ByteArrayOutputStream();
    try(InputStream in=c.getInputStream()){byte[] block=new byte[4096];int n;while((n=in.read(block))!=-1){buf.write(block,0,n);check(buf.size()<65536,"Invalid response");}}
    return buf.toByteArray();
   }finally{c.disconnect();}
  }
  void start(byte[] auth)throws Exception{
   check(auth!=null,"Login required");cookie=null;
   byte[] a=new byte[16];new SecureRandom().nextBytes(a);
   byte[] r=post("handshake1",a);check(r.length==48,"Unsupported plug protocol");
   byte[] b=Arrays.copyOf(r,16);
   check(MessageDigest.isEqual(sha(a,b,auth),Arrays.copyOfRange(r,16,48)),"Check TP-Link login");
   post("handshake2",sha(b,a,auth));
   iv=sha(bytes("iv"),a,b,auth);seq=ByteBuffer.wrap(iv,28,4).getInt();
   key=Arrays.copyOf(sha(bytes("lsk"),a,b,auth),16);sign=Arrays.copyOf(sha(bytes("ldk"),a,b,auth),28);
  }
  JSONObject call(byte[] auth,Boolean power)throws Exception{
   try{
    if(key==null)start(auth);
    JSONObject msg=new JSONObject().put("method",power==null?"get_device_info":"set_device_info").put("requestTimeMils",System.currentTimeMillis());
    if(power!=null)msg.put("params",new JSONObject().put("device_on",power));
    byte[] counter=ByteBuffer.allocate(4).putInt(++seq).array();System.arraycopy(counter,0,iv,12,4);
    Cipher cipher=Cipher.getInstance("AES/CBC/PKCS5Padding");SecretKeySpec secret=new SecretKeySpec(key,"AES");IvParameterSpec vector=new IvParameterSpec(iv,0,16);
    cipher.init(Cipher.ENCRYPT_MODE,secret,vector);byte[] body=cipher.doFinal(bytes(msg.toString()));
    byte[] reply=post("request?seq="+seq,ByteBuffer.allocate(32+body.length).put(sha(sign,counter,body)).put(body).array());
    check(reply.length>32,"Short reply");byte[] enc=Arrays.copyOfRange(reply,32,reply.length);
    check(MessageDigest.isEqual(Arrays.copyOf(reply,32),sha(sign,counter,enc)),"Invalid plug reply");
    cipher.init(Cipher.DECRYPT_MODE,secret,vector);
    JSONObject obj=new JSONObject(new String(cipher.doFinal(enc),"UTF-8"));
    check(obj.getInt("error_code")==0,"Plug rejected request");return power==null?obj.getJSONObject("result"):obj;
   }catch(Exception e){key=null;throw e;}
  }
 }
 static class Device {
  final String ip;final boolean lamp;final Plug plug;
  String id="",name="";boolean on;int level=60;
  Device(String addr,boolean bulb){ip=addr;lamp=bulb;plug=new Plug(ip);}
  void read(byte[] auth)throws Exception{
   JSONObject j;
   if(lamp)j=bulb(ip,QUERY).getJSONObject("system").getJSONObject("get_sysinfo");
   else {
    boolean cached=plug.key!=null;
    try{j=plug.call(auth,null);}catch(IOException e){
     if(!cached)throw e;
     j=plug.call(auth,null);
    }
   }
   check(j.getString("model").split("[(]")[0].equals(lamp?"KL135":"P125M"),"Wrong model");
   String mac=j.getString(lamp?"mic_mac":"mac").replaceAll("[:-]","").toUpperCase(Locale.US);
   check(mac.matches("[A-F0-9]{12}")&&(id.isEmpty()||mac.equals(id)),"Device changed");
   id=mac;
   if(lamp){
    name=j.optString("alias");JSONObject l=j.getJSONObject("light_state");on=l.getInt("on_off")==1;
    if(!on&&l.has("dft_on_state"))l=l.getJSONObject("dft_on_state");
    level=Math.min(100,Math.max(1,l.optInt("brightness",level)));
   }else{
    on=j.getBoolean("device_on");name="P125M";
    try{name=new String(Base64.getDecoder().decode(j.getString("nickname")),"UTF-8");}catch(Exception ignored){}
   }
  }
  void change(byte[] auth,boolean target,int brightness,int kelvin,int hue)throws Exception{
   read(auth);
   if(lamp){
    JSONObject p=new JSONObject().put("on_off",target?1:0);
    if(brightness>0)p.put("brightness",Math.min(100,brightness));
    if(kelvin>0||hue>=0)p.put("color_temp",kelvin).put("hue",Math.max(0,hue)).put("saturation",kelvin>0?0:70);
    p.put("ignore_default",!target||brightness>0||kelvin>0||hue>=0?1:0);
    if(on!=target||p.length()>2){
     JSONObject req=new JSONObject().put(LIGHT,new JSONObject().put("transition_light_state",p));
     check(bulb(ip,req.toString()).getJSONObject(LIGHT).getJSONObject("transition_light_state").optInt("err_code",0)==0,"Bulb rejected request");
    }
   }else if(on!=target)plug.call(auth,target);
   Thread.sleep(300);read(auth);check(on==target,"Not confirmed");
  }
 }
 static Map<String,Boolean> discover()throws Exception{
  Map<String,Boolean> found=new TreeMap<>();
  try(DatagramSocket s=new DatagramSocket()){
   s.setBroadcast(true);s.setSoTimeout(220);
   byte[] q=legacy(bytes(QUERY),false),p={2,0,0,1,0,0,0,0,0,0,0,0,70,60,(byte)181,(byte)211};
   InetAddress b=InetAddress.getByName("255.255.255.255");
   for(int step=0;step<3;step++){
    s.send(new DatagramPacket(q,q.length,b,9999));s.send(new DatagramPacket(p,p.length,b,20002));
    long end=System.nanoTime()+900000000L;
    while(System.nanoTime()<end)try{
     DatagramPacket r=new DatagramPacket(new byte[8192],8192);s.receive(r);
     String ip=r.getAddress().getHostAddress();if(!local(ip))continue;
     byte[] data=Arrays.copyOf(r.getData(),r.getLength());
     if(r.getPort()==9999&&new JSONObject(new String(legacy(data,true),"UTF-8")).getJSONObject("system").getJSONObject("get_sysinfo").optString("model").startsWith("KL135"))found.put(ip,true);
     if(r.getPort()==20002&&data.length>16&&new JSONObject(new String(data,16,data.length-16,"UTF-8")).getJSONObject("result").optString("device_model").startsWith("P125M"))found.put(ip,false);
    }catch(Exception ignored){}
   }
  }return found;
 }
}
