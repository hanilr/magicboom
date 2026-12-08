package com.magicboom.spell;

import com.magicboom.MagicBoom;
import com.magicboom.book.BookEntry;
import com.magicboom.book.SpellBook;
import com.magicboom.config.ServerConfig;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.item.ModDataComponents;
import com.magicboom.item.SchoolUniform;
import com.magicboom.item.SpellBookItem;
import com.magicboom.wand.WandDurability;
import com.magicboom.wand.WandItem;
import com.magicboom.wand.WandPart;
import com.magicboom.wand.WandParts;
import com.magicboom.wand.WandState;
import com.magicboom.mana.ManaService;
import com.magicboom.network.CastSpellPayload;
import com.magicboom.progression.ForbiddenPoints;
import com.magicboom.progression.WizardXp;
import com.magicboom.network.MagicBoomNetwork;
import com.magicboom.network.SpellFeedbackPayload;
import com.magicboom.spell.cast.CastCheck;
import com.magicboom.spell.cast.CastResult;
import com.magicboom.spell.effect.SpellContext;
import com.magicboom.spell.effect.SpellEffect;
import com.magicboom.spell.effect.SpellEffects;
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

import java.util.List;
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
                config, now, spell -> SchoolUniform.manaCost(player, spell));
        CastResult result = outcome.result();

        if (result == CastResult.MISTYPE) {
            // DamageSources.source(key) is private in vanilla, so the source is built from the holder.
            DamageSource mistype = new DamageSource(
                    level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(MISTYPE_DAMAGE));
            player.hurt(mistype, (float) config.levelRow(data.wizardLevel()).mistypeDamage());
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
        com.magicboom.book.Tuning tuning = spell.isPresent()
                ? SpellBookItem.tuning(stack, book.orElseThrow(), entry.orElseThrow(), spell.get())
                : com.magicboom.book.Tuning.FULL;
        spell = spell.map(tuning::apply);
        CastCheck.Outcome outcome = CastCheck.book(spell, data, ManaService.get(player), ServerConfigLoader.get(), now,
                found -> SchoolUniform.manaCost(player, found));
        CastResult result = outcome.result();

        // The Forbidden Tome stays dumb for anyone the Keeper has not taught.
        if (result == CastResult.SUCCESS && spell.orElseThrow().forbidden() && !com.magicboom.progression.ForbiddenRitual.taught(player)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.magicboom.pact.not_taught"));
            return CastResult.UNAVAILABLE;
        }
        if (result == CastResult.SUCCESS) {
            Spell cast = spell.orElseThrow();
            result = applySpell(player, cast, now, book.orElseThrow().power(entry.orElseThrow().castLevel()) * tuning.power() / 100.0 * CastEnchants.power(player, stack),
                    CastEnchants.cooldown(player, stack));
            if (result == CastResult.SUCCESS) {
                SpellBookItem.showSelectedCooldown(player, stack);
            }
        }

        // A book may hold a spell without an incantation; its id names it in the feedback then.
        String name = spell.map(found -> found.displayName().orElse(found.id().toLanguageKey("spell")))
                .or(() -> entry.map(found -> found.spell().toLanguageKey("spell")))
                .orElse(stack.getDescriptionId());
        sendFeedback(player, new SpellFeedbackPayload(result, shorten(name), outcome.cooldownSeconds()));
        return result;
    }

    /**
     * Casts the active spell of the wand in the given hand and returns what happened
     * ({@code docs/design.md} section 4). The power is the wand size's power, times the bonus of a
     * spell book held in the offhand while the wand is in the main hand; the cooldown is stretched
     * by the size's multiplier. A refused cast the player could have avoided counts as a failed cast
     * and wears the wand ({@link WandDurability#wears}).
     */
    public static CastResult castWand(ServerPlayer player, InteractionHand hand) {
        if (player.isSpectator() || !player.isAlive()) {
            return CastResult.INVALID_INPUT;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof WandItem wand)) {
            return CastResult.UNAVAILABLE;
        }
        ServerLevel level = player.serverLevel();
        ServerConfig config = ServerConfigLoader.get();
        long now = level.getServer().overworld().getGameTime();
        WandState state = WandItem.state(stack, config);

        List<Optional<WandPart>> parts = WandParts.INSTANCE.parts(wand);
        Optional<WandPart> part = parts.get(state.selected());
        Optional<Spell> spell = part.flatMap(found -> SpellRegistry.INSTANCE.get(found.spell()));
        String name = spell.map(found -> found.displayName().orElse(found.id().toLanguageKey("spell")))
                .or(() -> part.map(found -> found.spell().toLanguageKey("spell")))
                .orElse("");

        if (state.broken()) {
            sendFeedback(player, new SpellFeedbackPayload(CastResult.WAND_BROKEN, shorten(name), 0));
            return CastResult.WAND_BROKEN;
        }

        PlayerData data = PlayerDataStore.get(level, player.getUUID());
        CastCheck.Outcome outcome = CastCheck.wand(spell, data, ManaService.get(player), config, now,
                found -> SchoolUniform.manaCost(player, found));
        CastResult result = outcome.result();
        if (result == CastResult.SUCCESS) {
            Optional<WandPart> size = parts.get(0);
            double power = size.map(WandPart::power).orElse(1.0) * offhandBookBonus(player, hand, config) * CastEnchants.power(player, stack);
            double cooldownMultiplier = size.map(WandPart::cooldownMultiplier).orElse(1.0) * CastEnchants.cooldown(player, stack);
            result = applySpell(player, spell.orElseThrow(), now, power, cooldownMultiplier);
        }
        // A cooldown the wand did not start itself (the same spell cast by voice, a book, or another
        // wand, or a relog, which drops vanilla item cooldowns) is shown on the first refusal, so
        // held clicks stop reaching the server instead of wearing the wand.
        if (result == CastResult.SUCCESS || result == CastResult.ON_COOLDOWN) {
            WandItem.showSelectedCooldown(player, stack);
        }
        if (WandDurability.wears(result)) {
            WandState worn = WandDurability.afterFailure(state,
                    () -> player.getRandom().nextIntBetweenInclusive(config.wandFailedCastsMin(), config.wandFailedCastsMax()));
            stack.set(ModDataComponents.WAND.get(), worn);
        }

        sendFeedback(player, new SpellFeedbackPayload(result, shorten(name), outcome.cooldownSeconds()));
        return result;
    }

    /**
     * The power multiplier of a spell book in the offhand: {@code 1 + bonus} for a wand cast from
     * the main hand, otherwise 1 ({@code docs/design.md} section 3).
     */
    private static double offhandBookBonus(ServerPlayer player, InteractionHand hand, ServerConfig config) {
        if (hand != InteractionHand.MAIN_HAND || !(player.getOffhandItem().getItem() instanceof SpellBookItem book)) {
            return 1.0;
        }
        return 1.0 + config.offhandBookBonus(book.bookId());
    }

    /**
     * Runs an allowed spell at the given power. Mana and the cooldown are only paid when the
     * effect did something. The power is raised by a worn Ignis uniform for an Ignis spell. The
     * cooldown is the spell's own times the multiplier (a wand's size)
     * and a carried artifact's, rounded to whole ticks, and is stored under {@link Spell#baseId()}, so a variant shares it.
     * Callers have already run the checks; GameTests call it to cast a spell directly.
     */
    public static CastResult applySpell(ServerPlayer player, Spell base, long now, double power, double cooldownMultiplier) {
        double reach = com.magicboom.rune.RuneStore.multiplier(player, base, com.magicboom.rune.Rune.REACH);
        Spell spell = reach == 1.0 ? base : base.withReach(reach);
        Optional<SpellEffect> effect = SpellEffects.get(spell.effect());
        if (effect.isEmpty()) {
            // The data loader rejects unknown effects, so this only happens if the two disagree.
            LOGGER.error("Spell {} names unknown effect {}", spell.id(), spell.effect());
            return CastResult.NO_TARGET;
        }
        double cast = power * SchoolUniform.powerMultiplier(player, spell) * com.magicboom.item.Crystal.power(player, spell.school())
                * com.magicboom.rune.RuneStore.multiplier(player, spell, com.magicboom.rune.Rune.POWER);
        // Blink asks first: the first cast only shows where it leads and costs nothing.
        if (effect.get() instanceof com.magicboom.spell.effect.TeleportEffect blink
                && !blink.confirm(new SpellContext(player, spell, cast))) {
            return CastResult.AIMING;
        }
        SpellFx.begin();
        if (!com.magicboom.spell.effect.SpellDamage.during(spell, () -> effect.get().apply(new SpellContext(player, spell, cast)))) {
            return CastResult.NO_TARGET;
        }

        // A worn Arcanum uniform takes part of an Arcanum spell's cost off.
        ManaService.spend(player, SchoolUniform.manaCost(player, spell));
        // A carried school artifact shortens cooldowns on top of the wand's multiplier.
        long cooldown = Math.round(spell.cooldownTicks() * cooldownMultiplier
                * com.magicboom.item.SchoolArtifacts.cooldownMultiplier(player)
                * com.magicboom.rune.RuneStore.multiplier(player, spell, com.magicboom.rune.Rune.HASTE));
        if (cooldown > 0) {
            PlayerDataStore.setCooldownEnd(player.serverLevel(), player.getUUID(), spell.baseId(), now + cooldown);
        }
        playCastEffects(player, spell);
        SpellFx.cast(player, spell, cast);
        WizardXp.castSucceeded(player);
        // The school's basic spell counts for its Trial of Knowledge, from any casting path.
        com.magicboom.quest.MasterService.spellCast(player, spell);
        // Forbidden magic always leaves its mark (docs/design.md section 8).
        if (spell.forbidden()) {
            ForbiddenPoints.add(player, spell.forbiddenPoints());
        }
        return CastResult.SUCCESS;
    }

    /**
     * Plays the spell's sound for everyone nearby; its look is drawn by {@link SpellFx}.
     */
    public static void playCastEffects(ServerPlayer player, Spell spell) {
        ServerLevel level = player.serverLevel();
        // Every spell has a sound of its own (tools/sounds.py); the old palette sound is the fallback.
        net.minecraft.sounds.SoundEvent own = com.magicboom.entity.ModSounds.get("spell." + spell.id().getPath());
        if (own != null) {
            playSound(level, player, own);
        } else {
            SpellSounds.resolve(spell.sound())
                    .map(BuiltInRegistries.SOUND_EVENT::get)
                    .ifPresent(sound -> playSound(level, player, sound));
        }
    }

    private static void playSound(ServerLevel level, ServerPlayer player, SoundEvent sound) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void sendFeedback(ServerPlayer player, SpellFeedbackPayload payload) {
        MagicBoomNetwork.sendToPlayer(player, payload);
    }

    // The feedback payload carries at most as many characters as the cast box accepts.
    private static String shorten(String name) {
        return name.length() <= SpellFeedbackPayload.MAX_NAME_LENGTH ? name : name.substring(0, SpellFeedbackPayload.MAX_NAME_LENGTH);
    }
}
