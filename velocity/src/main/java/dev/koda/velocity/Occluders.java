package dev.koda.velocity;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

final class Occluders implements Geometry.Solid {
    private final BlockPos.Mutable pos = new BlockPos.Mutable();
    private final World world;
    int remaining;
    Occluders(World world) { this(world,512); }
    Occluders(World world,int limit) { this.world = world; remaining=limit; }

    public boolean test(int x,int y,int z) {
        if (remaining--<=0) return false;
        pos.set(x,y,z);
        if (!world.isChunkLoaded(x >> 4,z >> 4)) return false;
        return world.getBlockState(pos).isOpaqueFullCube(world,pos);
    }
}
