package com.magicboom.spell.effect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * {@code magicboom:disarm} ({@code disarm}): the entity the caster looks at drops what it holds in
 * its main hand. The item is never deleted; it lands on the ground at the target's eyes
 * ({@code docs/balance.md} section 6). An empty hand is nothing to act on.
 */
public final class DisarmEffect implements SpellEffect {
    // Keeps the target from snatching the item straight back (two seconds).
    private static final int PICKUP_DELAY_TICKS = com.magicboom.config.Balance.i("DisarmEffect.PICKUP_DELAY_TICKS", 40);

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        Optional<LivingEntity> target = Targets.entityInSight(caster, context.scaled(context.spell().range()))
                .filter(entity -> Targets.mayAffect(caster, entity))
                .filter(entity -> !entity.getMainHandItem().isEmpty());
        if (target.isEmpty()) {
            return false;
        }
        LivingEntity victim = target.get();
        ItemStack held = victim.getMainHandItem().copy();
        victim.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ItemEntity dropped = new ItemEntity(context.level(), victim.getX(), victim.getEyeY() - 0.3, victim.getZ(), held);
        dropped.setPickUpDelay(PICKUP_DELAY_TICKS);
        context.level().addFreshEntity(dropped);
        context.landed(victim);
        return true;
    }
}
