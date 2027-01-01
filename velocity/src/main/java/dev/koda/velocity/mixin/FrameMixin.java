package dev.koda.velocity.mixin;

import dev.koda.velocity.*;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.render.GameRenderer;

@Mixin(GameRenderer.class)
abstract class FrameMixin {
    @Inject(method="renderWorld",at=@At("HEAD"))
    private void velocity$begin(CallbackInfo ci) { Scale.begin(); }

    @Inject(method="renderWorld",at=@At("RETURN"))
    private void velocity$end(CallbackInfo ci) { Scale.end(); }

    @Inject(method="close",at=@At("HEAD"))
    private void velocity$release(CallbackInfo ci) { Scale.close(); }
}
