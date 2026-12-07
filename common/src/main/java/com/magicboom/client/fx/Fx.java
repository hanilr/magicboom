package com.magicboom.client.fx;

import com.magicboom.client.fx.FxStage.Sprite;
import com.magicboom.client.fx.FxStage.Tex;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * The building blocks the spell recipes are made of: fire, smoke, sparks, rock, frost, leaves,
 * light, shadow, runes, rings, beams, lightning, shields and the like.
 */
final class Fx {
    private Fx() {
    }

    static double rand(double from, double to) {
        return from + ThreadLocalRandom.current().nextDouble() * (to - from);
    }

    /** A particle count under the player's Particles video setting. */
    static int count(int wanted) {
        ParticleStatus status = Minecraft.getInstance().options.particles().get();
        double share = status == ParticleStatus.ALL ? 1.0 : status == ParticleStatus.DECREASED ? 0.5 : 0.2;
        return (int) Math.ceil(Math.min(wanted, 400) * share);
    }

    /** A point on the unit sphere. */
    static Vec3 dir() {
        double y = rand(-1, 1);
        double a = rand(0, Math.PI * 2);
        double r = Math.sqrt(1 - y * y);
        return new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
    }

    static Vec3 flat(double angle) {
        return new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
    }

    static Sprite sprite(Tex tex, Vec3 at) {
        Sprite sprite = new Sprite(tex, at);
        FxStage.add(sprite);
        return sprite;
    }

    static void later(int ticks, Runnable action) {
        FxStage.add(new FxStage.Emitter(ticks + 1, age -> {
            if (age == ticks) {
                action.run();
            }
        }));
    }

    static void repeat(int ticks, java.util.function.IntConsumer action) {
        FxStage.add(new FxStage.Emitter(ticks, action));
    }

    /** An entity's feet, remembered after it is gone. */
    static Supplier<Vec3> feet(Entity entity) {
        Vec3[] last = {entity.position()};
        return () -> {
            if (!entity.isRemoved()) {
                last[0] = entity.getPosition(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
            }
            return last[0];
        };
    }

    static Supplier<Vec3> middle(Entity entity) {
        Supplier<Vec3> feet = feet(entity);
        double half = entity.getBbHeight() * 0.55;
        return () -> feet.get().add(0, half, 0);
    }

    static Supplier<Vec3> head(Entity entity) {
        Supplier<Vec3> feet = feet(entity);
        double top = entity.getBbHeight() + 0.3;
        return () -> feet.get().add(0, top, 0);
    }

    static Supplier<Vec3> at(Vec3 point) {
        return () -> point;
    }

    // ---- Light ----

    static void flash(Vec3 at, int color, double size) {
        // "Hide Lightning Flashes" keeps every burst small.
        if (net.minecraft.client.Minecraft.getInstance().options.hideLightningFlash().get()) {
            size = Math.min(size, 0.5);
        }
        sprite(Tex.GLOW, at).color(color).size(size * 0.7, size * 1.8).life(11).alpha(0.9);
        sprite(Tex.STAR, at).color(FxStage.mix(color, 0xFFFFFF, 0.6F)).size(size * 0.6, size * 2.2).life(10).roll(rand(0, 6), 0.05);
    }

    static void motes(Vec3 at, int color, int amount, double spread, double rise) {
        for (int i = 0; i < count(amount); i++) {
            sprite(Tex.GLOW, at.add(dir().scale(rand(0, spread)))).color(0xFFFFFF, color).size(rand(0.08, 0.16), 0.02)
                    .motion(new Vec3(rand(-0.02, 0.02), rise * rand(0.4, 1.4), rand(-0.02, 0.02))).life((int) rand(14, 34));
        }
    }

    static void sparks(Vec3 at, int color, int amount, double speed, double gravity) {
        for (int i = 0; i < count(amount); i++) {
            sprite(Tex.SPARK, at).color(0xFFFFFF, color).size(0.06, 0.02).streak(rand(4, 9))
                    .motion(dir().scale(speed * rand(0.35, 1.2))).gravity(gravity).drag(0.9).bounce().life((int) rand(8, 22)).fadeIn(0.02);
        }
    }

    static void twinkles(Vec3 at, int color, int amount, double spread) {
        for (int i = 0; i < count(amount); i++) {
            sprite(Tex.STAR, at.add(dir().scale(rand(0, spread)))).color(color).size(0.02, rand(0.12, 0.3))
                    .life((int) rand(8, 16)).delay((int) rand(0, 12)).fadeIn(0.4);
        }
    }

    // ---- Fire and smoke ----

    static void fire(Vec3 at, int amount, double spread, Vec3 push) {
        for (int i = 0; i < count(amount); i++) {
            Tex tex = i % 2 == 0 ? Tex.FLAME_A : Tex.FLAME_B;
            sprite(tex, at.add(dir().scale(rand(0, spread)))).color(0xFFD27A, 0xB5200A).size(rand(0.18, 0.4), rand(0.04, 0.12))
                    .motion(push.scale(rand(0.5, 1.3)).add(dir().scale(0.04))).gravity(-0.006).roll(rand(-0.5, 0.5), rand(-0.06, 0.06))
                    .life((int) rand(9, 19)).drag(0.9);
        }
    }

    static void embers(Vec3 at, int amount, double spread) {
        for (int i = 0; i < count(amount); i++) {
            sprite(Tex.GLOW, at.add(dir().scale(rand(0, spread)))).color(0xFFB45A, 0xC22A00).size(rand(0.03, 0.07), 0.01)
                    .motion(new Vec3(rand(-0.07, 0.07), rand(0.02, 0.14), rand(-0.07, 0.07))).gravity(-0.001).drag(0.95)
                    .life((int) rand(20, 46));
        }
    }

    static void smoke(Vec3 at, int color, int amount, double spread, double size, int life) {
        for (int i = 0; i < count(amount); i++) {
            sprite(i % 2 == 0 ? Tex.SMOKE_A : Tex.SMOKE_B, at.add(dir().scale(rand(0, spread)))).color(color)
                    .size(size * rand(0.4, 0.8), size * rand(1.3, 2.2)).alpha(rand(0.3, 0.6)).roll(rand(0, 6), rand(-0.03, 0.03))
                    .motion(new Vec3(rand(-0.03, 0.03), rand(0.01, 0.06), rand(-0.03, 0.03))).life((int) rand(life * 0.7, life * 1.3));
        }
    }

    static void explosion(Vec3 at, double radius) {
        flash(at, 0xFFC27A, radius * 1.3);
        shockwave(at, 0xFFB060, radius * 1.4, 10);
        for (int i = 0; i < count((int) (radius * 16)); i++) {
            Vec3 d = dir();
            sprite(i % 2 == 0 ? Tex.FLAME_A : Tex.FLAME_B, at.add(d.scale(0.2))).color(0xFFE0A0, 0x9A1800)
                    .size(radius * 0.2, radius * 0.45).motion(d.scale(radius * rand(0.05, 0.13))).drag(0.84).roll(rand(0, 6), rand(-0.1, 0.1))
                    .life((int) rand(10, 20));
        }
        smoke(at, 0x35302C, (int) (radius * 10), radius * 0.5, radius * 0.35, 48);
        sparks(at, 0xFF8A20, (int) (radius * 14), radius * 0.2, 0.04);
        embers(at, (int) (radius * 12), radius * 0.6);
    }

    // ---- Earth, frost, nature ----

    static void rocks(Vec3 at, int color, int amount, double power) {
        for (int i = 0; i < count(amount); i++) {
            sprite(i % 2 == 0 ? Tex.ROCK_A : Tex.ROCK_B, at.add(rand(-0.4, 0.4), 0.1, rand(-0.4, 0.4))).color(color)
                    .size(rand(0.05, 0.17), 0.05).motion(new Vec3(rand(-1, 1) * power * 0.4, rand(0.4, 1.2) * power, rand(-1, 1) * power * 0.4))
                    .gravity(0.04).drag(0.98).roll(rand(0, 6), rand(-0.4, 0.4)).bounce().life((int) rand(18, 36)).fadeIn(0.02);
        }
    }

    static void dust(Vec3 at, int color, int amount, double spread) {
        smoke(at, color, amount, spread, 0.45, 34);
    }

    static void frost(Vec3 at, int amount, double spread, double speed) {
        for (int i = 0; i < count(amount); i++) {
            sprite(i % 3 == 0 ? Tex.CRYSTAL : Tex.SNOW, at.add(dir().scale(rand(0, spread)))).color(0xE8FAFF, 0x8FD0FF)
                    .size(rand(0.05, 0.14), 0.03).motion(dir().scale(speed * rand(0.3, 1.1))).gravity(0.006).drag(0.9)
                    .roll(rand(0, 6), rand(-0.25, 0.25)).life((int) rand(16, 34)).fadeIn(0.02);
        }
    }

    /** Crystals, thorns or stone teeth that burst out of the ground and stand a moment. */
    static void spikes(Vec3 centre, Tex tex, int color, int amount, double radius, double height, int life) {
        for (int i = 0; i < count(amount); i++) {
            Vec3 base = centre.add(flat(rand(0, Math.PI * 2)).scale(radius * Math.sqrt(rand(0.05, 1))));
            double tall = height * rand(0.5, 1.1);
            int wait = (int) rand(0, 5);
            double lean = rand(-0.35, 0.35);
            for (int part = 0; part < 4; part++) {
                sprite(tex, base.add(lean * part * tall * 0.12, tall * (0.1 + part * 0.22), 0)).color(color)
                        .size(tall * (0.34 - part * 0.06), tall * (0.34 - part * 0.06)).roll(lean * 0.6, 0).delay(wait + part)
                        .life(life).fadeIn(0.05);
            }
            sprite(Tex.SMOKE_A, base).color(0x6B5E4E).size(0.15, 0.5).alpha(0.4).delay(wait).life(18);
        }
    }

    static void leaves(Vec3 at, int color, int amount, double spread, double swirl) {
        for (int i = 0; i < count(amount); i++) {
            double angle = rand(0, Math.PI * 2);
            sprite(Tex.LEAF, at.add(flat(angle).scale(spread * rand(0.2, 1))).add(0, rand(-0.3, 1.2), 0))
                    .color(FxStage.mix(color, 0x20300A, (float) rand(0, 0.5))).size(rand(0.07, 0.14), 0.06)
                    .motion(flat(angle + Math.PI / 2).scale(swirl).add(0, rand(-0.02, 0.06), 0)).gravity(0.004).drag(0.96)
                    .roll(rand(0, 6), rand(-0.3, 0.3)).life((int) rand(24, 48));
        }
    }

    static void drops(Vec3 at, int color, int amount, double spread, double up) {
        for (int i = 0; i < count(amount); i++) {
            sprite(Tex.DROP, at.add(dir().scale(rand(0, spread)))).color(color).size(rand(0.04, 0.09), 0.03)
                    .motion(new Vec3(rand(-0.1, 0.1), rand(0, up), rand(-0.1, 0.1))).gravity(0.03).bounce().life((int) rand(14, 30));
        }
    }

    // ---- Circles and runes ----

    /** The casting circle under a point, turning while it lasts. */
    static void sigil(Vec3 feet, int color, double radius, int life) {
        sprite(Tex.SIGIL_A, feet.add(0, 0.06, 0)).ground().color(color).size(radius * 0.6, radius).roll(0, 0.05).life(life).alpha(0.85)
                .fadeIn(0.2);
        sprite(Tex.SIGIL_B, feet.add(0, 0.09, 0)).ground().color(color).size(radius * 0.3, radius * 0.62).roll(1, -0.09).life(life)
                .alpha(0.6).fadeIn(0.2);
        motes(feet.add(0, 0.2, 0), color, 14, radius * 0.7, 0.05);
    }

    /** A ring that races outward over the ground. */
    static void shockwave(Vec3 centre, int color, double radius, int life) {
        sprite(Tex.RING, centre.add(0, 0.12, 0)).ground().color(color).size(0.2, radius * 1.15).life(life).fadeIn(0.02);
        sprite(Tex.RING, centre.add(0, 0.3, 0)).ground().color(FxStage.mix(color, 0xFFFFFF, 0.5F)).size(0.1, radius * 0.8)
                .life(life).delay(2).alpha(0.6);
    }

    /** A ring that closes in on a point. */
    static void closing(Vec3 centre, int color, double radius, int life) {
        sprite(Tex.RING, centre).color(color).size(radius, 0.1).life(life).fadeIn(0.5);
    }

    static void glyphs(Vec3 at, int color, int amount, double spread, double rise) {
        Tex[] set = {Tex.RUNE_A, Tex.RUNE_B, Tex.RUNE_C};
        for (int i = 0; i < count(amount); i++) {
            sprite(set[i % 3], at.add(dir().scale(rand(0.2, spread)))).color(color).size(rand(0.09, 0.17), 0.06)
                    .motion(new Vec3(0, rise * rand(0.3, 1.3), 0)).life((int) rand(20, 40)).delay((int) rand(0, 10)).fadeIn(0.25);
        }
    }

    /** Things circling a creature: stars, runes, notes of sleep, chains of light. */
    static void orbit(Supplier<Vec3> centre, Tex tex, int color, int count, double radius, double size, int life, double speed) {
        repeat(Math.max(1, life), age -> {
            if (age % 2 != 0) {
                return;
            }
            for (int i = 0; i < count; i++) {
                double a = age * speed + Math.PI * 2 * i / count;
                sprite(tex, centre.get().add(Math.cos(a) * radius, Math.sin(age * 0.11 + i * 2) * 0.08, Math.sin(a) * radius))
                        .color(color).size(size, size * 0.7).life(7).fadeIn(0.2);
            }
        });
    }

    /** Strands that wind up around a creature. */
    static void helix(Supplier<Vec3> feet, int color, double radius, double height, int strands, int life) {
        repeat(life, age -> {
            double rise = (age % 20) / 20.0;
            for (int i = 0; i < strands; i++) {
                for (int step = 0; step < 2; step++) {
                    double h = rise + step * 0.025;
                    double a = h * 9 + Math.PI * 2 * i / strands;
                    sprite(Tex.GLOW, feet.get().add(Math.cos(a) * radius, h * height, Math.sin(a) * radius)).color(0xFFFFFF, color)
                            .size(0.13, 0.02).life(11).fadeIn(0.05);
                }
            }
        });
    }

    /** Matter or light drawn into a point. */
    static void implode(Supplier<Vec3> centre, Tex tex, int color, int amount, double radius, int life) {
        for (int i = 0; i < count(amount); i++) {
            Vec3 d = dir();
            int ticks = (int) rand(life * 0.6, life);
            sprite(tex, centre.get().add(d.scale(radius))).color(color).size(0.14, 0.03).motion(d.scale(-radius / ticks)).drag(1.0)
                    .life(ticks).fadeIn(0.3);
        }
    }

    // ---- Beams ----

    static void beam(Supplier<Vec3> from, Supplier<Vec3> to, int color, double width, int life) {
        FxStage.add(new FxStage.Ribbon(from, to, width, color, life, 0, 0, 0));
    }

    /** A living strand between two points that writhes: drains, binds and pulls. */
    static void tether(Supplier<Vec3> from, Supplier<Vec3> to, int color, double width, int life) {
        FxStage.add(new FxStage.Ribbon(from, to, width, color, life, 0, 0.22, 0));
        FxStage.add(new FxStage.Ribbon(from, to, width * 0.6, color, life, 0.12, 0.4, 7));
    }

    /** Motes that flow along a line from one end to the other. */
    static void stream(Supplier<Vec3> from, Supplier<Vec3> to, int color, int life) {
        repeat(life, age -> {
            for (int i = 0; i < count(2); i++) {
                Vec3 a = from.get().add(dir().scale(0.3));
                Vec3 step = to.get().subtract(a).scale(1.0 / 12);
                sprite(Tex.GLOW, a).color(0xFFFFFF, color).size(0.11, 0.03).motion(step).drag(1.0).life(12);
            }
        });
    }

    static void lightning(Supplier<Vec3> from, Supplier<Vec3> to, int color, double width, int life) {
        double length = from.get().distanceTo(to.get());
        long seed = ThreadLocalRandom.current().nextLong();
        FxStage.add(new FxStage.Ribbon(from, to, width, color, life, Math.min(1.1, length * 0.12), 0, seed));
        FxStage.add(new FxStage.Ribbon(from, to, width * 0.45, color, life, Math.min(2.0, length * 0.22), 0, seed + 99));
        // Branches that die in the air.
        for (int i = 0; i < 3; i++) {
            Vec3 knot = from.get().lerp(to.get(), rand(0.15, 0.85));
            Vec3 tip = knot.add(dir().scale(rand(0.5, 0.25 * length + 0.5)));
            FxStage.add(new FxStage.Ribbon(at(knot), at(tip), width * 0.3, color, Math.max(3, life - 3), 0.5, 0, seed + i));
        }
        flash(to.get(), color, 1.1);
        sparks(to.get(), color, 18, 0.35, 0.03);
    }

    static void shield(Supplier<Vec3> centre, int color, double radius, int life) {
        FxStage.add(new FxStage.Shell(centre, radius, color, life, false));
    }

    static void dome(Supplier<Vec3> centre, int color, double radius, int life) {
        FxStage.add(new FxStage.Shell(centre, radius, color, life, true));
    }

    static void pillar(Vec3 feet, int color, double height, double width, int life) {
        beam(at(feet), at(feet.add(0, height, 0)), color, width, life);
        sprite(Tex.GLOW, feet.add(0, 0.1, 0)).ground().color(color).size(width * 6, width * 12).life(life);
    }

    static void scorch(Vec3 at, double radius, int life) {
        sprite(Tex.SCORCH, at.add(0, 0.03, 0)).ground().color(0x120C08).size(radius * 0.8, radius).alpha(0.75).roll(rand(0, 6), 0).life(life);
        sprite(Tex.CRACK, at.add(0, 0.05, 0)).ground().color(0xFF7A20, 0x401000).size(radius * 0.7, radius * 0.9).roll(rand(0, 6), 0)
                .life(life * 2 / 3);
    }

    static void cracks(Vec3 at, int color, double radius, int life) {
        sprite(Tex.CRACK, at.add(0, 0.05, 0)).ground().color(color).size(radius * 0.3, radius).roll(rand(0, 6), 0).life(life);
    }

    static BlockPos pos(Vec3 at) {
        return BlockPos.containing(at);
    }
}
