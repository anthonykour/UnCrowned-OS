// SPDX-License-Identifier: Apache-2.0
// Crown reporting prototype. Never writes kernel controls.
#include <algorithm>
#include <chrono>
#include <cmath>
#include <cstdio>
#include <dirent.h>
#include <fstream>
#include <map>
#include <memory>
#include <mutex>
#include <optional>
#include <string>
#include <thread>
#include <vector>
#ifndef HOST_TEST
#include <aidl/android/hardware/thermal/BnThermal.h>
#include <android/binder_manager.h>
#include <android/binder_process.h>
#include <android/log.h>
using namespace aidl::android::hardware::thermal;
#endif
using namespace std;

template<class T> bool readNode(const string& path, T& out) {
    ifstream file(path);
    return bool(file >> out);
}
struct Snapshot {
    vector<Temperature> temps;
    vector<TemperatureThreshold> limits;
    vector<CoolingDevice> cooling;
};
struct Reader {
    string root;
    map<string,string> zones, devices;
    map<string,int> last;
    explicit Reader(string path): root(path) {}
    bool discover() {
        DIR* dir=opendir(root.c_str());
        if (!dir) return false;
        zones.clear();
        devices.clear();
        while (auto* ent=readdir(dir)) {
            string file=ent->d_name, path=root+"/"+file, type;
            if (!readNode(path+"/type",type)) continue;
            if (file.find("thermal_zone")==0) zones[type]=path;
            if (file.find("cooling_device")==0) devices[type]=path;
        }
        closedir(dir);
        return true;
    }
    bool sample(Snapshot& s) {
        s=Snapshot{};
        auto next=last;
        for (const auto& z : vector<pair<string,TemperatureType>>{
                {"skin_virtual",TemperatureType::SKIN},{"case_virtual",TemperatureType::UNKNOWN},
                {"mtktscpu",TemperatureType::CPU},{"mtktspmic",TemperatureType::UNKNOWN}}) {
            string name=z.first;
            if (!zones.count(name)) return false;
            string path=zones.at(name);
            int temp,count;
            if (!readNode(path+"/temp",temp) || temp < -40000 || temp>200000 ||
                !readNode(path+"/trips",count) || count<1 || count>32) return false;
            TemperatureThreshold lim{};
            lim.name=name;
            lim.type=z.second;
            lim.hotThrottlingThresholds={NAN,NAN,NAN,NAN,NAN,NAN,NAN};
            lim.coldThrottlingThresholds={NAN,NAN,NAN,NAN,NAN,NAN,NAN};
            int severity=0, critical=0;
            // Provisional Android reporting bands for Crown's skin only.
            // Do not translate a critical trip to automatic Android shutdown.
            for (int i=0;i<count;i++) {
                string key=path+"/trip_point_"+to_string(i)+"_",kind;
                int trip,hyst=0,level=0;
                if (!readNode(key+"temp",trip) || !readNode(key+"type",kind)) return false;
                if (kind=="critical" && (!critical || trip<critical)) critical=trip;
                if (name=="skin_virtual" && kind=="passive" && i>=3 && i<=5) {
                    level=i-2;
                    if (!readNode(key+"hyst",hyst) || hyst<0 || hyst>20000) return false;
                    if (trip<=0 || trip>=100000) return false;
                    lim.hotThrottlingThresholds[level]=trip/1000.f;
                    if (temp>=trip || (last[name]>=level && temp>=trip-hyst))
                        severity=max(severity,level);
                }
            }
            if (critical<=0 || critical>200000) return false;
            if (name=="skin_virtual") {
                const auto& h=lim.hotThrottlingThresholds;
                if (count!=7 || !(h[1]<h[2] && h[2]<h[3] && h[3]<critical/1000.f)) return false;
            }
            lim.hotThrottlingThresholds[4]=critical/1000.f;
            if (temp>=critical) severity=4;
            next[name]=severity;
            Temperature t{};
            t.name=name;
            t.type=z.second;
            t.value=temp/1000.f;
            t.throttlingStatus=static_cast<ThrottlingSeverity>(severity);
            s.temps.push_back(t);
            s.limits.push_back(lim);
        }
        for (const auto& e:vector<pair<string,CoolingType>>{
                {"lcd-backlight0",CoolingType::DISPLAY},{"wifi",CoolingType::WIFI},
                {"audio_cooler",CoolingType::SPEAKER},{"cpu_adaptive_0",CoolingType::CPU},
                {"cpu_adaptive_1",CoolingType::CPU},{"cpu_adaptive_2",CoolingType::CPU},
                {"cpu02",CoolingType::CPU}}) {
            CoolingDevice c{};
            c.name=e.first;
            c.type=e.second;
            if (devices.count(e.first) && readNode(devices.at(e.first)+"/cur_state",c.value))
                s.cooling.push_back(c);
        }
        last=next;
        return true;
    }
};
int probe(string root) {
    Reader reader(root);
    Snapshot s;
    if (!reader.discover() || !reader.sample(s)) {
        fprintf(stderr,"Incomplete sensor or trip data. Check permissions and sysfs.\n");
        return 1;
    }
    for (size_t i=0;i<s.temps.size();i++) {
        const auto& t=s.temps[i];
        printf("%s %.3f C, provisional severity %d, hot bands",t.name.c_str(),t.value,int(t.throttlingStatus));
        for (float v:s.limits[i].hotThrottlingThresholds) if (isfinite(v)) printf(" %.1f",v);
        puts("");
    }
    for (const auto& c:s.cooling) printf("%s state %lld\n",c.name.c_str(),(long long)c.value);
    return s.cooling.size()==7 ? 0 : 2;
}
#ifndef HOST_TEST
using Status=ndk::ScopedAStatus;
using TC=shared_ptr<IThermalChangedCallback>;
using CC=shared_ptr<ICoolingDeviceChangedCallback>;
template<class C,class Type,class Data> struct Observers {
    struct Entry { C cb; optional<Type> filter; map<string,int64_t> sent; };
    vector<Entry> list;
    mutex lock;
    Status edit(const C& cb,bool add,optional<Type> filter={}) {
        if (!cb) return Status::fromExceptionCode(EX_ILLEGAL_ARGUMENT);
        lock_guard<mutex> guard(lock);
        auto it=find_if(list.begin(),list.end(),[&](const Entry& x){
            return x.cb->asBinder()==cb->asBinder();
        });
        if (add==(it!=list.end())) return Status::fromExceptionCode(EX_ILLEGAL_ARGUMENT);
        if (add) list.push_back({cb,filter,{}}); else list.erase(it);
        return Status::ok();
    }
    template<class Key,class Send> void notify(const vector<Data>& data,Key key,Send send) {
        vector<pair<C,Data>> work;
        {
            lock_guard<mutex> guard(lock);
            for (auto& obs:list) for (const auto& d:data) {
                if (obs.filter && *obs.filter!=d.type) continue;
                if (!obs.sent.count(d.name) || obs.sent[d.name]!=key(d)) {
                    obs.sent[d.name]=key(d);
                    work.emplace_back(obs.cb,d);
                }
            }
        }
        for (auto& w:work) if (!send(w.first,w.second).isOk()) (void)edit(w.first,false);
    }
};
class Crown final: public BnThermal {
    Reader reader{"/sys/class/thermal"};
    mutex lock;
    Snapshot data;
    bool ready=false;
    Observers<TC,TemperatureType,Temperature> ts;
    Observers<CC,CoolingType,CoolingDevice> cs;
    template<class D,class T> Status get(vector<D>* out,const vector<D>& src,T type,bool filter) {
        lock_guard<mutex> guard(lock);
        out->clear();
        if (!ready) return Status::fromExceptionCode(EX_ILLEGAL_STATE);
        for (const auto& d:src) if (!filter || d.type==type) out->push_back(d);
        return Status::ok();
    }
public:
    void poll() {
        Snapshot s;
        bool ok=reader.discover() && reader.sample(s);
        {
            lock_guard<mutex> guard(lock);
            ready=ok;
            if (ok) data=s;
        }
        if (!ok) {
            __android_log_print(ANDROID_LOG_ERROR,"CrownThermal","Sensor snapshot unavailable");
            return;
        }
        ts.notify(s.temps,[](auto& t){return int(t.throttlingStatus);},
                  [](auto& cb,auto& t){return cb->notifyThrottling(t);});
        cs.notify(s.cooling,[](auto& c){return c.value;},
                  [](auto& cb,auto& c){return cb->notifyCoolingDeviceChanged(c);});
    }
    Status getTemperatures(vector<Temperature>* v) override {return get(v,data.temps,TemperatureType{},false);}
    Status getTemperaturesWithType(TemperatureType t,vector<Temperature>* v) override {return get(v,data.temps,t,true);}
    Status getTemperatureThresholds(vector<TemperatureThreshold>* v) override {return get(v,data.limits,TemperatureType{},false);}
    Status getTemperatureThresholdsWithType(TemperatureType t,vector<TemperatureThreshold>* v) override {return get(v,data.limits,t,true);}
    Status getCoolingDevices(vector<CoolingDevice>* v) override {return get(v,data.cooling,CoolingType{},false);}
    Status getCoolingDevicesWithType(CoolingType t,vector<CoolingDevice>* v) override {return get(v,data.cooling,t,true);}
    Status registerThermalChangedCallback(const TC& c) override {return ts.edit(c,true);}
    Status registerThermalChangedCallbackWithType(const TC& c,TemperatureType t) override {return ts.edit(c,true,t);}
    Status unregisterThermalChangedCallback(const TC& c) override {return ts.edit(c,false);}
    Status registerCoolingDeviceChangedCallbackWithType(const CC& c,CoolingType t) override {return cs.edit(c,true,t);}
    Status unregisterCoolingDeviceChangedCallback(const CC& c) override {return cs.edit(c,false);}
    Status forecastSkinTemperature(int32_t,float*) override {return Status::fromExceptionCode(EX_UNSUPPORTED_OPERATION);}
};
int main(int argc,char** argv) {
    if (argc==2 && string(argv[1])=="--probe") return probe("/sys/class/thermal");
    if (argc!=1) return 64;
    ABinderProcess_setThreadPoolMaxThreadCount(2);
    auto service=ndk::SharedRefBase::make<Crown>();
    service->poll();
    string name=string(Crown::descriptor)+"/default";
    if (AServiceManager_addService(service->asBinder().get(),name.c_str())!=STATUS_OK) return 1;
    ABinderProcess_startThreadPool();
    for (;;) {
        this_thread::sleep_for(chrono::seconds(1));
        service->poll();
    }
}
#endif
