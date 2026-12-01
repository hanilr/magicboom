package com.magicboom.item;

import com.magicboom.config.ServerConfig;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.mana.ManaService;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellSchool;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The Arcanum uniform's bonuses ({@code docs/world.md} section 5.2): each worn piece takes
 * {@code uniform_piece_mana_discount} (2%) off the mana cost of Arcanum spells, and the full set gives
 * {@code uniform_set_max_mana} (+1) max mana while all four pieces are worn. The maximum is checked
 * once a second, so putting a piece on or off shows within a second.
 */
public final class SchoolUniform {
    private static final List<EquipmentSlot> ARMOR_SLOTS =
            List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    // How often the full-set max mana is checked, in ticks.
    private static final int CHECK_INTERVAL = 20;

    private SchoolUniform() {
    }

    public static void init() {
        TickEvent.SERVER_POST.register(SchoolUniform::refreshMaxMana);
    }

    /**
     * How many Arcanum uniform pieces the entity wears.
     */
    public static int arcanumPieces(LivingEntity entity) {
        int pieces = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack worn = entity.getItemBySlot(slot);
            if (SchoolItems.ARCANUM_UNIFORM_PIECES.stream().anyMatch(piece -> worn.is(piece.get()))) {
                pieces++;
            }
        }
        return pieces;
    }

    /**
     * What the spell costs this player: an Arcanum spell costs less for each worn Arcanum piece.
     */
    public static double manaCost(LivingEntity caster, Spell spell) {
        if (spell.school() != SpellSchool.ARCANUM) {
            return spell.manaCost();
        }
        double discount = ServerConfigLoader.get().uniformPieceManaDiscount() * arcanumPieces(caster);
        return spell.manaCost() * Math.max(0.0, 1.0 - discount);
    }

    /**
     * The max mana the worn uniform gives: the set bonus with all four pieces, otherwise none.
     */
    public static int maxManaBonus(LivingEntity entity) {
        ServerConfig config = ServerConfigLoader.get();
        return arcanumPieces(entity) == ARMOR_SLOTS.size() ? config.uniformSetMaxMana() : 0;
    }

    private static void refreshMaxMana(MinecraftServer server) {
        if (server.getTickCount() % CHECK_INTERVAL != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ManaService.refreshMaxIfChanged(player);
        }
    }
}
