package dev.koda.velocity;

public class Checks {
    static int n;
    static void check(boolean b) {
        if (!b) throw new AssertionError("Failed check " + (n+1));
        n++;
    }
    public static void main(String[] args) {
        var v=Geometry.View.of(0,0,90,1);
        check(v.sees(0,0,20,1,1,1));
        check(!v.sees(0,0,-20,1,1,1));
        check(v.sees(10.1,0,10,.2,.2,.2));
        check(!v.sees(11,0,10,.2,.2,.2));
        check(Geometry.View.of(180,0,70,1.78).sees(0,0,-15,1,1,1));
        check(Geometry.View.of(0,-90,70,1.78).sees(0,20,0,1,1,1));
        check(v.priority(1600,0,0,40)<v.priority(1600,0,0,-40));
        check(v.priority(400,0,0,-20)==400);
        for (int sign : new int[]{1,-1}) {
            int plane=sign*4;
            check(Geometry.hidden((x,y,z)->x==plane,.5,.5,.5,sign*10,1,0,.5,1,.5));
            check(Geometry.hidden((x,y,z)->y==plane,.5,.5,.5,1,sign*10,0,.5,1,.5));
            check(Geometry.hidden((x,y,z)->z==plane,.5,.5,.5,0,0,sign*10,.5,1,.5));
            check(!Geometry.hidden((x,y,z)->z==plane && x!=0,.5,.5,.5,0,0,sign*10,2,1,.5));
            check(!Geometry.hidden((x,y,z)->z==plane,.5,.5,.5,0,0,sign*3,.5,1,.5));
        }
        // Any visible point inside a box must keep that box in the view.
        var random=new java.util.Random(4321);
        for (int i=0;i<10000;i++) {
            double yaw=random.nextDouble(-180,180), pitch=random.nextDouble(-89,89);
            var camera=Geometry.View.of(yaw,pitch,70,1.78);
            double d=random.nextDouble(.1,128);
            check(camera.sees(-camera.sy()*camera.cp()*d+random.nextDouble(-1,1),
                -camera.sp()*d+random.nextDouble(-1,1),
                camera.cy()*camera.cp()*d+random.nextDouble(-1,1),1,1,1));
        }
        var b=new Budget(75);
        for (int i=0;i<120;i++) b.frame(30_000_000,60,75,true);
        check(b.scale==70);
        for (int i=0;i<1200;i++) b.frame(30_000_000,60,75,true);
        check(b.scale==50);
        for (int i=0;i<1200;i++) b.frame(10_000_000,60,75,true);
        check(b.scale==75);
        System.out.println(n+" checks passed");
    }
}
