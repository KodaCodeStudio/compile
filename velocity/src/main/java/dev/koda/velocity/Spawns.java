package dev.koda.velocity;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

public final class Spawns {
    public static boolean visible(ServerWorld world,double x,double y,double z,
                           double rx,double ry,double rz,boolean walls) {
        for (var player : world.getPlayers()) {
            if (player.isSpectator() || !player.isAlive()) continue;
            Vec3d eye = player.getEyePos();
            double dx=x-eye.x,dy=y-eye.y,dz=z-eye.z;
            if (walls && dx*dx+dy*dy+dz*dz > 132*132) continue;
            var view=Geometry.View.of(player.getYaw(),player.getPitch(),Settings.FOV,Settings.ASPECT);
            if (!view.sees(dx,dy,dz,rx,ry,rz)) continue;
            if (!walls || !Geometry.hidden(new Occluders(world),eye.x,eye.y,eye.z,
                                          dx,dy,dz,rx,ry,rz)) return true;
        }
        return false;
    }
}
