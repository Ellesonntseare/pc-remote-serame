using System.Collections.Concurrent;
using System.Drawing;
using System.Runtime.InteropServices;
using System.Text.Json;
using System.Text;
using System.Windows.Forms;

internal sealed class SecondScreen : IDisposable
{
    [StructLayout(LayoutKind.Sequential,CharSet=CharSet.Unicode)]struct Device{public int size;[MarshalAs(UnmanagedType.ByValTStr,SizeConst=32)]public string name;[MarshalAs(UnmanagedType.ByValTStr,SizeConst=128)]public string description;public uint state;[MarshalAs(UnmanagedType.ByValTStr,SizeConst=128)]public string id;[MarshalAs(UnmanagedType.ByValTStr,SizeConst=128)]public string key;}
    [StructLayout(LayoutKind.Sequential,CharSet=CharSet.Unicode)]struct Mode{[MarshalAs(UnmanagedType.ByValTStr,SizeConst=32)]public string device;public ushort spec,driver,size,extra;public uint fields;public int x,y;public uint orientation,fixedOutput;public short color,duplex,yResolution,tt,collate;[MarshalAs(UnmanagedType.ByValTStr,SizeConst=32)]public string form;public ushort logPixels;public uint bits,width,height,flags,frequency,icmMethod,icmIntent,media,dither,reserved1,reserved2,panningWidth,panningHeight;}
    [StructLayout(LayoutKind.Sequential)]struct Rect{public int left,top,right,bottom;}
    delegate bool WindowCallback(IntPtr window,IntPtr data);
    [DllImport("user32.dll",CharSet=CharSet.Unicode)]static extern bool EnumDisplayDevices(string? device,uint index,ref Device result,uint flags);
    [DllImport("user32.dll",CharSet=CharSet.Unicode)]static extern bool EnumDisplaySettings(string name,int index,ref Mode mode);
    [DllImport("user32.dll",CharSet=CharSet.Unicode)]static extern int ChangeDisplaySettingsEx(string name,ref Mode mode,IntPtr window,uint flags,IntPtr data);
    [DllImport("user32.dll")]static extern IntPtr GetForegroundWindow();
    [DllImport("user32.dll")]static extern bool GetCursorPos(out Point point);
    [DllImport("user32.dll")]static extern bool SetCursorPos(int x,int y);
    [DllImport("user32.dll")]static extern bool EnumWindows(WindowCallback callback,IntPtr data);
    [DllImport("user32.dll")]static extern bool IsWindowVisible(IntPtr window);
    [DllImport("user32.dll")]static extern bool IsIconic(IntPtr window);
    [DllImport("user32.dll")]static extern bool GetWindowRect(IntPtr window,out Rect rect);
    [DllImport("user32.dll")]static extern bool SetWindowPos(IntPtr window,IntPtr insertAfter,int x,int y,int width,int height,uint flags);
    [DllImport("user32.dll",CharSet=CharSet.Unicode)]static extern int GetClassName(IntPtr window,StringBuilder name,int length);
    [DllImport("user32.dll",CharSet=CharSet.Unicode)]static extern int GetWindowTextLength(IntPtr window);
    [DllImport("user32.dll")]static extern bool SetProcessDpiAwarenessContext(IntPtr context);
    readonly ConcurrentQueue<string> commands=new();readonly System.Windows.Forms.Timer timer=new(){Interval=32};
    string deviceName="";Mode previous;Rectangle bounds;bool attached,previouslyAttached,mouseDown,disposed;long heartbeat=Environment.TickCount64,lastPointer;Point lastPoint;EdgeFileDrop? drop;
    Mutex? displayLease;
    static Mode EmptyMode()=>new(){size=(ushort)Marshal.SizeOf<Mode>()};
    static IEnumerable<Device> VirtualDisplays(){for(uint i=0;i<64;i++){var value=new Device{size=Marshal.SizeOf<Device>()};if(!EnumDisplayDevices(null,i,ref value,0))break;var name=value.description+" "+value.id;if(!name.Contains("MuMu",StringComparison.OrdinalIgnoreCase)&&(name.Contains("MttVDD",StringComparison.OrdinalIgnoreCase)||name.Contains("Virtual Display Driver",StringComparison.OrdinalIgnoreCase)))yield return value;}}
    static bool Acquire(Mutex mutex,int milliseconds){try{return mutex.WaitOne(milliseconds);}catch(AbandonedMutexException){return true;}}
    Device LeaseDisplay(){
        var displays=VirtualDisplays().ToArray();
        if(displays.Length==0)throw new InvalidOperationException("Install Virtual Display Driver on the PC.");
        foreach(var display in displays){
            if(Screen.PrimaryScreen?.DeviceName==display.name)continue;
            var lease=new Mutex(false,"Local\\EllesonConnectDisplay-"+display.name.Replace('\\','_'));
            if(Acquire(lease,0)){displayLease=lease;return display;}
            lease.Dispose();
        }
        throw new InvalidOperationException("All virtual displays are in use. Set the virtual display count to two on the PC to connect a second phone.");
    }
    static void Publish(object value)=>Console.WriteLine(JsonSerializer.Serialize(value));
    internal static void Probe(){try{SetProcessDpiAwarenessContext(new IntPtr(-4));var displays=VirtualDisplays().ToArray();Publish(new{ok=true,installed=displays.Length>0,driver=displays.FirstOrDefault().description,virtualDisplayCount=displays.Length,screens=Screen.AllScreens.Select(screen=>new{name=screen.DeviceName,primary=screen.Primary,width=screen.Bounds.Width,height=screen.Bounds.Height}),setupUrl="https://github.com/VirtualDrivers/Virtual-Display-Driver"});}catch{Publish(new{ok=false,error="Windows display information is unavailable."});}}
    internal static void Run(){
        try{SetProcessDpiAwarenessContext(new IntPtr(-4));var line=Console.ReadLine()??"";if(line.Length>8192)throw new ArgumentException();using var config=JsonDocument.Parse(line);using var session=new SecondScreen();session.Start(config.RootElement);_ = Task.Run(()=>{try{while(Console.ReadLine() is string input){if(input.Length>8192||session.commands.Count>256)break;session.commands.Enqueue(input);}}catch{}finally{session.commands.Enqueue("{\"type\":\"stop\"}");}});Application.Run();}
        catch(Exception error){Publish(new{kind="error",message=error.Message});}
    }
    void Start(JsonElement config){
        using var topology=new Mutex(false,"Local\\EllesonConnectDisplayTopology");
        if(!Acquire(topology,5000))throw new InvalidOperationException("Windows is updating its display layout. Try again.");
        try{Attach(config);}finally{topology.ReleaseMutex();}
    }
    void Attach(JsonElement config){
        var driver=LeaseDisplay();
        deviceName=driver.name;previouslyAttached=(driver.state&1)!=0;if(Screen.PrimaryScreen?.DeviceName==deviceName)throw new InvalidOperationException("Keep the physical monitor primary before starting the phone's second screen.");
        previous=EmptyMode();if(!EnumDisplaySettings(deviceName,-1,ref previous)){previous=EmptyMode();if(!EnumDisplaySettings(deviceName,-2,ref previous))throw new InvalidOperationException("Open Windows Display settings and finish the virtual monitor setup first.");}
        var side=config.GetProperty("side").GetString()??"right";if(!PhoneDeskGeometry.ValidSide(side))throw new ArgumentException("Choose the phone's position.");
        int width=config.GetProperty("width").GetInt32(),height=config.GetProperty("height").GetInt32();if(width is <320 or >8192||height is <320 or >8192)throw new ArgumentException("Invalid phone display dimensions.");
        double aspect=width/(double)height,best=double.MaxValue;var mode=previous;
        for(int index=0;index<512;index++){var candidate=EmptyMode();if(!EnumDisplaySettings(deviceName,index,ref candidate))break;if(candidate.width<640||candidate.height<480||candidate.width>1920||candidate.height>1920||(long)candidate.width*candidate.height>2073600||candidate.frequency<30)continue;double score=Math.Abs(Math.Log(candidate.width/(double)candidate.height/aspect))*12+Math.Abs(Math.Log(candidate.width*(double)candidate.height/2073600));if(score<best){best=score;mode=candidate;}}
        if(best==double.MaxValue||mode.width<2||mode.height<2)throw new InvalidOperationException("No usable virtual display mode was found. Configure it in Windows Display settings first.");
        // Windows rotates an advertised mode rather than requiring a separate
        // portrait mode in the driver's list. Restore this orientation on exit.
        if((aspect<1)!=(mode.width<mode.height)){(mode.width,mode.height)=(mode.height,mode.width);mode.orientation=(mode.orientation+1)%4;}
        var primary=Screen.PrimaryScreen?.Bounds??throw new InvalidOperationException("The physical PC screen is unavailable.");
        int? alignment=config.TryGetProperty("alignment",out var offset)&&offset.ValueKind==JsonValueKind.Number?offset.GetInt32():null;
        var size=new Size((int)mode.width,(int)mode.height);
        var occupied=Screen.AllScreens.Where(screen=>screen.DeviceName!=deviceName).Select(screen=>screen.Bounds).ToArray();
        var placement=new[]{side,"right","left","top","bottom"}.Distinct().Select(edge=>(Side:edge,Bounds:new Rectangle(PhoneDeskGeometry.PlaceDisplay(primary,size,edge,edge==side?alignment:null),size))).FirstOrDefault(option=>!occupied.Any(option.Bounds.IntersectsWith));
        if(placement.Bounds.IsEmpty)throw new InvalidOperationException("No free desktop edge fits this phone. Adjust the Windows display layout.");
        var position=placement.Bounds.Location;side=placement.Side;
        mode.x=position.X;mode.y=position.Y;mode.fields=0x20|0x80|0x40000|0x80000|0x100000|0x400000;
        if(ChangeDisplaySettingsEx(deviceName,ref mode,IntPtr.Zero,0,IntPtr.Zero)!=0)throw new InvalidOperationException("Windows could not extend the virtual display. Check its driver and display settings.");
        attached=true;bounds=new Rectangle(mode.x,mode.y,(int)mode.width,(int)mode.height);
        Publish(new{kind="ready",monitor=deviceName,width=bounds.Width,height=bounds.Height,side});
        drop=new EdgeFileDrop(side,paths=>Publish(new{kind="files",paths}),message=>Publish(new{kind="drop-error",message}));drop.Show();
        timer.Tick+=(_,_)=>Tick();timer.Start();
    }
    void Tick(){
        while(commands.TryDequeue(out var line))try{using var doc=JsonDocument.Parse(line);var item=doc.RootElement;switch(item.GetProperty("type").GetString()){
            case "heartbeat":heartbeat=Environment.TickCount64;break;
            case "stop":Application.ExitThread();return;
            case "recover":Recover();break;
            case "input":Input(item);break;
        }}catch{Application.ExitThread();return;}
        if(Environment.TickCount64-heartbeat>5000){Application.ExitThread();return;}
        if(GetCursorPos(out var point)&&(point!=lastPoint||Environment.TickCount64-lastPointer>1000)){lastPoint=point;lastPointer=Environment.TickCount64;Publish(new{kind="pointer",visible=bounds.Contains(point),x=Math.Clamp((point.X-bounds.Left)/(double)bounds.Width,0,1),y=Math.Clamp((point.Y-bounds.Top)/(double)bounds.Height,0,1)});}
    }
    void Input(JsonElement item){
        var action=item.GetProperty("action").GetString();
        if(action is "text" or "key"){Keyboard(item,action);return;}
        double x=item.GetProperty("x").GetDouble(),y=item.GetProperty("y").GetDouble();if(!double.IsFinite(x)||!double.IsFinite(y)||x<0||x>1||y<0||y>1)return;if(!SetCursorPos(bounds.Left+(int)(x*(bounds.Width-1)),bounds.Top+(int)(y*(bounds.Height-1))))throw new InvalidOperationException("Windows blocked pointer positioning.");switch(item.GetProperty("action").GetString()){
        case "down":if(!mouseDown){mouseDown=true;Program.SendMouse(2);}break;
        case "up":if(mouseDown){mouseDown=false;Program.SendMouse(4);}break;
        case "right":Program.SendMouse(8);Program.SendMouse(16);break;
        case "wheel":int delta=item.GetProperty("delta").GetInt32();if(delta is >=-1200 and <=1200)Program.SendMouse(0x800,data:unchecked((uint)delta));break;
    }}
    void Keyboard(JsonElement item,string action){
        long id=item.GetProperty("id").GetInt64();
        try{
            var window=GetForegroundWindow();
            if(window==IntPtr.Zero||!GetWindowRect(window,out var rect)||!bounds.IntersectsWith(Rectangle.FromLTRB(rect.left,rect.top,rect.right,rect.bottom)))
                throw new InvalidOperationException("Tap a text field on the extended display before sending text.");
            if(action=="text"){
                var text=item.GetProperty("text").GetString()??"";
                if(text.Length is <1 or >1024)throw new ArgumentException("Send up to 1,024 characters at a time.");
                Program.SendEdit(0,text);
            }else{
                int key=item.GetProperty("key").GetString() switch{
                    "Enter"=>13,"Backspace"=>8,"Tab"=>9,_=>throw new ArgumentException("Unsupported keyboard key.")
                };
                Program.PressKey(key,"press");
            }
            Publish(new{kind="input-result",id,action,ok=true});
        }catch(Exception error){
            Publish(new{kind="input-result",id,action,ok=false,message=error.Message});
        }
    }
    void Recover(){var physical=Screen.PrimaryScreen?.WorkingArea??Rectangle.Empty;if(physical.IsEmpty)return;EnumWindows((window,_)=>{var kind=new StringBuilder(128);GetClassName(window,kind,kind.Capacity);if(kind.ToString() is "Progman" or "WorkerW" or "Shell_TrayWnd" or "Shell_SecondaryTrayWnd")return true;if(IsWindowVisible(window)&&!IsIconic(window)&&GetWindowTextLength(window)>0&&GetWindowRect(window,out var rect)&&bounds.Contains((rect.left+rect.right)/2,(rect.top+rect.bottom)/2))SetWindowPos(window,IntPtr.Zero,physical.Left+24,physical.Top+24,0,0,0x1|0x4|0x10);return true;},IntPtr.Zero);if(GetCursorPos(out var cursor)&&bounds.Contains(cursor))SetCursorPos(physical.Left+physical.Width/2,physical.Top+physical.Height/2);}
    public void Dispose(){
        if(disposed)return;disposed=true;
        try{
            timer.Stop();timer.Dispose();drop?.Dispose();if(mouseDown)try{Program.SendMouse(4);}catch{}
            if(attached){
                using var topology=new Mutex(false,"Local\\EllesonConnectDisplayTopology");
                if(!Acquire(topology,5000))throw new InvalidOperationException("Windows is busy. Check the display layout.");
                try{Recover();var restore=previous;if(!previouslyAttached)restore.width=restore.height=0;restore.fields=0x20|0x80|0x40000|0x80000|0x100000|0x400000;ChangeDisplaySettingsEx(deviceName,ref restore,IntPtr.Zero,0,IntPtr.Zero);}
                finally{topology.ReleaseMutex();}
            }
        }finally{if(displayLease!=null){displayLease.ReleaseMutex();displayLease.Dispose();}}
    }
}
