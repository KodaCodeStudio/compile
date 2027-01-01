package dev.koda.velocity.mixin;

import dev.koda.velocity.*;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.block.entity.*;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;

@Mixin(BlockEntityRenderDispatcher.class)
abstract class BlockMixin {
    @Inject(method="render(Lnet/minecraft/block/entity/BlockEntity;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;)V",
            at=@At("HEAD"),cancellable=true)
    private void velocity$block(BlockEntity block,float delta,MatrixStack stack,
                                VertexConsumerProvider consumers,CallbackInfo ci) {
        if (ClientWork.BLOCKS && ClientWork.active &&
            (block instanceof ChestBlockEntity || block instanceof SignBlockEntity ||
             block instanceof EnderChestBlockEntity) &&
            ClientWork.hidden(new Box(block.getPos()).expand(1))) ci.cancel();
    }
}
