#![windows_subsystem = "windows"]
// x64 Windows. All COM references stay on the worker apartment.
use std::{fs,env,thread,time::Duration,path::PathBuf,ffi::c_void,ptr::null_mut};
type Ptr = *mut c_void;
#[repr(C)]
struct Guid(u32,u16,u16,[u8;8]);
#[link(name="ole32")]
extern "system" {
 fn CoInitializeEx(p:Ptr,flags:u32)->i32;
 fn CoCreateInstance(cls:&Guid,outer:Ptr,ctx:u32,iid:&Guid,out:*mut Ptr)->i32;
 fn CoTaskMemFree(p:Ptr);
 fn CoUninitialize();
}
#[link(name="kernel32")]
extern "system" {
 fn CreateMutexW(sa:Ptr,owner:i32,name:*const u16)->Ptr;
 fn GetLastError()->u32;
}
fn wide(s:&str)->Vec<u16>{s.encode_utf16().chain(Some(0)).collect()}
struct Com(Ptr);
macro_rules! slot {
 ($o:expr,$i:expr,$ty:ty)=>{std::mem::transmute::<Ptr,$ty>(*(*($o.0 as *const *const Ptr)).add($i))};
}
impl Drop for Com {
 fn drop(&mut self){unsafe{slot!(self,2,extern "system" fn(Ptr)->u32)(self.0);}}
}
fn obj(hr:i32,p:Ptr)->Result<Com,i32>{if hr<0 || p.is_null(){Err(hr)}else{Ok(Com(p))}}
fn create(c:Guid,i:Guid)->Result<Com,i32>{
 let mut p=null_mut();let hr=unsafe{CoCreateInstance(&c,null_mut(),23,&i,&mut p)};
 obj(hr,p)
}
fn enumerator()->Result<Com,i32>{
 create(Guid(0xbcde0395,0xe52f,0x467c,[0x8e,0x3d,0xc4,0x57,0x92,0x91,0x69,0x2e]),
 Guid(0xa95664d2,0x9614,0x4f35,[0xa7,0x46,0xde,0x8d,0xb6,0x36,0x17,0xe6]))
}
impl Com {
 fn active(&self,id:&str)->bool{unsafe{
  let mut p=null_mut();
  let hr=slot!(self,5,extern "system" fn(Ptr,*const u16,*mut Ptr)->i32)(self.0,wide(id).as_ptr(),&mut p);
  if let Ok(d)=obj(hr,p){
   let mut state=0;
   return slot!(d,6,extern "system" fn(Ptr,*mut u32)->i32)(p,&mut state)>=0 && state==1
  }false
 }}
 fn current(&self,n:usize)->Result<String,i32>{unsafe{
  let mut p=null_mut();
  let hr=slot!(self,4,extern "system" fn(Ptr,u32,u32,*mut Ptr)->i32)(self.0,(n/3) as u32,(n%3) as u32,&mut p);
  if hr as u32==0x80070490{return Ok(String::new())}
  let d=obj(hr,p)?;
  let mut s:*mut u16=null_mut();
  let hr=slot!(d,5,extern "system" fn(Ptr,*mut *mut u16)->i32)(p,&mut s);
  if hr<0 || s.is_null(){return Err(hr)}
  let mut len=0;while *s.add(len)!=0{len+=1}
  let id=String::from_utf16_lossy(std::slice::from_raw_parts(s,len));
  CoTaskMemFree(s.cast());Ok(id)
 }}
}
// Undocumented IPolicyConfig::SetDefaultEndpoint. Never change endpoint visibility.
fn set(id:&str,n:usize)->Result<(),i32>{
 let p=create(Guid(0x870af99c,0x171d,0x4f9e,[0xaf,0x0d,0xe6,0x3d,0xf4,0x0c,0x2b,0xc9]),
 Guid(0xf8679f50,0x850a,0x41cf,[0x9c,0x72,0x43,0x0f,0x29,0x02,0x90,0xc8]))?;
 let hr=unsafe{slot!(p,13,extern "system" fn(Ptr,*const u16,u32)->i32)(p.0,wide(id).as_ptr(),(n%3) as u32)};
 if hr<0{Err(hr)}else{Ok(())}
}
fn route(dev:&Com,ids:&[&str],old:&mut Option<Vec<String>>,changed:&mut [bool;6],stop:bool,attempt:&mut u8)->Result<&'static str,i32>{
 if stop || !ids.iter().all(|id|dev.active(id)){
  if let Some(prev)=old.as_ref(){
   for n in 0..6{
    if changed[n] && dev.active(&prev[n]) && dev.current(n)?==ids[n/3]{set(&prev[n],n)?;}
   }
  }
  *old=None;*changed=[false;6];*attempt=0;
  return Ok(if stop{"Paused"}else{"Waiting for the selected devices"})
 }
 if old.is_none(){*old=Some((0..6).map(|n|dev.current(n)).collect::<Result<Vec<_>,_>>()?);}
 let mut mismatch=false;
 if *attempt<4{*attempt+=1;}
 for n in 0..6{
  let id=ids[n/3];
  if dev.current(n)?!=id{
   if *attempt<=3{set(id,n)?;changed[n]=true;}
   if dev.current(n)?!=id{mismatch=true;}
  }
 }
 Ok(if mismatch{"Defaults differ. Apply again to retry."}else{"Windows defaults verified. Test physical playback."})
}
fn main(){
 let dir=PathBuf::from(env::var_os("LOCALAPPDATA").unwrap()).join("BoyaDesk");
 let probe=env::args().nth(1)==Some("--probe".into());
 unsafe{
  if !probe && (CreateMutexW(null_mut(),1,wide("Local\\BoyaDeskRust").as_ptr()).is_null() || GetLastError()==183){return}
  if CoInitializeEx(null_mut(),0)<0{std::process::exit(2)}
 }
 if probe{
  let dev=enumerator().unwrap();
  for n in 0..6{let id=dev.current(n).unwrap();assert!(id.is_empty() || dev.active(&id));}
  drop(dev);unsafe{CoUninitialize()};return
 }
 let raw=fs::read_to_string(dir.join("route.txt")).unwrap_or_default();
 let ids:Vec<_>=raw.lines().collect();
 if ids.len()!=2 || !ids[0].starts_with("{0.0.0.") || !ids[1].starts_with("{0.0.1."){return}
 let(mut old,mut changed,mut attempt,mut last)=(None,[false;6],0,String::new());
 loop{
  let stop=dir.join("stop").exists();
  let status=match enumerator().and_then(|dev|route(&dev,&ids,&mut old,&mut changed,stop,&mut attempt)){
   Ok(s)=>s.to_owned(),Err(hr)=>format!("Audio error 0x{:08X}. Check Windows Sound.",hr)
  };
  if status!=last{let _=fs::write(dir.join("status.txt"),&status);last=status;}
  if stop{break}
  thread::sleep(Duration::from_millis(650));
 }
 unsafe{CoUninitialize()}
}
