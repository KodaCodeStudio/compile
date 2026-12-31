#pragma once
#include <string>
#include <windows.h>
#include <winsvc.h>

namespace setup {
struct Handle {
    SC_HANDLE value;
    ~Handle(){if(value) CloseServiceHandle(value);}
};
inline DWORD manage(const wchar_t* verb,const wchar_t* name) {
    const bool install=!_wcsicmp(verb,L"--install");
    const bool remove=!_wcsicmp(verb,L"--remove");
    Handle manager{OpenSCManagerW(nullptr,nullptr,SC_MANAGER_CONNECT|(install?SC_MANAGER_CREATE_SERVICE:0))};
    if(!manager.value) return GetLastError();
    wchar_t exe[MAX_PATH]{};
    DWORD len=GetModuleFileNameW(nullptr,exe,MAX_PATH);
    if(!len || len>=MAX_PATH) return ERROR_BAD_PATHNAME;
    std::wstring path=std::wstring(L"\"")+exe+L"\"";
    Handle svc{OpenServiceW(manager.value,name,SERVICE_QUERY_CONFIG|SERVICE_QUERY_STATUS|
                    SERVICE_STOP|(install?SERVICE_START|SERVICE_CHANGE_CONFIG:0)|(remove?DELETE:0))};
    if(!svc.value) {
        DWORD err=GetLastError();
        if(err!=ERROR_SERVICE_DOES_NOT_EXIST) return err;
        if(!install) return ERROR_SUCCESS;
        svc.value=CreateServiceW(manager.value,name,L"MiD Fixer",SERVICE_START|SERVICE_CHANGE_CONFIG|
            SERVICE_QUERY_STATUS|DELETE,SERVICE_WIN32_OWN_PROCESS,SERVICE_AUTO_START,SERVICE_ERROR_NORMAL,
            path.c_str(),nullptr,nullptr,L"AudioEndpointBuilder\0",L"NT AUTHORITY\\LocalService",nullptr);
        if(!svc.value) return GetLastError();
    } else {
        alignas(QUERY_SERVICE_CONFIGW) BYTE data[8192]{};
        auto config=reinterpret_cast<QUERY_SERVICE_CONFIGW*>(data);
        DWORD size=0;
        if(!QueryServiceConfigW(svc.value,config,sizeof(data),&size)) return GetLastError();
        if(_wcsicmp(config->lpBinaryPathName,path.c_str()) ||
           _wcsicmp(config->lpServiceStartName,L"NT AUTHORITY\\LocalService")) return ERROR_ALREADY_EXISTS;
    }
    if(install) {
        SERVICE_DELAYED_AUTO_START_INFO delay{TRUE};
        if(!ChangeServiceConfig2W(svc.value,SERVICE_CONFIG_DELAYED_AUTO_START_INFO,&delay)) return GetLastError();
        if(!StartServiceW(svc.value,0,nullptr)) {
            DWORD err=GetLastError();
            if(err!=ERROR_SERVICE_ALREADY_RUNNING && err!=ERROR_SERVICE_DEPENDENCY_FAIL) return err;
        }
        return ERROR_SUCCESS;
    }
    SERVICE_STATUS status{};
    if(!QueryServiceStatus(svc.value,&status)) return GetLastError();
    if(status.dwCurrentState!=SERVICE_STOPPED && status.dwCurrentState!=SERVICE_STOP_PENDING) {
        if(!ControlService(svc.value,SERVICE_CONTROL_STOP,&status) &&
           GetLastError()!=ERROR_SERVICE_NOT_ACTIVE) return GetLastError();
    }
    for(int i=0;i<150;i++) {
        if(!QueryServiceStatus(svc.value,&status)) return GetLastError();
        if(status.dwCurrentState==SERVICE_STOPPED) {
            if(remove && !DeleteService(svc.value)) return GetLastError();
            return ERROR_SUCCESS;
        }
        Sleep(100);
    }
    return ERROR_TIMEOUT;
}
}
