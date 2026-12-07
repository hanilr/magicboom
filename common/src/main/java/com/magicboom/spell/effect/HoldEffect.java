package com.magicboom.spell.effect;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * {@code magicboom:silence} and {@code magicboom:sleep}: holds the non-boss creature the caster
 * looks at still for the spell's duration by switching its AI off, so it cannot move, attack, or use
 * its special abilities. A sleeper wakes when it is damaged; a silenced creature does not.
 */
public final class HoldEffect implements SpellEffect {
    private record Hold(ServerLevel level, Mob mob, long end, boolean wakesOnDamage) {
    }

    // Server thread only.
    private static final List<Hold> HOLDS = new ArrayList<>();
    private static final int CHECK_INTERVAL = 5;

    private final boolean wakesOnDamage;

    public HoldEffect(boolean wakesOnDamage) {
        this.wakesOnDamage = wakesOnDamage;
    }

    public static void init() {
        TickEvent.SERVER_POST.register(server -> {
            if (HOLDS.isEmpty() || server.getTickCount() % CHECK_INTERVAL != 0) {
                return;
            }
            HOLDS.removeIf(hold -> {
                boolean over = !hold.mob().isAlive() || hold.level().getGameTime() >= hold.end();
                if (over) {
                    release(hold.mob());
                }
                return over;
            });
        });
        EntityEvent.LIVING_HURT.register((victim, source, amount) -> {
            HOLDS.removeIf(hold -> {
                boolean wake = hold.mob() == victim && hold.wakesOnDamage();
                if (wake) {
                    release(hold.mob());
                }
                return wake;
            });
            return EventResult.pass();
        });
        LifecycleEvent.SERVER_STOPPED.register(server -> HOLDS.clear());
    }

    public static boolean held(LivingEntity entity) {
        return HOLDS.stream().anyMatch(hold -> hold.mob() == entity);
    }

    private static void release(Mob mob) {
        if (mob.isAlive()) {
            mob.setNoAi(false);
        }
    }

    @Override
    public boolean apply(SpellContext context) {
        Optional<LivingEntity> target = Targets.entityInSight(context.caster(), context.scaled(context.spell().range()))
                .filter(entity -> entity instanceof Mob && Targets.mayAffect(context.caster(), entity) && !Targets.isBoss(entity));
        target.ifPresent(entity -> {
            Mob mob = (Mob) entity;
            mob.setNoAi(true);
            mob.setTarget(null);
            if (mob instanceof net.minecraft.world.entity.monster.Creeper creeper) {
                // The fuse counts outside the AI, so a swelling creeper has to be told to calm down.
                creeper.setSwellDir(-1);
            }
            HOLDS.removeIf(hold -> hold.mob() == mob);
            HOLDS.add(new Hold(context.level(), mob, context.level().getGameTime() + context.spell().durationTicks(), wakesOnDamage));
            context.landed(mob);
        });
        return target.isPresent();
    }
}
