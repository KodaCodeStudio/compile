using System;
using System.IO;
using System.Drawing;
using System.Linq;
using System.Diagnostics;
using System.Windows.Forms;
using System.Runtime.InteropServices;
using Microsoft.Win32;
using System.Threading;

[ComImport,Guid("5CDF2C82-841E-4546-9722-0CF74078229A"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface Volume {
 void A(); void B(); void C(); void D(); void SetLevel(float s,IntPtr ctx);
 void F(); void GetLevel(out float s); void H(); void I(); void J(); void K();
 void Mute(bool mute, IntPtr ctx); void Muted(out bool mute);
}
[ComImport,Guid("C02216F6-8C67-4B5B-9D00-D008E73E0064"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface Meter {void Peak(out float value);}
partial class Desk {
 static string old=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"BoyaRoute");
 static bool Running(){
  Mutex m;if(!Mutex.TryOpenExisting("Local\\BoyaDeskRust",out m))return false;
  m.Dispose();return true;
 }
 static void Halt(){
  File.WriteAllText(stop,"");
  for(int i=0;i<60 && Running();i++)Thread.Sleep(100);
  if(Running())throw new Exception("Worker is busy. Try again.");
 }
 static void Legacy(bool restore){
  string path=Path.Combine(old,"BoyaRoute.exe");
  using(var k=Registry.CurrentUser.CreateSubKey(run)){
   string expected="\""+path+"\" watch";
   if(!restore && String.Equals(k.GetValue("BoyaRoute") as string,expected,StringComparison.OrdinalIgnoreCase)){
    File.WriteAllText(Path.Combine(home,"legacy"),"");
    File.WriteAllText(Path.Combine(old,"stop"),"");
    k.DeleteValue("BoyaRoute",false);
    using(var m=new Mutex(false,"Local\\BoyaRouteWorker")){
     try{if(!m.WaitOne(12000))throw new Exception("Close the previous router before retrying.");}
     catch(AbandonedMutexException){}m.ReleaseMutex();
    }
   }
   if(restore && File.Exists(Path.Combine(home,"legacy")) && File.Exists(path) && File.Exists(Path.Combine(old,"devices.txt")) && k.GetValue("BoyaRoute")==null){
    File.Delete(Path.Combine(old,"stop"));k.SetValue("BoyaRoute",expected);
   }
  }
 }
 static void StartRoute(string output,string input){
  Halt();Legacy(false);
  File.WriteAllLines(cfg,new[]{output,input});
  File.Delete(stop);File.WriteAllText(log,"Starting...");
  using(var k=Registry.CurrentUser.CreateSubKey(run))k.SetValue("BoyaDesk","\""+exe+"\"");
  Process.Start(exe);
 }
 static void PauseRoute(){
  Halt();using(var k=Registry.CurrentUser.CreateSubKey(run))k.DeleteValue("BoyaDesk",false);
 }
 static void Access(string id,Type t,Action<object> action){
  var en=(Devices)new Enumerator();Device d;
  try {en.Find(id,out d);}finally {Marshal.ReleaseComObject(en);}
  try{
   object o;Guid iid=t.GUID;d.Activate(ref iid,23,IntPtr.Zero,out o);
   try{action(o);}finally{Marshal.ReleaseComObject(o);}
  }finally{Marshal.ReleaseComObject(d);}
 }
 ComboBox[] pick=new ComboBox[2];TrackBar[] level=new TrackBar[2];Button[] mute=new Button[2];
 Label state,notice;ProgressBar meter; int frames; System.Windows.Forms.Timer clock=new System.Windows.Forms.Timer();
 Color ink=Color.FromArgb(18,38,58),teal=Color.FromArgb(0,111,103);
 T Add<T>(T c,int x,int y,int w,int h) where T:Control{
  c.SetBounds(x,y,w,h);Controls.Add(c);return c;
 }
 Label Caption(string s,int x,int y,int w,int h,float size){
  return Add(new Label{Text=s,Font=new Font("Segoe UI",size,FontStyle.Bold),ForeColor=ink},x,y,w,h);
 }
 Button Btn(string s,int x,int y,int w,Action a){
  var b=Add(new Button{Text=s,BackColor=ink,ForeColor=Color.White,FlatStyle=FlatStyle.Flat,Cursor=Cursors.Hand},x,y,w,37);
  b.FlatAppearance.BorderSize=0;
  b.Click+=delegate{try{a();}catch(Exception e){MessageBox.Show(e.Message,"Boya Desk");}};return b;
 }
 End Selected(int f){return (End)pick[f].SelectedItem;}
 void ReadLevel(int f){
  var e=Selected(f);level[f].Enabled=mute[f].Enabled=false;mute[f].Text="Offline";
  if(e==null)return;
  if(f==0)notice.Text=e.name.ToLowerInvariant().Contains("headphone")?
   "Shared jack detected. If speakers are silent in Headset mode, use a USB headset adapter for the mic and leave the laptop jack empty.":"Test playback at low volume. Apps with their own device selection may need to use Windows defaults.";
  try{Access(e.id,typeof(Volume),o=>{
   var v=(Volume)o;float s;bool m;v.GetLevel(out s);v.Muted(out m);
   level[f].Value=(int)Math.Round(s*100);mute[f].Text=m?"Unmute":"Mute";level[f].Enabled=mute[f].Enabled=true;
  });}catch(COMException){}
 }
 static End Suggest(int f,System.Collections.Generic.List<End> list){
  string key=f==0?"speakers":"jack mic";
  return list.FirstOrDefault(e=>e.name.ToLowerInvariant().Contains(key)&&e.name.ToLowerInvariant().Contains("realtek"));
 }
 void RefreshList(){
  var saved=File.Exists(cfg)?File.ReadAllLines(cfg):new string[0];
  for(int f=0;f<2;f++){
   var all=List(f).Where(e=>e.state==1||e.state==8).ToList();
   var wanted=saved.Length==2?all.Find(e=>e.id==saved[f]):null;
   var combo=pick[f];combo.Items.Clear();combo.Items.AddRange(all.ToArray());
   combo.SelectedItem=wanted??Suggest(f,all)??all.FirstOrDefault(e=>e.state==1);
   ReadLevel(f);
  }
 }
 void Row(int f,int y){
  Caption(f==0?"01    PLAYBACK":"02    MICROPHONE",30,y,330,24,10);
  var combo=pick[f]=Add(new ComboBox{DropDownStyle=ComboBoxStyle.DropDownList},30,y+26,530,32);
  var slider=level[f]=Add(new TrackBar{Maximum=100,TickStyle=TickStyle.None,AutoSize=false},26,y+65,412,35);
  mute[f]=Btn("Mute",448,y+58,112,delegate{
   Access(Selected(f).id,typeof(Volume),o=>{bool m;((Volume)o).Muted(out m);((Volume)o).Mute(!m,IntPtr.Zero);});ReadLevel(f);
  });
  combo.SelectedIndexChanged+=delegate{ReadLevel(f);};
  slider.Scroll+=delegate{try{Access(Selected(f).id,typeof(Volume),o=>((Volume)o).SetLevel(slider.Value/100f,IntPtr.Zero));}catch(COMException){ReadLevel(f);}};
 }
 void Tick(){
  try{
   if(++frames%7==0){
    for(int f=0;f<2;f++){
     var e=Selected(f);if(e==null)continue;
     var live=List(f).Find(d=>d.id==e.id);int st=live==null?4:live.state;
     if(st!=e.state){e.state=st;pick[f].Items[pick[f].SelectedIndex]=e;ReadLevel(f);}
    }
   }
   state.Text=Running() && File.Exists(log)?File.ReadAllText(log):"Routing paused or not configured";
   meter.Value=0;
   if(Selected(1)!=null && level[1].Enabled)Access(Selected(1).id,typeof(Meter),o=>{float v;((Meter)o).Peak(out v);meter.Value=Math.Min(100,(int)(v*100));});
  }catch(COMException){meter.Value=0;}catch(IOException){}
 }
 Desk(){
  Text="Boya Desk";Font=new Font("Segoe UI",10);BackColor=Color.FromArgb(245,248,249);
  ClientSize=new Size(590,574);FormBorderStyle=FormBorderStyle.FixedSingle;MaximizeBox=false;StartPosition=FormStartPosition.CenterScreen;
  Caption("Boya Desk",28,16,300,42,21);
  Btn("Refresh",447,19,113,RefreshList);
  state=Caption("",30,64,532,42,10);state.ForeColor=teal;
  notice=Caption("",30,373,533,67,9);
  Row(0,108);Row(1,217);
  Caption("Input level",30,328,105,26,9);meter=Add(new ProgressBar{Maximum=100},140,331,420,10);
  Btn("Apply + auto-start",30,444,202,delegate{
   if(Selected(0)==null||Selected(1)==null)throw new Exception("Choose both devices.");
   StartRoute(Selected(0).id,Selected(1).id);
  }).BackColor=teal;
  Btn("Pause",244,444,110,PauseRoute);
  Btn("Test default output",366,444,194,delegate{System.Media.SystemSounds.Asterisk.Play();});
  Btn("Windows Sound",30,494,166,delegate{Process.Start("ms-settings:sound");});
  Btn("Volume mixer",207,494,165,delegate{Process.Start("sndvol.exe");});
  Btn("Audio devices",383,494,177,delegate{Process.Start("control.exe","mmsys.cpl");});
  Btn("Jack services",383,539,177,delegate{
   if(MessageBox.Show("Open Windows Services to inspect Realtek Audio Service and Waves Audio Services? Disabled services can affect jack prompts. They cannot split a combined output.","Jack detection",MessageBoxButtons.OKCancel)==DialogResult.OK)Process.Start("services.msc");
  });
  Caption("Routing continues after closing.",30,546,340,25,9);
  RefreshList();Tick();clock.Interval=300;clock.Tick+=delegate{Tick();};clock.Start();
 }
 [STAThread] static int Main(string[] args){
  string mode=args.FirstOrDefault()??"";
  try{
   Application.EnableVisualStyles();
   if(mode=="probe"){
    using(var form=new Desk()){
     for(int i=0;i<2;i++)if(form.Selected(i)==null || !form.level[i].Enabled)return 4;
     Access(form.Selected(1).id,typeof(Meter),o=>{float v;((Meter)o).Peak(out v);});
    }return 0;
   }
   Directory.CreateDirectory(home);
   if(mode=="stop"){Halt();return 0;}
   if(mode=="remove"){PauseRoute();Legacy(true);return 0;}
   if(mode=="setup"){
    string previous=Path.Combine(old,"devices.txt");
    var pair=File.Exists(cfg)?File.ReadAllLines(cfg):File.Exists(previous)?File.ReadAllLines(previous):new string[0];
    if(pair.Length!=2){
     var ends=Enumerable.Range(0,2).Select(f=>Suggest(f,List(f).Where(e=>e.state==1||e.state==8).ToList())).ToArray();
     if(ends.Any(e=>e==null))return 3;
     pair=ends.Select(e=>e.id).ToArray();
    }
    StartRoute(pair[0],pair[1]);return 0;
   }
   Application.Run(new Desk());return 0;
  }catch(Exception e){if(mode=="")MessageBox.Show(e.Message,"Boya Desk");else Console.Error.WriteLine(e);return 1;}
 }
}
