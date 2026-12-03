package com.magicboom.spell.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * {@code magicboom:chain} ({@code chain}, Catena): lightning strikes the nearest creature in range,
 * then jumps to the nearest creature within {@link #JUMP_RANGE} blocks that has not been hit yet,
 * twice more ({@code docs/balance.md} section 1). Each target takes the spell's damage once. A cast
 * with no first target costs nothing.
 */
public final class ChainEffect implements SpellEffect {
    /** How far the bolt jumps from one target to the next, in blocks. */
    public static final double JUMP_RANGE = 8.0;
    /** How many creatures one cast can hit, the first one included. */
    public static final int MAX_TARGETS = 3;

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        double range = context.scaled(context.spell().range());
        List<LivingEntity> candidates = context.level().getEntitiesOfClass(LivingEntity.class,
                caster.getBoundingBox().inflate(range),
                entity -> entity != caster && entity.isAlive() && !entity.isSpectator() && Targets.mayAffect(caster, entity));
        List<Vec3> positions = candidates.stream().map(LivingEntity::position).toList();
        int first = nearestIndex(positions, caster.position(), Set.of(), range);
        if (first < 0) {
            return false;
        }

        DamageSource source = SpellDamage.spell(context.level(), caster, caster);
        for (int index : jumpOrder(positions, first, MAX_TARGETS, JUMP_RANGE)) {
            LivingEntity target = candidates.get(index);
            context.level().sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    target.getX(), target.getY() + 1.0, target.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
            if (context.spell().damage() > 0.0) {
                SpellDamage.deal(target, source, (float) context.scaled(context.spell().damage()));
            }
            context.landed(target);
        }
        return true;
    }

    /**
     * The order the bolt visits: the first target, then the nearest unhit position within
     * {@code jumpRange} of the last one, up to {@code maxTargets} targets. Indices, so the order can
     * be unit tested without a world.
     */
    public static List<Integer> jumpOrder(List<Vec3> positions, int first, int maxTargets, double jumpRange) {
        List<Integer> order = new ArrayList<>();
        if (positions.isEmpty() || first < 0 || first >= positions.size() || maxTargets < 1) {
            return order;
        }
        order.add(first);
        Set<Integer> hit = new HashSet<>();
        hit.add(first);
        while (order.size() < maxTargets) {
            int next = nearestIndex(positions, positions.get(order.size() - 1), hit, jumpRange);
            if (next < 0) {
                break;
            }
            order.add(next);
            hit.add(next);
        }
        return order;
    }

    /**
     * The index of the nearest position to {@code from} that is not taken and is within
     * {@code maxDistance}; -1 when there is none.
     */
    static int nearestIndex(List<Vec3> positions, Vec3 from, Set<Integer> taken, double maxDistance) {
        int nearest = -1;
        double best = maxDistance;
        for (int index = 0; index < positions.size(); index++) {
            if (taken.contains(index)) {
                continue;
            }
            double distance = positions.get(index).distanceTo(from);
            if (distance <= best) {
                best = distance;
                nearest = index;
            }
        }
        return nearest;
    }
}
