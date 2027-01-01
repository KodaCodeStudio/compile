package dev.koda.velocity;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.*;
import org.lwjgl.opengl.GL30;

public final class Scale {
    private static final boolean compatible = !FabricLoader.getInstance().isModLoaded("iris")
        && !FabricLoader.getInstance().isModLoaded("vulkanmod")
        && !FabricLoader.getInstance().isModLoaded("sodium")
        && !FabricLoader.getInstance().isModLoaded("immediatelyfast");
    public static SimpleFramebuffer target;
    public static boolean drawing;
    static int lastScale=100;

    public static void begin() {
        ClientWork.begin();
        lastScale=100;
        int s=ClientWork.budget.scale;
        if (!compatible || s>=100 || MinecraftClient.isFabulousGraphicsOrBetter()) return;
        Framebuffer main=MinecraftClient.getInstance().getFramebuffer();
        int width=main.textureWidth*s/100, height=main.textureHeight*s/100;
        if (width<2 || height<2) return;
        if (target==null) target=new SimpleFramebuffer(width,height,true,MinecraftClient.IS_SYSTEM_MAC);
        else if (width!=target.textureWidth || height!=target.textureHeight)
            target.resize(width,height,MinecraftClient.IS_SYSTEM_MAC);
        target.clear(MinecraftClient.IS_SYSTEM_MAC);
        target.beginWrite(true);
        drawing=true;
        lastScale=s;
    }

    public static void end() {
        if (!drawing) return;
        drawing=false;
        Framebuffer main=MinecraftClient.getInstance().getFramebuffer();
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,target.fbo);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,main.fbo);
        GL30.glBlitFramebuffer(0,0,target.textureWidth,target.textureHeight,
            0,0,main.textureWidth,main.textureHeight,GL30.GL_COLOR_BUFFER_BIT,GL30.GL_LINEAR);
        main.beginWrite(true);
    }

    public static void close() {
        drawing=false;
        if (target!=null) { target.delete(); target=null; }
    }
}
