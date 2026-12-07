package com.magicboom.client;

import com.magicboom.MagicBoom;
import com.magicboom.entity.CinderHound;
import com.magicboom.entity.EmberImp;
import com.magicboom.entity.FlameWarden;
import com.magicboom.entity.MirrorWisp;
import com.magicboom.entity.Pyraxis;
import com.magicboom.entity.RuneConstruct;
import com.magicboom.npc.SchoolMasterEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.BlazeModel;
import net.minecraft.client.model.GhastModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Placeholder looks of the schools ({@code docs/roadmap.md} section 3): vanilla models with flat
 * school-colored textures from {@code tools/arcanum_assets.py} and {@code tools/ignis_assets.py}.
 */
public final class SchoolRenderers {
    private SchoolRenderers() {
    }

    /** The Rune Construct: the zombie model, a little larger, in rune stone. */
    public static final class Construct extends HumanoidMobRenderer<RuneConstruct, HumanoidModel<RuneConstruct>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/rune_construct.png");
        private static final float SCALE = 1.15F;

        public Construct(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.6F);
        }

        @Override
        protected void scale(RuneConstruct entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }

        @Override
        public ResourceLocation getTextureLocation(RuneConstruct entity) {
            return TEXTURE;
        }
    }

    /** The Thread Weaver: the zombie model, taller, in a threaded robe. */
    public static final class Weaver extends HumanoidMobRenderer<com.magicboom.entity.ThreadWeaver, HumanoidModel<com.magicboom.entity.ThreadWeaver>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/thread_weaver.png");
        private static final float SCALE = 1.1F;

        public Weaver(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.6F);
        }

        @Override
        protected void scale(com.magicboom.entity.ThreadWeaver entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }

        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.ThreadWeaver entity) {
            return TEXTURE;
        }
    }

    /** Aetheron: the zombie model, half again a player's size, in glowing runes. */
    public static final class AetheronRenderer extends HumanoidMobRenderer<com.magicboom.entity.Aetheron, HumanoidModel<com.magicboom.entity.Aetheron>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/aetheron.png");
        private static final float SCALE = 1.5F;

        public AetheronRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.8F);
        }

        @Override
        protected void scale(com.magicboom.entity.Aetheron entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }

        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.Aetheron entity) {
            return TEXTURE;
        }
    }

    /** The Mirror Wisp: a small, pale ghast. */
    public static final class Wisp extends MobRenderer<MirrorWisp, GhastModel<MirrorWisp>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/mirror_wisp.png");
        // The ghast model fills its hitbox at 4.5 for 4 blocks; this fits the wisp's 0.8.
        private static final float SCALE = 0.9F;

        public Wisp(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Wisp<>(context.bakeLayer(ModelLayers.GHAST)), 0.25F);
        }

        @Override
        protected void scale(MirrorWisp entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }

        @Override
        public ResourceLocation getTextureLocation(MirrorWisp entity) {
            return TEXTURE;
        }
    }

    /** The Ember Imp: a small, glowing ghast. */
    public static final class EmberImpRenderer extends MobRenderer<EmberImp, GhastModel<EmberImp>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/ember_imp.png");
        // The ghast model is one block before the vanilla renderer's 4.5 scale; this fits the imp's 0.8.
        private static final float SCALE = 0.7F;

        public EmberImpRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Wisp<>(context.bakeLayer(ModelLayers.GHAST)), 0.25F);
        }

        @Override
        protected void scale(EmberImp entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }

        @Override
        public ResourceLocation getTextureLocation(EmberImp entity) {
            return TEXTURE;
        }
    }

    /** The Cinder Hound: the wolf model in ash and ember. */
    public static final class Hound extends MobRenderer<CinderHound, HoundModel> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/cinder_hound.png");

        public Hound(EntityRendererProvider.Context context) {
            super(context, new HoundModel(context.bakeLayer(ModelLayers.WOLF)), 0.5F);
        }

        @Override
        protected void scale(CinderHound entity, com.mojang.blaze3d.vertex.PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
        }

        @Override
        public ResourceLocation getTextureLocation(CinderHound entity) {
            return TEXTURE;
        }
    }

    /**
     * The wolf model's main parts as a plain quadruped: the wolf's own model is bound to the wolf
     * entity, and its upper body and tail are root parts the quadruped base would not draw.
     */
    static final class HoundModel extends QuadrupedModel<CinderHound> {
        private final ModelPart upperBody;
        private final ModelPart tail;

        HoundModel(ModelPart root) {
            super(root, false, 4.0F, 4.0F, 2.0F, 2.0F, 24);
            this.upperBody = root.getChild("upper_body");
            this.tail = root.getChild("tail");
        }

        @Override
        protected Iterable<ModelPart> bodyParts() {
            return List.of(body, upperBody, tail);
        }
    }

    /** The Flame Warden: the zombie model, taller, in a burning robe. */
    public static final class FlameWardenRenderer extends HumanoidMobRenderer<FlameWarden, HumanoidModel<FlameWarden>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/flame_warden.png");
        private static final float SCALE = 1.1F;

        public FlameWardenRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.6F);
        }

        @Override
        protected void scale(FlameWarden entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }

        @Override
        public ResourceLocation getTextureLocation(FlameWarden entity) {
            return TEXTURE;
        }
    }

    /** Pyraxis: the blaze model, scaled up in crimson and flame. */
    public static final class PyraxisRenderer extends MobRenderer<Pyraxis, BlazeModel<Pyraxis>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/pyraxis.png");
        private static final float SCALE = 1.5F;

        public PyraxisRenderer(EntityRendererProvider.Context context) {
            super(context, new BlazeModel<>(context.bakeLayer(ModelLayers.BLAZE)), 0.8F);
        }

        @Override
        protected void scale(Pyraxis entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }

        @Override
        public ResourceLocation getTextureLocation(Pyraxis entity) {
            return TEXTURE;
        }
    }

    /** The Root Crawler: the spider model, low and wide, in moss and bark. */
    public static final class CrawlerRenderer extends MobRenderer<com.magicboom.entity.RootCrawler, net.minecraft.client.model.SpiderModel<com.magicboom.entity.RootCrawler>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/root_crawler.png");
        public CrawlerRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Crawler<>(context.bakeLayer(ModelLayers.SPIDER)), 0.6F);
        }

        @Override
        protected void scale(com.magicboom.entity.RootCrawler entity, com.mojang.blaze3d.vertex.PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.RootCrawler entity) {
            return TEXTURE;
        }
    }

    /** The Thorn Beast: the pig model, a little larger, in bark and thorns. */
    public static final class BeastRenderer extends MobRenderer<com.magicboom.entity.ThornBeast, net.minecraft.client.model.PigModel<com.magicboom.entity.ThornBeast>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/thorn_beast.png");
        private static final float SCALE = 1.2F;
        public BeastRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Boar<>(context.bakeLayer(ModelLayers.PIG)), 0.5F);
        }
        @Override
        protected void scale(com.magicboom.entity.ThornBeast entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.ThornBeast entity) {
            return TEXTURE;
        }
    }

    /** The Stone Sentinel: the zombie model, taller, in carved stone. */
    public static final class SentinelRenderer extends HumanoidMobRenderer<com.magicboom.entity.StoneSentinel, HumanoidModel<com.magicboom.entity.StoneSentinel>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/stone_sentinel.png");
        private static final float SCALE = 1.2F;
        public SentinelRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.7F);
        }
        @Override
        protected void scale(com.magicboom.entity.StoneSentinel entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.StoneSentinel entity) {
            return TEXTURE;
        }
    }

    /** Terramach: the zombie model, twice a player's size, in stone and moss. */
    public static final class TerramachRenderer extends HumanoidMobRenderer<com.magicboom.entity.Terramach, HumanoidModel<com.magicboom.entity.Terramach>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/terramach.png");
        private static final float SCALE = 1.9F;
        public TerramachRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 1.0F);
        }
        @Override
        protected void scale(com.magicboom.entity.Terramach entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.Terramach entity) {
            return TEXTURE;
        }
    }

    /** The Gale Wisp: a small pale ghast. */
    public static final class WispRenderer extends MobRenderer<com.magicboom.entity.GaleWisp, GhastModel<com.magicboom.entity.GaleWisp>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/gale_wisp.png");
        private static final float SCALE = 0.7F;
        public WispRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Wisp<>(context.bakeLayer(ModelLayers.GHAST)), 0.25F);
        }
        @Override
        protected void scale(com.magicboom.entity.GaleWisp entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.GaleWisp entity) {
            return TEXTURE;
        }
    }

    /** The Storm Falcon: the chicken model, a little larger, in storm grey and gold. */
    public static final class FalconRenderer extends MobRenderer<com.magicboom.entity.StormFalcon, net.minecraft.client.model.ChickenModel<com.magicboom.entity.StormFalcon>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/storm_falcon.png");
        private static final float SCALE = 1.3F;
        public FalconRenderer(EntityRendererProvider.Context context) {
            super(context, new net.minecraft.client.model.ChickenModel<>(context.bakeLayer(ModelLayers.CHICKEN)), 0.3F);
        }
        @Override
        protected float getBob(com.magicboom.entity.StormFalcon falcon, float partialTick) {
            return (net.minecraft.util.Mth.sin((falcon.tickCount + partialTick) * 0.9F) + 1.0F) * 0.9F;
        }
        @Override
        protected void scale(com.magicboom.entity.StormFalcon entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.StormFalcon entity) {
            return TEXTURE;
        }
    }

    /** The Tempest Herald: the zombie model, taller, in storm cloth. */
    public static final class HeraldRenderer extends HumanoidMobRenderer<com.magicboom.entity.TempestHerald, HumanoidModel<com.magicboom.entity.TempestHerald>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/tempest_herald.png");
        private static final float SCALE = 1.15F;
        public HeraldRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.6F);
        }
        @Override
        protected void scale(com.magicboom.entity.TempestHerald entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.TempestHerald entity) {
            return TEXTURE;
        }
    }

    /** Zephyros: the zombie model, about twice a player's size, in cloud and lightning. */
    public static final class ZephyrosRenderer extends HumanoidMobRenderer<com.magicboom.entity.Zephyros, HumanoidModel<com.magicboom.entity.Zephyros>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/zephyros.png");
        private static final float SCALE = 1.7F;
        public ZephyrosRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.9F);
        }
        @Override
        protected void scale(com.magicboom.entity.Zephyros entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.Zephyros entity) {
            return TEXTURE;
        }
    }

    /** The Radiant Moth: a small glowing ghast. */
    public static final class MothRenderer extends MobRenderer<com.magicboom.entity.RadiantMoth, GhastModel<com.magicboom.entity.RadiantMoth>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/radiant_moth.png");
        private static final float SCALE = 0.7F;
        public MothRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Wisp<>(context.bakeLayer(ModelLayers.GHAST)), 0.25F);
        }
        @Override
        protected void scale(com.magicboom.entity.RadiantMoth entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.RadiantMoth entity) {
            return TEXTURE;
        }
    }

    /** The Dawn Sentinel: the zombie model in white and gold. */
    public static final class DawnRenderer extends HumanoidMobRenderer<com.magicboom.entity.DawnSentinel, HumanoidModel<com.magicboom.entity.DawnSentinel>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/dawn_sentinel.png");
        private static final float SCALE = 1.0F;
        public DawnRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.6F);
        }
        @Override
        protected void scale(com.magicboom.entity.DawnSentinel entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.DawnSentinel entity) {
            return TEXTURE;
        }
    }

    /** The Light Warden: the zombie model, taller, in white and gold. */
    public static final class LightWardenRenderer extends HumanoidMobRenderer<com.magicboom.entity.LightWarden, HumanoidModel<com.magicboom.entity.LightWarden>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/light_warden.png");
        private static final float SCALE = 1.15F;
        public LightWardenRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.6F);
        }
        @Override
        protected void scale(com.magicboom.entity.LightWarden entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.LightWarden entity) {
            return TEXTURE;
        }
    }

    /** Solara: the zombie model, about twice a player's size, in white light. */
    public static final class SolaraRenderer extends HumanoidMobRenderer<com.magicboom.entity.Solara, HumanoidModel<com.magicboom.entity.Solara>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/solara.png");
        private static final float SCALE = 1.7F;
        public SolaraRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.9F);
        }
        @Override
        protected void scale(com.magicboom.entity.Solara entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.Solara entity) {
            return TEXTURE;
        }
    }

    /** The Grave Wisp: a small dark ghast. */
    public static final class GraveWispRenderer extends MobRenderer<com.magicboom.entity.GraveWisp, GhastModel<com.magicboom.entity.GraveWisp>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/grave_wisp.png");
        private static final float SCALE = 0.7F;
        public GraveWispRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Wisp<>(context.bakeLayer(ModelLayers.GHAST)), 0.25F);
        }
        @Override
        protected void scale(com.magicboom.entity.GraveWisp entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.GraveWisp entity) {
            return TEXTURE;
        }
    }

    /** A forest stalker or ruin warden: the zombie model with its own skin (textures/entity/NAME.png). */
    public static final class StalkerRenderer<T extends com.magicboom.entity.ForestStalker> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
        private final ResourceLocation texture;
        private final float scale;
        public StalkerRenderer(EntityRendererProvider.Context context, String name, float scale) {
            super(context, new StalkerModel<>(context.bakeLayer(StalkerModel.LAYER)), 0.6F);
            this.texture = MagicBoom.id("textures/entity/" + name + ".png");
            this.scale = scale;
        }
        @Override
        protected void scale(T entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(scale, scale, scale);
        }
        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }
    }
    /** A marauder of the cult: the zombie model, with its own skin and size. */
    public static final class RaiderRenderer<T extends net.minecraft.world.entity.Mob> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
        private final ResourceLocation texture;
        private final float scale;
        public RaiderRenderer(EntityRendererProvider.Context context, String name, float scale) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.6F * scale);
            this.texture = MagicBoom.id("textures/entity/" + name + ".png");
            this.scale = scale;
        }
        @Override
        protected void scale(T entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(scale, scale, scale);
        }
        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }
    }
    /** The Shade: the zombie model in living shadow. */
    public static final class ShadeRenderer extends HumanoidMobRenderer<com.magicboom.entity.Shade, HumanoidModel<com.magicboom.entity.Shade>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/shade.png");
        private static final float SCALE = 1.0F;
        public ShadeRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.6F);
        }
        @Override
        protected void scale(com.magicboom.entity.Shade entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.Shade entity) {
            return TEXTURE;
        }
    }

    /** The Hollow Knight: the zombie model, taller, in black iron. */
    public static final class KnightRenderer extends HumanoidMobRenderer<com.magicboom.entity.HollowKnight, HumanoidModel<com.magicboom.entity.HollowKnight>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/hollow_knight.png");
        private static final float SCALE = 1.15F;
        public KnightRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.6F);
        }
        @Override
        protected void scale(com.magicboom.entity.HollowKnight entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.HollowKnight entity) {
            return TEXTURE;
        }
    }

    /** Tenebris: the zombie model, about twice a player's size, in white light. */
    public static final class TenebrisRenderer extends HumanoidMobRenderer<com.magicboom.entity.Tenebris, HumanoidModel<com.magicboom.entity.Tenebris>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/tenebris.png");
        private static final float SCALE = 1.7F;
        public TenebrisRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.9F);
        }
        @Override
        protected void scale(com.magicboom.entity.Tenebris entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.Tenebris entity) {
            return TEXTURE;
        }
    }

    /** The DreadEnemy: the zombie model in the dark of a forbidden day. */
    public static final class DreadRenderer extends HumanoidMobRenderer<com.magicboom.entity.DreadEnemy, HumanoidModel<com.magicboom.entity.DreadEnemy>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/dread_enemy.png");
        private static final float SCALE = 1.1F;
        public DreadRenderer(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.6F);
        }
        @Override
        protected void scale(com.magicboom.entity.DreadEnemy entity, PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(SCALE, SCALE, SCALE);
        }
        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.DreadEnemy entity) {
            return TEXTURE;
        }
    }

    /** A school master: the villager model in the school's robe. */
    public static final class Master extends MobRenderer<SchoolMasterEntity, VillagerModel<SchoolMasterEntity>> {
        public Master(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Sage<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(SchoolMasterEntity entity) {
            return MagicBoom.id("textures/entity/master_" + entity.school().getSerializedName() + ".png");
        }
    }
}
