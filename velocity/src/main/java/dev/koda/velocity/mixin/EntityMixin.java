package dev.koda.velocity.mixin;

import dev.koda.velocity.*;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.ItemEntity;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityMixin {
    @Inject(method="shouldRender",at=@At("RETURN"),cancellable=true)
    private void velocity$entity(Entity e, Frustum f, double x,double y,double z,
                                 CallbackInfoReturnable<Boolean> result) {
        if (!ClientWork.ENTITIES || !result.getReturnValueZ() ||
            !(e instanceof MobEntity || e instanceof ItemEntity) ||
            e.hasCustomName() || e.hasPassengers() || e.hasVehicle() ||
            MinecraftClient.getInstance().hasOutline(e) ||
            e instanceof MobEntity mob && mob.isLeashed()) return;
        if (ClientWork.hidden(e.getBoundingBox())) result.setReturnValue(false);
    }
}
