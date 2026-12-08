package com.magicboom.client;

import com.magicboom.MagicBoom;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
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
import net.minecraft.world.entity.Mob;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A creature with a body of its own: the shapes come from {@link CreatureDesigns} (written by
 * {@code tools/creature_models.py}), and each part moves by what its name says it is.
 */
public final class CreatureBody {
    private CreatureBody() {
    }

    record Box(int u, int v, float x, float y, float z, int w, int h, int d, float inflate) {
    }

    record Part(String name, String parent, float x, float y, float z, float xRot, float yRot, float zRot, List<Box> boxes) {
    }

    record Design(String name, float shadow, List<Part> parts) {
        Design(String name, float shadow, Part... parts) {
            this(name, shadow, List.of(parts));
        }
    }

    static Box box(int u, int v, float x, float y, float z, int w, int h, int d, float inflate) {
        return new Box(u, v, x, y, z, w, h, d, inflate);
    }

    static Part part(String name, String parent, float x, float y, float z, float xDegrees, float yDegrees, float zDegrees, Box... boxes) {
        return new Part(name, parent, x, y, z, xDegrees * Mth.DEG_TO_RAD, yDegrees * Mth.DEG_TO_RAD, zDegrees * Mth.DEG_TO_RAD,
                List.of(boxes));
    }

    static final class Model<T extends Mob> extends HierarchicalModel<T> {
        private final ModelPart root;
        private final List<ModelPart> parts = new ArrayList<>();
        private final List<String> names = new ArrayList<>();
        private final boolean floating;

        Model(Design design) {
            MeshDefinition mesh = new MeshDefinition();
            Map<String, PartDefinition> made = new HashMap<>();
            for (Part part : design.parts()) {
                CubeListBuilder cubes = CubeListBuilder.create();
                for (Box box : part.boxes()) {
                    cubes.texOffs(box.u(), box.v()).addBox(box.x(), box.y(), box.z(), box.w(), box.h(), box.d(),
                            new CubeDeformation(box.inflate()));
                }
                PartDefinition parent = part.parent() == null ? mesh.getRoot() : made.get(part.parent());
                made.put(part.name(), parent.addOrReplaceChild(part.name(), cubes,
                        PartPose.offsetAndRotation(part.x(), part.y(), part.z(), part.xRot(), part.yRot(), part.zRot())));
            }
            root = LayerDefinition.create(mesh, 256, 256).bakeRoot();
            Map<String, ModelPart> baked = new HashMap<>();
            for (Part part : design.parts()) {
                ModelPart found = (part.parent() == null ? root : baked.get(part.parent())).getChild(part.name());
                baked.put(part.name(), found);
                parts.add(found);
                names.add(part.name());
            }
            floating = names.contains("cape_low");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            float step = Mth.cos(swing * 0.66F) * amount;
            float strike = Mth.sin(attackTime * Mth.PI);
            float breath = Mth.sin(age * 0.08F);
            root.resetPose();
            if (floating) {
                // Legless bodies hang in the air.
                root.y -= 2.5F + 1.5F * breath;
            }
            for (int i = 0; i < parts.size(); i++) {
                ModelPart part = parts.get(i);
                String name = names.get(i);
                part.resetPose();
                boolean left = name.startsWith("arm_l") || name.startsWith("leg_l") || name.startsWith("wing_l");
                float side = left ? -1.0F : 1.0F;
                if (name.equals("head")) {
                    part.yRot += headYaw * Mth.DEG_TO_RAD;
                    part.xRot += headPitch * Mth.DEG_TO_RAD;
                } else if (name.startsWith("arm_")) {
                    part.xRot += -step * side * 0.9F - (left ? 0.3F : 1.0F) * strike * 1.8F;
                    part.zRot += side * (0.06F + 0.04F * breath);
                } else if (name.startsWith("leg_")) {
                    // Neighbouring legs of a many legged body step in turn.
                    float turn = name.length() > 5 && (name.charAt(5) - '0') % 2 == 1 ? -1.0F : 1.0F;
                    part.xRot += step * side * turn * 1.2F;
                } else if (name.startsWith("wing_")) {
                    part.zRot += side * Mth.sin(age * 0.7F) * 0.7F;
                } else if (name.startsWith("tail")) {
                    part.yRot += Mth.sin(age * 0.12F + i) * 0.35F;
                    part.xRot += Mth.sin(age * 0.09F + i) * 0.15F + amount * 0.4F;
                } else if (name.startsWith("orbit")) {
                    part.yRot += age * (name.startsWith("orbit_ring") ? (i % 2 == 0 ? 0.25F : -0.2F) : 0.06F);
                    part.y += Mth.sin(age * 0.1F + i * 1.7F) * 1.5F;
                } else if (name.startsWith("cape")) {
                    part.xRot += 0.08F + amount * 0.5F + 0.04F * breath;
                } else if (name.equals("body")) {
                    part.yRot += strike * 0.25F;
                }
            }
        }
    }

    /** Renders a creature of one design, its eyes and magic glowing in the dark. */
    static final class Renderer<T extends Mob> extends MobRenderer<T, Model<T>> {
        private final ResourceLocation skin;

        Renderer(EntityRendererProvider.Context context, Design design) {
            super(context, new Model<>(design), design.shadow());
            skin = MagicBoom.id("textures/entity/creature/" + design.name() + ".png");
            RenderType glow = RenderType.eyes(MagicBoom.id("textures/entity/creature/" + design.name() + "_glow.png"));
            addLayer(new EyesLayer<T, Model<T>>(this) {
                @Override
                public RenderType renderType() {
                    return glow;
                }
            });
        }

        @Override
        protected void scale(T entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return skin;
        }
    }

    /** The renderer for the named design. */
    public static <T extends Mob> EntityRendererProvider<T> of(String name) {
        Design design = java.util.Objects.requireNonNull(CreatureDesigns.ALL.get(name), name);
        return context -> new Renderer<>(context, design);
    }
}
