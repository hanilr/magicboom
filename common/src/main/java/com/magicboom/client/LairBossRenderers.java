package com.magicboom.client;

import com.magicboom.MagicBoom;
import com.magicboom.entity.AncientBeast;
import com.magicboom.entity.ElderGolem;
import com.magicboom.entity.LairBoss;
import com.magicboom.entity.WildDragon;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.function.Consumer;

/**
 * The lair bosses' own shapes. Every sheet is 128x128 with the head at (0, 0), where
 * {@code tools/lairs.py} paints the eyes; the other boxes lie elsewhere on the sheet.
 */
public final class LairBossRenderers {
    private LairBossRenderers() {
    }

    public static MobRenderer<ElderGolem, Model<ElderGolem>> golem(EntityRendererProvider.Context context) {
        return new Renderer<>(context, "elder_golem", 2.2F, golemLayer(), (model, age, swing, amount) -> {
            model.part("right_arm").xRot = Mth.cos(swing * 0.5F) * amount * 0.8F - model.attack * 2.2F;
            model.part("left_arm").xRot = -Mth.cos(swing * 0.5F) * amount * 0.8F - model.attack * 2.2F;
            model.part("right_leg").xRot = -Mth.cos(swing * 0.5F) * amount;
            model.part("left_leg").xRot = Mth.cos(swing * 0.5F) * amount;
        });
    }

    public static MobRenderer<WildDragon, Model<WildDragon>> dragon(EntityRendererProvider.Context context) {
        return new Renderer<>(context, "wild_dragon", 4.0F, dragonLayer(), (model, age, swing, amount) -> {
            float beat = Mth.sin(age * 0.25F) * 0.6F;
            model.part("left_wing").zRot = beat;
            model.part("right_wing").zRot = -beat;
            model.part("tail").yRot = Mth.sin(age * 0.12F) * 0.35F;
            model.part("neck").xRot = -0.5F + Mth.sin(age * 0.1F) * 0.1F;
        });
    }

    public static MobRenderer<AncientBeast, Model<AncientBeast>> beast(EntityRendererProvider.Context context) {
        return new Renderer<>(context, "ancient_beast", 2.0F, beastLayer(), (model, age, swing, amount) -> {
            for (int i = 0; i < 4; i++) {
                model.part("leg" + i).xRot = Mth.cos(swing * 0.6F + (i == 0 || i == 3 ? 0 : Mth.PI)) * amount * 1.2F;
            }
            model.part("tail").yRot = Mth.sin(age * 0.1F) * 0.4F;
        });
    }

    private interface Anim<T extends LairBoss> {
        void apply(Model<T> model, float age, float swing, float amount);
    }

    private static final class Renderer<T extends LairBoss> extends MobRenderer<T, Model<T>> {
        private final ResourceLocation texture;
        private final float scale;

        private Renderer(EntityRendererProvider.Context context, String name, float scale, LayerDefinition layer, Anim<T> anim) {
            super(context, new Model<>(layer.bakeRoot(), anim), scale);
            this.texture = MagicBoom.id("textures/entity/" + name + ".png");
            this.scale = scale;
            RenderType eyes = RenderType.eyes(MagicBoom.id("textures/entity/" + name + "_eyes.png"));
            addLayer(new EyesLayer<T, Model<T>>(this) {
                @Override
                public RenderType renderType() {
                    return eyes;
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(T boss) {
            return texture;
        }

        @Override
        protected void scale(T boss, PoseStack pose, float partialTick) {
            pose.scale(scale, scale, scale);
        }
    }

    public static final class Model<T extends LairBoss> extends HierarchicalModel<T> {
        private final ModelPart root;
        private final Anim<T> anim;
        private float attack;

        private Model(ModelPart root, Anim<T> anim) {
            this.root = root;
            this.anim = anim;
        }

        private ModelPart part(String name) {
            return root.getChild(name);
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(T boss, float swing, float amount, float age, float headYaw, float headPitch) {
            attack = Mth.sin(attackTime * Mth.PI);
            anim.apply(this, age, swing, amount);
        }
    }

    private static LayerDefinition sheet(Consumer<PartDefinition> parts) {
        MeshDefinition mesh = new MeshDefinition();
        parts.accept(mesh.getRoot());
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
    }

    // A hulking stone body with a sunken head, a glowing core, pillar arms and a mossy back with crystals.
    private static LayerDefinition golemLayer() {
        return sheet(root -> {
            root.addOrReplaceChild("head", box(0, 0, -4, -7, -4, 8, 7, 8), PartPose.offset(0, -3, -5));
            root.addOrReplaceChild("body", box(0, 32, -11, -6, -6, 22, 14, 12)
                    .texOffs(0, 60).addBox(-6, 8, -4, 12, 6, 8)
                    .texOffs(70, 32).addBox(-3, -2, -7, 6, 6, 1)
                    .texOffs(48, 60).addBox(-8, -11, 1, 4, 6, 4)
                    .texOffs(48, 60).addBox(3, -13, 2, 3, 8, 3)
                    .texOffs(48, 60).addBox(7, -9, 0, 3, 4, 3), PartPose.offset(0, 2, 0));
            root.addOrReplaceChild("right_arm", box(0, 76, -7, -3, -3, 7, 22, 7).texOffs(30, 76).addBox(-8, 15, -4, 9, 8, 9),
                    PartPose.offset(-11, -1, 0));
            root.addOrReplaceChild("left_arm", box(0, 76, 0, -3, -3, 7, 22, 7).texOffs(30, 76).addBox(-1, 15, -4, 9, 8, 9),
                    PartPose.offset(11, -1, 0));
            root.addOrReplaceChild("right_leg", box(70, 76, -4, 0, -3, 7, 10, 7), PartPose.offset(-4, 14, 0));
            root.addOrReplaceChild("left_leg", box(70, 76, -3, 0, -3, 7, 10, 7), PartPose.offset(4, 14, 0));
        });
    }

    // Long horned neck, spined back, two broad wings, a barbed tail.
    private static LayerDefinition dragonLayer() {
        return sheet(root -> {
            PartDefinition neck = root.addOrReplaceChild("neck", box(0, 32, -2.5F, -2.5F, -10, 5, 5, 10), PartPose.offset(0, 11, -8));
            neck.addOrReplaceChild("head", box(0, 0, -4, -4, -8, 8, 6, 8)
                            .texOffs(32, 32).addBox(-3, -1, -13, 6, 3, 5)
                            // Long swept horns, brow spikes, upper fangs.
                            .texOffs(56, 32).addBox(-4, -12, -1, 1, 8, 1)
                            .texOffs(56, 32).addBox(3, -12, -1, 1, 8, 1)
                            .texOffs(56, 32).addBox(-6, -3, -2, 2, 1, 6)
                            .texOffs(56, 32).addBox(4, -3, -2, 2, 1, 6)
                            .texOffs(56, 32).addBox(-3, 2, -13, 1, 2, 1)
                            .texOffs(56, 32).addBox(2, 2, -13, 1, 2, 1)
                            .texOffs(56, 32).addBox(-3, 2, -10, 1, 1, 1)
                            .texOffs(56, 32).addBox(2, 2, -10, 1, 1, 1),
                    PartPose.offsetAndRotation(0, 0, -10, 0.5F, 0, 0))
                    // The jaw hangs open.
                    .addOrReplaceChild("jaw", box(92, 32, -3, 0, -9, 6, 2, 9)
                            .texOffs(56, 32).addBox(-3, -2, -9, 1, 2, 1)
                            .texOffs(56, 32).addBox(2, -2, -9, 1, 2, 1)
                            .texOffs(56, 32).addBox(-0.5F, -1, -9, 1, 1, 1),
                    PartPose.offsetAndRotation(0, 2, -3, 0.35F, 0, 0));
            root.addOrReplaceChild("body", box(0, 48, -6, -5, -9, 12, 10, 18)
                    .texOffs(56, 32).addBox(-0.5F, -9, -6, 1, 4, 2)
                    .texOffs(56, 32).addBox(-0.5F, -9, -1, 1, 4, 2)
                    .texOffs(56, 32).addBox(-0.5F, -8, 4, 1, 3, 2)
                    .texOffs(56, 32).addBox(-0.5F, -7, 7, 1, 2, 2), PartPose.offset(0, 13, 0));
            root.addOrReplaceChild("left_wing", box(0, 96, 0, -1, -2, 16, 2, 3).texOffs(56, 32).addBox(15, -5, -2, 2, 4, 2).texOffs(0, 104).addBox(0, 0, 0, 22, 0.5F, 14),
                    PartPose.offset(6, 9, -4));
            root.addOrReplaceChild("right_wing", box(0, 96, -16, -1, -2, 16, 2, 3).texOffs(56, 32).addBox(-17, -5, -2, 2, 4, 2).texOffs(0, 104).addBox(-22, 0, 0, 22, 0.5F, 14),
                    PartPose.offset(-6, 9, -4));
            root.addOrReplaceChild("tail", box(62, 48, -2.5F, -2.5F, 0, 5, 5, 10)
                    .texOffs(62, 64).addBox(-1.5F, -1.5F, 10, 3, 3, 10)
                    .texOffs(56, 32).addBox(-3, -0.5F, 19, 6, 1, 4), PartPose.offset(0, 12, 9));
            for (int x = -1; x <= 1; x += 2) {
                for (int z = -1; z <= 1; z += 2) {
                    root.addOrReplaceChild("leg" + x + z, box(92, 48, -2, 0, -2, 4, 7, 4), PartPose.offset(x * 5, 17, z * 6));
                }
            }
        });
    }

    // A low, heavy quadruped: curling horns, tusks, a thorned back.
    private static LayerDefinition beastLayer() {
        return sheet(root -> {
            root.addOrReplaceChild("head", box(0, 0, -6, -5, -9, 12, 10, 9)
                    .texOffs(48, 0).addBox(-4, 0, -12, 8, 5, 3)
                    .texOffs(72, 0).addBox(-10, -7, -5, 4, 3, 3)
                    .texOffs(72, 0).addBox(6, -7, -5, 4, 3, 3)
                    .texOffs(88, 0).addBox(-10, -13, -5, 2, 6, 2)
                    .texOffs(88, 0).addBox(8, -13, -5, 2, 6, 2)
                    .texOffs(88, 0).addBox(-5, 3, -13, 1, 4, 1)
                    .texOffs(88, 0).addBox(4, 3, -13, 1, 4, 1), PartPose.offset(0, 10, -11));
            root.addOrReplaceChild("body", box(0, 32, -9, -9, -11, 18, 15, 12)
                    .texOffs(0, 60).addBox(-7, -6, 1, 14, 12, 12)
                    .texOffs(88, 0).addBox(-1, -14, -8, 2, 6, 2)
                    .texOffs(88, 0).addBox(-5, -13, -4, 2, 5, 2)
                    .texOffs(88, 0).addBox(3, -12, -2, 2, 4, 2)
                    .texOffs(88, 0).addBox(-1, -11, 5, 2, 5, 2), PartPose.offset(0, 11, 0));
            for (int i = 0; i < 4; i++) {
                root.addOrReplaceChild("leg" + i, box(0, 88, -3, 0, -3, 6, 9, 6),
                        PartPose.offset(i % 2 == 0 ? -6 : 6, 15, i < 2 ? -7 : 9));
            }
            root.addOrReplaceChild("tail", box(24, 88, -1.5F, -1.5F, 0, 3, 3, 12), PartPose.offset(0, 8, 13));
        });
    }
}
