package com.magicboom.item;

import com.magicboom.MagicBoom;
import com.magicboom.config.ForbiddenArmorConfig;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.mana.ManaService;
import com.magicboom.network.ArmorDrainPayload;
import com.magicboom.network.MagicBoomNetwork;
import com.magicboom.progression.ForbiddenRitual;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The forbidden armor: each piece has an ability its wearer switches on and off, paid in mana.
 * Only someone the Keeper has taught can wake them. The server owns all of it; the clients read the
 * switches from the stacks to draw wings and sparks.
 *
 * <ul>
 * <li>hood: night sight, and creatures nearby glow</li>
 * <li>robe: flight, paid while in the air</li>
 * <li>leggings: high jumps and no fall damage</li>
 * <li>boots: much faster sprinting, paid while sprinting</li>
 * </ul>
 */
public final class ForbiddenArmor {
    public static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final net.minecraft.resources.ResourceLocation SPEED = MagicBoom.id("forbidden_swiftness");
    // An entity tag is saved with the player, so flight we gave is still taken back after a restart.
    private static final String FLIGHT_TAG = "magicboom.wing_flight";
    private static final double GLOW_RANGE = 24.0;

    // Each wearer's mana a second ago, for the drain shown on the HUD.
    private static final java.util.Map<ServerPlayer, Double> LAST_MANA = new java.util.WeakHashMap<>();

    private static final int GRACE_PAYMENTS = 3;
    public static final int MIN_PERCENT = 50;
    public static final int MAX_PERCENT = 200;
    private static final float FLY_SPEED = 0.05F;
    private static final double LEAP_STRENGTH = 0.3;
    private static final net.minecraft.resources.ResourceLocation LEAP = MagicBoom.id("forbidden_leap");
    private static final java.util.Map<ServerPlayer, int[]> SHORTFALLS = new java.util.WeakHashMap<>();

    private ForbiddenArmor() {
    }

    public static void init() {
        TickEvent.PLAYER_POST.register(player -> {
            if (player instanceof ServerPlayer server) {
                tick(server, server.tickCount % 20 == 0);
            }
        });
    }

    public static boolean isPiece(ItemStack stack, EquipmentSlot slot) {
        return stack.is(SchoolItems.FORBIDDEN_PIECES.get(SLOTS.indexOf(slot)).get());
    }

    /** Whether the ability is working right now: switched on and not waiting for mana. */
    public static boolean isOn(LivingEntity wearer, EquipmentSlot slot) {
        return isSwitchedOn(wearer, slot) && !wearer.getItemBySlot(slot).getOrDefault(ModDataComponents.ABILITY_RESTING.get(), false);
    }

    public static boolean isSwitchedOn(LivingEntity wearer, EquipmentSlot slot) {
        ItemStack stack = wearer.getItemBySlot(slot);
        return isPiece(stack, slot) && stack.getOrDefault(ModDataComponents.ABILITY_ON.get(), false);
    }

    /** Switches a worn piece's ability, as the player asked. */
    public static boolean toggle(ServerPlayer player, EquipmentSlot slot) {
        if (!SLOTS.contains(slot) || !isPiece(player.getItemBySlot(slot), slot)) {
            return false;
        }
        if (!ForbiddenRitual.taught(player)) {
            player.displayClientMessage(Component.translatable("message.magicboom.armor.not_taught"), true);
            return false;
        }
        player.getItemBySlot(slot).set(ModDataComponents.ABILITY_ON.get(), !isSwitchedOn(player, slot));
        player.getItemBySlot(slot).remove(ModDataComponents.ABILITY_RESTING.get());
        tick(player, false);
        return true;
    }

    /** The strength set on the worn piece, 100 when never set; {@code climb} reads the robe's second one. */
    public static int percent(LivingEntity wearer, EquipmentSlot slot, boolean climb) {
        return Math.clamp(wearer.getItemBySlot(slot).getOrDefault(
                (climb ? ModDataComponents.ABILITY_CLIMB : ModDataComponents.ABILITY_POWER).get(), 100), MIN_PERCENT, MAX_PERCENT);
    }

    /** Mana per second of an ability at a strength; flight averages its two. */
    public static double cost(double base, int... percents) {
        return base * java.util.Arrays.stream(percents).average().orElse(100) / 100.0;
    }

    /** Sets a worn piece's strength, as the player asked. */
    public static void tune(ServerPlayer player, EquipmentSlot slot, boolean climb, int percent) {
        if (!isPiece(player.getItemBySlot(slot), slot) || climb && slot != EquipmentSlot.CHEST) {
            return;
        }
        player.getItemBySlot(slot).set((climb ? ModDataComponents.ABILITY_CLIMB : ModDataComponents.ABILITY_POWER).get(),
                Math.clamp(percent, MIN_PERCENT, MAX_PERCENT));
        tick(player, false);
    }

    /** Whether the armor may hand out or take back flight: creative and spectator keep their own. */
    public static boolean grantsFlight(boolean robeOn, boolean creative, boolean spectator) {
        return robeOn && !creative && !spectator;
    }

    /** One tick of the abilities; {@code pay} is true once a second. */
    public static void tick(ServerPlayer player, boolean pay) {
        ForbiddenArmorConfig config = ServerConfigLoader.get().forbiddenArmor();
        var mana = ManaService.get(player);
        if (mana.current() >= mana.max()) {
            SLOTS.forEach(slot -> player.getItemBySlot(slot).remove(ModDataComponents.ABILITY_RESTING.get()));
        }

        int range = percent(player, EquipmentSlot.HEAD, false);
        int forward = percent(player, EquipmentSlot.CHEST, false);
        int climb = percent(player, EquipmentSlot.CHEST, true);
        int height = percent(player, EquipmentSlot.LEGS, false);
        int sprint = percent(player, EquipmentSlot.FEET, false);
        double sightCost = cost(config.sightMana(), range);
        double flightCost = cost(config.flightMana(), forward, climb);
        double leapCost = cost(config.leapMana(), height);
        double swiftCost = cost(config.swiftMana(), sprint);

        boolean sight = isOn(player, EquipmentSlot.HEAD) && paid(player, EquipmentSlot.HEAD, pay ? sightCost : 0);
        if (sight && (pay || !player.hasEffect(MobEffects.NIGHT_VISION))) {
            // Longer than vanilla's 10 s blink warning.
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, false, false));
            player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(GLOW_RANGE * range / 100.0), other -> other != player)
                    .forEach(other -> other.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false)));
        }

        boolean leap = isOn(player, EquipmentSlot.LEGS) && paid(player, EquipmentSlot.LEGS, pay ? leapCost : 0);
        AttributeInstance jump = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (leap) {
            jump.addOrUpdateTransientModifier(new AttributeModifier(LEAP, LEAP_STRENGTH * height / 100.0, AttributeModifier.Operation.ADD_VALUE));
            player.fallDistance = 0.0F;
        } else {
            jump.removeModifier(LEAP);
        }

        boolean swift = isOn(player, EquipmentSlot.FEET) && player.isSprinting()
                && paid(player, EquipmentSlot.FEET, pay ? swiftCost : 0);
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (swift) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(SPEED, config.swiftSpeed() * sprint / 100.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else {
            speed.removeModifier(SPEED);
        }

        boolean fly = grantsFlight(isOn(player, EquipmentSlot.CHEST), player.isCreative(), player.isSpectator())
                && paid(player, EquipmentSlot.CHEST, pay && player.getAbilities().flying ? flightCost : 0);
        float flySpeed = FLY_SPEED * forward / 100.0F;
        if (fly && (!player.getAbilities().mayfly || player.getAbilities().getFlyingSpeed() != flySpeed)) {
            player.addTag(FLIGHT_TAG);
            player.getAbilities().mayfly = true;
            player.getAbilities().setFlyingSpeed(flySpeed);
            player.onUpdateAbilities();
        } else if (!fly && player.removeTag(FLIGHT_TAG)) {
            // The speed is saved with the player, so it goes back even for someone now in creative.
            player.getAbilities().setFlyingSpeed(FLY_SPEED);
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
            }
            player.onUpdateAbilities();
        }
        if (pay) {
            double paidTotal = (sight ? sightCost : 0) + (leap ? leapCost : 0) + (swift ? swiftCost : 0)
                    + (fly && player.getAbilities().flying ? flightCost : 0);
            if (SLOTS.stream().anyMatch(slot -> isOn(player, slot))) {
                // Measured, not worked out: surges and overcharge change what comes back.
                double left = ManaService.get(player).current();
                Double before = LAST_MANA.put(player, left);
                double net = before != null ? before - left : paidTotal - ServerConfigLoader.get().manaRegenPerSecond();
                MagicBoomNetwork.sendToPlayer(player, new ArmorDrainPayload((float) net));
            } else {
                LAST_MANA.remove(player);
            }
        }
        ItemStack robe = player.getItemBySlot(EquipmentSlot.CHEST);
        if (isPiece(robe, EquipmentSlot.CHEST)) {
            boolean airborne = fly && player.getAbilities().flying;
            // Written only on a change: other clients open and close the wings from it.
            if (robe.getOrDefault(ModDataComponents.WINGS_OPEN.get(), false) != airborne) {
                robe.set(ModDataComponents.WINGS_OPEN.get(), airborne);
            }
        }
    }

    /** The leggings' energy, let out under a jumping wearer for everyone to see. */
    public static void burst(ServerPlayer player) {
        net.minecraft.server.level.ServerLevel level = player.serverLevel();
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12;
            // A count of 0 makes the offsets a velocity: an expanding ring.
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 0.1, player.getZ(),
                    0, Math.cos(angle), 0.02, Math.sin(angle), 0.28);
        }
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 0.3, player.getZ(), 30, 0.3, 0.2, 0.3, 0.1);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLASH, player.getX(), player.getY() + 0.2, player.getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.BREEZE_JUMP, net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 0.8F);
    }

    /**
     * Takes the mana. A spell that just emptied the pool is forgiven for a couple of seconds; when
     * there is still not enough after that, the ability rests until the mana is full again.
     */
    private static boolean paid(ServerPlayer player, EquipmentSlot slot, double cost) {
        if (cost <= 0) {
            return true;
        }
        int[] shortfalls = SHORTFALLS.computeIfAbsent(player, key -> new int[SLOTS.size()]);
        int index = SLOTS.indexOf(slot);
        if (ManaService.spend(player, cost)) {
            shortfalls[index] = 0;
            return true;
        }
        if (++shortfalls[index] < GRACE_PAYMENTS) {
            return true;
        }
        shortfalls[index] = 0;
        player.getItemBySlot(slot).set(ModDataComponents.ABILITY_RESTING.get(), true);
        player.displayClientMessage(Component.translatable("message.magicboom.armor.no_mana"), true);
        return false;
    }
}
