package com.magicboom.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.GhastModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.IronGolemModel;
import net.minecraft.client.model.PigModel;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.IronGolem;

/**
 * Each creature's own way of moving, laid over the vanilla model it borrows. {@link #body} moves the
 * whole creature (renderers call it from {@code scale}); the model classes below move its limbs.
 * The lair bosses have their own animations in {@link LairBossRenderers}.
 */
public final class CreatureMotion {
    private CreatureMotion() {
    }

    private static String name(Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
    }

    private static boolean angry(Entity entity) {
        return entity instanceof Mob mob && mob.isAggressive();
    }

    /**
     * Whole-body motion. The pose is at the creature's feet with y pointing down: a negative y lifts,
     * a positive x rotation leans forward.
     */
    public static void body(LivingEntity entity, PoseStack pose, float partialTick) {
        // Each individual keeps its own beat.
        float age = entity.tickCount + partialTick + entity.getId() * 7 % 100;
        float walk = Math.min(1.0F, entity.walkAnimation.speed(partialTick));
        float stride = entity.walkAnimation.position(partialTick);
        switch (name(entity)) {
            // Floating casters and wisps.
            case "aetheron" -> {
                lift(pose, 0.25F + wave(age, 0.06F) * 0.12F);
                turn(pose, wave(age, 0.03F) * 8);
            }
            case "mirror_wisp" -> {
                lift(pose, wave(age, 0.1F) * 0.15F);
                turn(pose, age * 3 % 360);
            }
            case "ember_imp" -> {
                lift(pose, wave(age, 0.35F) * 0.08F);
                roll(pose, wave(age, 0.5F) * 7);
                squash(pose, wave(age, 0.7F) * 0.05F);
            }
            case "gale_wisp" -> {
                lift(pose, wave(age, 0.13F) * 0.2F);
                roll(pose, wave(age, 0.09F) * 20);
                turn(pose, wave(age, 0.05F) * 40);
            }
            case "radiant_moth" -> {
                lift(pose, Math.abs(wave(age, 0.4F)) * 0.18F);
                roll(pose, wave(age, 0.2F) * 12);
            }
            case "grave_wisp" -> {
                lift(pose, wave(age, 0.04F) * 0.25F);
                lean(pose, wave(age, 0.03F) * 15);
                squash(pose, wave(age, 0.08F) * 0.08F);
            }
            case "zephyros" -> {
                lift(pose, 0.35F + wave(age, 0.12F) * 0.15F);
                roll(pose, wave(age, 0.07F) * 6);
                lean(pose, walk * 20);
            }
            case "solara" -> lift(pose, 0.3F + wave(age, 0.05F) * 0.1F);
            case "tenebris" -> {
                lift(pose, 0.2F + wave(age, 0.045F) * 0.15F);
                squash(pose, wave(age, 0.09F) * 0.03F);
            }
            case "phantom" -> {
                lift(pose, 0.15F + wave(age, 0.09F) * 0.1F);
                lean(pose, walk * 25);
            }
            case "shade" -> {
                // It flickers: a sudden sideways jerk now and then.
                if (age % 47 < 3) {
                    pose.translate((age % 2 < 1 ? 0.12F : -0.12F), 0, 0);
                }
                lean(pose, 8 + wave(age, 0.07F) * 5);
            }
            // Heavy things of stone and iron: they rock from foot to foot.
            case "rune_construct" -> roll(pose, Mth.cos(stride * 0.33F) * walk * 6);
            case "stone_sentinel" -> {
                roll(pose, Mth.cos(stride * 0.33F) * walk * 8);
                lift(pose, Math.abs(Mth.sin(stride * 0.33F)) * walk * 0.08F);
            }
            case "terramach" -> {
                roll(pose, Mth.cos(stride * 0.25F) * walk * 9);
                squash(pose, wave(age, 0.05F) * 0.015F);
            }
            case "ruin_warden", "warlord" -> {
                roll(pose, Mth.cos(stride * 0.33F) * walk * 7);
                squash(pose, wave(age, 0.07F) * 0.02F);
            }
            case "magic_golem" -> roll(pose, Mth.cos(stride * 0.25F) * walk * 4);
            // Knights and sentinels stand proud and march.
            case "hollow_knight" -> {
                lean(pose, walk * 6);
                lift(pose, Math.abs(Mth.sin(stride * 0.66F)) * walk * 0.05F);
            }
            case "dawn_sentinel", "light_warden" -> lift(pose, wave(age, 0.06F) * 0.03F);
            // Hunters.
            case "lurker" -> {
                lean(pose, 12 + walk * 18);
                squash(pose, -0.08F + wave(age, 0.05F) * 0.03F);
            }
            case "reaver" -> {
                lean(pose, walk * 22);
                lift(pose, Math.abs(Mth.sin(stride * 0.66F)) * walk * 0.15F);
            }
            case "marauder" -> {
                lean(pose, walk * 10);
                turn(pose, wave(age, 0.05F) * 5);
            }
            case "hexer" -> {
                lean(pose, 6);
                roll(pose, wave(age, 0.06F) * 3);
                if (angry(entity)) {
                    lift(pose, 0.2F + wave(age, 0.2F) * 0.05F);
                }
            }
            case "dread_enemy" -> {
                if (angry(entity)) {
                    pose.translate(wave(age, 2.3F) * 0.025F, 0, wave(age, 1.7F) * 0.025F);
                }
            }
            // Beasts.
            case "root_crawler" -> {
                lift(pose, Math.abs(wave(age, 0.5F)) * walk * 0.1F);
                if (angry(entity)) {
                    lean(pose, -14);
                }
            }
            case "thorn_beast" -> lift(pose, Math.abs(Mth.sin(stride * 0.66F)) * walk * 0.12F);
            case "cinder_hound" -> {
                lift(pose, Math.abs(Mth.sin(stride * 0.5F)) * walk * 0.18F);
                lean(pose, Mth.sin(stride) * walk * 7);
            }
            case "familiar" -> lift(pose, Math.abs(Mth.sin(stride * 0.7F)) * walk * 0.2F);
            case "storm_falcon" -> {
                lift(pose, 0.2F + wave(age, 0.15F) * 0.15F);
                lean(pose, walk * 30);
                roll(pose, wave(age, 0.07F) * 12);
            }
            case "pyraxis" -> {
                lift(pose, wave(age, 0.08F) * 0.2F);
                turn(pose, age * 2 % 360);
                squash(pose, wave(age, 0.25F) * 0.04F);
            }
            case "risen_dead" -> roll(pose, wave(age, 0.11F) * 5);
            case "demon_servant" -> {
                squash(pose, wave(age, 0.1F) * 0.04F);
                lean(pose, walk * 18);
            }
            // The gentle ones.
            case "mooncalf" -> {
                lift(pose, 0.06F + wave(age, 0.05F) * 0.06F);
                roll(pose, wave(age, 0.03F) * 3);
            }
            case "ember_boar" -> {
                squash(pose, wave(age, 0.12F) * 0.03F);
                lift(pose, Math.abs(Mth.sin(stride * 0.66F)) * walk * 0.07F);
            }
            case "glimmerfowl" -> lift(pose, Math.abs(Mth.sin(stride)) * walk * 0.12F);
            case "polymorph_chicken" -> roll(pose, wave(age, 0.6F) * 8);
            case "helper" -> lift(pose, Math.abs(wave(age, 0.2F)) * 0.1F);
            default -> {
            }
        }
    }

    private static float wave(float age, float speed) {
        return Mth.sin(age * speed);
    }

    private static void lift(PoseStack pose, float blocks) {
        pose.translate(0, -blocks, 0);
    }

    private static void lean(PoseStack pose, float degrees) {
        pose.mulPose(Axis.XP.rotationDegrees(degrees));
    }

    private static void roll(PoseStack pose, float degrees) {
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
    }

    private static void turn(PoseStack pose, float degrees) {
        pose.mulPose(Axis.YP.rotationDegrees(degrees));
    }

    /** Positive breathes taller and thinner. */
    private static void squash(PoseStack pose, float amount) {
        pose.scale(1 - amount * 0.5F, 1 + amount, 1 - amount * 0.5F);
    }

    /** The two-legged ones. */
    public static class Biped<T extends LivingEntity> extends HumanoidModel<T> {
        public Biped(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            head.zRot = 0;
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            arms(this, entity, swing, amount, age);
            hat.copyFrom(head);
        }
    }

    /** Arms and head, after the vanilla pose; {@link StalkerModel} calls it too. */
    static void arms(HumanoidModel<?> model, LivingEntity entity, float swing, float amount, float age) {
        ModelPart right = model.rightArm;
        ModelPart left = model.leftArm;
        ModelPart head = model.head;
        boolean angry = angry(entity);
        float slow = Mth.sin(age * 0.07F);
        switch (name(entity)) {
            // Casters raise and weave their hands.
            case "aetheron" -> {
                spread(right, left, 1.1F + slow * 0.2F);
                both(right, left, -0.5F + (angry ? -1.4F : 0));
            }
            case "thread_weaver" -> {
                right.xRot = -1.2F + Mth.sin(age * 0.3F) * 0.4F;
                left.xRot = -1.2F + Mth.cos(age * 0.3F) * 0.4F;
                right.yRot = -0.3F + Mth.cos(age * 0.2F) * 0.3F;
                left.yRot = 0.3F - Mth.sin(age * 0.2F) * 0.3F;
            }
            case "flame_warden" -> {
                both(right, left, angry ? -2.7F + Mth.sin(age * 0.5F) * 0.2F : -0.3F + slow * 0.1F);
                spread(right, left, 0.35F);
            }
            case "tempest_herald" -> {
                right.xRot = angry ? -2.9F : -0.2F;
                left.zRot = -1.3F + Mth.sin(age * 0.25F) * 0.35F;
                right.zRot = 0.2F;
            }
            case "light_warden" -> {
                spread(right, left, angry ? 2.3F : 0.5F + slow * 0.15F);
                head.xRot -= 0.15F;
            }
            case "solara" -> {
                spread(right, left, 1.5F + slow * 0.25F);
                head.xRot = angry ? -0.4F : head.xRot;
            }
            case "zephyros" -> {
                right.zRot = 1.0F + Mth.sin(age * 0.18F) * 0.7F;
                left.zRot = -1.0F - Mth.cos(age * 0.18F) * 0.7F;
            }
            case "tenebris" -> {
                both(right, left, angry ? -1.9F : -0.35F);
                spread(right, left, 0.8F + slow * 0.3F);
                head.zRot = Mth.sin(age * 0.04F) * 0.25F;
            }
            // Constructs and giants swing heavy fists.
            case "rune_construct" -> {
                both(right, left, angry ? -1.5F + Mth.sin(age * 0.4F) * 0.3F : Mth.cos(swing * 0.33F) * amount * 0.4F);
                // The head turns in stiff steps.
                head.yRot = Mth.floor(head.yRot * 4) / 4.0F;
            }
            case "stone_sentinel" -> {
                both(right, left, angry ? -2.6F + Math.abs(Mth.sin(age * 0.15F)) * 1.8F : 0);
                spread(right, left, 0.2F);
            }
            case "terramach" -> {
                spread(right, left, 0.35F + slow * 0.05F);
                if (angry) {
                    right.xRot = -2.8F + Math.abs(Mth.sin(age * 0.12F)) * 2.4F;
                    left.xRot = -2.8F + Math.abs(Mth.cos(age * 0.12F)) * 2.4F;
                }
            }
            // Warriors.
            case "hollow_knight" -> {
                right.xRot = angry ? -2.2F + Mth.sin(age * 0.2F) * 0.5F : -0.25F;
                left.xRot = -0.9F;
                left.yRot = 0.7F;
            }
            case "dawn_sentinel" -> {
                right.xRot = -0.9F;
                right.yRot = -0.5F;
                left.xRot = angry ? -1.6F : -0.9F;
                left.yRot = 0.5F;
            }
            case "marauder" -> {
                right.xRot = angry ? -2.4F + Mth.sin(age * 0.45F) * 0.6F : right.xRot;
                left.zRot -= 0.3F;
            }
            case "warlord" -> {
                spread(right, left, 0.45F);
                right.xRot = angry ? -2.9F + Math.abs(Mth.sin(age * 0.2F)) * 1.6F : right.xRot;
                head.xRot -= 0.1F;
            }
            case "risen_dead" -> {
                both(right, left, angry ? -1.6F + Mth.sin(age * 0.5F) * 0.5F : -1.2F + slow * 0.1F);
                head.zRot = Mth.sin(age * 0.06F) * 0.3F;
            }
            case "demon_servant" -> {
                spread(right, left, 0.6F + slow * 0.15F);
                both(right, left, angry ? -2.3F + Math.abs(Mth.sin(age * 0.3F)) * 1.8F : 0);
            }
            // Horrors.
            case "shade" -> {
                both(right, left, -1.4F + Mth.sin(age * 0.12F) * 0.15F);
                head.zRot = Mth.sin(age * 0.09F) * 0.35F;
            }
            case "dread_enemy" -> {
                head.zRot = angry ? Mth.sin(age * 1.9F) * 0.2F : 0.25F;
                both(right, left, angry ? -1.7F + Mth.sin(age * 0.8F) * 0.35F : right.xRot);
            }
            case "lurker" -> {
                both(right, left, angry ? -1.3F + Mth.sin(age * 0.6F) * 0.5F : 0.3F);
                head.yRot += Mth.sin(age * 0.05F) * 0.7F;
            }
            case "reaver" -> {
                right.xRot = angry ? -2.0F + Mth.sin(age * 0.7F) * 1.0F : -0.2F + Mth.cos(swing * 0.66F) * amount;
                left.xRot = angry ? -2.0F - Mth.sin(age * 0.7F) * 1.0F : -0.2F - Mth.cos(swing * 0.66F) * amount;
            }
            case "phantom" -> {
                both(right, left, 0.9F + slow * 0.2F);
                spread(right, left, 0.5F);
                model.rightLeg.xRot = 0.5F + slow * 0.15F;
                model.leftLeg.xRot = 0.3F - slow * 0.15F;
            }
            case "ruin_warden" -> {
                spread(right, left, 0.3F + slow * 0.08F);
                both(right, left, angry ? -2.5F + Math.abs(Mth.sin(age * 0.14F)) * 2.0F : 0.2F);
            }
            default -> {
            }
        }
    }

    private static void both(ModelPart right, ModelPart left, float xRot) {
        right.xRot = xRot;
        left.xRot = xRot;
    }

    private static void spread(ModelPart right, ModelPart left, float zRot) {
        right.zRot = zRot;
        left.zRot = -zRot;
    }

    /** The wisps: the ghast's nine tentacles, each kind swaying its own way. */
    public static final class Wisp<T extends Entity> extends GhastModel<T> {
        private final ModelPart[] tentacles = new ModelPart[9];

        public Wisp(ModelPart root) {
            super(root);
            for (int i = 0; i < tentacles.length; i++) {
                tentacles[i] = root.getChild("tentacle" + i);
            }
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            String name = name(entity);
            for (int i = 0; i < tentacles.length; i++) {
                ModelPart tentacle = tentacles[i];
                tentacle.zRot = 0;
                switch (name) {
                    case "mirror_wisp" -> tentacle.zRot = Mth.sin(age * 0.2F + i * 0.7F) * 0.5F;
                    case "ember_imp" -> tentacle.xRot = 0.4F + Mth.sin(age * 0.9F + i * 2.1F) * 0.6F;
                    case "gale_wisp" -> {
                        tentacle.xRot = 1.1F + Mth.sin(age * 0.4F + i) * 0.2F;
                        tentacle.zRot = Mth.cos(age * 0.4F + i) * 0.4F;
                    }
                    case "radiant_moth" -> tentacle.zRot = (i % 3 - 1) * (0.8F + Mth.sin(age * 0.8F) * 0.7F);
                    case "grave_wisp" -> tentacle.xRot = 0.15F + Mth.sin(age * 0.06F + i * 0.9F) * 0.45F;
                    default -> {
                    }
                }
            }
        }
    }

    /** The villager-shaped folk: the keepers, the masters, the village wizards and the helpers. */
    public static final class Sage<T extends Entity> extends VillagerModel<T> {
        private final ModelPart head;
        private final ModelPart arms;

        public Sage(ModelPart root) {
            super(root);
            this.head = root.getChild("head");
            this.arms = root.getChild("arms");
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            float own = age + entity.getId() * 7 % 100;
            arms.xRot = -0.75F + Mth.sin(own * 0.06F) * 0.04F;
            arms.yRot = 0;
            String name = name(entity);
            switch (name) {
                case "keeper" -> {
                    // Brooding: the head stays bowed and tilts as if listening.
                    head.xRot += 0.2F;
                    head.zRot = Mth.sin(own * 0.025F) * 0.18F;
                }
                case "island_guardian" -> head.yRot += Mth.sin(own * 0.03F) * 0.5F;
                case "master_arcanum" -> arms.xRot = -1.1F + Mth.sin(own * 0.08F) * 0.2F;
                case "master_ignis" -> {
                    arms.xRot = -0.75F + Math.max(0, Mth.sin(own * 0.05F)) * -0.6F;
                    head.xRot -= 0.12F;
                }
                case "master_terra" -> head.xRot += Math.max(0, Mth.sin(own * 0.04F)) * 0.3F;
                case "master_aer" -> {
                    head.zRot = Mth.sin(own * 0.07F) * 0.12F;
                    arms.yRot = Mth.sin(own * 0.07F) * 0.15F;
                }
                case "master_lumen" -> head.xRot -= 0.2F + Mth.sin(own * 0.03F) * 0.1F;
                case "master_umbra" -> {
                    head.xRot += 0.15F;
                    arms.yRot = Mth.sin(own * 0.025F) * 0.25F;
                }
                case "helper" -> arms.xRot = -0.75F + Mth.sin(own * 0.35F) * 0.35F;
                // The village wizards chat with their hands now and then.
                default -> arms.xRot += own % 160 < 40 ? Mth.sin(own * 0.5F) * 0.25F : 0;
            }
        }
    }

    /** The root crawler: its head darts about and the front legs rear when it hunts. */
    public static final class Crawler<T extends Entity> extends SpiderModel<T> {
        private final ModelPart head;
        private final ModelPart right;
        private final ModelPart left;

        public Crawler(ModelPart root) {
            super(root);
            this.head = root.getChild("head");
            this.right = root.getChild("right_front_leg");
            this.left = root.getChild("left_front_leg");
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            head.zRot = age % 60 < 8 ? Mth.sin(age * 2.0F) * 0.35F : 0;
            if (angry(entity)) {
                right.zRot -= 0.5F + Mth.sin(age * 0.6F) * 0.3F;
                left.zRot += 0.5F + Mth.cos(age * 0.6F) * 0.3F;
            }
        }
    }

    /** The thorn beast and the ember boar: they root and snort, and put their heads down to charge. */
    public static final class Boar<T extends Entity> extends PigModel<T> {
        public Boar(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            if (angry(entity)) {
                head.xRot = 0.55F + Mth.sin(age * 0.5F) * 0.1F;
            } else if (amount < 0.1F && (age + entity.getId() * 13 % 200) % 140 < 40) {
                head.xRot = 0.7F + Mth.sin(age * 0.8F) * 0.1F;
            }
        }
    }

    /** The magic golem: its head scans, and its arms hum while it stands guard. */
    public static final class Guard<T extends IronGolem> extends IronGolemModel<T> {
        private final ModelPart head;

        public Guard(ModelPart root) {
            super(root);
            this.head = root.getChild("head");
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            if (amount < 0.1F) {
                head.yRot += Mth.sin(age * 0.04F) * 0.6F;
            }
        }
    }
}
