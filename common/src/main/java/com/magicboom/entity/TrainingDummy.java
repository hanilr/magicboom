package com.magicboom.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Takes spell hits and tells the attacker how much they dealt ({@code docs/registry.md}). It never
 * dies of them; a sneaking blow picks it up again.
 */
public class TrainingDummy extends Mob {
    public TrainingDummy(EntityType<? extends TrainingDummy> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide() && source.getDirectEntity() instanceof Player player && player.isShiftKeyDown() && player.mayBuild()) {
            ItemStack item = getPickResult();
            if (item != null && !player.isCreative()) {
                spawnAtLocation(item);
            }
            discard();
            return true;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            super.actuallyHurt(source, amount);
        } else if (source.getEntity() instanceof Player player) {
            player.displayClientMessage(Component.translatable("message.magicboom.dummy_damage",
                    String.format(java.util.Locale.ROOT, "%.1f", amount)), true);
        }
    }
}
