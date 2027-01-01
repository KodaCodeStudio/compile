package dev.koda.velocity;

/** Camera-space tests shared by client and server. Coordinates are relative to the eye. */
public final class Geometry {
    private Geometry() {}

    public record View(double sy, double cy, double sp, double cp, double horizontal, double vertical) {
        public static View of(double yaw, double pitch, double verticalDegrees, double aspect) {
            double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
            double t = Math.tan(Math.toRadians(verticalDegrees * .5));
            return new View(Math.sin(y), Math.cos(y), Math.sin(p), Math.cos(p), t * aspect, t);
        }

        // Test a box against all four side planes using its support radius.
        public boolean sees(double x, double y, double z, double rx, double ry, double rz) {
            double forward = z * cy - x * sy;
            double depth = forward * cp - y * sp;
            double fRadius = Math.abs(cy) * rz + Math.abs(sy) * rx;
            double far = depth + Math.abs(cp) * fRadius + Math.abs(sp) * ry;
            return far >= 0
                && Math.abs(x * cy + z * sy) <= far * horizontal + Math.abs(cy) * rx + Math.abs(sy) * rz
                && Math.abs(forward * sp + y * cp) <= far * vertical + Math.abs(sp) * fRadius + Math.abs(cp) * ry;
        }

        public double priority(double original, double x, double y, double z) {
            if (original <= 1024) return original;
            double dot = (z * cy - x * sy) * cp - y * sp;
            return original * (dot < 0 ? 1.8 : sees(x,y,z,8,8,8) ? .65 : 1.1);
        }
    }

    @FunctionalInterface
    public interface Solid { boolean test(int x, int y, int z); }

    // A complete opaque cross section between eye and box proves occlusion.
    // Sample a bounded number of planes. Missing one only costs a missed cull.
    public static boolean hidden(Solid solid, double x, double y, double z,
                                 double dx, double dy, double dz, double rx, double ry, double rz) {
        if (Math.abs(dx) >= Math.max(Math.abs(dy), Math.abs(dz)))
            return planes(solid,0,x,y,z,dx,dy,dz,rx,ry,rz);
        if (Math.abs(dy) >= Math.abs(dz))
            return planes(solid,1,y,z,x,dy,dz,dx,ry,rz,rx);
        return planes(solid,2,z,x,y,dz,dx,dy,rz,rx,ry);
    }

    private static boolean planes(Solid solid, int axis, double a, double b, double c,
                                  double da, double db, double dc, double ra, double rb, double rc) {
        double near = Math.abs(da) - ra, far = Math.abs(da) + ra;
        if (near < 1.5) return false;
        int sign = da < 0 ? -1 : 1;
        int first = (int)Math.floor(a) + sign;
        int count = Math.min(40, (int)near);
        for (int i=0; i<count; i++) {
            // Check close cover first, then distribute the remaining samples to the target.
            int offset = near <= 40 || i<12 ? i : 12+(int)((near-12)*(i-12)/28);
            int k = first + offset * sign;
            double d = (k + .5 - a) * sign;
            if (d >= near) break;
            double t0 = d / far, t1 = d / near;
            int u0 = (int)Math.floor(b + (db-rb) * (db-rb < 0 ? t1 : t0) - 1e-5);
            int u1 = (int)Math.floor(b + (db+rb) * (db+rb > 0 ? t1 : t0) + 1e-5);
            int v0 = (int)Math.floor(c + (dc-rc) * (dc-rc < 0 ? t1 : t0) - 1e-5);
            int v1 = (int)Math.floor(c + (dc+rc) * (dc+rc > 0 ? t1 : t0) + 1e-5);
            if ((long)(u1-u0+1)*(v1-v0+1)>32) continue;
            boolean full = true;
            for (int u=u0; full && u<=u1; u++)
                for (int v=v0; v<=v1; v++) {
                    boolean blocked = switch(axis) {
                        case 0 -> solid.test(k,u,v);
                        case 1 -> solid.test(v,k,u);
                        default -> solid.test(u,v,k);
                    };
                    if (!blocked) { full=false; break; }
                }
            if (full) return true;
        }
        return false;
    }
}
