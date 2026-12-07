package com.magicboom.mixin.client;

import com.magicboom.MagicBoom;
import com.magicboom.world.RegnumHub;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Regnum's third light (owner decision, 2026-12-07): a purple sun straight overhead, drawn after
 * the vanilla sky so the sun and moon on the horizons stay.
 */
@Mixin(LevelRenderer.class)
public abstract class PurpleSunMixin {
    @Shadow
    private ClientLevel level;

    @Inject(method = "renderSky", at = @At("TAIL"))
    private void magicboom$purpleSun(Matrix4f view, Matrix4f projection, float partialTick, Camera camera, boolean foggy,
                                     Runnable fog, CallbackInfo info) {
        if (level == null || !level.dimension().equals(RegnumHub.REGNUM)) {
            return;
        }
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        float time = (level.getGameTime() + partialTick) / 20.0F;
        // The corona glows (added to the sky) and turns slowly, twice over for a shimmer; the disc lies on top.
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        magicboom$quad("purple_corona", new Matrix4f(view).rotateY(time * 0.05F), 34.0F + (float) Math.sin(time * 0.8F));
        magicboom$quad("purple_corona", new Matrix4f(view).rotateY(-time * 0.08F + 0.4F), 27.0F);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        magicboom$quad("purple_sun", new Matrix4f(view).rotateY(time * 0.01F), 15.0F);
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
    }

    /** A textured square of this half width, 100 blocks straight up. */
    @Unique
    private static void magicboom$quad(String texture, Matrix4f matrix, float s) {
        RenderSystem.setShaderTexture(0, MagicBoom.id("textures/environment/" + texture + ".png"));
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(matrix, -s, 100.0F, -s).setUv(0.0F, 0.0F);
        buffer.addVertex(matrix, s, 100.0F, -s).setUv(1.0F, 0.0F);
        buffer.addVertex(matrix, s, 100.0F, s).setUv(1.0F, 1.0F);
        buffer.addVertex(matrix, -s, 100.0F, s).setUv(0.0F, 1.0F);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }
}
