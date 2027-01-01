package dev.koda.velocity.mixin;

import dev.koda.velocity.*;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.particle.*;
import net.minecraft.particle.ParticleEffect;

@Mixin(ParticleManager.class)
abstract class ParticleMixin {
    @Inject(method="addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at=@At("HEAD"),cancellable=true)
    private void velocity$particle(ParticleEffect effect,double x,double y,double z,
                                   double vx,double vy,double vz,CallbackInfoReturnable<Particle> ci) {
        if (!ClientWork.PARTICLES || effect.getType().shouldAlwaysSpawn()) return;
        var camera=net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera();
        var eye=camera.getPos();
        var v=ClientWork.view;
        if (v==null) return;
        double dx=x-eye.x,dy=y-eye.y,dz=z-eye.z;
        if (dx*dx+dy*dy+dz*dz<16) return;
        if (!v.sees(dx,dy,dz,3,3,3) || ++ClientWork.budget.particles>ClientWork.PARTICLE_LIMIT) {
            ClientWork.budget.culled++;
            ci.setReturnValue(null);
        }
    }
}
