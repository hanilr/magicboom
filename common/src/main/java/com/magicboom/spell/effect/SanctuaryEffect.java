package com.magicboom.spell.effect;

import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code magicboom:sanctuary} ({@code sanctuary}, Templum): a zone of light around the caster for
 * the spell's duration; hostile creatures that are not bosses cannot enter it and are pushed
 * back out.
 */
public final class SanctuaryEffect implements SpellEffect {
    private record Zone(ServerLevel level, Vec3 center, double radius, long end) {
    }

    // Server thread only.
    private static final List<Zone> ZONES = new ArrayList<>();
    private static final int PUSH_INTERVAL = 5;

    public static void init() {
        TickEvent.SERVER_POST.register(server -> {
            if (ZONES.isEmpty() || server.getTickCount() % PUSH_INTERVAL != 0) {
                return;
            }
            ZONES.removeIf(zone -> zone.level().getGameTime() >= zone.end());
            ZONES.forEach(SanctuaryEffect::repel);
        });
        LifecycleEvent.SERVER_STOPPED.register(server -> ZONES.clear());
    }

    public static boolean covers(ServerLevel level, BlockPos pos) {
        return ZONES.stream().anyMatch(zone -> zone.level() == level
                && zone.center().distanceToSqr(pos.getX() + 0.5, zone.center().y, pos.getZ() + 0.5) <= zone.radius() * zone.radius());
    }

    @Override
    public boolean apply(SpellContext context) {
        double radius = context.scaled(context.spell().radius());
        ZONES.add(new Zone(context.level(), context.caster().position(), radius,
                context.level().getGameTime() + context.spell().durationTicks()));
        return true;
    }

    private static void repel(Zone zone) {
        zone.level().getEntitiesOfClass(Monster.class,
                net.minecraft.world.phys.AABB.ofSize(zone.center(), zone.radius() * 2, 8.0, zone.radius() * 2),
                mob -> mob.isAlive() && !Targets.isBoss(mob)).forEach(mob -> {
            Vec3 offset = mob.position().subtract(zone.center()).multiply(1.0, 0.0, 1.0);
            if (offset.length() > zone.radius()) {
                return;
            }
            Vec3 away = offset.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : offset.normalize();
            mob.setDeltaMovement(away.x * 0.7, 0.2, away.z * 0.7);
            mob.hurtMarked = true;
            mob.setTarget(null);
        });
        zone.level().sendParticles(ParticleTypes.END_ROD, zone.center().x, zone.center().y + 0.2, zone.center().z, 12, zone.radius() / 2, 0.1, zone.radius() / 2, 0.01);
    }
}
