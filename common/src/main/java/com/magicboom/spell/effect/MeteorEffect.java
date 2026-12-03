package com.magicboom.spell.effect;

import com.magicboom.item.SchoolArtifacts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

import java.util.List;

/**
 * {@code magicboom:meteor} ({@code meteor}, Bothynus): a meteor falls on the first block the caster
 * aims at; everything within {@code radius} takes the spell's damage and burns, and when
 * {@code spell_block_damage} is on, the shallow dome below the impact breaks ({@link SpellBlocks}).
 * A cast aimed at nothing in range costs nothing.
 */
public final class MeteorEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        Vec3 eye = caster.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(caster.getLookAngle().scale(context.scaled(context.spell().range()))),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }

        BlockPos impact = hit.getBlockPos();
        Vec3 center = Vec3.atBottomCenterOf(impact);
        double radius = context.scaled(context.spell().radius());
        AABB area = new AABB(center, center).inflate(radius);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity != caster && entity.isAlive() && !entity.isSpectator()
                        && entity.distanceToSqr(center) <= radius * radius && Targets.mayAffect(caster, entity));

        DamageSource source = SpellDamage.spell(level, caster, caster);
        int igniteTicks = context.spell().durationTicks() + SchoolArtifacts.igniteBonus(caster);
        for (LivingEntity target : targets) {
            if (context.spell().damage() > 0.0) {
                SpellDamage.deal(target, source, (float) context.scaled(context.spell().damage()));
            }
            if (igniteTicks > 0) {
                target.igniteForTicks(igniteTicks);
            }
            context.landed(target);
        }

        playImpact(level, center);
        SpellBlocks.breakDome(caster, impact, radius, SpellBlocks.DOME_DEPTH);
        return true;
    }

    private static void playImpact(ServerLevel level, Vec3 center) {
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 1.0, center.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y + 1.0, center.z, 40, 1.2, 0.6, 1.2, 0.06);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
