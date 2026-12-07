package com.magicboom.client;

import com.magicboom.MagicBoom;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.IronGolemRenderer;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;

/** Vanilla renderers with the mod's skins (tools/animal_skins.py). */
public final class MagicCreatureRenderers {
    private MagicCreatureRenderers() {
    }

    private static ResourceLocation skin(String name) {
        return MagicBoom.id("textures/entity/" + name + ".png");
    }

    public static final class Golem extends IronGolemRenderer {
        public Golem(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(IronGolem entity) {
            return skin("magic_golem");
        }
    }

    public static final class Mooncalf extends CowRenderer {
        public Mooncalf(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(Cow entity) {
            return skin("mooncalf");
        }
    }

    public static final class EmberBoar extends PigRenderer {
        public EmberBoar(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(Pig entity) {
            return skin("ember_boar");
        }
    }

    public static final class Glimmerfowl extends ChickenRenderer {
        public Glimmerfowl(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(Chicken entity) {
            return skin("glimmerfowl");
        }
    }
}
