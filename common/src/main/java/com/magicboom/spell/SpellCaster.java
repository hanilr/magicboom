package com.magicboom.spell;

import com.magicboom.MagicBoom;
import com.magicboom.book.BookEntry;
import com.magicboom.book.SpellBook;
import com.magicboom.config.ServerConfig;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.item.SpellBookItem;
import com.magicboom.mana.ManaService;
import com.magicboom.network.CastSpellPayload;
import com.magicboom.network.MagicBoomNetwork;
import com.magicboom.network.SpellFeedbackPayload;
import com.magicboom.spell.cast.CastCheck;
import com.magicboom.spell.cast.CastResult;
import com.magicboom.spell.effect.SpellContext;
import com.magicboom.spell.effect.SpellEffect;
import com.magicboom.spell.effect.SpellEffects;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/**
 * The single entry point for every cast, whatever the casting path ({@code docs/tech.md}
 * section 3.2). The checks live in {@link CastCheck}; this class applies their result to the
 * world and always answers the caster with feedback.
 */
public final class SpellCaster {
    /**
     * Damage type for an unknown incantation; its death message is
     * {@code death.attack.magicboom.mistype}.
     */
    public static final ResourceKey<DamageType> MISTYPE_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, MagicBoom.id("mistype"));

    /**
     * Verbal casting always casts at full power ({@code docs/design.md} section 2).
     */
    private static final double VERBAL_POWER = 1.0;

    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/cast");

    private SpellCaster() {
    }

    /**
     * Casts the spell whose incantation the player typed and returns what happened. Spectators
     * and dead players cannot cast; they get {@link CastResult#INVALID_INPUT} and no feedback.
     */
    public static CastResult castVerbal(ServerPlayer player, String typed) {
        if (player.isSpectator() || !player.isAlive()) {
            return CastResult.INVALID_INPUT;
        }
        ServerLevel level = player.serverLevel();
        ServerConfig config = ServerConfigLoader.get();
        long now = level.getServer().overworld().getGameTime();
        PlayerData data = PlayerDataStore.get(level, player.getUUID());

        CastCheck.Outcome outcome = CastCheck.verbal(typed, SpellRegistry.INSTANCE, data, ManaService.get(player),
                config, now);
        CastResult result = outcome.result();

        if (result == CastResult.MISTYPE) {
            // DamageSources.source(key) is private in vanilla, so the source is built from the holder.
            DamageSource mistype = new DamageSource(
                    level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(MISTYPE_DAMAGE));
            player.hurt(mistype, (float) config.mistypeDamage());
        } else if (result == CastResult.SUCCESS) {
            result = applySpell(player, outcome.spell().orElseThrow(), now, VERBAL_POWER, 1.0);
        }

        String name = outcome.spell().flatMap(Spell::displayName).orElse(typed.trim());
        sendFeedback(player, new SpellFeedbackPayload(result, shorten(name), outcome.cooldownSeconds()));
        return result;
    }

    /**
     * Casts the selected spell of the book in the given hand and returns what happened. The book
     * speaks the spell, so it need not be learned; it is cast at the power of its entry's cast
     * level, and the book item shows the spell's cooldown ({@code docs/systems.md} section 3).
     */
    public static CastResult castBook(ServerPlayer player, InteractionHand hand) {
        if (player.isSpectator() || !player.isAlive()) {
            return CastResult.INVALID_INPUT;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof SpellBookItem item)) {
            return CastResult.UNAVAILABLE;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getServer().overworld().getGameTime();
        PlayerData data = PlayerDataStore.get(level, player.getUUID());

        Optional<SpellBook> book = item.book();
        Optional<BookEntry> entry = book.flatMap(found -> SpellBookItem.selectedEntry(stack, found, SpellRegistry.INSTANCE));
        Optional<Spell> spell = entry.flatMap(found -> SpellRegistry.INSTANCE.get(found.spell()));
        CastCheck.Outcome outcome = CastCheck.book(spell, data, ManaService.get(player), ServerConfigLoader.get(), now);
        CastResult result = outcome.result();

        if (result == CastResult.SUCCESS) {
            Spell cast = spell.orElseThrow();
            result = applySpell(player, cast, now, book.orElseThrow().power(entry.orElseThrow().castLevel()), 1.0);
            if (result == CastResult.SUCCESS) {
                SpellBookItem.showSelectedCooldown(player, stack);
            }
        }

        // A book may hold a spell without an incantation; its id names it in the feedback then.
        String name = spell.map(found -> found.displayName().orElse(found.id().getPath()))
                .or(() -> entry.map(found -> found.spell().getPath()))
                .orElse("");
        sendFeedback(player, new SpellFeedbackPayload(result, shorten(name), outcome.cooldownSeconds()));
        return result;
    }

    /**
     * Runs an allowed spell at the given power. Mana and the cooldown are only paid when the
     * effect did something. The cooldown is the spell's own times the multiplier (a wand's size),
     * rounded to whole ticks, and is stored under {@link Spell#baseId()}, so a variant shares it.
     * Callers have already run the checks; GameTests call it to cast a spell directly.
     */
    public static CastResult applySpell(ServerPlayer player, Spell spell, long now, double power, double cooldownMultiplier) {
        Optional<SpellEffect> effect = SpellEffects.get(spell.effect());
        if (effect.isEmpty()) {
            // The data loader rejects unknown effects, so this only happens if the two disagree.
            LOGGER.error("Spell {} names unknown effect {}", spell.id(), spell.effect());
            return CastResult.NO_TARGET;
        }
        if (!effect.get().apply(new SpellContext(player, spell, power))) {
            return CastResult.NO_TARGET;
        }

        ManaService.spend(player, spell.manaCost());
        long cooldown = Math.round(spell.cooldownTicks() * cooldownMultiplier);
        if (cooldown > 0) {
            PlayerDataStore.setCooldownEnd(player.serverLevel(), player.getUUID(), spell.baseId(), now + cooldown);
        }
        playCastEffects(player, spell);
        return CastResult.SUCCESS;
    }

    /**
     * Plays the spell's sound for everyone nearby and puts its particles around the caster.
     */
    private static void playCastEffects(ServerPlayer player, Spell spell) {
        ServerLevel level = player.serverLevel();
        SpellSounds.resolve(spell.sound())
                .map(BuiltInRegistries.SOUND_EVENT::get)
                .ifPresent(sound -> playSound(level, player, sound));
        spell.particle()
                .map(BuiltInRegistries.PARTICLE_TYPE::get)
                .filter(SimpleParticleType.class::isInstance)
                .map(SimpleParticleType.class::cast)
                .ifPresent(particle -> level.sendParticles(particle, player.getX(), player.getY() + 1.0, player.getZ(),
                        16, 0.4, 0.6, 0.4, 0.02));
    }

    private static void playSound(ServerLevel level, ServerPlayer player, SoundEvent sound) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void sendFeedback(ServerPlayer player, SpellFeedbackPayload payload) {
        MagicBoomNetwork.sendToPlayer(player, payload);
    }

    // The feedback payload carries at most as many characters as the cast box accepts.
    private static String shorten(String name) {
        return name.length() <= CastSpellPayload.MAX_LENGTH ? name : name.substring(0, CastSpellPayload.MAX_LENGTH);
    }
}
