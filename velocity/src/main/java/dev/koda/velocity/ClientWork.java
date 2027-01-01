package dev.koda.velocity;

import java.util.Arrays;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.*;


public final class ClientWork {
    public static final boolean ENTITIES=Settings.flag("entityWalls",true);
    public static final boolean BLOCKS=Settings.flag("blockEntityWalls",true);
    public static final boolean PARTICLES=Settings.flag("particles",true);
    public static final boolean PRIORITY=Settings.flag("prioritizeChunks",true);
    public static final boolean METRICS=Settings.flag("metrics",false);
    private static final int PROBES=Settings.number("blockProbesPerFrame",1200,0,50000);
    public static final int LIMIT=Settings.number("wallChecksPerFrame",120,0,4096);
    public static final int PARTICLE_LIMIT=Settings.number("particlesPerFrame",600,0,50000);
    public static final int MAX=Settings.number("scale",75,50,100);
    public static final boolean ADAPT=Settings.flag("adaptive",false);
    public static final int TARGET=Settings.number("targetFps",60,30,360);
    public static final Budget budget=new Budget(MAX);
    public static Geometry.View view, predicted;
    private static float previousYaw;
    private static long cameraTime;
    private static final long[] samples = new long[300];
    public static Vec3d eye;
    public static Occluders blocks;
    public static long last, window, frames, removed;
    public static boolean active;

    public static void begin() {
        long now=System.nanoTime();
        if (METRICS) {
            removed+=budget.culled;
            if (window==0) window=now;
            samples[(int)frames]=last==0 ? 0 : now-last;
            if (++frames>=300) {
                Arrays.sort(samples);
                System.out.printf("[Velocity] %.1f fps, p99 %.2f ms, scale %d%%, skipped %d submissions%n",
                    frames*1e9/(now-window),samples[296]/1e6,Scale.drawing ? budget.scale : Scale.lastScale,removed);
                window=now; frames=removed=0;
            }
        }
        budget.frame(now-last,TARGET,MAX,ADAPT);
        last=now;
        active=false;
    }

    public static void camera(Camera camera) {
        var client=MinecraftClient.getInstance();
        var window=client.getWindow();
        double aspect=window.getFramebufferWidth()/(double)Math.max(1,window.getFramebufferHeight());
        eye=camera.getPos();
        view=Geometry.View.of(camera.getYaw(),camera.getPitch(),
            Math.min(150,client.options.getFov().getValue()+30),aspect);
        long dt=last-cameraTime;
        double turn=dt>0 && dt<150_000_000L
            ? Math.clamp(MathHelper.wrapDegrees(camera.getYaw()-previousYaw)*75_000_000.0/dt,-50,50) : 0;
        predicted=Math.abs(turn)<3 ? view : Geometry.View.of(camera.getYaw()+turn,
            camera.getPitch(),client.options.getFov().getValue(),aspect);
        previousYaw=camera.getYaw();
        cameraTime=last;
        blocks=new Occluders(client.world,PROBES);
        active=true;
    }

    public static boolean hidden(Box b) {
        if (!active || budget.checks>=LIMIT || blocks.remaining<=0) return false;
        double x=(b.minX+b.maxX)*.5-eye.x,y=(b.minY+b.maxY)*.5-eye.y,z=(b.minZ+b.maxZ)*.5-eye.z;
        double d=x*x+y*y+z*z;
        if (d<16 || d>128*128) return false;
        budget.checks++;
        boolean hide=Geometry.hidden(blocks,eye.x,eye.y,eye.z,x,y,z,
            b.getLengthX()*.5+.5,b.getLengthY()*.5+.5,b.getLengthZ()*.5+.5);
        if (hide) budget.culled++;
        return hide;
    }

    public static void end() { active=false; blocks=null; eye=null; }
}
