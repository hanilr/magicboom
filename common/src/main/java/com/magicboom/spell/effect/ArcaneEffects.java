package com.magicboom.spell.effect;

import com.magicboom.MagicBoom;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/**
 * The marker mob effects of the Arcanum spells. Each is synced to clients like any effect, shows
 * its icon, and ends on its own; the spells give them with the spell's {@code duration_ticks}.
 *
 * <ul>
 *   <li>{@code marked} ({@code mark}, Nota): the bearer takes {@code amount} more damage from every
 *       source (applied by {@code mixin/LivingEntityMixin}).</li>
 *   <li>{@code confused} ({@code confuse}, Perturbo): a player's movement keys are reversed on their
 *       own client ({@code mixin/client/KeyboardInputMixin}); a mob forgets its target and
 *       stumbles somewhere random every second.</li>
 *   <li>{@code mirror_ward} ({@code mirror_ward}, Reddo): the next spell that lands on the bearer
 *       is cast back at its caster ({@link MirrorWard}).</li>
 * </ul>
 */
public final class ArcaneEffects {
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.MOB_EFFECT);

    /** The spell whose {@code amount} is the marked bearer's extra damage share. */
    public static final ResourceLocation MARK_SPELL = MagicBoom.id("mark");

    public static final RegistrySupplier<MobEffect> MARKED = EFFECTS.register("marked",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x7B3FA0) {
            });

    /** The elixir's doubled mana regeneration. */
    public static final RegistrySupplier<MobEffect> MANA_SURGE = EFFECTS.register("mana_surge",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x4FA8FF) {
            });

    public static final RegistrySupplier<MobEffect> CONFUSED = EFFECTS.register("confused",
            () -> new Confused(MobEffectCategory.HARMFUL, 0xB07FD0));

    public static final RegistrySupplier<MobEffect> MIRROR_WARD = EFFECTS.register("mirror_ward",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xD8C8F0) {
            });

    // How far a confused mob may stumble each time, horizontally and vertically.
    private static final int STUMBLE_RANGE = com.magicboom.config.Balance.i("ArcaneEffects.STUMBLE_RANGE", 5);
    private static final int STUMBLE_HEIGHT = com.magicboom.config.Balance.i("ArcaneEffects.STUMBLE_HEIGHT", 2);
    // A confused mob picks a new random spot this often, in ticks.
    private static final int STUMBLE_INTERVAL = com.magicboom.config.Balance.i("ArcaneEffects.STUMBLE_INTERVAL", 20);

    private ArcaneEffects() {
    }

    public static void init() {
        EFFECTS.register();
    }

    public static Holder<MobEffect> marked() {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(MARKED.get());
    }

    public static Holder<MobEffect> confused() {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(CONFUSED.get());
    }

    public static Holder<MobEffect> mirrorWard() {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(MIRROR_WARD.get());
    }

    /**
     * The damage a marked entity takes instead of {@code amount}: unchanged without the mark, or
     * when the mark spell is not loaded (a datapack removed it).
     */
    public static float markedDamage(LivingEntity victim, float amount) {
        if (!MARKED.isPresent() || !victim.hasEffect(marked())) {
            return amount;
        }
        double bonus = SpellRegistry.INSTANCE.get(MARK_SPELL).map(Spell::amount).orElse(0.0);
        return (float) (amount * (1.0 + bonus));
    }

    /**
     * Whether a client should reverse this player's movement keys.
     */
    public static boolean isConfused(LivingEntity entity) {
        return CONFUSED.isPresent() && entity.hasEffect(confused());
    }

    /**
     * A confused mob drops its target every tick and wanders to a random nearby spot every second.
     */
    private static final class Confused extends MobEffect {
        private Confused(MobEffectCategory category, int color) {
            super(category, color);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return true;
        }

        @Override
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity.level().isClientSide() || !(entity instanceof Mob mob)) {
                return true;
            }
            mob.setTarget(null);
            if (mob instanceof PathfinderMob walker && walker.tickCount % STUMBLE_INTERVAL == 0) {
                Vec3 spot = DefaultRandomPos.getPos(walker, STUMBLE_RANGE, STUMBLE_HEIGHT);
                if (spot != null) {
                    walker.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0);
                }
            }
            return true;
        }
    }
}
