package dev.koda.velocity.mixin;

import dev.koda.velocity.*;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;

@Mixin(MinecraftClient.class)
abstract class BufferMixin {
    @Inject(method="getFramebuffer",at=@At("HEAD"),cancellable=true)
    private void velocity$buffer(CallbackInfoReturnable<Framebuffer> result) {
        if (Scale.drawing) result.setReturnValue(Scale.target);
    }
}
