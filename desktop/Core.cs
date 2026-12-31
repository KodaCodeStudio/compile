using System.Windows.Forms;
using System.Drawing;
using System.Diagnostics;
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
 [PreserveSig] int GetDefault(int flow,int role,out Device device); void Find([MarshalAs(UnmanagedType.LPWStr)] string id,out Device device);
}
[ComImport,Guid("0BD7A1BE-7A1A-44DB-8397-CC5392387B5E"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface Collection { void Count(out uint n); void Item(uint i,out Device d); }
[ComImport,Guid("D666063F-1587-4E43-81F1-B948E807363F"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface Device {
 void Activate(ref Guid id,int ctx,IntPtr param,[MarshalAs(UnmanagedType.IUnknown)] out object endpoint); void Open(int mode,out Properties store);
 void Id([MarshalAs(UnmanagedType.LPWStr)] out string id); void State(out int state);
}
[StructLayout(LayoutKind.Sequential)] struct Key { public Guid fmt; public uint pid; }
[StructLayout(LayoutKind.Explicit,Size=24)] struct Value {
 [FieldOffset(0)] public ushort type; [FieldOffset(8)] public IntPtr ptr;
}
[ComImport,Guid("886D8EEB-8CF2-4446-8D02-CDBA1DBDCF99"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface Properties { void Count(); void At(); void Get(ref Key k,out Value v); }
partial class Desk : Form {
 [DllImport("ole32.dll")] static extern int PropVariantClear(ref Value v);
 static string home=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"BoyaDesk");
 static string cfg=Path.Combine(home,"route.txt"), log=Path.Combine(home,"status.txt");
 const string run=@"Software\Microsoft\Windows\CurrentVersion\Run";
 static string exe=Path.Combine(home,"BoyaWorker.exe");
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

}
