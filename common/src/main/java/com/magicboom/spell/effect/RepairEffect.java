package com.magicboom.spell.effect;

import com.magicboom.wand.WandItem;
import net.minecraft.world.item.ItemStack;

/**
 * {@code magicboom:repair} ({@code repair}, Refectio): restores {@code amount} (a share, 0.25) of
 * the full durability of the first damaged item (main hand, off hand, armour), scaled by power. Wands are left out: the repair table with
 * wand plant planks stays the only way to fix them. With nothing damaged held or worn
 * it is a miss that costs nothing.
 */
public final class RepairEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        // Main hand, off hand, then armour: casting with a wand or a book leaves the tool elsewhere.
        ItemStack held = null;
        for (ItemStack stack : context.caster().getAllSlots()) {
            if (!(stack.getItem() instanceof WandItem) && stack.isDamageableItem() && stack.isDamaged()) {
                held = stack;
                break;
            }
        }
        if (held == null) {
            return false;
        }
        int restored = Math.max(1, (int) Math.ceil(held.getMaxDamage() * context.scaled(context.spell().amount())));
        held.setDamageValue(Math.max(0, held.getDamageValue() - restored));
        return true;
    }
}
