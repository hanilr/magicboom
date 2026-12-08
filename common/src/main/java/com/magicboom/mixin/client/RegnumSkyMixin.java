package com.magicboom.mixin.client;

import com.magicboom.world.RegnumHub;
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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Regnum's own sky: a dark violet dome with crystal lights drifting across it. It is painted
 * over the vanilla sky before the purple sun, which stays on top.
 */
@Mixin(value = LevelRenderer.class, priority = 900)
public abstract class RegnumSkyMixin {
    @Shadow
    private ClientLevel level;

    @Inject(method = "renderSky", at = @At("TAIL"))
    private void magicboom$sky(Matrix4f view, Matrix4f projection, float partialTick, Camera camera, boolean foggy, Runnable fog,
                               CallbackInfo info) {
        if (level == null || foggy || !level.dimension().equals(RegnumHub.REGNUM)) {
            return;
        }
        float time = (level.getGameTime() + partialTick) / 20.0F;
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        // The dome: rings from below the horizon to the zenith, darker the higher they are.
        BufferBuilder dome = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float[] heights = {-0.4F, 0.0F, 0.25F, 0.6F, 1.0F};
        int[] colors = {0xFF12061F, 0xFF3A1660, 0xFF240D45, 0xFF14062A, 0xFF07020F};
        for (int ring = 0; ring < heights.length - 1; ring++) {
            for (int side = 0; side < 24; side++) {
                magicboom$point(dome, view, side, heights[ring], colors[ring]);
                magicboom$point(dome, view, side + 1, heights[ring], colors[ring]);
                magicboom$point(dome, view, side + 1, heights[ring + 1], colors[ring + 1]);
                magicboom$point(dome, view, side, heights[ring + 1], colors[ring + 1]);
            }
        }
        BufferUploader.drawWithShader(dome.buildOrThrow());

        // The crystal lights: small diamonds, each twinkling and drifting at its own pace.
        BufferBuilder lights = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        RandomSource random = RandomSource.create(73L);
        int[] tints = {0xC89BFF, 0xFF8AE0, 0x8AD8FF, 0xFFFFFF};
        for (int i = 0; i < 420; i++) {
            float yaw = random.nextFloat() * Mth.TWO_PI + time * (0.002F + random.nextFloat() * 0.006F);
            float up = 0.04F + random.nextFloat() * 0.9F + 0.02F * Mth.sin(time * 0.3F + i);
            float size = 0.15F + random.nextFloat() * random.nextFloat() * 0.8F;
            float twinkle = 0.55F + 0.45F * Mth.sin(time * (0.5F + random.nextFloat() * 2.0F) + i);
            int color = (int) (twinkle * 255) << 24 | tints[random.nextInt(tints.length)];
            float flat = Mth.sqrt(Math.max(0.0F, 1.0F - up * up));
            Vector3f center = new Vector3f(Mth.cos(yaw) * flat, up, Mth.sin(yaw) * flat).mul(90.0F);
            Vector3f right = new Vector3f(-Mth.sin(yaw), 0.0F, Mth.cos(yaw)).mul(size);
            Vector3f over = new Vector3f(center).normalize().cross(right, new Vector3f()).mul(1.6F);
            lights.addVertex(view, center.x - right.x, center.y - right.y, center.z - right.z).setColor(color);
            lights.addVertex(view, center.x + over.x, center.y + over.y, center.z + over.z).setColor(color);
            lights.addVertex(view, center.x + right.x, center.y + right.y, center.z + right.z).setColor(color);
            lights.addVertex(view, center.x - over.x, center.y - over.y, center.z - over.z).setColor(color);
        }
        RenderSystem.disableCull();
        BufferUploader.drawWithShader(lights.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
    }

    @org.spongepowered.asm.mixin.Unique
    private static void magicboom$point(BufferBuilder buffer, Matrix4f view, int side, float up, int color) {
        float angle = side * Mth.TWO_PI / 24;
        float flat = Mth.sqrt(Math.max(0.0F, 1.0F - up * up)) * 100.0F;
        buffer.addVertex(view, Mth.cos(angle) * flat, up * 100.0F, Mth.sin(angle) * flat).setColor(color);
    }
}
