using System;
using System.IO;
using System.Linq;
using System.Threading;
using System.Runtime.InteropServices;
using System.Collections.Generic;
using Microsoft.Win32;

[ComImport,Guid("BCDE0395-E52F-467C-8E3D-C4579291692E")] class Enumerator {}
[ComImport,Guid("A95664D2-9614-4F35-A746-DE8DB63617E6"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface Devices {
 void Enumerate(int flow,uint mask,out Collection list);
 [PreserveSig] int GetDefault(int flow,int role,out Device device);
}
[ComImport,Guid("0BD7A1BE-7A1A-44DB-8397-CC5392387B5E"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface Collection { void Count(out uint n); void Item(uint i,out Device d); }
[ComImport,Guid("D666063F-1587-4E43-81F1-B948E807363F"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface Device {
 void Activate(); void Open(int mode,out Properties store);
 void Id([MarshalAs(UnmanagedType.LPWStr)] out string id); void State(out int state);
}
[StructLayout(LayoutKind.Sequential)] struct Key { public Guid fmt; public uint pid; }
[StructLayout(LayoutKind.Explicit,Size=24)] struct Value {
 [FieldOffset(0)] public ushort type; [FieldOffset(8)] public IntPtr ptr;
}
[ComImport,Guid("886D8EEB-8CF2-4446-8D02-CDBA1DBDCF99"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface Properties { void Count(); void At(); void Get(ref Key k,out Value v); }
// Windows' undocumented PolicyConfig interface. Only SetDefaultEndpoint is used.
[ComImport,Guid("870AF99C-171D-4F9E-AF0D-E63DF40C2BC9")] class PolicyClient {}
[ComImport,Guid("F8679F50-850A-41CF-9C72-430F290290C8"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface Policy {
 void A(); void B(); void C(); void D(); void E(); void F(); void G(); void H(); void I(); void J();
 void SetDefaultEndpoint([MarshalAs(UnmanagedType.LPWStr)] string id,int role);
}
class Router {
 [DllImport("ole32.dll")] static extern int PropVariantClear(ref Value v);
 static string home=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"BoyaRoute");
 static string cfg=Path.Combine(home,"devices.txt"), log=Path.Combine(home,"status.txt");
 const string run=@"Software\Microsoft\Windows\CurrentVersion\Run";
 static string exe=Path.Combine(home,"BoyaRoute.exe");
 static string stop=Path.Combine(home,"stop");
 class End { public string id,name; public int state;
  public override string ToString(){return name+"  ["+(state==1?"active":state==8?"unplugged":state==2?"disabled":"missing")+"]";}
 }
 static List<End> List(int flow) {
  var result=new List<End>(); var en=(Devices)new Enumerator(); Collection c;
  try { en.Enumerate(flow,15,out c); } finally {Marshal.ReleaseComObject(en);}
  try {
   uint n; c.Count(out n);
   for(uint i=0;i<n;i++){
    Device d; c.Item(i,out d);
    try {
     End e=new End(); d.Id(out e.id); d.State(out e.state);
     Properties p; d.Open(0,out p);
     try {
      Key k=new Key{fmt=new Guid("a45c254e-df1c-4efd-8020-67d146a850e0"),pid=14};
      Value v; p.Get(ref k,out v);
      try {e.name=v.type==31?Marshal.PtrToStringUni(v.ptr):e.id;}
      finally {PropVariantClear(ref v);}
     } finally {Marshal.ReleaseComObject(p);}
     result.Add(e);
    } finally {Marshal.ReleaseComObject(d);}
   }
  } finally {Marshal.ReleaseComObject(c);}
  return result;
 }
 static string Current(int flow,int role){
  var en=(Devices)new Enumerator(); Device d;
  try {
   int hr=en.GetDefault(flow,role,out d);
   if(hr==unchecked((int)0x80070490))return "";
   Marshal.ThrowExceptionForHR(hr);
   try {string id; d.Id(out id);return id;} finally {Marshal.ReleaseComObject(d);}
  } finally {Marshal.ReleaseComObject(en);}
 }
 static void Set(string id,int role){
  var p=(Policy)new PolicyClient();
  try {p.SetDefaultEndpoint(id,role);}finally{Marshal.ReleaseComObject(p);}
 }
 static bool Active(List<End> all,string id){return all.Any(e=>e.id==id && e.state==1);}
 static bool Shared(string name){return name.IndexOf("headphone",StringComparison.OrdinalIgnoreCase)>=0;}
 static void Status(string s){
  try {File.WriteAllText(log,DateTime.Now+"  "+s);}catch(IOException){}
 }
 static void Watch(string[] ids){
  string[] old=null; bool[] changed=new bool[6]; int ticks=0,attempts=0;
  try {
   while(!File.Exists(stop)){
    try {
     var devices=new[]{List(0),List(1)};
     bool ready=Active(devices[0],ids[0]) && Active(devices[1],ids[1]);
     if(ready && old==null){
      old=Enumerable.Range(0,6).Select(i=>Current(i/3,i%3)).ToArray();
      ticks=0; attempts=0;
     }
     if(ready && ticks<3 && attempts<6){
      attempts++;
      for(int i=0;i<6;i++){
       string target=ids[i/3];
       if(Current(i/3,i%3)!=target){
        Set(target,i%3); changed[i]=true;
       }
      }
      if(!Enumerable.Range(0,6).All(i=>Current(i/3,i%3)==ids[i/3]))
       throw new Exception("Windows did not retain the selected defaults.");
      ticks++;
      Status("Defaults selected. Physical speaker playback must be checked separately.");
     }
     if(!ready){
      if(old!=null){Restore(ids,old,changed);old=null;Array.Clear(changed,0,6);}
      if(ticks!=-1)Status("Waiting for the configured microphone and output.");
      ticks=-1;
     }
    } catch(Exception e){Status(e.Message);Thread.Sleep(2000);}
    Thread.Sleep(1200);
   }
  } finally {if(old!=null)Restore(ids,old,changed);}
 }
 static void Restore(string[] ids,string[] old,bool[] changed){
  for(int i=0;i<6;i++)try {
   if(changed[i] && Current(i/3,i%3)==ids[i/3] && Active(List(i/3),old[i]))Set(old[i],i%3);
  }catch(Exception e){Status("Restore failed. "+e.Message);}
 }
 static End Choose(int flow){
  var devices=List(flow).Where(e=>e.state==1 || e.state==8).ToList();
  Console.WriteLine(flow==1?"Select external mic (connect USB first)":"Select laptop speakers");
  for(int i=0;i<devices.Count;i++)Console.WriteLine((i+1)+"  "+devices[i]);
  int n;
  if(!int.TryParse(Console.ReadLine(),out n)||n<1||n>devices.Count)throw new Exception("Cancelled.");
  return devices[n-1];
 }
 static void Halt(){
  File.WriteAllText(stop,"");
  using(var m=new Mutex(false,"Local\\BoyaRouteWorker")){
   try {if(!m.WaitOne(12000))throw new Exception("Worker busy. Retry in a few seconds.");}
   catch(AbandonedMutexException){}
   m.ReleaseMutex();
  }
 }
 static int Main(string[] args){
  try{
   Directory.CreateDirectory(home);
   string mode=args.FirstOrDefault()??"check";
   if(mode=="watch"){
    bool first;
    using(var m=new Mutex(true,"Local\\BoyaRouteWorker",out first)){
     if(first)Watch(File.ReadAllLines(cfg));
    }
   }else if(mode=="remove"){
    using(var k=Registry.CurrentUser.CreateSubKey(run))k.DeleteValue("BoyaRoute",false);
    Halt(); File.Delete(cfg);
    for(int i=0;i<10 && File.Exists(exe);i++)try{File.Delete(exe);}catch(IOException){Thread.Sleep(250);}
    Console.WriteLine("Startup removed. Status files remain in "+home);
   }else if(mode=="install"){
    var mic=Choose(1);var output=Choose(0);
    if(Shared(output.name)){
     Console.WriteLine("Shared output. A plug in the laptop jack may silence the speakers. Use a USB mic adapter with the laptop jack EMPTY.");
    }
    Console.WriteLine("Change all Windows default audio roles when both devices are active? This includes virtual cable defaults. Type YES to install.");
    if(Console.ReadLine()!="YES")return 1;
    Halt(); Thread.Sleep(500);
    File.Copy(Path.Combine(AppDomain.CurrentDomain.BaseDirectory,"BoyaRoute.exe"),exe,true);
    File.WriteAllLines(cfg,new[]{output.id,mic.id});
    File.Delete(stop);
    using(var k=Registry.CurrentUser.CreateSubKey(run))k.SetValue("BoyaRoute","\""+exe+"\" watch");
    System.Diagnostics.Process.Start(exe,"watch");
    Console.WriteLine("Installed for this Windows user. Run Check.cmd for status.");
   }else{
    for(int f=0;f<2;f++){
     Console.WriteLine(f==0?"Outputs":"Inputs");
     var all=List(f);
     string id=Current(f,0);
     foreach(var e in all)Console.WriteLine((id==e.id?" * ":"   ")+e);
     if(f==0 && all.Any(e=>e.state==1 && Shared(e.name)))Console.WriteLine("Headphone output detected. A combined speaker/headphone device cannot be split by this tool.");
    }
    if(File.Exists(cfg)&&File.Exists(log))Console.WriteLine(File.ReadAllText(log));
    Console.WriteLine("* = Windows console default");
   }
   return 0;
  }catch(Exception e){Console.WriteLine(e.Message);if(args.Contains("watch"))Status(e.Message);return 1;}
 }
}
