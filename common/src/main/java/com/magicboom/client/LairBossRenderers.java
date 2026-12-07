package com.magicboom.client;

import com.magicboom.MagicBoom;
import com.magicboom.entity.AncientBeast;
import com.magicboom.entity.ElderGolem;
import com.magicboom.entity.LairBoss;
import com.magicboom.entity.PrimordialChimera;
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
 * The lair bosses' own shapes and movements. Every sheet is 128x128 with the head at (0, 0), where
 * {@code tools/lairs.py} paints the eyes; the other boxes lie elsewhere on the sheet.
 */
public final class LairBossRenderers {
    private LairBossRenderers() {
    }

    public static MobRenderer<ElderGolem, Model<ElderGolem>> golem(EntityRendererProvider.Context context) {
        return new Renderer<>(context, "elder_golem", 2.2F, golemLayer(), (model, pose) -> {
            model.part("right_arm").xRot = Mth.cos(pose.swing * 0.5F) * pose.amount * 0.8F - model.attack * 2.2F - pose.cast * 2.6F;
            model.part("left_arm").xRot = -Mth.cos(pose.swing * 0.5F) * pose.amount * 0.8F - model.attack * 2.2F - pose.cast * 2.6F;
            model.part("right_leg").xRot = -Mth.cos(pose.swing * 0.5F) * pose.amount;
            model.part("left_leg").xRot = Mth.cos(pose.swing * 0.5F) * pose.amount;
        });
    }

    public static MobRenderer<WildDragon, Model<WildDragon>> dragon(EntityRendererProvider.Context context) {
        return new Renderer<>(context, "wild_dragon", 4.0F, dragonLayer(), (model, pose) -> {
            boolean gust = pose.skill == 2;
            float dive = pose.skill == 3 ? pose.cast : 0;
            float flap = pose.age * 0.22F;
            float reach = 0.55F + (gust ? pose.cast * 0.5F : 0);
            // The body rides each beat, rears to breathe and tips forward into a dive.
            model.root.y = Mth.cos(flap) * 1.5F;
            model.root.xRot = dive > 0 ? dive * 0.6F : -pose.cast * 0.3F;
            for (int side = -1; side <= 1; side += 2) {
                ModelPart wing = model.part(side < 0 ? "right_wing" : "left_wing");
                // The tip lags the shoulder, so the wing folds on the way up and snaps open on the way down.
                wing.zRot = side * (Mth.sin(flap) * reach - dive * 0.5F);
                wing.yRot = -side * dive * 0.9F;
                wing.getChild("tip").zRot = side * Mth.sin(flap - 1.1F) * reach * 0.9F;
            }
            ModelPart link = model.part("neck");
            for (int i = 0; i < 3; i++) {
                link.xRot = (i == 0 ? -0.45F : -0.1F) + Mth.sin(pose.age * 0.09F - i * 0.8F) * 0.07F + pose.cast * (i == 0 ? -0.25F : 0.2F);
                link.yRot = pose.headYaw * Mth.DEG_TO_RAD * 0.2F;
                link = link.getChild(i < 2 ? "neck" : "head");
            }
            link.xRot = 0.75F + pose.headPitch * Mth.DEG_TO_RAD * 0.5F - pose.cast * 0.3F;
            link.yRot = pose.headYaw * Mth.DEG_TO_RAD * 0.3F;
            link.getChild("jaw").xRot = 0.2F + Mth.sin(pose.age * 0.08F) * 0.08F + Math.max(pose.cast * 0.8F, model.attack * 0.6F);
            wave(model.part("tail"), 4, pose.age * 0.12F, 0.22F, 0.12F);
            for (int x = -1; x <= 1; x += 2) {
                for (int z = -1; z <= 1; z += 2) {
                    model.part("leg" + x + z).xRot = 0.6F + Mth.sin(flap) * 0.15F - dive * 1.2F;
                }
            }
        });
    }

    public static MobRenderer<AncientBeast, Model<AncientBeast>> beast(EntityRendererProvider.Context context) {
        return new Renderer<>(context, "ancient_beast", 2.0F, beastLayer(), (model, pose) -> {
            for (int i = 0; i < 4; i++) {
                model.part("leg" + i).xRot = Mth.cos(pose.swing * 0.6F + (i == 0 || i == 3 ? 0 : Mth.PI)) * pose.amount * 1.2F;
            }
            model.part("head").xRot = pose.headPitch * Mth.DEG_TO_RAD - pose.cast * 0.6F + model.attack * 0.5F;
            model.part("tail").yRot = Mth.sin(pose.age * 0.1F) * 0.4F;
        });
    }

    public static MobRenderer<PrimordialChimera, Model<PrimordialChimera>> chimera(EntityRendererProvider.Context context) {
        return new Renderer<>(context, "primordial_chimera", 3.5F, chimeraLayer(), (model, pose) -> {
            float breath = Mth.sin(pose.age * 0.07F);
            // It rears up to cast, and its great fists lift with it.
            model.part("front").xRot = -pose.cast * 0.35F + breath * 0.02F;
            for (int side = -1; side <= 1; side += 2) {
                float step = Mth.cos(pose.swing * 0.4F + (side < 0 ? 0 : Mth.PI)) * pose.amount;
                model.part(side < 0 ? "right_arm" : "left_arm").xRot = step - pose.cast * 1.6F - model.attack * 1.8F;
                model.part(side < 0 ? "right_leg" : "left_leg").xRot = -step;
                ModelPart wing = model.part(side < 0 ? "front/right_wing" : "front/left_wing");
                wing.zRot = side * (-0.35F + Mth.sin(pose.age * 0.12F) * 0.25F - pose.cast * 0.6F);
                wing.yRot = side * -0.35F * (1 - pose.cast);
                wing.getChild("tip").zRot = side * (0.5F + Mth.sin(pose.age * 0.12F - 1.0F) * 0.3F - pose.cast * 0.5F);
            }
            ModelPart head = model.part("front/neck/head");
            model.part("front/neck").yRot = pose.headYaw * Mth.DEG_TO_RAD * 0.4F;
            head.yRot = pose.headYaw * Mth.DEG_TO_RAD * 0.4F;
            head.xRot = pose.headPitch * Mth.DEG_TO_RAD * 0.5F + breath * 0.05F - pose.cast * 0.3F;
            head.getChild("jaw").xRot = 0.18F + breath * 0.07F + Math.max(pose.cast * 0.8F, model.attack * 0.5F);
            wave(model.part("tail"), 4, pose.age * 0.09F, 0.3F, 0.08F);
        });
    }

    /** A chain of "next" segments swaying one behind the other. */
    private static void wave(ModelPart link, int length, float time, float side, float up) {
        for (int i = 0; i < length; i++) {
            link.yRot = Mth.sin(time - i * 0.9F) * side;
            link.xRot = Mth.cos(time - i * 0.9F) * up;
            if (i < length - 1) {
                link = link.getChild("next");
            }
        }
    }

    /** What a frame is posed from; {@code cast} rises and falls over a skill, {@code skill} is -1 between them. */
    private record Pose(float age, float swing, float amount, float headYaw, float headPitch, int skill, float cast) {
    }

    private interface Anim<T extends LairBoss> {
        void apply(Model<T> model, Pose pose);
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

        private ModelPart part(String path) {
            ModelPart part = root;
            for (String name : path.split("/")) {
                part = part.getChild(name);
            }
            return part;
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(T boss, float swing, float amount, float age, float headYaw, float headPitch) {
            attack = Mth.sin(attackTime * Mth.PI);
            anim.apply(this, new Pose(age, swing, amount, headYaw, headPitch, boss.castSkill(age), boss.castPose(age)));
        }
    }

    private static LayerDefinition sheet(Consumer<PartDefinition> parts) {
        return sheet(128, parts);
    }

    private static LayerDefinition sheet(int size, Consumer<PartDefinition> parts) {
        MeshDefinition mesh = new MeshDefinition();
        parts.accept(mesh.getRoot());
        return LayerDefinition.create(mesh, size, size);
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

    // A three-jointed neck, a gaping jaw, folding wings and a long barbed tail.
    private static LayerDefinition dragonLayer() {
        return sheet(root -> {
            PartDefinition neck = root.addOrReplaceChild("neck", box(0, 32, -2.5F, -2.5F, -5, 5, 5, 5)
                    .texOffs(56, 32).addBox(-0.5F, -5, -4, 1, 3, 2), PartPose.offset(0, 11, -8));
            for (int i = 0; i < 2; i++) {
                neck = neck.addOrReplaceChild("neck", box(0, 32, -2, -2, -5, 4, 4, 5)
                        .texOffs(56, 32).addBox(-0.5F, -4, -4, 1, 2, 2), PartPose.offset(0, 0, -4));
            }
            PartDefinition head = neck.addOrReplaceChild("head", box(0, 0, -4, -4, -8, 8, 6, 8)
                    .texOffs(32, 32).addBox(-3, -1, -13, 6, 3, 5)
                    // Long swept horns, brow spikes, upper fangs.
                    .texOffs(56, 32).addBox(-4, -12, -1, 1, 8, 1)
                    .texOffs(56, 32).addBox(3, -12, -1, 1, 8, 1)
                    .texOffs(56, 32).addBox(-6, -3, -2, 2, 1, 6)
                    .texOffs(56, 32).addBox(4, -3, -2, 2, 1, 6)
                    .texOffs(56, 32).addBox(-3, 2, -13, 1, 2, 1)
                    .texOffs(56, 32).addBox(2, 2, -13, 1, 2, 1)
                    .texOffs(56, 32).addBox(-3, 2, -10, 1, 1, 1)
                    .texOffs(56, 32).addBox(2, 2, -10, 1, 1, 1), PartPose.offset(0, 0, -4));
            head.addOrReplaceChild("jaw", box(92, 32, -3, 0, -9, 6, 2, 9)
                    .texOffs(56, 32).addBox(-3, -2, -9, 1, 2, 1)
                    .texOffs(56, 32).addBox(2, -2, -9, 1, 2, 1)
                    .texOffs(56, 32).addBox(-0.5F, -1, -9, 1, 1, 1), PartPose.offset(0, 2, -3));
            root.addOrReplaceChild("body", box(0, 48, -6, -5, -9, 12, 10, 18)
                    .texOffs(56, 32).addBox(-0.5F, -9, -6, 1, 4, 2)
                    .texOffs(56, 32).addBox(-0.5F, -9, -1, 1, 4, 2)
                    .texOffs(56, 32).addBox(-0.5F, -8, 4, 1, 3, 2)
                    .texOffs(56, 32).addBox(-0.5F, -7, 7, 1, 2, 2), PartPose.offset(0, 13, 0));
            for (int side = -1; side <= 1; side += 2) {
                PartDefinition wing = root.addOrReplaceChild(side < 0 ? "right_wing" : "left_wing",
                        box(0, 96, side < 0 ? -12 : 0, -1, -2, 12, 2, 3).texOffs(0, 104).addBox(side < 0 ? -12 : 0, 0, 0, 12, 0.5F, 15),
                        PartPose.offset(side * 6, 9, -4));
                wing.addOrReplaceChild("tip", box(0, 96, side < 0 ? -14 : 0, -0.5F, -1.5F, 14, 1, 2)
                        .texOffs(0, 104).addBox(side < 0 ? -15 : 0, 0.1F, 0, 15, 0.5F, 12)
                        .texOffs(56, 32).addBox(-1, -4, -1, 2, 4, 2), PartPose.offset(side * 12, 0, 0));
            }
            PartDefinition tail = root.addOrReplaceChild("tail", box(62, 48, -2.5F, -2.5F, 0, 5, 5, 7), PartPose.offset(0, 12, 9));
            tail = tail.addOrReplaceChild("next", box(62, 48, -2, -2, 0, 4, 4, 7), PartPose.offset(0, 0, 6));
            tail = tail.addOrReplaceChild("next", box(62, 64, -1.5F, -1.5F, 0, 3, 3, 7), PartPose.offset(0, 0, 6));
            tail.addOrReplaceChild("next", box(62, 64, -1, -1, 0, 2, 2, 7).texOffs(56, 32).addBox(-4, -0.5F, 5, 8, 1, 4),
                    PartPose.offset(0, 0, 6));
            for (int x = -1; x <= 1; x += 2) {
                for (int z = -1; z <= 1; z += 2) {
                    root.addOrReplaceChild("leg" + x + z, box(92, 48, -2, 0, -2, 4, 7, 4)
                            .texOffs(56, 32).addBox(-2, 7, -4, 4, 1, 2), PartPose.offset(x * 5, 15, z * 6));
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

    // The beast's hunched bulk, the golem's stone fists and plates, the dragon's wings and jaw.
    private static LayerDefinition chimeraLayer() {
        return sheet(256, root -> {
            PartDefinition front = root.addOrReplaceChild("front", box(0, 32, -12, -10, -9, 24, 20, 18)
                    .texOffs(210, 0).addBox(-4, -2, -11, 8, 8, 2)
                    .texOffs(96, 72).addBox(-16, -14, -8, 12, 8, 14)
                    .texOffs(96, 72).addBox(4, -14, -8, 12, 8, 14)
                    .texOffs(210, 12).addBox(-12, -23, -4, 4, 10, 4)
                    .texOffs(210, 12).addBox(8, -23, -4, 4, 10, 4)
                    .texOffs(210, 12).addBox(-2, -18, 2, 4, 10, 4), PartPose.offset(0, 4, -4));
            PartDefinition neck = front.addOrReplaceChild("neck", box(84, 32, -5, -5, -8, 10, 10, 8), PartPose.offset(0, -5, -8));
            PartDefinition head = neck.addOrReplaceChild("head", box(0, 0, -7, -7, -12, 14, 11, 12)
                    .texOffs(52, 0).addBox(-5, -2, -18, 10, 6, 6)
                    .texOffs(128, 0).addBox(-13, -8, -7, 6, 3, 3)
                    .texOffs(128, 0).addBox(7, -8, -7, 6, 3, 3)
                    .texOffs(128, 12).addBox(-13, -19, -7, 3, 11, 3)
                    .texOffs(128, 12).addBox(10, -19, -7, 3, 11, 3)
                    .texOffs(128, 12).addBox(-4, -17, -2, 2, 10, 2)
                    .texOffs(128, 12).addBox(2, -17, -2, 2, 10, 2)
                    .texOffs(150, 12).addBox(-5, 4, -18, 1, 3, 1)
                    .texOffs(150, 12).addBox(4, 4, -18, 1, 3, 1)
                    .texOffs(150, 12).addBox(-2, 4, -18, 1, 2, 1)
                    .texOffs(150, 12).addBox(1, 4, -18, 1, 2, 1), PartPose.offset(0, 0, -8));
            head.addOrReplaceChild("jaw", box(84, 0, -5, 0, -14, 10, 3, 12)
                    .texOffs(150, 12).addBox(-5, -3, -14, 1, 3, 1)
                    .texOffs(150, 12).addBox(4, -3, -14, 1, 3, 1), PartPose.offset(0, 4, -3));
            for (int side = -1; side <= 1; side += 2) {
                PartDefinition wing = front.addOrReplaceChild(side < 0 ? "right_wing" : "left_wing",
                        box(0, 136, side < 0 ? -20 : 0, -1.5F, -1.5F, 20, 3, 3)
                                .texOffs(0, 144).addBox(side < 0 ? -20 : 0, 0, 0, 20, 0.5F, 22),
                        PartPose.offset(side * 10, -10, 0));
                wing.addOrReplaceChild("tip", box(0, 136, side < 0 ? -20 : 0, -1, -1, 20, 2, 2)
                        .texOffs(0, 144).addBox(side < 0 ? -26 : 0, 0.1F, 0, 26, 0.5F, 18), PartPose.offset(side * 20, 0, 0));
                root.addOrReplaceChild(side < 0 ? "right_arm" : "left_arm",
                        box(160, 32, -4.5F, -3, -4.5F, 9, 18, 9).texOffs(160, 60).addBox(-5.5F, 9, -6.5F, 11, 9, 11),
                        PartPose.offset(side * 15, 6, -7));
                root.addOrReplaceChild(side < 0 ? "right_leg" : "left_leg",
                        box(0, 108, -4, -2, -4.5F, 8, 16, 9).texOffs(150, 12).addBox(-3, 12, -7, 1, 2, 3)
                                .texOffs(150, 12).addBox(2, 12, -7, 1, 2, 3),
                        PartPose.offset(side * 8, 10, 18));
            }
            root.addOrReplaceChild("rear", box(0, 72, -9, -8, 0, 18, 16, 18)
                    .texOffs(128, 12).addBox(-1, -15, 4, 2, 8, 2)
                    .texOffs(128, 12).addBox(-1, -13, 11, 2, 6, 2), PartPose.offset(0, 6, 5));
            PartDefinition tail = root.addOrReplaceChild("tail", box(36, 108, -3, -3, 0, 6, 6, 10), PartPose.offset(0, 4, 22));
            for (int i = 0; i < 2; i++) {
                tail = tail.addOrReplaceChild("next", box(36, 108, -2.5F, -2.5F, 0, 5, 5, 10), PartPose.offset(0, 0, 9));
            }
            tail.addOrReplaceChild("next", box(36, 108, -2, -2, 0, 4, 4, 10).texOffs(96, 72).addBox(-4, -4, 8, 8, 8, 7),
                    PartPose.offset(0, 0, 9));
        });
    }
}
