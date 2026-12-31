#pragma once
#define WIN32_LEAN_AND_MEAN
#define NOMINMAX
#include <windows.h>
#include <ks.h>
#include <ksmedia.h>
#include <initguid.h>
#include <mmdeviceapi.h>
#include <devicetopology.h>
#include <functiondiscoverykeys_devpkey.h>
#include <wrl/client.h>
#include <map>
#include <iostream>
#include <memory>
#include "route.hpp"

namespace audio {
using Microsoft::WRL::ComPtr;
using namespace routing;
inline void check(HRESULT hr) { if (FAILED(hr)) throw hr; }
template<class T, class U> ComPtr<T> activate(U* owner) {
    ComPtr<T> p;
    if constexpr (std::is_same_v<U,IMMDevice>)
        check(owner->Activate(__uuidof(T),CLSCTX_ALL,nullptr,
                              reinterpret_cast<void**>(p.GetAddressOf())));
    else
        check(owner->Activate(CLSCTX_ALL,__uuidof(T),
                              reinterpret_cast<void**>(p.GetAddressOf())));
    if (!p) throw E_NOINTERFACE;
    return p;
}
struct String {
    LPWSTR ptr = nullptr;
    ~String(){ CoTaskMemFree(ptr); }
};
struct Value {
    PROPVARIANT v{};
    ~Value(){ PropVariantClear(&v); }
};
inline ComPtr<IMMDeviceEnumerator> enumerator() {
    ComPtr<IMMDeviceEnumerator> e;
    check(CoCreateInstance(__uuidof(MMDeviceEnumerator),nullptr,CLSCTX_ALL,
                           IID_PPV_ARGS(e.GetAddressOf())));
    return e;
}
struct Adapter {
    ComPtr<IDeviceTopology> topology;
    std::vector<Pin> pins;
    std::vector<Switch> switches;
    bool valid=true;

    template<class T> void inspect(IPart* part, bool input, bool verbose) {
        ComPtr<T> control;
        HRESULT hr=part->Activate(CLSCTX_ALL,__uuidof(T),
                                   reinterpret_cast<void**>(control.GetAddressOf()));
        if (hr==E_NOINTERFACE || hr==HRESULT_FROM_WIN32(ERROR_NOT_SUPPORTED)) return;
        if (FAILED(hr) || !control) return; // unrelated subunits have no selector
        Switch sw{};
        sw.input=input;
        check(part->GetLocalId(&sw.id));
        check(control->GetSelection(&sw.selected));
        ComPtr<IPartsList> list;
        check(input ? part->EnumPartsIncoming(&list) : part->EnumPartsOutgoing(&list));
        if (!list) throw E_FAIL;
        UINT count=0;
        check(list->GetCount(&count));
        for (UINT i=0;i<count;i++) {
            ComPtr<IPart> link;
            check(list->GetPart(i,&link));
            UINT id=0;
            check(link->GetLocalId(&id));
            sw.links.push_back(id);
        }
        if (verbose) {
            std::wcout << (input?L"  input":L"  output") << L" selector=" << sw.id
                       << L" selected=" << sw.selected << L" direct links";
            for(auto id:sw.links) std::wcout << L" " << id;
            std::wcout << L"\n";
        }
        switches.push_back(std::move(sw));
    }
    void scan(bool verbose) {
        UINT count=0;
        check(topology->GetSubunitCount(&count));
        for(UINT i=0;i<count;i++) {
            ComPtr<ISubunit> unit;
            ComPtr<IPart> part;
            check(topology->GetSubunit(i,&unit));
            check(unit.As(&part));
            inspect<IAudioInputSelector>(part.Get(),true,verbose);
            inspect<IAudioOutputSelector>(part.Get(),false,verbose);
        }
    }
    ComPtr<IPart> get(Id id) const {
        ComPtr<IPart> p;
        check(topology->GetPartById(id,&p));
        return p;
    }
    std::optional<Id> read(Change c) const {
        try {
            auto p=get(c.control);
            UINT v=0;
            if(c.input) check(activate<IAudioInputSelector>(p.Get())->GetSelection(&v));
            else check(activate<IAudioOutputSelector>(p.Get())->GetSelection(&v));
            return v;
        } catch(HRESULT) { return {}; }
    }
    bool write(Change c, Id id) const {
        try {
            auto p=get(c.control);
            if(c.input) check(activate<IAudioInputSelector>(p.Get())->SetSelection(id,nullptr));
            else check(activate<IAudioOutputSelector>(p.Get())->SetSelection(id,nullptr));
            return true;
        } catch(HRESULT) { return false; }
    }
};
using Inventory=std::map<std::wstring,Adapter>;
inline KSJACK_DESCRIPTION jack(IPart* p, bool external) {
    auto info=activate<IKsJackDescription>(p);
    UINT n=0;
    check(info->GetJackCount(&n));
    if(n!=1) throw E_NOTIMPL;
    KSJACK_DESCRIPTION d{};
    check(info->GetJackDescription(0,&d));
    if(external) {
        auto caps=activate<IKsJackDescription2>(p);
        KSJACK_DESCRIPTION2 data{};
        check(caps->GetJackDescription2(0,&data));
        if(!(data.JackCapabilities & JACKDESC2_PRESENCE_DETECT_CAPABILITY) ||
           d.ConnectionType!=eConnType3Point5mm || d.PortConnection!=ePortConnJack)
            throw E_NOTIMPL;
    }
    return d;
}
inline void endpoint(IMMDevice* device, Inventory& inventory, bool verbose) {
    DWORD state=0;
    check(device->GetState(&state));
    ComPtr<IMMEndpoint> ep;
    check(device->QueryInterface(IID_PPV_ARGS(ep.GetAddressOf())));
    EDataFlow flow{};
    check(ep->GetDataFlow(&flow));
    ComPtr<IPropertyStore> props;
    check(device->OpenPropertyStore(STGM_READ,&props));
    if(verbose) {
        Value name;
        props->GetValue(PKEY_Device_FriendlyName,&name.v);
        String id;
        check(device->GetId(&id.ptr));
        std::wcout << (flow==eCapture?L"Capture ":L"Render ")
                   << (name.v.vt==VT_LPWSTR?name.v.pwszVal:L"?")
                   << L" state=" << state << L" id=" << id.ptr << L"\n";
    }
    Value form;
    check(props->GetValue(PKEY_AudioEndpoint_FormFactor,&form.v));
    if(form.v.vt!=VT_UI4) return;
    auto f=form.v.ulVal;
    if(verbose) std::wcout << L"  form=" << f << L"\n";
    if(state!=DEVICE_STATE_ACTIVE && state!=DEVICE_STATE_UNPLUGGED) return;
    auto top=activate<IDeviceTopology>(device);
    UINT count=0;
    check(top->GetConnectorCount(&count));
    if(count!=1) return;
    ComPtr<IConnector> end,bridge;
    check(top->GetConnector(0,&end));
    check(end->GetConnectedTo(&bridge));
    ComPtr<IPart> part;
    check(bridge.As(&part));
    ComPtr<IDeviceTopology> adapter;
    check(part->GetTopologyObject(&adapter));
    String key;
    check(adapter->GetDeviceId(&key.ptr));
    auto& a=inventory[key.ptr];
    a.topology=adapter;
    UINT id=0;
    check(part->GetLocalId(&id));
    if(verbose) std::wcout << L"  topology=" << key.ptr << L" part=" << id << L"\n";
    auto d=jack(part.Get(),false);
    bool external=d.PortConnection==ePortConnJack;
    if(verbose) std::wcout << L"  connection=" << d.ConnectionType << L" port="
        << d.PortConnection << L" location=" << d.GeoLocation << L" connected="
        << d.IsConnected << L"\n";
    if(external) d=jack(part.Get(),true);
    else if(d.PortConnection!=ePortConnIntegratedDevice) return;
    Kind k=Kind::Other;
    if(flow==eCapture && (f==Microphone || f==Headset))
        k=external?Kind::JackMic:Kind::InternalMic;
    if(flow==eRender && f==Speakers && !external) k=Kind::Speaker;
    if(flow==eRender && (f==Headphones || f==Headset) && external) k=Kind::JackPlayback;
    if(k==Kind::Other) return;
    a.pins.push_back({id,k,d.IsConnected!=FALSE,state==DEVICE_STATE_ACTIVE,
        static_cast<unsigned>(d.GeoLocation)});
    if(verbose) std::wcout << L"  classified=" << static_cast<int>(k) << L"\n";
}
inline Inventory snapshot(IMMDeviceEnumerator* e, bool verbose) {
    if(verbose) for(auto flow:{eRender,eCapture}) for(auto role:{eConsole,eMultimedia,eCommunications}) {
        ComPtr<IMMDevice> d;
        if(SUCCEEDED(e->GetDefaultAudioEndpoint(flow,role,&d))) {
            String id;
            check(d->GetId(&id.ptr));
            std::wcout << L"default flow=" << flow << L" role=" << role << L" " << id.ptr << L"\n";
        }
    }
    Inventory result;
    ComPtr<IMMDeviceCollection> all;
    check(e->EnumAudioEndpoints(eAll,DEVICE_STATEMASK_ALL,&all));
    UINT n=0;
    check(all->GetCount(&n));
    for(UINT i=0;i<n;i++) {
        ComPtr<IMMDevice> device;
        check(all->Item(i,&device));
        try {endpoint(device.Get(),result,verbose);}
        catch(HRESULT hr) {
            if(verbose) std::wcout << L"  pin unavailable 0x" << std::hex << hr << std::dec << L"\n";
        }
    }
    for(auto& [key,a]:result) {
        if(verbose) std::wcout << L"Adapter " << key << L"\n";
        if(!verbose && !unique(a.pins,Kind::JackMic)) continue;
        try {a.scan(verbose);}
        catch(HRESULT) {a.valid=false;}
        if(verbose) std::wcout << L"  route eligible now=" << (a.valid && decide(a.pins,a.switches).has_value()) << L"\n";
    }
    return result;
}
}
