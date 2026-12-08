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
 *
 * <p>Each piece also works passively while worn, for anyone and for free: the hood mines under water
 * at full speed, the robe pricks attackers, the leggings resist knockback and the boots stop fall damage.
 */
public final class ForbiddenArmor {
    public static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final net.minecraft.resources.ResourceLocation SPEED = MagicBoom.id("forbidden_swiftness");
    // An entity tag is saved with the player, so flight we gave is still taken back after a restart.
    private static final String FLIGHT_TAG = "magicboom.wing_flight";

    // Each wearer's mana a second ago, for the drain shown on the HUD.
    private static final java.util.Map<ServerPlayer, Double> LAST_MANA = new java.util.WeakHashMap<>();

    private static final float FLY_SPEED = 0.05F;
    private static final net.minecraft.resources.ResourceLocation LEAP = MagicBoom.id("forbidden_leap");

    // Mana is taken this often, so stopping in the air is felt at once.
    private static final int PAY_TICKS = 5;
    private static final double PAY_SECONDS = PAY_TICKS / 20.0;
    // Where each flyer was at the last payment.
    private static final java.util.Map<ServerPlayer, net.minecraft.world.phys.Vec3> LAST_SPOT = new java.util.WeakHashMap<>();

    /** Whether a flyer stayed put since the last payment; a little drift still counts. */
    public static boolean hovering(net.minecraft.world.phys.Vec3 before, net.minecraft.world.phys.Vec3 now) {
        return before.distanceToSqr(now) < 0.25;
    }

    private ForbiddenArmor() {
    }

    public static void init() {
        dev.architectury.event.events.common.EntityEvent.LIVING_HURT.register((victim, source, amount) -> hurt(victim, source));
        TickEvent.PLAYER_POST.register(player -> {
            if (player instanceof ServerPlayer server) {
                tick(server, server.tickCount % PAY_TICKS == 0);
            }
        });
    }

    private static final float THORNS_DAMAGE = 3.0F;
    private static final double KNOCKBACK_RESISTANCE = 0.5;
    // Aqua Affinity's own number: the base 0.2 under water becomes 1.
    private static final double AQUA_AFFINITY = 4.0;
    private static final net.minecraft.resources.ResourceLocation AQUA = MagicBoom.id("forbidden_aqua");
    private static final net.minecraft.resources.ResourceLocation STEADY = MagicBoom.id("forbidden_steady");

    /** The passives that answer damage: the boots take a fall, the robe's thorns prick a close attacker. */
    public static dev.architectury.event.EventResult hurt(LivingEntity victim, net.minecraft.world.damagesource.DamageSource source) {
        if (!(victim instanceof ServerPlayer player)) {
            return dev.architectury.event.EventResult.pass();
        }
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FALL) && isPiece(player.getItemBySlot(EquipmentSlot.FEET), EquipmentSlot.FEET)) {
            return dev.architectury.event.EventResult.interruptFalse();
        }
        // Not while the last hit's protection lasts, and never in answer to thorns.
        if (source.getDirectEntity() instanceof LivingEntity attacker && attacker != player && player.invulnerableTime <= 10
                && !source.is(net.minecraft.world.damagesource.DamageTypes.THORNS)
                && isPiece(player.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST)) {
            attacker.hurt(player.damageSources().thorns(player), THORNS_DAMAGE);
        }
        return dev.architectury.event.EventResult.pass();
    }

    /** Puts the modifier at this amount, or takes it off at 0; touched only on a change, which is synced. */
    private static void modifier(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                 net.minecraft.resources.ResourceLocation id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (amount == 0) {
            instance.removeModifier(id);
        } else if (instance.getModifier(id) == null || instance.getModifier(id).amount() != amount) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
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

    /** The five settings. Jump is in tenths of a block, run in tenths of the sprint speed. */
    public enum Knob {
        SIGHT(EquipmentSlot.HEAD, 12, 128, 24, 4),
        FLIGHT(EquipmentSlot.CHEST, 50, 400, 100, 10),
        CLIMB(EquipmentSlot.CHEST, 50, 400, 100, 10),
        JUMP(EquipmentSlot.LEGS, 15, 100, 30, 5),
        RUN(EquipmentSlot.FEET, 15, 100, 20, 5);

        public final EquipmentSlot slot;
        public final int min;
        public final int max;
        public final int normal;
        public final int step;

        Knob(EquipmentSlot slot, int min, int max, int normal, int step) {
            this.slot = slot;
            this.min = min;
            this.max = max;
            this.normal = normal;
            this.step = step;
        }

        public static Knob of(EquipmentSlot slot, boolean climb) {
            return climb ? CLIMB : java.util.Arrays.stream(values()).filter(knob -> knob.slot == slot).findFirst().orElseThrow();
        }

        /** What a setting multiplies the cost by: in step with it up to normal, logarithmically past it. */
        public double factor(int value) {
            double ratio = value / (double) normal;
            return ratio > 1.0 ? 1.0 + Math.log(ratio) / Math.log(2.0) : ratio;
        }
    }

    /** The setting on the worn piece, its normal one when never set. */
    public static int value(LivingEntity wearer, Knob knob) {
        return Math.clamp(wearer.getItemBySlot(knob.slot).getOrDefault(
                (knob == Knob.CLIMB ? ModDataComponents.ABILITY_CLIMB : ModDataComponents.ABILITY_POWER).get(), knob.normal),
                knob.min, knob.max);
    }

    /** Mana per second of an ability whose settings multiply its cost by these; flight averages its two. */
    public static double cost(double base, double... factors) {
        return base * java.util.Arrays.stream(factors).average().orElse(1.0);
    }

    /** Sets a worn piece's setting, as the player asked. */
    public static void tune(ServerPlayer player, EquipmentSlot slot, boolean climb, int value) {
        if (!isPiece(player.getItemBySlot(slot), slot) || climb && slot != EquipmentSlot.CHEST) {
            return;
        }
        Knob knob = Knob.of(slot, climb);
        player.getItemBySlot(slot).set((climb ? ModDataComponents.ABILITY_CLIMB : ModDataComponents.ABILITY_POWER).get(),
                Math.clamp(value, knob.min, knob.max));
        tick(player, false);
    }

    /** The upward speed a jump needs to reach this height, under vanilla's gravity and drag. */
    public static double jumpSpeed(double height) {
        double low = 0.0;
        double high = 4.0;
        for (int i = 0; i < 40; i++) {
            double middle = (low + high) / 2;
            double reached = 0.0;
            for (double speed = middle; speed > 0; speed = (speed - 0.08) * 0.98) {
                reached += speed;
            }
            if (reached < height) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return high;
    }

    /** Whether the armor may hand out or take back flight: creative and spectator keep their own. */
    public static boolean grantsFlight(boolean robeOn, boolean creative, boolean spectator) {
        return robeOn && !creative && !spectator;
    }

    /** One tick of the abilities; {@code pay} is true four times a second. */
    public static void tick(ServerPlayer player, boolean pay) {
        ForbiddenArmorConfig config = ServerConfigLoader.get().forbiddenArmor();
        var mana = ManaService.get(player);
        if (mana.current() >= mana.max()) {
            SLOTS.forEach(slot -> player.getItemBySlot(slot).remove(ModDataComponents.ABILITY_RESTING.get()));
        }

        int range = value(player, Knob.SIGHT);
        int forward = value(player, Knob.FLIGHT);
        int climb = value(player, Knob.CLIMB);
        int height = value(player, Knob.JUMP);
        int sprint = value(player, Knob.RUN);
        double sightCost = cost(config.sightMana(), Knob.SIGHT.factor(range));
        double flightCost = cost(config.flightMana(), Knob.FLIGHT.factor(forward), Knob.CLIMB.factor(climb));
        double leapCost = cost(config.leapMana(), Knob.JUMP.factor(height));
        double swiftCost = cost(config.swiftMana(), Knob.RUN.factor(sprint));

        boolean sight = isOn(player, EquipmentSlot.HEAD) && paid(player, EquipmentSlot.HEAD, pay ? sightCost : 0);
        if (sight && (player.tickCount % 20 == 0 || !player.hasEffect(MobEffects.NIGHT_VISION))) {
            // Longer than vanilla's 10 s blink warning.
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, false, false));
            player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range), other -> other != player)
                    .forEach(other -> other.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false)));
        }

        boolean leap = isOn(player, EquipmentSlot.LEGS) && paid(player, EquipmentSlot.LEGS, pay ? leapCost : 0);
        modifier(player, Attributes.JUMP_STRENGTH, LEAP,
                leap ? jumpSpeed(height / 10.0) - player.getAttribute(Attributes.JUMP_STRENGTH).getBaseValue() : 0,
                AttributeModifier.Operation.ADD_VALUE);
        if (leap) {
            player.fallDistance = 0.0F;
        }

        boolean swift = isOn(player, EquipmentSlot.FEET) && player.isSprinting()
                && paid(player, EquipmentSlot.FEET, pay ? swiftCost : 0);
        modifier(player, Attributes.MOVEMENT_SPEED, SPEED, swift ? sprint / 10.0 - 1.0 : 0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        modifier(player, Attributes.SUBMERGED_MINING_SPEED, AQUA,
                isPiece(player.getItemBySlot(EquipmentSlot.HEAD), EquipmentSlot.HEAD) ? AQUA_AFFINITY : 0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modifier(player, Attributes.KNOCKBACK_RESISTANCE, STEADY,
                isPiece(player.getItemBySlot(EquipmentSlot.LEGS), EquipmentSlot.LEGS) ? KNOCKBACK_RESISTANCE : 0,
                AttributeModifier.Operation.ADD_VALUE);

        // Hanging still in the air costs next to nothing, whatever the speeds are set to.
        if (pay && player.getAbilities().flying) {
            net.minecraft.world.phys.Vec3 before = LAST_SPOT.put(player, player.position());
            if (before != null && hovering(before, player.position())) {
                flightCost = config.hoverMana();
            }
        } else if (pay) {
            LAST_SPOT.remove(player);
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
                double net = before != null ? (before - left) / PAY_SECONDS : paidTotal;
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

    /** Takes the mana; without enough of it the ability ends at once and rests until the mana is full. */
    private static boolean paid(ServerPlayer player, EquipmentSlot slot, double cost) {
        if (cost <= 0 || ManaService.spend(player, cost * PAY_SECONDS)) {
            return true;
        }
        player.getItemBySlot(slot).set(ModDataComponents.ABILITY_RESTING.get(), true);
        player.displayClientMessage(Component.translatable("message.magicboom.armor.no_mana"), true);
        return false;
    }
}
