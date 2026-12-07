package com.magicboom.npc;

import com.magicboom.item.ModItems;
import com.magicboom.plant.ModDreadwood;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.Optional;

/**
 * What a ground wizard does ({@code docs/world.md} section 4.3): each role has its own skin
 * ({@code wizard_<id>.png}) and its own trades. Emeralds are the coin; the elder wants dread
 * essence, which the creatures of the ground drop.
 */
public enum WizardRole {
    ELDER("elder"), ALCHEMIST("alchemist"), WOODWRIGHT("woodwright"), SCRIBE("scribe"), WANDERER("wanderer");

    private final String id;

    WizardRole(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static WizardRole byOrdinal(int ordinal) {
        WizardRole[] roles = values();
        return roles[Math.floorMod(ordinal, roles.length)];
    }

    /** This role's trades. */
    public MerchantOffers offers() {
        MerchantOffers offers = new MerchantOffers();
        switch (this) {
            case ELDER -> {
                // The elder pays for essence with the rare things the forbidden items need.
                add(offers, cost(ModItems.DREAD_ESSENCE.get(), 2), new ItemStack(Items.EXPERIENCE_BOTTLE, 3), 12, 4);
                add(offers, cost(ModItems.DREAD_ESSENCE.get(), 4), new ItemStack(Items.DIAMOND), 6, 8);
                add(offers, cost(ModItems.DREAD_ESSENCE.get(), 6), new ItemStack(Items.ECHO_SHARD), 3, 12);
                add(offers, cost(ModItems.DREAD_ESSENCE.get(), 3), new ItemStack(Items.WITHER_ROSE), 3, 10);
                add(offers, cost(ModItems.DREAD_ESSENCE.get(), 16), new ItemStack(Items.NETHERITE_INGOT), 1, 30);
            }
            case ALCHEMIST -> {
                add(offers, cost(Items.EMERALD, 1), new ItemStack(Items.REDSTONE, 8), 16, 2);
                add(offers, cost(Items.EMERALD, 1), new ItemStack(Items.LAPIS_LAZULI, 6), 16, 2);
                add(offers, cost(Items.EMERALD, 1), new ItemStack(Items.BONE_MEAL, 12), 16, 2);
                add(offers, cost(Items.EMERALD, 2), new ItemStack(Items.AMETHYST_SHARD, 4), 12, 3);
                add(offers, cost(Items.EMERALD, 3), new ItemStack(Items.GOLD_INGOT, 2), 8, 4);
                add(offers, cost(Items.OBSIDIAN, 2), new ItemStack(Items.EMERALD), 16, 2);
                add(offers, cost(Items.BONE, 10), new ItemStack(Items.EMERALD), 16, 2);
            }
            case WOODWRIGHT -> {
                for (String wood : ModDreadwood.WOODS) {
                    add(offers, cost(Items.EMERALD, 2), new ItemStack(ModDreadwood.sapling(wood)), 6, 3);
                    add(offers, cost(Items.EMERALD, 1), new ItemStack(ModDreadwood.planks(wood), 12), 12, 2);
                    add(offers, cost(ModDreadwood.log(wood).asItem(), 8), new ItemStack(Items.EMERALD), 12, 2);
                }
            }
            case SCRIBE -> {
                add(offers, cost(Items.EMERALD, 2), new ItemStack(Items.BOOK, 2), 12, 2);
                add(offers, cost(Items.EMERALD, 3), new ItemStack(Items.EXPERIENCE_BOTTLE, 3), 12, 3);
                add(offers, cost(Items.EMERALD, 1), new ItemStack(Items.SOUL_LANTERN), 12, 2);
                add(offers, cost(Items.PAPER, 16), new ItemStack(Items.EMERALD), 12, 2);
                add(offers, cost(ModItems.DREAD_ESSENCE.get(), 1), new ItemStack(Items.EMERALD, 2), 12, 3);
            }
            case WANDERER -> {
                add(offers, cost(Items.EMERALD, 4), new ItemStack(ModItems.POTIO_MINOR.get()), 6, 4);
                add(offers, cost(Items.EMERALD, 10), new ItemStack(ModItems.POTIO_MAIOR.get()), 3, 10);
                add(offers, cost(Items.EMERALD, 12), new ItemStack(Items.ECHO_SHARD), 2, 10);
                add(offers, cost(Items.EMERALD, 6), new ItemStack(Items.DIAMOND), 3, 8);
                add(offers, cost(Items.EMERALD, 6), new ItemStack(Items.WITHER_ROSE), 4, 6);
                add(offers, cost(ModItems.DREAD_ESSENCE.get(), 1), new ItemStack(Items.EMERALD, 2), 8, 4);
                add(offers, cost(Items.EMERALD, 12), new ItemStack(Items.NETHERITE_SCRAP), 2, 12);
            }
            default -> {
            }
        }
        return offers;
    }

    private static ItemCost cost(Item item, int count) {
        return new ItemCost(item, count);
    }

    private static void add(MerchantOffers offers, ItemCost cost, ItemStack result, int uses, int xp) {
        offers.add(new MerchantOffer(cost, Optional.empty(), result, uses, xp, 0.05F));
    }
}
