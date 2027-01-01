package dev.koda.velocity.mixin;

import dev.koda.velocity.Settings;
import dev.koda.velocity.Spawns;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.block.spawner.MobSpawnerLogic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobSpawnerLogic.class)
abstract class SpawnerMixin {
    @Inject(method="isPlayerInRange",at=@At("RETURN"),cancellable=true)
    private void velocity$check(World world,BlockPos p,CallbackInfoReturnable<Boolean> cir) {
        if (Settings.SPAWNS && Settings.SPAWNERS && cir.getReturnValueZ()
            && world instanceof ServerWorld server &&
            !Spawns.visible(server,p.getX()+.5,p.getY()+.5,p.getZ()+.5,.5,.5,.5,true))
            cir.setReturnValue(false);
    }
}
