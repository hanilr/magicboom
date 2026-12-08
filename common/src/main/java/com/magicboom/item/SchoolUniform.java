package com.magicboom.item;

import com.magicboom.config.ServerConfig;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.mana.ManaService;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellSchool;
import dev.architectury.event.events.common.TickEvent;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The school uniforms' bonuses ({@code docs/world.md} section 5.2). Each school has its own table of
 * four pieces and its own per-piece and full-set bonus: the Arcanum uniform takes
 * {@code uniform_piece_mana_discount} (2%) off the mana cost of Arcanum spells per worn piece, and
 * the full set gives {@code uniform_set_max_mana} (+1) max mana while all four pieces are worn; each
 * worn Ignis piece adds {@code uniform_piece_power_bonus} (2%) to the power of Ignis spells, and the
 * full set gives fire resistance. The set bonuses are checked once a second, so putting a piece on
 * or off shows within a second.
 */
public final class SchoolUniform {
    private static final List<EquipmentSlot> ARMOR_SLOTS =
            List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    // How often the set bonuses are checked, in ticks.
    private static final int CHECK_INTERVAL = 20;
    // How long the full Ignis set's fire resistance is refreshed for; it wears off two seconds after
    // the last piece comes off.
    private static final int SET_EFFECT_TICKS = com.magicboom.config.Balance.i("SchoolUniform.SET_EFFECT_TICKS", 40);
    // How long after the last blow a Lumen wearer counts as out of combat (10 s).
    private static final int OUT_OF_COMBAT_TICKS = com.magicboom.config.Balance.i("SchoolUniform.OUT_OF_COMBAT_TICKS", 200);

    /**
     * One school's uniform: its four pieces, hood to boots.
     */
    public record Uniform(List<RegistrySupplier<Item>> pieces) {
        /**
         * How many pieces of this uniform the entity wears.
         */
        public int worn(LivingEntity entity) {
            int pieces = 0;
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                ItemStack worn = entity.getItemBySlot(slot);
                if (this.pieces.stream().anyMatch(piece -> worn.is(piece.get()))) {
                    pieces++;
                }
            }
            return pieces;
        }

        /**
         * Whether all four pieces are worn.
         */
        public boolean full(LivingEntity entity) {
            return worn(entity) == ARMOR_SLOTS.size();
        }
    }

    public static final Uniform ARCANUM = new Uniform(SchoolItems.ARCANUM_UNIFORM_PIECES);
    public static final Uniform IGNIS = new Uniform(SchoolItems.IGNIS_UNIFORM_PIECES);
    public static final Uniform TERRA = new Uniform(SchoolItems.TERRA_UNIFORM_PIECES);
    public static final Uniform AER = new Uniform(SchoolItems.AER_UNIFORM_PIECES);
    public static final Uniform LUMEN = new Uniform(SchoolItems.LUMEN_UNIFORM_PIECES);
    public static final Uniform UMBRA = new Uniform(SchoolItems.UMBRA_UNIFORM_PIECES);

    private SchoolUniform() {
    }

    public static void init() {
        TickEvent.SERVER_POST.register(SchoolUniform::refreshSetBonuses);
        TickEvent.SERVER_POST.register(SchoolUniform::clearPoison);
    }

    /**
     * How many Arcanum uniform pieces the entity wears.
     */
    public static int arcanumPieces(LivingEntity entity) {
        return ARCANUM.worn(entity);
    }

    /**
     * How many Ignis uniform pieces the entity wears.
     */
    public static int ignisPieces(LivingEntity entity) {
        return IGNIS.worn(entity);
    }

    /**
     * What the spell costs this player: an Arcanum spell costs less for each worn Arcanum piece,
     * and a thrift rune in the spell takes more off.
     */
    public static double manaCost(LivingEntity caster, Spell spell) {
        double cost = baseManaCost(caster, spell);
        return caster instanceof ServerPlayer player
                ? cost * com.magicboom.rune.RuneStore.multiplier(player, spell, com.magicboom.rune.Rune.THRIFT)
                : cost;
    }

    private static double baseManaCost(LivingEntity caster, Spell spell) {
        if (spell.forbidden() && caster instanceof ServerPlayer player) {
            return Math.max(0.0, spell.manaCost() - SchoolArtifacts.forbiddenDiscount(player));
        }
        if (spell.school() != SpellSchool.ARCANUM) {
            return spell.manaCost();
        }
        double discount = ServerConfigLoader.get().uniformPieceManaDiscount() * arcanumPieces(caster);
        return spell.manaCost() * Math.max(0.0, 1.0 - discount);
    }

    /**
     * The multiplier the worn Ignis uniform puts on an Ignis spell's power; 1 for every other school.
     */
    public static double powerMultiplier(LivingEntity caster, Spell spell) {
        Uniform uniform = switch (spell.school()) {
            case IGNIS -> IGNIS;
            case TERRA -> TERRA;
            case AER -> AER;
            case LUMEN -> LUMEN;
            case UMBRA -> UMBRA;
            default -> null;
        };
        if (uniform == null) {
            return 1.0;
        }
        return 1.0 + ServerConfigLoader.get().uniformPiecePowerBonus() * uniform.worn(caster);
    }

    /**
     * The max mana the worn uniform gives: the set bonus with all four pieces, otherwise none.
     */
    public static int maxManaBonus(LivingEntity entity) {
        ServerConfig config = ServerConfigLoader.get();
        return ARCANUM.full(entity) ? config.uniformSetMaxMana() : 0;
    }

    private static void refreshSetBonuses(MinecraftServer server) {
        if (server.getTickCount() % CHECK_INTERVAL != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ManaService.refreshMaxIfChanged(player);
            refreshFireResistance(player);
            refreshSlowFalling(player);
            refreshRegeneration(player);
        }
    }

    // The full Terra set makes the wearer immune to poison: any poison is removed. Runs every tick
    // for those wearing the set, because poison hurts every few ticks.
    private static void clearPoison(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.hasEffect(MobEffects.POISON) && TERRA.full(player)) {
                player.removeEffect(MobEffects.POISON);
            }
        }
    }

    // The full Lumen set regenerates its wearer while out of combat (not hurt for ten seconds).
    private static void refreshRegeneration(ServerPlayer player) {
        if (!LUMEN.full(player) || player.getHealth() >= player.getMaxHealth()
                || player.tickCount - player.getLastHurtByMobTimestamp() < OUT_OF_COMBAT_TICKS) {
            return;
        }
        MobEffectInstance current = player.getEffect(MobEffects.REGENERATION);
        if (current == null || current.getDuration() < SET_EFFECT_TICKS) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, SET_EFFECT_TICKS, 0, true, false, true));
        }
    }

    // The full Aer set keeps slow falling on the player, never shortening a longer one.
    private static void refreshSlowFalling(ServerPlayer player) {
        if (!AER.full(player)) {
            return;
        }
        MobEffectInstance current = player.getEffect(MobEffects.SLOW_FALLING);
        if (current == null || current.getDuration() < SET_EFFECT_TICKS) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SET_EFFECT_TICKS, 0, true, false, true));
        }
    }

    // The full Ignis set keeps fire resistance on the player; a potion's longer fire resistance is
    // never shortened by the refresh.
    private static void refreshFireResistance(ServerPlayer player) {
        if (!IGNIS.full(player)) {
            return;
        }
        MobEffectInstance current = player.getEffect(MobEffects.FIRE_RESISTANCE);
        if (current == null || current.getDuration() < SET_EFFECT_TICKS) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, SET_EFFECT_TICKS, 0,
                    true, false, true));
        }
    }
}
