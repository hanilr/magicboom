package com.magicboom.spell.effect;

import com.magicboom.wand.WandItem;
import net.minecraft.world.item.ItemStack;

/**
 * {@code magicboom:repair} ({@code repair}, Refectio): restores {@code amount} (a share, 0.25) of
 * the main-hand item's full durability, scaled by power. Wands are left out: the repair table with
 * wand plant planks stays the only way to fix them. An undamaged or unbreakable item, or an empty
 * hand, is a miss that costs nothing.
 */
public final class RepairEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ItemStack held = context.caster().getMainHandItem();
        if (held.isEmpty() || held.getItem() instanceof WandItem || !held.isDamageableItem() || !held.isDamaged()) {
            return false;
        }
        int restored = Math.max(1, (int) Math.ceil(held.getMaxDamage() * context.scaled(context.spell().amount())));
        held.setDamageValue(Math.max(0, held.getDamageValue() - restored));
        return true;
    }
}
