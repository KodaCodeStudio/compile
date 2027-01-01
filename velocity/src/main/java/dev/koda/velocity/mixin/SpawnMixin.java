package dev.koda.velocity.mixin;

import dev.koda.velocity.*;

import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.world.SpawnHelper;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(SpawnHelper.class)
abstract class SpawnMixin {
    @Inject(method="spawn", at=@At("HEAD"), cancellable=true)
    private static void velocity$chunk(ServerWorld world, WorldChunk chunk, SpawnHelper.Info info,
                                       boolean animals, boolean monsters, boolean rare, CallbackInfo ci) {
        if (!Settings.SPAWNS) return;
        ChunkPos pos = chunk.getPos();
        // Entire vertical column, with margin for packs that wander into a neighbouring chunk.
        if (!Spawns.visible(world,pos.getCenterX(),world.getBottomY()+world.getHeight()/2.0,
                pos.getCenterZ(),40,world.getHeight()/2.0+4,40,false)) ci.cancel();
    }

    @Inject(method="isValidSpawn", at=@At("RETURN"), cancellable=true)
    private static void velocity$mob(ServerWorld world, MobEntity mob, double distance,
                                     CallbackInfoReturnable<Boolean> result) {
        if (!Settings.SPAWNS || !result.getReturnValueZ()) return;
        Box b = mob.getBoundingBox();
        if (!Spawns.visible(world,mob.getX(),(b.minY+b.maxY)*.5,mob.getZ(),
                b.getLengthX()*.5,b.getLengthY()*.5,b.getLengthZ()*.5,true))
            result.setReturnValue(false);
    }
}
