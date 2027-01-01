package dev.koda.velocity.mixin;

import dev.koda.velocity.*;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.WorldRenderer;

@Mixin(WorldRenderer.class)
abstract class WorldMixin {
    @Inject(method="render",at=@At("HEAD"))
    private void velocity$start(CallbackInfo ci) {
        ClientWork.camera(MinecraftClient.getInstance().gameRenderer.getCamera());
    }

    @Inject(method="render",at=@At("RETURN"))
    private void velocity$stop(CallbackInfo ci) { ClientWork.end(); }
}
