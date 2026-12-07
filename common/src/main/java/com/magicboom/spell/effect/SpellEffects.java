package com.magicboom.spell.effect;

import com.magicboom.MagicBoom;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Maps the {@code effect} id in spell JSON to the class that runs it. A spell whose effect id is
 * not listed here is rejected when the spell data loads.
 */
public final class SpellEffects {
    private static final Map<ResourceLocation, SpellEffect> EFFECTS = effects();

    private SpellEffects() {
    }

    private static Map<ResourceLocation, SpellEffect> effects() {
        Map<ResourceLocation, SpellEffect> effects = new LinkedHashMap<>();
        effects.put(MagicBoom.id("soul_drain"), new ForbiddenEffects.SoulDrain());
        effects.put(MagicBoom.id("summon_servants"), new ForbiddenEffects.SummonServants());
        effects.put(MagicBoom.id("dominate"), new ForbiddenEffects.Dominate());
        effects.put(MagicBoom.id("plague"), new ForbiddenEffects.Pestilence());
        effects.put(MagicBoom.id("blood_pact"), new ForbiddenEffects.BloodPact());
        effects.put(MagicBoom.id("oblivion"), new ForbiddenEffects.Oblivion());
        effects.put(MagicBoom.id("steal_health"), new ForbiddenEffects.StealHealth());
        effects.put(MagicBoom.id("unmake"), new ForbiddenEffects.Unmake());
        effects.put(MagicBoom.id("heal"), new HealEffect());
        effects.put(MagicBoom.id("ward"), new WardEffect());
        effects.put(MagicBoom.id("teleport"), new TeleportEffect());
        effects.put(MagicBoom.id("place_light"), new PlaceLightEffect());
        effects.put(MagicBoom.id("projectile_damage"), new ProjectileDamageEffect());
        effects.put(MagicBoom.id("cone_push"), new ConeEffect.Push());
        effects.put(MagicBoom.id("cone_fire"), new ConeEffect.Fire());
        effects.put(MagicBoom.id("armor_piercing_strike"), new ArmorPiercingStrikeEffect());
        effects.put(MagicBoom.id("lightning_strike"), new LightningStrikeEffect());
        effects.put(MagicBoom.id("target_status"), new StatusEffects.OnTarget());
        effects.put(MagicBoom.id("levitate"), new StatusEffects.Levitate());
        effects.put(MagicBoom.id("area_status"), new StatusEffects.InArea());
        effects.put(MagicBoom.id("self_status"), new StatusEffects.OnSelf());
        effects.put(MagicBoom.id("cleanse"), new StatusEffects.Cleanse());
        effects.put(MagicBoom.id("unlock"), new UnlockEffect());
        effects.put(MagicBoom.id("disarm"), new DisarmEffect());
        effects.put(MagicBoom.id("glide"), new GlideEffect());
        effects.put(MagicBoom.id("mirror_ward"), new MirrorWard());
        effects.put(MagicBoom.id("beam"), new BeamEffect());
        effects.put(MagicBoom.id("confuse"), new StatusEffects.OnNonBoss());
        effects.put(MagicBoom.id("swap"), new SwapEffect());
        effects.put(MagicBoom.id("polymorph"), new PolymorphEffect());
        effects.put(MagicBoom.id("repair"), new RepairEffect());
        effects.put(MagicBoom.id("recall"), new RecallEffect());
        effects.put(MagicBoom.id("enchant"), new EnchantEffect());
        effects.put(MagicBoom.id("pocket"), new PocketEffect());
        effects.put(MagicBoom.id("portal"), new PortalEffect());
        effects.put(MagicBoom.id("sentry"), new SentryEffect());
        effects.put(MagicBoom.id("area_burst"), new AreaBurstEffect());
        effects.put(MagicBoom.id("chain"), new ChainEffect());
        effects.put(MagicBoom.id("meteor"), new MeteorEffect());
        effects.put(MagicBoom.id("barrier"), new BarrierEffect());
        effects.put(MagicBoom.id("thorns"), new ThornsEffect());
        effects.put(MagicBoom.id("target_damage_status"), new StatusEffects.DamageAndStatus());
        effects.put(MagicBoom.id("non_boss_status"), new StatusEffects.OnNonBoss());
        effects.put(MagicBoom.id("familiar"), new FamiliarEffect());
        effects.put(MagicBoom.id("pull"), new PullEffect());
        effects.put(MagicBoom.id("dash"), new DashEffect());
        effects.put(MagicBoom.id("water_walk"), new WaterWalkEffect());
        effects.put(MagicBoom.id("whirlwind"), new WhirlwindEffect());
        effects.put(MagicBoom.id("dispel"), new DispelEffect());
        effects.put(MagicBoom.id("aegis"), new AegisEffect());
        effects.put(MagicBoom.id("last_stand"), new LastStandEffect());
        effects.put(MagicBoom.id("sanctuary"), new SanctuaryEffect());
        effects.put(MagicBoom.id("silence"), new HoldEffect(false));
        effects.put(MagicBoom.id("sleep"), new HoldEffect(true));
        effects.put(MagicBoom.id("fear"), new FearEffect());
        effects.put(MagicBoom.id("siphon"), new SiphonEffect());
        return Map.copyOf(effects);
    }

    public static Optional<SpellEffect> get(ResourceLocation id) {
        return Optional.ofNullable(EFFECTS.get(id));
    }

    public static Set<ResourceLocation> ids() {
        return EFFECTS.keySet();
    }
}
