package org.uncrowned.controls;
import android.service.controls.*;
import android.service.controls.actions.*;
import android.service.controls.templates.*;
import android.app.PendingIntent;
import android.content.Intent;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.Flow.*;
import java.util.function.Consumer;
public class Provider extends ControlsProviderService{
 final Set<Feed> feeds=ConcurrentHashMap.newKeySet();
 public void onCreate(){super.onCreate();Hub.init(this);}
 public void onDestroy(){for(Feed f:feeds)f.cancel();super.onDestroy();}
 Control build(int i,boolean live){
  String id="room"+i;int type=i==0?DeviceTypes.TYPE_GENERIC_ON_OFF:i<3?DeviceTypes.TYPE_LIGHT:DeviceTypes.TYPE_OUTLET;
  PendingIntent pi=PendingIntent.getActivity(this,i,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  if(!live)return new Control.StatelessBuilder(id,pi).setTitle(Hub.titles[i]).setStructure("Bedroom").setDeviceType(type).build();
  Hub.State s=Hub.states[i];
  Control.StatefulBuilder b=new Control.StatefulBuilder(id,pi).setTitle(Hub.titles[i]).setDeviceType(type).setStructure("Bedroom").setStatusText(s.label).setStatus(s.online?Control.STATUS_OK:Control.STATUS_ERROR);
  if(s.online){
   ControlButton button=new ControlButton(s.on,Hub.titles[i]);
   b.setControlTemplate(i==1||i==2?new ToggleRangeTemplate(id,button,new RangeTemplate(id+"level",1,100,Math.max(1,s.level),1,"%.0f%%")):new ToggleTemplate(id,button));
  }return b.build();
 }
 class Feed implements Subscription,Runnable{
  final Subscriber<? super Control> sub;final List<String> ids;
  long demand;boolean done;ScheduledFuture<?> future;
  Feed(Subscriber<? super Control> s,List<String> list){sub=s;ids=list;feeds.add(this);}
  public synchronized void cancel(){done=true;feeds.remove(this);Hub.listeners.remove(this);if(future!=null)future.cancel(false);}
  public synchronized void request(long n){
   if(done)return;if(n<1){cancel();sub.onError(new IllegalArgumentException());return;}
   demand+=Math.min(n,Long.MAX_VALUE-demand);
   if(future!=null)return;
   if(ids!=null){Hub.listeners.add(this);future=Hub.timer.scheduleWithFixedDelay(Hub::refresh,0,12,TimeUnit.SECONDS);}
   Hub.worker.execute(this);
  }
  int cursor;
  public synchronized void run(){
   if(done)return;
   for(int i=ids==null?cursor:0;i<5;i++){
    if(ids!=null&&!ids.contains("room"+i))continue;
    if(demand==0||done)return;
    demand--;cursor=i+1;sub.onNext(build(i,ids!=null));
   }
   if(ids==null&&!done){cancel();sub.onComplete();}
  }
 }
 public Publisher<Control> createPublisherForAllAvailable(){return s->s.onSubscribe(new Feed(s,null));}
 public Publisher<Control> createPublisherForSuggested(){return s->{Feed f=new Feed(s,null);f.cursor=1;s.onSubscribe(f);};}
 public Publisher<Control> createPublisherFor(List<String> ids){return s->s.onSubscribe(new Feed(s,ids));}
 public void performControlAction(String id,ControlAction action,Consumer<Integer> cb){
  Hub.worker.execute(()->{
   boolean ok=false;
   if(id.matches("room[0-4]")){
    int i=id.charAt(4)-48;
    if(action instanceof BooleanAction)ok=Hub.run(i,((BooleanAction)action).getNewState(),0,0,-1);
    else if((i==1||i==2)&&action instanceof FloatAction)ok=Hub.run(i,true,Math.max(1,Math.round(((FloatAction)action).getNewValue())),0,-1);
   }
   cb.accept(ok?ControlAction.RESPONSE_OK:ControlAction.RESPONSE_FAIL);
  });
 }
}
