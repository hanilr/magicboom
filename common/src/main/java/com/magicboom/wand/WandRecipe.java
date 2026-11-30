package com.magicboom.wand;

import com.magicboom.item.ModDataComponents;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.Optional;

/**
 * What the wand crafting table makes ({@code docs/systems.md} section 1): the size, texture, and
 * color whose part ingredients match the three input slots. The ingredients come from the wand
 * part data, so a datapack can change them.
 */
public final class WandRecipe {
    private WandRecipe() {
    }

    /**
     * The wand the three inputs make, undamaged; empty when any input matches no part of its kind.
     */
    public static ItemStack result(ItemStack size, ItemStack texture, ItemStack color, WandParts parts, int durability) {
        Optional<WandSize> foundSize = Arrays.stream(WandSize.values())
                .filter(value -> parts.size(value).filter(part -> part.ingredient().test(size)).isPresent())
                .findFirst();
        Optional<WandTexture> foundTexture = Arrays.stream(WandTexture.values())
                .filter(value -> parts.texture(value).filter(part -> part.ingredient().test(texture)).isPresent())
                .findFirst();
        Optional<WandColor> foundColor = Arrays.stream(WandColor.values())
                .filter(value -> parts.color(value).filter(part -> part.ingredient().test(color)).isPresent())
                .findFirst();
        if (foundSize.isEmpty() || foundTexture.isEmpty() || foundColor.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return WandItem.of(foundSize.get(), foundTexture.get(), foundColor.get())
                .map(wand -> {
                    ItemStack stack = new ItemStack(wand);
                    stack.set(ModDataComponents.WAND.get(), WandState.full(durability));
                    return stack;
                })
                .orElse(ItemStack.EMPTY);
    }

    /**
     * Which input slot (0 size, 1 texture, 2 color) takes this item, for shift-clicking it in;
     * -1 when it is no wand ingredient.
     */
    public static int slotFor(ItemStack stack, WandParts parts) {
        WandPart.Kind[] kinds = WandPart.Kind.values();
        for (int slot = 0; slot < kinds.length; slot++) {
            WandPart.Kind kind = kinds[slot];
            boolean matches = kind.names().stream()
                    .anyMatch(name -> parts.get(kind, name).filter(part -> part.ingredient().test(stack)).isPresent());
            if (matches) {
                return slot;
            }
        }
        return -1;
    }
}
