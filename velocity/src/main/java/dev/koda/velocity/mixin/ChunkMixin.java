package dev.koda.velocity.mixin;

import dev.koda.velocity.*;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.util.math.BlockPos;

@Mixin(ChunkBuilder.BuiltChunk.class)
abstract class ChunkMixin {
    @Shadow public abstract BlockPos getOrigin();

    @Inject(method="getSquaredCameraDistance",at=@At("RETURN"),cancellable=true)
    private void velocity$distance(CallbackInfoReturnable<Double> ci) {
        var view=ClientWork.view;
        var eye=ClientWork.eye;
        if (!ClientWork.PRIORITY || !ClientWork.active || view==null || eye==null) return;
        var p=getOrigin();
        double x=p.getX()+8-eye.x,y=p.getY()+8-eye.y,z=p.getZ()+8-eye.z;
        double d=ci.getReturnValueD();
        double weight=view.priority(d,x,y,z);
        if (weight>d && ClientWork.predicted.sees(x,y,z,8,8,8)) weight=d*.85;
        ci.setReturnValue(weight);
    }
}
