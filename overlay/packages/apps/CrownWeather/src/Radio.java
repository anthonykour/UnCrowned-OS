package org.uncrowned.weather;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import java.net.URL;
final class Radio {
    static byte[] packet(String mac)throws IOException{
        ByteArrayOutputStream buf=new ByteArrayOutputStream();
        DataOutputStream d=new DataOutputStream(buf);
        d.writeShort(1);d.writeUTF("en_US");d.writeUTF("");d.writeUTF("5.1.9B176");
        d.writeInt(1);d.writeInt(25);
        d.write(new byte[]{18,19,10,17});d.writeBytes(mac);d.write(new byte[]{24,0,32,1});
        return buf.toByteArray();
    }
    static long number(InputStream in)throws IOException{
        long value=0;
        for(int shift=0;shift<64;shift+=7){
            int b=in.read();if(b<0 || (shift==63 && b>1))throw new IOException();
            value|=((long)(b&127))<<shift;
            if(b<128)return value;
        }
        throw new IOException();
    }
    static byte[] bytes(InputStream in,long n)throws IOException{
        if(n<0 || n>65536 || n>in.available())throw new IOException();
        byte[] b=new byte[(int)n];new DataInputStream(in).readFully(b);return b;
    }
    static List<byte[]> fields(byte[] msg,int id,long[] vals)throws IOException{
        List<byte[]> found=new ArrayList<>();
        ByteArrayInputStream in=new ByteArrayInputStream(msg);
        while(in.available()>0){
            long tag=number(in);int key=(int)(tag>>>3);
            if(key<=0)throw new IOException();
            switch((int)(tag&7)){
                case 0:long v=number(in);if(vals!=null && key<vals.length)vals[key]=v;break;
                case 2:byte[] data=bytes(in,number(in));if(key==id)found.add(data);break;
                case 1:bytes(in,8);break;
                case 5:bytes(in,4);break;
                default:throw new IOException();
            }
        }
        return found;
    }
    static long[] decode(byte[] raw,String mac)throws IOException{
        if(raw.length<10)throw new IOException();
        for(byte[] entry:fields(Arrays.copyOfRange(raw,10,raw.length),2,null)){
            List<byte[]> names=fields(entry,1,null);
            if(names.size()!=1)continue;
            String[] parts=new String(names.get(0),StandardCharsets.US_ASCII).split(":");
            if(parts.length!=6)continue;
            for(int i=0;i<6;i++)if(parts[i].length()==1)parts[i]="0"+parts[i];
            if(!String.join(":",parts).equalsIgnoreCase(mac))continue;
            for(byte[] loc:fields(entry,2,null)){
                long[] pos={0,Long.MIN_VALUE,Long.MIN_VALUE,-1};
                fields(loc,0,pos);
                if(pos[1]>=-9000000000L && pos[1]<=9000000000L &&
                   pos[2]>-18000000000L && pos[2]<=18000000000L &&
                   (pos[1]!=0 || pos[2]!=0) && pos[3]>0 && pos[3]<=30000)return pos;
            }
        }
        return null;
    }
    static byte[] request(String url,byte[] data)throws IOException{
        return request(url,data,null);
    }
    static byte[] request(String url,byte[] data,android.net.Network active)throws IOException{
        URL target=new URL(url);
        HttpsURLConnection c=(HttpsURLConnection)(active==null?target.openConnection():active.openConnection(target));
        try{
            c.setConnectTimeout(12000);c.setReadTimeout(15000);c.setUseCaches(false);
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("User-Agent",data==null?"UnCrowned-WeatherCheck/1.0":"UnCrowned-WiFiCheck/1.0");
            if(data!=null){
                c.setRequestMethod("POST");c.setDoOutput(true);c.setFixedLengthStreamingMode(data.length);
                c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");
                try(OutputStream o=c.getOutputStream()){o.write(data);}
            }else c.setRequestProperty("Accept","application/json");
            int status=c.getResponseCode();
            if(status!=200)throw new IOException("HTTP "+status);
            try(InputStream in=c.getInputStream()){
                ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;
                while((n=in.read(buf))!=-1){
                    if(b.size()+n>(data==null?524288:65536))throw new IOException();
                    b.write(buf,0,n);
                }
                return b.toByteArray();
            }
        }finally{c.disconnect();}
    }
}
