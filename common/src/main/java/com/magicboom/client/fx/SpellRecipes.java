package com.magicboom.client.fx;

import com.magicboom.client.fx.FxStage.Tex;
import com.magicboom.network.SpellFxPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.magicboom.client.fx.Fx.*;

/**
 * How every spell looks: one recipe per spell id, put together from {@link Fx}. A spell without a
 * recipe fails the unit test, so a new spell cannot ship without its look.
 */
public final class SpellRecipes {
    // School colours.
    private static final int ARCANE = 0xA45CFF;
    private static final int FIRE = 0xFF7A1E;
    private static final int EARTH = 0x7CCB45;
    private static final int AIR = 0xBFE9FF;
    private static final int HOLY = 0xFFE08A;
    private static final int SHADOW = 0x8A2BE2;
    private static final int BLOOD = 0xD0102A;
    private static final int SOUL = 0x40E6D0;
    private static final int STONE = 0x8D8578;

    /** One effect being drawn. */
    private record Scene(SpellFxPayload data, Entity caster, List<Entity> targets) {
        Vec3 from() {
            return data.from();
        }

        Vec3 to() {
            return data.to();
        }

        double radius(double fallback) {
            return data.radius() > 0 ? data.radius() : fallback;
        }

        int lasting(int fallback) {
            return Math.min(data.duration() > 0 ? data.duration() : fallback, 1200);
        }

        Vec3 feet() {
            return caster != null ? caster.position() : from().add(0, -1.6, 0);
        }

        Supplier<Vec3> self() {
            return caster != null ? Fx.middle(caster) : at(from());
        }

        /** In front of the caster's hand. */
        Vec3 hand() {
            Vec3 look = to().subtract(from()).normalize();
            Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize();
            return from().add(look.scale(0.9)).add(side.scale(0.3)).add(0, -0.25, 0);
        }

        Vec3 look() {
            return to().subtract(from()).normalize();
        }

        /** The middle of what the spell landed on, or the aimed point. */
        Supplier<Vec3> target() {
            return targets.isEmpty() ? at(to()) : Fx.middle(targets.get(0));
        }

        Vec3 targetFeet() {
            return targets.isEmpty() ? to() : targets.get(0).position();
        }

        void eachTarget(Consumer<Entity> action) {
            targets.forEach(action);
        }
    }

    private static final Map<String, Consumer<Scene>> CAST = new HashMap<>();
    private static final Map<String, Consumer<Vec3>> IMPACT = new HashMap<>();
    private static final Map<String, Consumer<Vec3>> TRAIL = new HashMap<>();

    private SpellRecipes() {
    }

    /** The spells that have a look. */
    public static Set<String> spells() {
        return CAST.keySet();
    }

    /** Draws what the server reports. */
    public static void play(SpellFxPayload data) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        String id = data.spell().getPath();
        if (data.impact()) {
            // Looks without a recipe of their own (sentry shots, old saves) fly as a plain bolt.
            Consumer<Vec3> impact = IMPACT.getOrDefault(id, IMPACT.get("bolt"));
            if (impact != null) {
                impact.accept(data.from());
            }
            return;
        }
        Entity caster = minecraft.level.getEntity(data.caster());
        List<Entity> targets = new ArrayList<>();
        for (int entityId : data.targets()) {
            Entity target = minecraft.level.getEntity(entityId);
            if (target != null) {
                targets.add(target);
            }
        }
        Consumer<Scene> cast = CAST.get(id);
        if (cast != null) {
            cast.accept(new Scene(data, caster, targets));
        }
    }

    /** One tick of a flying projectile. */
    public static void trail(Entity projectile, String spell) {
        Consumer<Vec3> trail = TRAIL.getOrDefault(spell.substring(spell.indexOf(':') + 1), TRAIL.get("bolt"));
        Vec3 now = projectile.position();
        Vec3 step = projectile.getDeltaMovement();
        trail.accept(now);
        trail.accept(now.add(step.scale(0.5)));
    }

    private static void spell(String id, Consumer<Scene> cast) {
        CAST.put(id, cast);
    }

    /** A projectile: a muzzle flash in the colour, a head and wake in flight, and a landing. */
    private static void bolt(String id, int color, Consumer<Vec3> wake, Consumer<Vec3> landing) {
        spell(id, s -> {
            Vec3 hand = s.hand();
            flash(hand, color, 0.55);
            sparks(hand, color, 10, 0.18, 0.01);
            sprite(Tex.SIGIL_B, hand).color(color).size(0.15, 0.55).roll(0, 0.25).life(9);
        });
        TRAIL.put(id, at -> {
            sprite(Tex.GLOW, at).color(0xFFFFFF, color).size(0.45, 0.1).life(8).fadeIn(0.01);
            sprite(Tex.GLOW, at).color(color).size(0.85, 0.15).life(11).alpha(0.65).fadeIn(0.01);
            wake.accept(at);
        });
        IMPACT.put(id, at -> {
            flash(at, color, 1.0);
            closing(at, color, 0.2, 4);
            sprite(Tex.RING, at).color(color).size(0.2, 1.3).life(9);
            landing.accept(at);
        });
    }

    static {
        projectiles();
        arcane();
        ignis();
        terra();
        aer();
        lumen();
        umbra();
        forbidden();
    }

    private static void projectiles() {
        bolt("bolt", ARCANE, at -> motes(at, ARCANE, 2, 0.15, 0.0), at -> {
            sparks(at, ARCANE, 26, 0.3, 0.015);
            glyphs(at, ARCANE, 5, 0.6, 0.03);
        });
        bolt("bolt_arcane", 0xE070FF, at -> {
            if (rand(0, 1) < 0.35) {
                glyphs(at, 0xE070FF, 1, 0.3, 0.0);
            }
        }, at -> {
            sparks(at, 0xE070FF, 20, 0.25, 0.0);
            sprite(Tex.SIGIL_A, at).color(0xE070FF).size(0.2, 1.1).roll(0, 0.12).life(16);
            glyphs(at, 0xFFC0FF, 8, 0.9, 0.02);
        });
        bolt("bolt_fire", FIRE, at -> {
            fire(at, 2, 0.06, Vec3.ZERO);
            embers(at, 1, 0.1);
            smoke(at, 0x2E2622, 1, 0.05, 0.18, 18);
        }, at -> explosion(at, 1.1));
        bolt("bolt_frost", 0x8FD8FF, at -> frost(at, 2, 0.15, 0.02), at -> {
            frost(at, 34, 0.2, 0.22);
            smoke(at, 0xD8F2FF, 8, 0.3, 0.4, 26);
            spikes(at.add(0, -0.4, 0), Tex.SHARD, 0xBFEBFF, 5, 0.6, 0.7, 30);
        });
        bolt("bolt_light", HOLY, at -> twinkles(at, HOLY, 1, 0.2), at -> {
            sparks(at, HOLY, 24, 0.3, 0.0);
            twinkles(at, 0xFFFFFF, 14, 0.8);
            pillar(at.add(0, -1, 0), HOLY, 3.0, 0.09, 10);
        });
        bolt("bolt_lightning", 0x9AB8FF, at -> {
            if (rand(0, 1) < 0.6) {
                beam(at(at), at(at.add(dir().scale(0.5))), 0x9AB8FF, 0.025, 3);
            }
        }, at -> {
            for (int i = 0; i < 5; i++) {
                lightning(at(at), at(at.add(dir().scale(1.4))), 0x9AB8FF, 0.035, 7);
            }
        });
        bolt("bolt_shadow", SHADOW, at -> smoke(at, 0x120820, 2, 0.08, 0.22, 20), at -> {
            smoke(at, 0x0A0414, 18, 0.4, 0.5, 34);
            implode(at(at), Tex.GLOW, SHADOW, 22, 1.4, 12);
        });
        bolt("bolt_venom", 0x8CE63C, at -> drops(at, 0x6FBF28, 1, 0.1, 0.02), at -> {
            drops(at, 0x6FBF28, 30, 0.2, 0.3);
            smoke(at, 0x5C8A2A, 10, 0.4, 0.45, 40);
        });
        bolt("frost", AIR, at -> {
            frost(at, 3, 0.2, 0.01);
            smoke(at, 0xE6F8FF, 1, 0.05, 0.2, 14);
        }, at -> {
            frost(at, 50, 0.3, 0.2);
            smoke(at, 0xE6F8FF, 14, 0.5, 0.55, 34);
            spikes(at.add(0, -0.6, 0), Tex.SHARD, 0xCFF2FF, 9, 0.9, 1.1, 50);
            sprite(Tex.FLAKE, at.add(0, -0.55, 0)).ground().color(0x9FDCFF).size(0.2, 1.6).life(50);
        });
        bolt("ricochet", 0xFF62C8, at -> sprite(Tex.SPARK, at).color(0xFF62C8).size(0.04, 0.01).life(6), at -> {
            sparks(at, 0xFF62C8, 30, 0.4, 0.02);
            sprite(Tex.RING, at).color(0xFFFFFF).size(0.1, 1.0).life(6);
        });
        bolt("seeker", 0x50C8FF, at -> {
            motes(at, 0x50C8FF, 2, 0.1, 0.0);
            if (rand(0, 1) < 0.25) {
                sprite(Tex.SIGIL_B, at).color(0x50C8FF).size(0.16, 0.05).roll(0, 0.3).life(10);
            }
        }, at -> {
            closing(at, 0x50C8FF, 1.4, 8);
            sparks(at, 0x50C8FF, 22, 0.28, 0.01);
        });
        bolt("swarm", 0xC084FF, at -> {
            for (int i = 0; i < 2; i++) {
                sprite(Tex.GLOW, at.add(dir().scale(0.3))).color(0xFFFFFF, 0xC084FF).size(0.07, 0.02).motion(dir().scale(0.05)).life(8);
            }
        }, at -> {
            sparks(at, 0xC084FF, 12, 0.22, 0.01);
            motes(at, 0xC084FF, 10, 0.4, 0.02);
        });
        bolt("venom", EARTH, at -> {
            drops(at, 0x74C22E, 2, 0.12, 0.03);
            smoke(at, 0x6A9A32, 1, 0.05, 0.18, 16);
        }, at -> {
            drops(at, 0x74C22E, 44, 0.25, 0.35);
            smoke(at, 0x55802A, 16, 0.6, 0.6, 60);
            sprite(Tex.BLOT, at.add(0, -0.5, 0)).ground().color(0x3F6A18).size(0.3, 1.3).alpha(0.7).life(60);
        });
    }

    private static void arcane() {
        spell("beam", s -> {
            Vec3 hand = s.hand();
            beam(at(hand), at(s.to()), ARCANE, 0.11, 12);
            FxStage.add(new FxStage.Ribbon(at(hand), at(s.to()), 0.03, 0xE0B0FF, 12, 0, 0.35, 0));
            flash(hand, ARCANE, 0.8);
            flash(s.to(), ARCANE, 1.3);
            sparks(s.to(), ARCANE, 30, 0.35, 0.02);
            for (double d = 1.5; d < hand.distanceTo(s.to()); d += 2.5) {
                sprite(Tex.SIGIL_B, hand.add(s.look().scale(d))).color(ARCANE).size(0.15, 0.75).roll(0, 0.2).life(14)
                        .delay((int) (d / 4));
            }
        });
        // Not a spell: the mark that shows where blink will land.
        spell("blink_aim", s -> {
            Vec3 spot = s.to();
            sigil(spot, ARCANE, 0.7, 6);
            pillar(spot, ARCANE, 1.9, 0.05, 6);
        });
        spell("blink", s -> {
            Vec3 gone = s.feet();
            implode(at(gone.add(0, 1, 0)), Tex.GLOW, ARCANE, 36, 1.2, 10);
            pillar(gone, ARCANE, 2.4, 0.12, 10);
            smoke(gone.add(0, 1, 0), 0x3A2060, 10, 0.4, 0.4, 22);
            // The caster has already moved by the time the next frames run.
            later(3, () -> {
                Vec3 here = s.caster != null ? s.caster.position() : s.to();
                beam(at(gone.add(0, 1, 0)), at(here.add(0, 1, 0)), 0xC9A0FF, 0.05, 8);
                shockwave(here, ARCANE, 1.6, 12);
                sparks(here.add(0, 1, 0), 0xC9A0FF, 30, 0.25, 0.0);
            });
        });
        spell("confuse", s -> {
            tether(at(s.hand()), s.target(), 0xE860C0, 0.05, 10);
            s.eachTarget(t -> {
                orbit(head(t), Tex.STAR, 0xFFD060, 4, 0.55, 0.14, s.lasting(100), 0.22);
                orbit(head(t), Tex.RUNE_B, 0xE860C0, 2, 0.4, 0.11, s.lasting(100), -0.17);
            });
        });
        spell("disarm", s -> {
            beam(at(s.hand()), s.target(), 0xFF5050, 0.05, 8);
            Vec3 hit = s.target().get();
            flash(hit, 0xFF7060, 1.0);
            sparks(hit, 0xFFB060, 34, 0.4, 0.045);
            sprite(Tex.RING, hit).color(0xFF8070).size(0.2, 1.2).life(9);
        });
        spell("enchant", s -> {
            sigil(s.feet(), 0xB070FF, 1.5, 40);
            Supplier<Vec3> self = s.self();
            implode(self, Tex.RUNE_A, 0xD0A0FF, 24, 2.0, 22);
            later(20, () -> {
                flash(self.get(), 0xD0A0FF, 1.4);
                twinkles(self.get(), 0xFFFFFF, 20, 0.9);
            });
            orbit(self, Tex.RUNE_C, 0xB070FF, 5, 0.8, 0.13, 30, 0.2);
        });
        spell("mark", s -> {
            beam(at(s.hand()), s.target(), 0xFF3060, 0.02, 7);
            s.eachTarget(t -> {
                Supplier<Vec3> head = head(t);
                closing(head.get(), 0xFF3060, 1.5, 12);
                repeat(s.lasting(200), age -> {
                    if (age % 8 == 0) {
                        sprite(Tex.SIGIL_B, head.get().add(0, 0.25, 0)).color(0xFF3060).size(0.34, 0.3).roll(age * 0.05, 0.05).life(12);
                        sprite(Tex.SPARK, head.get().add(0, 0.7, 0)).color(0xFF6080).size(0.06, 0.04).motion(new Vec3(0, -0.04, 0))
                                .streak(3).life(10);
                    }
                });
            });
        });
        spell("mirror_ward", s -> {
            Supplier<Vec3> self = s.self();
            shield(self, 0xB48CFF, 1.35, s.lasting(80));
            orbit(self, Tex.SHARD, 0xE0D0FF, 5, 1.35, 0.2, s.lasting(80), 0.13);
            twinkles(self.get(), 0xFFFFFF, 14, 1.2);
        });
        spell("pocket", s -> {
            Vec3 mouth = s.hand().add(s.look().scale(0.5));
            repeat(24, age -> sprite(Tex.SIGIL_A, mouth).color(0x7040C0).size(0.55, 0.5).roll(age * 0.4, 0.4).life(3).alpha(0.7));
            implode(at(mouth), Tex.STAR, 0xC0A0FF, 26, 1.2, 18);
            smoke(mouth, 0x180830, 6, 0.1, 0.35, 24);
        });
        spell("polymorph", s -> s.eachTarget(t -> {
            Vec3 middle = middle(t).get();
            tether(at(s.hand()), at(middle), 0xFF80E0, 0.05, 8);
            implode(at(middle), Tex.GLOW, 0xFF80E0, 24, 1.2, 8);
            later(8, () -> {
                smoke(middle, 0xF0D8F8, 26, 0.5, 0.55, 28);
                twinkles(middle, 0xFFB0F0, 28, 1.0);
                flash(middle, 0xFF80E0, 1.4);
            });
        }));
        spell("portal", s -> {
            sigil(s.feet(), 0x6A30D0, 1.4, 30);
            sigil(s.to(), 0x30C0D0, 1.4, 30);
            beam(at(s.feet().add(0, 1, 0)), at(s.to().add(0, 1, 0)), 0x8060F0, 0.035, 16);
            pillar(s.to(), 0x30C0D0, 3.0, 0.1, 16);
        });
        spell("recall", s -> {
            Vec3 gone = s.feet();
            helix(at(gone), 0x70B0FF, 0.8, 2.6, 4, 16);
            pillar(gone, 0x70B0FF, 12.0, 0.18, 22);
            later(5, () -> {
                Vec3 here = s.caster != null ? s.caster.position() : gone;
                pillar(here, 0x70B0FF, 12.0, 0.18, 22);
                shockwave(here, 0x70B0FF, 2.2, 14);
                glyphs(here.add(0, 1, 0), 0xA0D0FF, 18, 1.2, 0.04);
            });
        });
        spell("repair", s -> {
            Vec3 hand = s.hand();
            repeat(22, age -> {
                if (age % 5 == 0) {
                    // Hammer blows of light.
                    sparks(hand, 0xFFC050, 14, 0.2, 0.035);
                    flash(hand, 0xFFD080, 0.4);
                }
            });
            orbit(at(hand), Tex.GLOW, 0xC0A0FF, 3, 0.35, 0.07, 22, 0.5);
        });
        spell("sentry", s -> {
            sigil(s.to(), 0x50E0FF, 1.2, 34);
            pillar(s.to(), 0x50E0FF, 4.0, 0.12, 14);
            implode(at(s.to().add(0, 1, 0)), Tex.SHARD, 0x90F0FF, 20, 1.6, 16);
        });
        spell("swap", s -> {
            Vec3 mine = s.feet().add(0, 1, 0);
            Vec3 theirs = s.target().get();
            FxStage.add(new FxStage.Ribbon(at(mine), at(theirs), 0.045, 0xFF70D0, 16, 0, 0.7, 0));
            FxStage.add(new FxStage.Ribbon(at(theirs), at(mine), 0.045, 0x70D0FF, 16, 0, 0.7, 0));
            for (Vec3 end : new Vec3[]{mine, theirs}) {
                implode(at(end), Tex.GLOW, 0xD0B0FF, 20, 1.1, 9);
                later(8, () -> {
                    flash(end, 0xD0B0FF, 1.2);
                    sprite(Tex.RING, end).color(0xD0B0FF).size(0.2, 1.5).life(10);
                });
            }
        });
        spell("unlock", s -> {
            tether(at(s.hand()), at(s.to()), HOLY, 0.025, 12);
            sprite(Tex.SIGIL_B, s.to().subtract(s.look().scale(0.1))).color(HOLY).size(0.15, 0.6).roll(0, 0.35).life(20);
            later(10, () -> {
                sparks(s.to(), HOLY, 18, 0.15, 0.025);
                flash(s.to(), HOLY, 0.7);
            });
        });
    }

    private static void ignis() {
        spell("fire_burst", s -> {
            Vec3 hand = s.hand();
            flash(hand, FIRE, 1.2);
            repeat(9, age -> {
                for (int i = 0; i < count(14); i++) {
                    Vec3 d = s.look().add(dir().scale(0.42)).normalize();
                    sprite(i % 2 == 0 ? Tex.FLAME_A : Tex.FLAME_B, hand).color(0xFFE8B0, 0xA81C00).size(0.1, rand(0.45, 0.9))
                            .motion(d.scale(rand(0.35, 0.75))).drag(0.88).gravity(-0.008).roll(rand(0, 6), rand(-0.12, 0.12))
                            .life((int) rand(11, 19));
                }
                embers(hand.add(s.look().scale(age * 0.5)), 5, 0.5);
                if (age % 3 == 0) {
                    smoke(hand.add(s.look().scale(1.5 + age * 0.4)), 0x2A2220, 4, 0.5, 0.5, 36);
                }
            });
        });
        spell("thunder", s -> {
            Vec3 ground = s.targetFeet();
            Vec3 sky = ground.add(rand(-3, 3), 22, rand(-3, 3));
            // Two strokes down the same channel, as real lightning flickers.
            for (int stroke = 0; stroke < 2; stroke++) {
                later(stroke * 4, () -> lightning(at(sky), at(ground), 0x9CB4FF, 0.16, 8));
            }
            flash(ground.add(0, 1, 0), 0xDCE6FF, 4.0);
            flash(sky, 0x6070C0, 5.0);
            shockwave(ground, 0xB8C8FF, 3.2, 12);
            scorch(ground, 1.6, 90);
            sparks(ground.add(0, 0.3, 0), 0xBFD0FF, 46, 0.55, 0.045);
            smoke(ground, 0x55555E, 14, 0.6, 0.6, 50);
        });
        spell("chain", s -> {
            Vec3 start = s.hand();
            Supplier<Vec3> previous = at(start);
            flash(start, 0x80A0FF, 0.8);
            int order = 0;
            for (Entity target : s.targets) {
                Supplier<Vec3> from = previous;
                Supplier<Vec3> to = Fx.middle(target);
                later(order++ * 3, () -> {
                    lightning(from, to, 0x86A8FF, 0.07, 9);
                    sprite(Tex.RING, to.get()).color(0x86A8FF).size(0.2, 1.1).life(9);
                });
                previous = to;
            }
        });
        spell("nova", s -> {
            Vec3 feet = s.feet();
            double radius = s.radius(6);
            flash(feet.add(0, 1, 0), 0xFFB050, 3.0);
            shockwave(feet, FIRE, radius, 14);
            scorch(feet, radius * 0.45, 70);
            for (int i = 0; i < count((int) (radius * 22)); i++) {
                Vec3 out = flat(rand(0, Math.PI * 2));
                sprite(i % 2 == 0 ? Tex.FLAME_A : Tex.FLAME_B, feet.add(out.scale(0.6)).add(0, rand(0.1, 0.8), 0))
                        .color(0xFFE0A0, 0xA01800).size(0.3, rand(0.5, 0.9)).motion(out.scale(radius / 11.0 * rand(0.8, 1.1)))
                        .drag(0.9).gravity(-0.006).roll(rand(-0.4, 0.4), rand(-0.08, 0.08)).life((int) rand(13, 21));
            }
            embers(feet.add(0, 0.5, 0), 60, radius * 0.6);
            smoke(feet, 0x2C2420, 22, radius * 0.7, 0.7, 54);
        });
        spell("meteor", s -> {
            Vec3 ground = s.to();
            double radius = s.radius(3);
            // From beyond the target, toward the caster, so the fall is always in view.
            Vec3 ahead = ground.subtract(s.from()).multiply(1, 0, 1).normalize();
            Vec3 sky = ground.add(ahead.x * 9, 20, ahead.z * 9);
            int fall = com.magicboom.spell.effect.MeteorEffect.FALL_TICKS;
            Vec3 step = ground.subtract(sky).scale(1.0 / fall);
            sigil(ground, 0xFF4010, radius, fall + 4);
            sprite(Tex.ROCK_A, sky).color(0x6A3A28).size(1.1, 1.1).motion(step).drag(1.0).roll(0, 0.3).life(fall).fadeIn(0.05);
            repeat(fall, age -> {
                Vec3 now = sky.add(step.scale(age));
                sprite(Tex.GLOW, now).color(0xFF9A30).size(2.4, 1.0).motion(step.scale(0.5)).life(5);
                fire(now, 18, 0.7, step.scale(0.15));
                smoke(now, 0x2A201C, 5, 0.6, 0.8, 40);
                embers(now, 5, 0.8);
            });
            later(fall, () -> {
                explosion(ground.add(0, 0.6, 0), radius * 1.1);
                scorch(ground, radius * 0.9, 160);
                rocks(ground, 0x4A3A30, 40, 0.55);
                pillar(ground, 0xFF8020, radius * 2.0, radius * 0.12, 12);
            });
        });
    }

    private static void terra() {
        spell("shatter", s -> {
            Vec3 hit = s.target().get();
            beam(at(s.hand()), at(hit), 0xC8B890, 0.035, 6);
            flash(hit, 0xFFE0B0, 0.9);
            cracks(s.targetFeet(), 0xE0C080, 1.3, 30);
            rocks(hit, STONE, 24, 0.35);
            sparks(hit, 0xFFD890, 20, 0.4, 0.04);
            dust(hit, 0x9A8C74, 10, 0.5);
        });
        spell("quake", s -> {
            Vec3 feet = s.feet();
            double radius = s.radius(8);
            shockwave(feet, 0xC8A060, radius, 18);
            cracks(feet, 0xE09040, radius * 0.7, 60);
            for (int wave = 1; wave <= 4; wave++) {
                double reach = radius * wave / 4.0;
                later(wave * 3, () -> {
                    for (int i = 0; i < count((int) (reach * 5)); i++) {
                        Vec3 spot = feet.add(flat(rand(0, Math.PI * 2)).scale(reach));
                        rocks(spot, 0x6E6152, 2, 0.3);
                        dust(spot, 0x8C7A60, 1, 0.3);
                    }
                    spikes(feet, Tex.CRYSTAL, 0x7A6A58, (int) reach, reach, 0.9, 30);
                });
            }
        });
        spell("barrier", s -> {
            Vec3 centre = s.to();
            Vec3 side = s.look().cross(new Vec3(0, 1, 0)).normalize();
            sigil(s.feet(), EARTH, 1.0, 20);
            for (int i = -3; i <= 3; i++) {
                Vec3 base = centre.add(side.scale(i * 0.55));
                rocks(base, 0x7A7064, 5, 0.25);
                dust(base, 0x8A7C66, 3, 0.3);
                pillar(base.add(0, -0.2, 0), 0x9ADF70, 3.0, 0.05, 18);
            }
            shockwave(centre, EARTH, 2.5, 12);
        });
        spell("thorns", s -> {
            Supplier<Vec3> self = s.self();
            int life = s.lasting(200);
            spikes(s.feet(), Tex.SHARD, 0x6FA040, 14, 1.2, 0.9, 40);
            leaves(self.get(), EARTH, 30, 1.2, 0.1);
            orbit(self, Tex.SHARD, 0x9FD060, 6, 0.75, 0.13, life, 0.09);
            repeat(life, age -> {
                if (age % 14 == 0) {
                    leaves(self.get(), EARTH, 2, 0.9, 0.06);
                }
            });
        });
        spell("lance", s -> {
            Vec3 hand = s.hand();
            beam(at(hand), at(s.to()), 0xB8FF70, 0.09, 11);
            for (double d = 0.5; d < hand.distanceTo(s.to()); d += 0.8) {
                Vec3 point = hand.add(s.look().scale(d));
                sprite(Tex.SHARD, point.add(dir().scale(0.2))).color(0xD0FFA0).size(0.2, 0.05).motion(s.look().scale(0.18)).streak(3.5)
                        .delay((int) (d / 5)).life(14);
            }
            rocks(s.to(), STONE, 16, 0.3);
            flash(s.to(), 0xC0FF80, 1.1);
        });
        spell("crush", s -> s.eachTarget(t -> {
            Vec3 feet = t.position();
            Vec3 middle = middle(t).get();
            // Two slabs of stone slam together over the creature.
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < count(22); i++) {
                    Vec3 from = middle.add(side * 1.8, rand(-0.7, 0.9), rand(-0.7, 0.7));
                    sprite(i % 2 == 0 ? Tex.ROCK_A : Tex.ROCK_B, from).color(0x77695A).size(0.2, 0.2).motion(new Vec3(-side * 0.28, 0, 0))
                            .drag(1.0).life(7).fadeIn(0.05);
                }
            }
            later(6, () -> {
                flash(middle, 0xE0B070, 1.2);
                rocks(middle, STONE, 26, 0.3);
                dust(middle, 0x8C7A60, 14, 0.7);
                shockwave(feet, 0xC8A060, 2.0, 10);
                cracks(feet, 0xE09040, 1.4, 50);
            });
        }));
        spell("petrify", s -> {
            tether(at(s.hand()), s.target(), 0xB8B0A0, 0.05, 10);
            s.eachTarget(t -> {
                Supplier<Vec3> feet = feet(t);
                spikes(t.position(), Tex.CRYSTAL, 0x8A857C, 10, t.getBbWidth() * 0.8, t.getBbHeight() * 0.7, s.lasting(100));
                repeat(s.lasting(100), age -> {
                    if (age % 3 == 0) {
                        double h = rand(0, t.getBbHeight());
                        sprite(Tex.ROCK_B, feet.get().add(flat(rand(0, 6.3)).scale(t.getBbWidth() * 0.55)).add(0, h, 0))
                                .color(0xA09A90).size(0.09, 0.07).life(14);
                    }
                });
            });
        });
        spell("familiar", s -> summon(s.to(), EARTH, 0x7A9A50));
    }

    private static void summon(Vec3 ground, int light, int matter) {
        sigil(ground, light, 1.3, 36);
        pillar(ground, light, 4.0, 0.14, 18);
        later(8, () -> {
            smoke(ground.add(0, 0.6, 0), matter, 20, 0.6, 0.6, 30);
            twinkles(ground.add(0, 0.8, 0), light, 20, 1.0);
            shockwave(ground, light, 1.8, 12);
        });
    }

    private static void aer() {
        spell("force_push", s -> {
            Vec3 hand = s.hand();
            for (int ring = 0; ring < 4; ring++) {
                sprite(Tex.RIM, hand).color(0xEAF6FF).size(0.2, 1.5 + ring * 0.5).motion(s.look().scale(0.55)).drag(0.92)
                        .alpha(0.55).delay(ring * 2).life(12);
            }
            for (int i = 0; i < count(50); i++) {
                Vec3 d = s.look().add(dir().scale(0.45)).normalize();
                sprite(Tex.SPARK, hand).color(AIR).size(0.025, 0.01).streak(12).motion(d.scale(rand(0.5, 1.0))).drag(0.9)
                        .life((int) rand(8, 14));
            }
            smoke(hand.add(s.look().scale(2)), 0xDDEAF2, 10, 0.8, 0.5, 18);
        });
        spell("dash", s -> {
            Supplier<Vec3> self = s.self();
            shockwave(s.feet(), AIR, 1.8, 10);
            dust(s.feet(), 0xC8CCD0, 8, 0.4);
            repeat(12, age -> {
                for (int i = 0; i < count(6); i++) {
                    sprite(Tex.SPARK, self.get().add(dir().scale(0.7))).color(AIR).size(0.025, 0.01).streak(16)
                            .motion(s.look().scale(-0.4)).life(8);
                }
            });
        });
        spell("feather", s -> {
            Supplier<Vec3> self = s.self();
            helix(feet(s.caster != null ? s.caster : Minecraft.getInstance().player), 0xE8F8FF, 0.7, 1.9, 2, 24);
            repeat(Math.min(s.lasting(200), 600), age -> {
                if (age % 6 == 0) {
                    sprite(Tex.LEAF, self.get().add(rand(-0.8, 0.8), rand(0.2, 1.2), rand(-0.8, 0.8))).color(0xFFFFFF).size(0.11, 0.09)
                            .motion(new Vec3(rand(-0.02, 0.02), -0.025, rand(-0.02, 0.02))).roll(rand(0, 6), 0.07).life(34);
                }
            });
        });
        spell("glide", s -> {
            if (s.caster == null) {
                return;
            }
            Entity rider = s.caster;
            Supplier<Vec3> self = s.self();
            shockwave(s.feet(), AIR, 2.0, 12);
            repeat(200, age -> {
                Vec3 motion = rider.getDeltaMovement();
                if (motion.lengthSqr() > 0.02) {
                    for (int side = -1; side <= 1; side += 2) {
                        Vec3 wing = motion.normalize().cross(new Vec3(0, 1, 0)).scale(side * 0.8);
                        sprite(Tex.GLOW, self.get().add(wing)).color(0xFFFFFF, AIR).size(0.12, 0.02).life(14).alpha(0.7);
                    }
                }
            });
        });
        spell("levitate", s -> {
            Entity lifted = s.targets.isEmpty() ? s.caster : s.targets.get(0);
            if (lifted == null) {
                return;
            }
            Supplier<Vec3> feet = feet(lifted);
            sigil(lifted.position(), AIR, 1.1, 30);
            helix(feet, AIR, lifted.getBbWidth() * 0.9, lifted.getBbHeight(), 3, s.lasting(80));
            rocks(lifted.position(), 0x8A8478, 10, 0.12);
        });
        spell("telekinesis", s -> {
            Supplier<Vec3> hand = at(s.hand());
            s.eachTarget(t -> {
                tether(Fx.middle(t), hand, 0xA0D8FF, 0.035, 14);
                stream(Fx.middle(t), hand, 0xA0D8FF, 12);
            });
            closing(s.hand().add(s.look()), AIR, 2.0, 12);
        });
        spell("water_walk", s -> {
            Supplier<Vec3> feet = feet(s.caster != null ? s.caster : Minecraft.getInstance().player);
            int life = s.lasting(300);
            shockwave(s.feet(), 0x60B8FF, 1.8, 16);
            drops(s.feet().add(0, 0.3, 0), 0x78C0F0, 24, 0.5, 0.22);
            repeat(life, age -> {
                if (age % 7 == 0) {
                    sprite(Tex.RING, feet.get().add(0, 0.05, 0)).ground().color(0x50A8F0).size(0.2, 0.8).alpha(0.5).life(18);
                }
            });
        });
        spell("whirlwind", s -> {
            Vec3 feet = s.feet();
            double radius = s.radius(4);
            repeat(34, age -> {
                for (int i = 0; i < count(22); i++) {
                    double h = rand(0, 4.0);
                    double r = radius * (0.25 + h / 5.5);
                    double a = age * 0.6 + rand(0, 6.3);
                    var wisp = sprite(i % 3 == 0 ? Tex.SPARK : Tex.SMOKE_B, feet.add(Math.cos(a) * r, h, Math.sin(a) * r))
                            .color(i % 3 == 0 ? 0xE8FAFF : 0xB8C4CC).size(i % 3 == 0 ? 0.03 : 0.16, i % 3 == 0 ? 0.01 : 0.3)
                            .alpha(i % 3 == 0 ? 1.0 : 0.2).motion(flat(a + Math.PI / 2).scale(r * 0.35).add(0, 0.09, 0)).life(9);
                    // Only the sparks are drawn out: stretched smoke covers the whole screen.
                    if (i % 3 == 0) {
                        wisp.streak(9);
                    }
                }
                if (age % 3 == 0) {
                    leaves(feet, 0x7A9A40, 3, radius * 0.7, 0.35);
                    dust(feet, 0xA89C84, 2, radius * 0.5);
                }
            });
            shockwave(feet, AIR, radius, 16);
        });
    }

    private static void lumen() {
        spell("light", s -> {
            tether(at(s.hand()), at(s.to()), HOLY, 0.02, 9);
            later(5, () -> {
                flash(s.to(), HOLY, 1.2);
                twinkles(s.to(), 0xFFF8D0, 16, 0.7);
            });
        });
        spell("mend", s -> {
            Supplier<Vec3> feet = feet(s.caster != null ? s.caster : Minecraft.getInstance().player);
            sigil(s.feet(), 0x80FF90, 1.2, 30);
            helix(feet, 0x80FF90, 0.65, 2.1, 3, 24);
            motes(s.feet().add(0, 0.8, 0), 0xC0FFB0, 34, 0.7, 0.07);
            twinkles(s.feet().add(0, 1.2, 0), HOLY, 14, 0.8);
        });
        spell("ward", s -> {
            Supplier<Vec3> self = s.self();
            shield(self, HOLY, 1.25, s.lasting(160));
            sigil(s.feet(), HOLY, 1.4, 26);
            orbit(self, Tex.RUNE_A, HOLY, 3, 1.25, 0.12, s.lasting(160), 0.07);
        });
        spell("aegis", s -> {
            Supplier<Vec3> self = s.self();
            shield(self, 0xFFF0B0, 1.5, s.lasting(200));
            shield(self, 0x90C8FF, 1.35, s.lasting(200));
            sigil(s.feet(), HOLY, 2.0, 40);
            pillar(s.feet(), HOLY, 6.0, 0.14, 20);
            orbit(self, Tex.STAR, 0xFFFFFF, 6, 1.5, 0.16, s.lasting(200), 0.06);
        });
        spell("cleanse", s -> {
            Vec3 feet = s.feet();
            pillar(feet, 0xE0FFFF, 5.0, 0.2, 16);
            shockwave(feet, 0xC0F8FF, 2.4, 14);
            motes(feet.add(0, 0.5, 0), 0xE0FFFF, 40, 0.8, 0.11);
            drops(feet.add(0, 1.4, 0), 0x303028, 14, 0.6, 0.18);
        });
        spell("dispel", s -> s.eachTarget(t -> {
            Vec3 middle = middle(t).get();
            beam(at(s.hand()), at(middle), 0xF8F8FF, 0.04, 8);
            closing(middle, 0xF8F8FF, 2.2, 10);
            later(8, () -> {
                sparks(middle, 0xE0E8FF, 30, 0.35, 0.0);
                glyphs(middle, 0x9090C0, 12, 1.0, -0.03);
            });
        }));
        spell("night_eye", s -> {
            Supplier<Vec3> head = at(s.from().add(s.look().scale(0.8)));
            closing(head.get(), 0xFFE060, 0.9, 14);
            sprite(Tex.STAR, head.get()).color(0xFFF0A0).size(0.1, 0.55).life(16);
            twinkles(s.from(), HOLY, 18, 1.2);
        });
        spell("reflect", s -> {
            Supplier<Vec3> self = s.self();
            shield(self, 0xE8F4FF, 1.2, s.lasting(80));
            orbit(self, Tex.CRYSTAL, 0xFFFFFF, 6, 1.2, 0.17, s.lasting(80), -0.15);
            flash(self.get(), 0xFFFFFF, 1.5);
        });
        spell("reveal", s -> {
            Vec3 feet = s.feet();
            double radius = s.radius(16);
            shockwave(feet, HOLY, radius, 26);
            later(6, () -> shockwave(feet, 0xFFFFFF, radius, 26));
            s.eachTarget(t -> {
                sprite(Tex.STAR, head(t).get()).color(HOLY).size(0.2, 0.7).life(30).delay(8);
                pillar(t.position(), HOLY, 4.0, 0.05, 40);
            });
        });
        spell("sanctuary", s -> {
            Vec3 feet = s.feet();
            double radius = s.radius(6);
            int life = s.lasting(200);
            dome(at(feet), HOLY, radius, life);
            sprite(Tex.SIGIL_A, feet.add(0, 0.07, 0)).ground().color(HOLY).size(radius, radius).roll(0, 0.008).life(life).alpha(0.7);
            repeat(life, age -> motes(feet.add(flat(rand(0, 6.3)).scale(rand(0, radius))), HOLY, 2, 0.2, 0.05));
        });
        spell("last_stand", s -> {
            Supplier<Vec3> self = s.self();
            pillar(s.feet(), 0xFFD060, 8.0, 0.25, 26);
            sigil(s.feet(), 0xFFB030, 1.8, 40);
            // Wings of light.
            for (int side = -1; side <= 1; side += 2) {
                Vec3 span = s.look().cross(new Vec3(0, 1, 0)).normalize().scale(side);
                for (int feather = 0; feather < 7; feather++) {
                    beam(at(self.get().add(0, 0.3, 0)), at(self.get().add(span.scale(1.1 + feather * 0.2)).add(0, 1.4 - feather * 0.3, 0)),
                            0xFFE0A0, 0.04, 30);
                }
            }
            orbit(self, Tex.GLOW, 0xFFD060, 2, 0.7, 0.09, s.lasting(1200), 0.12);
        });
    }

    private static void umbra() {
        spell("bind", s -> s.eachTarget(t -> {
            Supplier<Vec3> feet = feet(t);
            tether(at(s.hand()), Fx.middle(t), SHADOW, 0.04, 10);
            sigil(t.position(), SHADOW, 1.2, s.lasting(60));
            for (int i = 0; i < 4; i++) {
                Vec3 anchor = t.position().add(flat(i * Math.PI / 2 + 0.4).scale(1.1));
                FxStage.add(new FxStage.Ribbon(at(anchor), Fx.middle(t), 0.04, SHADOW, s.lasting(60), 0, 0.12, i));
            }
            orbit(Fx.middle(t), Tex.RUNE_B, 0xC070FF, 4, t.getBbWidth() * 0.8, 0.1, s.lasting(60), 0.12);
        }));
        spell("veil", s -> {
            Supplier<Vec3> self = s.self();
            smoke(self.get(), 0x100818, 34, 0.8, 0.6, 40);
            implode(self, Tex.GLOW, 0x5A2090, 20, 1.5, 14);
            repeat(s.lasting(200), age -> {
                if (age % 8 == 0) {
                    smoke(self.get().add(0, -0.8, 0), 0x140A20, 1, 0.3, 0.25, 22);
                }
            });
        });
        spell("silence", s -> {
            beam(at(s.hand()), s.target(), 0x606080, 0.04, 8);
            s.eachTarget(t -> {
                Supplier<Vec3> mouth = Fx.middle(t);
                closing(head(t).get(), 0x8080B0, 1.2, 10);
                orbit(mouth, Tex.GLYPH_A, 0x15101F, 6, t.getBbWidth() * 0.75, 0.13, s.lasting(100), 0.1);
                orbit(mouth, Tex.GLOW, 0x7060A0, 3, t.getBbWidth() * 0.75, 0.09, s.lasting(100), 0.1);
            });
        });
        spell("fear", s -> {
            Vec3 feet = s.feet();
            double radius = s.radius(10);
            shockwave(feet, 0x7010A0, radius, 18);
            smoke(feet, 0x0C0414, 40, radius * 0.4, 0.8, 44);
            s.eachTarget(t -> {
                sprite(Tex.GLYPH_B, head(t).get()).color(0x200828).size(0.2, 0.5).life(36);
                repeat(60, age -> {
                    if (age % 5 == 0) {
                        smoke(head(t).get(), 0x2A1040, 1, 0.2, 0.2, 18);
                    }
                });
            });
        });
        spell("sleep", s -> {
            tether(at(s.hand()), s.target(), 0x6070E0, 0.03, 10);
            s.eachTarget(t -> {
                Supplier<Vec3> head = head(t);
                repeat(s.lasting(120), age -> {
                    if (age % 11 == 0) {
                        sprite(Tex.RUNE_C, head.get()).color(0xA0B0FF).size(0.08, 0.22).motion(new Vec3(0.012, 0.025, 0)).life(32);
                        sprite(Tex.GLOW, head.get().add(dir().scale(0.4))).color(0x6070E0).size(0.05, 0.02).life(24);
                    }
                });
                orbit(head, Tex.GLOW, 0x7080F0, 3, 0.45, 0.08, s.lasting(120), 0.05);
            });
        });
        spell("blind", s -> {
            tether(at(s.hand()), s.target(), 0x201030, 0.05, 9);
            s.eachTarget(t -> {
                Supplier<Vec3> head = Fx.head(t);
                repeat(s.lasting(100), age -> {
                    if (age % 3 == 0) {
                        smoke(head.get().add(0, -0.55, 0), 0x05020A, 1, 0.2, 0.3, 14);
                    }
                });
            });
        });
        spell("siphon", s -> s.eachTarget(t -> {
            tether(Fx.middle(t), s.self(), 0x3090FF, 0.045, 24);
            stream(Fx.middle(t), s.self(), 0x50B0FF, 22);
            implode(Fx.middle(t), Tex.GLOW, 0x3090FF, 14, 1.0, 10);
        }));
        spell("spectral_wolf", s -> {
            summon(s.to(), SOUL, 0x1A4A48);
            later(8, () -> {
                // Two eyes open in the mist before the wolf is seen.
                Vec3 side = s.look().cross(new Vec3(0, 1, 0)).normalize().scale(0.16);
                for (Vec3 eye : new Vec3[]{s.to().add(side).add(0, 0.8, 0), s.to().subtract(side).add(0, 0.8, 0)}) {
                    sprite(Tex.STAR, eye).color(SOUL).size(0.14, 0.2).life(24);
                }
            });
        });
    }

    private static void forbidden() {
        spell("soul_drain", s -> s.eachTarget(t -> {
            tether(Fx.middle(t), s.self(), BLOOD, 0.07, 26);
            stream(Fx.middle(t), s.self(), 0xFF4060, 24);
            drops(middle(t).get(), 0x7A0010, 18, 0.3, 0.2);
            skulls(middle(t).get(), 0x300008, 4);
        }));
        spell("raise_dead", s -> grave(s, SOUL));
        spell("demon", s -> {
            Vec3 ground = s.to();
            sigil(ground, 0xFF1818, 2.2, 50);
            cracks(ground, 0xFF3010, 2.4, 60);
            pillar(ground, 0xC00000, 7.0, 0.3, 28);
            repeat(26, age -> {
                fire(ground, 8, 1.2, new Vec3(0, 0.18, 0));
                smoke(ground, 0x180404, 2, 1.0, 0.7, 36);
            });
            later(20, () -> explosion(ground.add(0, 0.6, 0), 1.8));
        });
        spell("curse", s -> {
            double radius = s.radius(6);
            sigil(s.feet(), 0x8010A0, radius, 50);
            smoke(s.feet(), 0x1A0428, 30, radius * 0.7, 0.6, 50);
            s.eachTarget(t -> {
                orbit(head(t), Tex.RUNE_A, 0xB020E0, 3, 0.5, 0.13, s.lasting(200), -0.1);
                skulls(head(t).get(), 0x200830, 1);
            });
        });
        spell("dominate", s -> s.eachTarget(t -> {
            tether(s.self(), Fx.head(t), 0xE020C0, 0.04, 30);
            closing(head(t).get(), 0xE020C0, 1.8, 14);
            // A crown of will over the thrall.
            orbit(head(t), Tex.SHARD, 0xFF40D0, 6, 0.35, 0.13, s.lasting(300), 0.08);
        }));
        spell("plague", s -> {
            Vec3 feet = s.feet();
            double radius = s.radius(8);
            shockwave(feet, 0x80A020, radius, 24);
            repeat(40, age -> {
                for (int i = 0; i < count(5); i++) {
                    Vec3 spot = feet.add(flat(rand(0, 6.3)).scale(rand(0, radius))).add(0, rand(0.1, 1.6), 0);
                    smoke(spot, 0x4E5A18, 1, 0.2, 0.55, 40);
                    // Flies in the miasma.
                    sprite(Tex.BLOT, spot).color(0x101400).size(0.04, 0.03).motion(dir().scale(0.09)).drag(1.0).life(16);
                }
            });
            s.eachTarget(t -> drops(head(t).get(), 0x6A7A10, 14, 0.3, 0.12));
        });
        spell("blood_pact", s -> {
            Supplier<Vec3> self = s.self();
            sigil(s.feet(), BLOOD, 1.6, 40);
            drops(self.get(), 0x90000C, 40, 0.5, 0.3);
            helix(feet(s.caster != null ? s.caster : Minecraft.getInstance().player), BLOOD, 0.75, 2.2, 3, 30);
            later(16, () -> flash(self.get(), BLOOD, 1.8));
        });
        spell("oblivion", s -> s.eachTarget(t -> {
            Vec3 middle = middle(t).get();
            beam(at(s.hand()), at(middle), 0x5000A0, 0.08, 10);
            // The world folds into a black point, then it is gone.
            repeat(14, age -> sprite(Tex.BLOT, middle).color(0x000000).size(0.2 + age * 0.09, 0.2 + age * 0.09).life(2));
            implode(at(middle), Tex.SPARK, 0xB060FF, 50, 3.0, 14);
            later(14, () -> {
                flash(middle, 0xB060FF, 2.6);
                sprite(Tex.RING, middle).color(0xD0A0FF).size(0.2, 3.5).life(12);
                smoke(middle, 0x000000, 22, 0.5, 0.7, 36);
            });
        }));
        spell("soul_steal", s -> s.eachTarget(t -> {
            skulls(middle(t).get(), 0x103830, 3);
            // The soul is pulled out of the body into the caster.
            Vec3 from = middle(t).get();
            Supplier<Vec3> self = s.self();
            repeat(18, age -> {
                Vec3 now = from.lerp(self.get(), age / 18.0).add(0, Math.sin(age / 18.0 * Math.PI) * 1.2, 0);
                sprite(Tex.GLOW, now).color(0xD0FFF8, SOUL).size(0.5, 0.1).life(10);
                smoke(now, 0x60D0C0, 1, 0.1, 0.2, 14);
            });
            tether(at(from), self, SOUL, 0.03, 18);
        }));
        spell("nightmare", s -> s.eachTarget(t -> {
            tether(at(s.hand()), Fx.head(t), 0x500050, 0.05, 10);
            Supplier<Vec3> head = Fx.head(t);
            repeat(s.lasting(160), age -> {
                if (age % 6 == 0) {
                    smoke(head.get(), 0x14001C, 1, 0.4, 0.35, 22);
                }
                if (age % 17 == 0) {
                    // Watching eyes.
                    Vec3 spot = head.get().add(dir().scale(0.8));
                    sprite(Tex.GLOW, spot.add(0.09, 0, 0)).color(0xFF2020).size(0.05, 0.05).life(14);
                    sprite(Tex.GLOW, spot.add(-0.09, 0, 0)).color(0xFF2020).size(0.05, 0.05).life(14);
                }
            });
        }));
        spell("withering", s -> s.eachTarget(t -> {
            tether(at(s.hand()), Fx.middle(t), 0x3A3040, 0.06, 12);
            Supplier<Vec3> middle = Fx.middle(t);
            smoke(middle.get(), 0x080608, 20, 0.5, 0.5, 40);
            repeat(Math.min(s.lasting(200), 600), age -> {
                if (age % 4 == 0) {
                    sprite(Tex.ROCK_B, middle.get().add(dir().scale(0.5))).color(0x201C1A).size(0.06, 0.03)
                            .motion(new Vec3(0, -0.02, 0)).gravity(0.004).life(24);
                }
            });
        }));
        spell("unmake", s -> {
            Vec3 centre = s.to();
            beam(at(s.hand()), at(centre), 0x7000C0, 0.07, 10);
            implode(at(centre), Tex.CRYSTAL, 0x1A1028, 60, 2.6, 16);
            repeat(16, age -> sprite(Tex.SIGIL_A, centre).color(0xA030FF).size(1.6 - age * 0.08, 1.5 - age * 0.08)
                    .roll(age * 0.5, 0.5).life(3));
            later(15, () -> {
                flash(centre, 0xC080FF, 2.4);
                rocks(centre, 0x30283A, 34, 0.3);
                smoke(centre, 0x060208, 18, 0.8, 0.7, 40);
            });
        });
    }

    private static void skulls(Vec3 at, int color, int amount) {
        for (int i = 0; i < count(amount); i++) {
            Vec3 spot = at.add(dir().scale(0.5));
            Vec3 rise = new Vec3(rand(-0.015, 0.015), rand(0.02, 0.05), rand(-0.015, 0.015));
            // A wisp with two hollow eyes.
            sprite(Tex.MIST, spot).color(color).size(0.18, 0.3).motion(rise).drag(1.0).life(30).alpha(0.8);
            sprite(Tex.GLOW, spot.add(0.07, 0.04, 0)).color(0x80FFE0).size(0.045, 0.03).motion(rise).drag(1.0).life(30);
            sprite(Tex.GLOW, spot.add(-0.07, 0.04, 0)).color(0x80FFE0).size(0.045, 0.03).motion(rise).drag(1.0).life(30);
        }
    }

    private static void grave(Scene s, int color) {
        Vec3 ground = s.to();
        sigil(ground, color, 2.0, 44);
        cracks(ground, color, 2.0, 50);
        for (int i = 0; i < 3; i++) {
            Vec3 spot = ground.add(flat(i * 2.1).scale(1.2));
            later(6 + i * 5, () -> {
                rocks(spot, 0x3A3028, 16, 0.28);
                dust(spot, 0x2E3A30, 8, 0.4);
                pillar(spot, color, 2.6, 0.08, 16);
                skulls(spot.add(0, 0.8, 0), 0x12302A, 2);
            });
        }
    }
}
