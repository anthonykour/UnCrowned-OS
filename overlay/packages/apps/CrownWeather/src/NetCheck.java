package org.uncrowned.weather;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.LinkProperties;
import android.content.Context;
import java.net.InetAddress;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
final class NetCheck {
    static String reason(Throwable e){
        StringBuilder out=new StringBuilder();
        for(int i=0;e!=null && i<5;i++,e=e.getCause()){
            if(i>0)out.append("/");
            out.append(e.getClass().getSimpleName());
            String m=e.getMessage();
            if(m==null)continue;
            if(m.matches("HTTP [0-9]{3}"))out.append(" ").append(m);
            for(String code:new String[]{"EACCES","EPERM","EAI_NODATA","EAI_AGAIN","ENETUNREACH","ENONET","ECONNREFUSED","ECONNRESET","ETIMEDOUT","EHOSTUNREACH","EAI_NONAME","ENETDOWN","EAI_FAIL","EAI_SYSTEM"}){
                if(m.contains(code))out.append(" ").append(code);
            }
        }
        return out.toString();
    }
    static void start(Context c){
        new Thread(()->{
            try{
                ConnectivityManager cm=c.getSystemService(ConnectivityManager.class);
                Network net=cm.getActiveNetwork();
                NetworkCapabilities cap=net==null?null:cm.getNetworkCapabilities(net);
                LinkProperties lp=net==null?null:cm.getLinkProperties(net);
                Fetch.log("Network active="+(net!=null)+" WiFi="+(cap!=null && cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))+
                    " validated="+(cap!=null && cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))+
                    " VPN="+(cap!=null && cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN))+
                    " DNSservers="+(lp==null?0:lp.getDnsServers().size())+" privateDNS="+(lp!=null && lp.isPrivateDnsActive())+
                    " proxy="+(cm.getDefaultProxy()!=null)+" dataSaver="+cm.getRestrictBackgroundStatus()+
                    " internetPermission="+(c.checkSelfPermission(android.Manifest.permission.INTERNET)==0));
                Thread control=new Thread(()->probe("open-meteo.com",net),"CrownControl");
                control.start();
                probe("api.open-meteo.com",net);
                control.join();
            }catch(Exception e){Fetch.log("Network inspection "+reason(e));}
            finally{Fetch.log("Network check complete");}
        },"CrownNetwork").start();
    }
    static void probe(String host,Network net){
        String d="failed",a="no-network";
        try{d=answer(InetAddress.getAllByName(host));}catch(Exception e){d=reason(e);}
        if(net!=null)try{a=answer(net.getAllByName(host));}catch(Exception e){a=reason(e);}
        Fetch.log("DNS "+host+" default="+d+" active="+a);
        HttpsURLConnection con=null;
        try{
            con=(HttpsURLConnection)new URL("https://"+host+(host.startsWith("api.")?"/v1/forecast":"/")).openConnection();
            con.setRequestMethod("HEAD");con.setConnectTimeout(7000);con.setReadTimeout(7000);
            con.setUseCaches(false);con.setInstanceFollowRedirects(false);
            Fetch.log("HTTPS "+host+" HTTP "+con.getResponseCode());
        }catch(Exception e){Fetch.log("HTTPS "+host+" "+reason(e));}
        finally{if(con!=null)con.disconnect();}
    }
    static String answer(InetAddress[] addresses){
        int v4=0,v6=0;
        for(InetAddress ip:addresses){
            if(ip.isAnyLocalAddress() || ip.isLoopbackAddress())return "local-answer";
            if(ip instanceof java.net.Inet4Address)v4++;else v6++;
        }
        return "v4:"+v4+",v6:"+v6;
    }
}
