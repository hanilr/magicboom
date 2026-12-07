package com.magicboom.client.fx;

import com.magicboom.client.fx.FxStage.Tex;
import com.magicboom.spell.FxHooks;
import net.minecraft.world.phys.Vec3;

import static com.magicboom.client.fx.Fx.*;

/**
 * Effects of things that stay in the world: projectiles in flight, portal ends and magic lights.
 */
public final class WorldFx {
    private WorldFx() {
    }

    public static void init() {
        FxHooks.projectile = SpellRecipes::trail;
        FxHooks.portal = portal -> {
            Vec3 middle = portal.position().add(0, portal.getBbHeight() / 2, 0);
            int tick = portal.tickCount;
            if (tick % 3 == 0) {
                sprite(Tex.SIGIL_A, middle).color(0x7A40E0).size(0.85, 0.85).roll(tick * 0.08, 0.08).life(5).alpha(0.8);
                sprite(Tex.SIGIL_B, middle).color(0x40C8E0).size(0.55, 0.55).roll(-tick * 0.13, -0.13).life(5).alpha(0.8);
                sprite(Tex.BLOT, middle).color(0x08021A).size(0.55, 0.55).life(5).alpha(0.8);
            }
            double angle = tick * 0.35;
            Vec3 rim = middle.add(Math.cos(angle) * 0.7, Math.sin(angle) * 1.0, rand(-0.1, 0.1));
            sprite(Tex.GLOW, rim).color(0xD0B0FF, 0x5020B0).size(0.14, 0.02).motion(middle.subtract(rim).scale(0.05)).life(14);
        };
        FxHooks.light = pos -> {
            // The block calls this now and then, not every tick, so each glow lasts a while.
            Vec3 middle = Vec3.atCenterOf(pos);
            sprite(Tex.GLOW, middle).color(0xFFE6A0).size(0.5, 0.62).life(40).alpha(0.7).fadeIn(0.5);
            sprite(Tex.STAR, middle).color(0xFFF6D0).size(0.2, 0.34).roll(rand(0, 6), 0.02).life(30).fadeIn(0.5);
            motes(middle, 0xFFE6A0, 2, 0.3, 0.012);
        };
    }
}
