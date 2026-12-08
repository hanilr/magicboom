package com.magicboom.item;

import com.magicboom.MagicBoom;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.Block;

/**
 * What the school artifacts do ({@code docs/combat.md}, school artifacts). An artifact works while
 * it is in the offhand or the hotbar, or worn in a Curios or Trinkets slot. The Arcanum artifact (M7c) shortens cooldowns; the Ignis one
 * (M8) makes spells burn their targets longer. "One artifact active at a time" is not enforced yet.
 */
public final class SchoolArtifacts {
    /** The Arcanum artifact's spell cooldown multiplier (−10%). */
    public static final double ARCANUM_COOLDOWN = com.magicboom.config.Balance.d("SchoolArtifacts.ARCANUM_COOLDOWN", 0.9);

    /** The extra burn the Ignis artifact gives a spell's fire, in ticks (2 s). */
    public static final int IGNIS_IGNITE_BONUS = com.magicboom.config.Balance.i("SchoolArtifacts.IGNIS_IGNITE_BONUS", 100);

    /** The armor the Terra artifact gives on natural ground. */
    public static final double TERRA_ARMOR = com.magicboom.config.Balance.d("SchoolArtifacts.TERRA_ARMOR", 3.0);
    public static final double LUMEN_HEALING = com.magicboom.config.Balance.d("SchoolArtifacts.LUMEN_HEALING", 0.35);
    public static final double UMBRA_FORBIDDEN_DISCOUNT = com.magicboom.config.Balance.d("SchoolArtifacts.UMBRA_FORBIDDEN_DISCOUNT", 2.0);
    /** The blocks that count as natural ground for the Terra artifact. */
    public static final TagKey<Block> NATURAL_GROUND = TagKey.create(Registries.BLOCK, MagicBoom.id("natural_ground"));

    private static final ResourceLocation TERRA_MODIFIER = MagicBoom.id("artifact_terra");
    // How often the Terra artifact's armor is checked, in ticks.
    private static final int CHECK_INTERVAL = 5;

    /**
     * Whether the player wears the item in an accessory slot. The loader entry point replaces this
     * when Curios or Trinkets is installed.
     */
    public static java.util.function.BiPredicate<ServerPlayer, net.minecraft.world.item.Item> accessorySlots = (player, item) -> false;

    private SchoolArtifacts() {
    }

    /**
     * Registers the tick that keeps the Terra artifact's armor in step. Called once from mod
     * initialization.
     */
    public static void init() {
        TickEvent.SERVER_POST.register(SchoolArtifacts::refreshTerraArmor);
        // The Aer artifact: a carrier takes no fall damage.
        EntityEvent.LIVING_HURT.register((victim, source, amount) ->
                source.is(net.minecraft.tags.DamageTypeTags.IS_FALL) && victim instanceof ServerPlayer player
                        && carries(player, SchoolItems.ARTIFACT_AER.get())
                        ? EventResult.interruptFalse() : EventResult.pass());
    }

    private static void refreshTerraArmor(MinecraftServer server) {
        if (server.getTickCount() % CHECK_INTERVAL != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
            if (armor != null) {
                setTerraArmor(player, armor, terraArmorActive(player));
            }
        }
    }

    /**
     * Whether the player's Terra artifact is giving armor right now: carried, and standing on a
     * block of {@link #NATURAL_GROUND}.
     */
    public static boolean terraArmorActive(ServerPlayer player) {
        return player.onGround() && carries(player, SchoolItems.ARTIFACT_TERRA.get())
                && player.serverLevel().getBlockState(player.blockPosition().below()).is(NATURAL_GROUND);
    }

    /** Puts the artifact's armor on the player or takes it off. */
    public static void setTerraArmor(ServerPlayer player, AttributeInstance armor, boolean active) {
        boolean has = armor.getModifier(TERRA_MODIFIER) != null;
        if (active && !has) {
            armor.addTransientModifier(new AttributeModifier(TERRA_MODIFIER, TERRA_ARMOR, AttributeModifier.Operation.ADD_VALUE));
        } else if (!active && has) {
            armor.removeModifier(TERRA_MODIFIER);
        }
    }

    /**
     * The multiplier the player's artifacts put on a spell's cooldown: {@link #ARCANUM_COOLDOWN}
     * with the Arcanum artifact in the offhand or the hotbar, otherwise 1.
     */
    public static double cooldownMultiplier(net.minecraft.world.entity.player.Player player) {
        return carries(player, SchoolItems.ARTIFACT_ARCANUM.get()) ? ARCANUM_COOLDOWN : 1.0;
    }

    /**
     * The extra burn the player's artifact gives a spell that sets a target on fire:
     * {@link #IGNIS_IGNITE_BONUS} with the Ignis artifact in the offhand or the hotbar, otherwise 0.
     */
    public static double healingMultiplier(ServerPlayer player) {
        return carries(player, SchoolItems.ARTIFACT_LUMEN.get()) ? 1.0 + LUMEN_HEALING : 1.0;
    }

    /** How much less mana a forbidden spell costs its caster: 1 with the Umbra artifact. */
    public static double forbiddenDiscount(ServerPlayer player) {
        return carries(player, SchoolItems.ARTIFACT_UMBRA.get()) ? UMBRA_FORBIDDEN_DISCOUNT : 0.0;
    }

    public static int igniteBonus(ServerPlayer player) {
        return carries(player, SchoolItems.ARTIFACT_IGNIS.get()) ? IGNIS_IGNITE_BONUS : 0;
    }

    static boolean carries(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.Item artifact) {
        if (player.getOffhandItem().is(artifact) || Accessories.worn(player, artifact) || player instanceof ServerPlayer server && accessorySlots.test(server, artifact)) { // Curios and Trinkets slots are only known on the server.
            return true;
        }
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (player.getInventory().getItem(slot).is(artifact)) {
                return true;
            }
        }
        return false;
    }
}
