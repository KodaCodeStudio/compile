#include <type_traits>
#include <fcntl.h>
#include <io.h>
#include "audio.hpp"
#include "setup.hpp"
using namespace audio;

namespace {
constexpr wchar_t serviceName[]=L"MiDFixer";
HANDLE stopped=nullptr, changed=nullptr;
SERVICE_STATUS_HANDLE scm=nullptr;

void report(DWORD state,DWORD error=0) {
    SERVICE_STATUS s{};
    s.dwServiceType=SERVICE_WIN32_OWN_PROCESS;
    s.dwCurrentState=state;
    s.dwWin32ExitCode=error;
    if(state==SERVICE_RUNNING) s.dwControlsAccepted=SERVICE_ACCEPT_STOP|SERVICE_ACCEPT_SHUTDOWN;
    if(state==SERVICE_STOP_PENDING || state==SERVICE_START_PENDING) {
        s.dwWaitHint=10000;
        s.dwCheckPoint=1;
    }
    SetServiceStatus(scm,&s);
}
DWORD WINAPI handler(DWORD code,DWORD,void*,void*) {
    if(code==SERVICE_CONTROL_STOP || code==SERVICE_CONTROL_SHUTDOWN) {
        report(SERVICE_STOP_PENDING);
        SetEvent(stopped);
        return NO_ERROR;
    }
    return code==SERVICE_CONTROL_INTERROGATE?NO_ERROR:ERROR_CALL_NOT_IMPLEMENTED;
}
class Watch final: public IMMNotificationClient {
    LONG refs=1;
    HRESULT signal(){SetEvent(changed);return S_OK;}
public:
    HRESULT STDMETHODCALLTYPE QueryInterface(REFIID id,void** p) override {
        if(!p) return E_POINTER;
        *p=nullptr;
        if(id!=__uuidof(IUnknown) && id!=__uuidof(IMMNotificationClient)) return E_NOINTERFACE;
        *p=static_cast<IMMNotificationClient*>(this); AddRef(); return S_OK;
    }
    ULONG STDMETHODCALLTYPE AddRef() override {return InterlockedIncrement(&refs);}
    ULONG STDMETHODCALLTYPE Release() override {
        auto left=InterlockedDecrement(&refs);
        if(!left) delete this;
        return left;
    }
    HRESULT STDMETHODCALLTYPE OnDeviceStateChanged(LPCWSTR,DWORD) override {return signal();}
    HRESULT STDMETHODCALLTYPE OnDeviceAdded(LPCWSTR) override {return signal();}
    HRESULT STDMETHODCALLTYPE OnDeviceRemoved(LPCWSTR) override {return signal();}
    HRESULT STDMETHODCALLTYPE OnDefaultDeviceChanged(EDataFlow,ERole,LPCWSTR) override {return signal();}
    HRESULT STDMETHODCALLTYPE OnPropertyValueChanged(LPCWSTR,const PROPERTYKEY) override {return signal();}
};
struct Session {
    Adapter adapter;
    Id mic;
    std::vector<Change> owned;
    bool rollback=false;
    bool release(bool unplugged) {
        if(unplugged) {
            // Playback may already have switched to headphones on insertion.
            // Never send it back to an empty jack.
            owned.erase(std::remove_if(owned.begin(),owned.end(),
                         [](Change c){return !c.input;}),owned.end());
        }
        return restore(owned,[this](Change c){return adapter.read(c);},
            [this](Change c,Id id){return adapter.write(c,id);});
    }
    bool disconnected() const {
        return !jack(adapter.get(mic).Get(),true).IsConnected;
    }
};
struct Engine {
    std::map<std::wstring,Session> sessions;
    void tick(IMMDeviceEnumerator* enumeratorPtr) {
        auto devices=snapshot(enumeratorPtr,false);
        for(auto it=sessions.begin();it!=sessions.end();) {
            auto& s=it->second;
            try {
                bool gone=s.disconnected();
                if((gone || s.rollback) && s.release(gone)) {
                    it=sessions.erase(it);
                    continue;
                }
            } catch(HRESULT) {
                // Invalidated topology. Never replay old local IDs on a different device.
                if(!devices.count(it->first)) {it=sessions.erase(it);continue;}
                auto& current=devices.at(it->first);
                auto p=unique(current.pins,Kind::JackMic);
                if(p && !p->connected) {it=sessions.erase(it);continue;}
            }
            ++it;
        }
        for(auto& [key,a]:devices) {
            if(!a.valid || sessions.count(key)) continue;
            auto plan=decide(a.pins,a.switches);
            if(!plan) continue;
            Session s{a,plan->jack,{},false};
            if(s.disconnected()) continue;
            auto& active=sessions.emplace(key,std::move(s)).first->second;
            active.rollback=!apply(*plan,active.owned,
                [&](Change c){return a.read(c);},
                [&](Change c,Id id){return a.write(c,id);});
            if(active.rollback && active.owned.empty()) sessions.erase(key);
        }
    }
    ~Engine() {
        for(auto& item:sessions) {
            auto& s=item.second;
            try {s.release(s.disconnected());} catch(HRESULT) {}
        }
    }
};
void run() {
    Engine engine;
    HANDLE events[]={stopped,changed};
    ComPtr<Watch> watch;
    watch.Attach(new Watch);
    while(WaitForSingleObject(stopped,0)==WAIT_TIMEOUT) {
        try {
            auto e=enumerator();
            bool listening=SUCCEEDED(e->RegisterEndpointNotificationCallback(watch.Get()));
            try {
                for(;;) {
                    engine.tick(e.Get());
                    DWORD status=WaitForMultipleObjects(2,events,FALSE,listening?30000:5000);
                    if(status==WAIT_OBJECT_0) break;
                    if(status==WAIT_FAILED) throw E_FAIL;
                    if(status==WAIT_OBJECT_0+1 && WaitForSingleObject(stopped,450)!=WAIT_TIMEOUT) break;
                    if(!listening || status==WAIT_TIMEOUT) break; // reconnect after audio service restart
                }
            } catch(...) {
                if(listening) e->UnregisterEndpointNotificationCallback(watch.Get());
                throw;
            }
            if(listening) e->UnregisterEndpointNotificationCallback(watch.Get());
        } catch(HRESULT) {WaitForSingleObject(stopped,5000);}
    }
}
void WINAPI serviceMain(DWORD,LPWSTR*) {
    scm=RegisterServiceCtrlHandlerExW(serviceName,handler,nullptr);
    if(!scm) return;
    report(SERVICE_START_PENDING);
    stopped=CreateEventW(nullptr,TRUE,FALSE,nullptr);
    changed=CreateEventW(nullptr,FALSE,FALSE,nullptr);
    if(!stopped || !changed) {report(SERVICE_STOPPED,ERROR_NOT_ENOUGH_MEMORY);return;}
    HRESULT hr=CoInitializeEx(nullptr,COINIT_MULTITHREADED);
    if(FAILED(hr)) {report(SERVICE_STOPPED,ERROR_DLL_INIT_FAILED);return;}
    report(SERVICE_RUNNING);
    DWORD result=0;
    try {run();} catch(...) {result=ERROR_EXCEPTION_IN_SERVICE;}
    CoUninitialize();
    report(SERVICE_STOPPED,result);
}
}
int wmain(int argc,wchar_t** argv) {
    if(argc==2 && (!_wcsicmp(argv[1],L"--install") || !_wcsicmp(argv[1],L"--remove") || !_wcsicmp(argv[1],L"--stop")))
        return static_cast<int>(setup::manage(argv[1],serviceName));
    if(argc==2 && !_wcsicmp(argv[1],L"--probe")) {
        _setmode(_fileno(stdout),_O_U16TEXT);
        if(FAILED(CoInitializeEx(nullptr,COINIT_MULTITHREADED))) return 1;
        int rc=0;
        try {snapshot(enumerator().Get(),true);}
        catch(HRESULT hr){std::wcout << L"Core Audio error 0x" << std::hex << hr << L"\n";rc=2;}
        CoUninitialize();
        return rc;
    }
    SERVICE_TABLE_ENTRYW table[]={{const_cast<LPWSTR>(serviceName),serviceMain},{nullptr,nullptr}};
    return StartServiceCtrlDispatcherW(table)?0:static_cast<int>(GetLastError());
}
