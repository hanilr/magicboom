package com.magicboom.client;

import com.magicboom.MagicBoom;
import com.magicboom.item.ForbiddenArmor;
import com.magicboom.item.ModDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.WeakHashMap;

/** The forbidden robe's wings: they unfold when the wearer takes off, beat, and fold away on landing. */
public final class WingLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/forbidden_wings.png");
    private static final float OPEN_TICKS = 8.0F;
    // How far open each player's wings are, and when that was last worked out.
    private final Map<AbstractClientPlayer, float[]> spread = new WeakHashMap<>();
    private final ModelPart right;
    private final ModelPart left;

    public WingLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
        MeshDefinition mesh = new MeshDefinition();
        // One flat 24x20 sheet per side; the shape comes from the texture's transparency.
        mesh.getRoot().addOrReplaceChild("right", CubeListBuilder.create().texOffs(0, 0).addBox(-24.0F, -6.0F, 0.0F, 24, 20, 0),
                PartPose.offset(-1.0F, 2.0F, 3.0F));
        mesh.getRoot().addOrReplaceChild("left", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(0.0F, -6.0F, 0.0F, 24, 20, 0),
                PartPose.offset(1.0F, 2.0F, 3.0F));
        ModelPart root = LayerDefinition.create(mesh, 64, 32).bakeRoot();
        right = root.getChild("right");
        left = root.getChild("left");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        ItemStack robe = player.getItemBySlot(EquipmentSlot.CHEST);
        if (player.isInvisible() || !ForbiddenArmor.isPiece(robe, EquipmentSlot.CHEST)) {
            return;
        }
        float[] state = spread.computeIfAbsent(player, key -> new float[] {0.0F, age});
        float step = Math.max(0.0F, age - state[1]) / OPEN_TICKS;
        boolean open = robe.getOrDefault(ModDataComponents.WINGS_OPEN.get(), false);
        state[0] = Mth.clamp(state[0] + (open ? step : -step), 0.0F, 1.0F);
        state[1] = age;
        if (state[0] <= 0.0F) {
            return;
        }
        float amount = Mth.sin(state[0] * Mth.HALF_PI);
        float beat = Mth.sin(age * 0.35F) * 0.35F * amount;
        // Folded straight back at 0, swept wide at 1.
        right.yRot = Mth.lerp(amount, 1.45F, 0.35F) + beat;
        left.yRot = -right.yRot;
        right.zRot = beat * 0.3F;
        left.zRot = -right.zRot;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        float size = 0.4F + 0.6F * amount;
        pose.scale(size, size, size);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        // Full bright: the wings glow in the dark.
        right.render(pose, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        left.render(pose, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
