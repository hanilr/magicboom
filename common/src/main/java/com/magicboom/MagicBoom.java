package com.magicboom;

import com.magicboom.block.ModBlocks;
import com.magicboom.book.BookSync;
import com.magicboom.book.SpellBookLoader;
import com.magicboom.command.MagicBoomCommand;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.entity.ModEntities;
import com.magicboom.item.ModDataComponents;
import com.magicboom.item.ModItems;
import com.magicboom.item.SchoolItems;
import com.magicboom.item.SchoolUniform;
import com.magicboom.quest.MasterService;
import com.magicboom.world.SchoolSites;
import com.magicboom.mana.ManaService;
import com.magicboom.menu.ModMenus;
import com.magicboom.network.MagicBoomNetwork;
import com.magicboom.plant.ModPlants;
import com.magicboom.npc.GuardianService;
import com.magicboom.npc.KeeperService;
import com.magicboom.progression.ForbiddenPoints;
import com.magicboom.progression.SpellKills;
import com.magicboom.progression.WizardXp;
import com.magicboom.particle.ModParticles;
import com.magicboom.spell.effect.ArcaneEffects;
import com.magicboom.spell.effect.GlideEffect;
import com.magicboom.spell.effect.EnchantEffect;
import com.magicboom.spell.effect.MirrorWard;
import com.magicboom.spell.effect.PocketEffect;
import com.magicboom.spell.effect.ThornsEffect;
import com.magicboom.spell.effect.WardEffect;
import com.magicboom.spell.SpellDataLoader;
import com.magicboom.wand.WandPartsLoader;
import com.magicboom.world.ModStructures;
import com.magicboom.world.RegnumTravel;
import dev.architectury.registry.ReloadListenerRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;

import java.util.List;

/**
 * Shared constants and entry point for Magic Boom.
 */
public final class MagicBoom {
    public static final String MOD_ID = "magicboom";

    private MagicBoom() {
    }

    /**
     * Runs once per loader during mod initialization.
     */
    public static void init() {
        // Shared registries and event handlers are added here as milestones land.
        // The server config is read first so later registrations can use its values.
        ServerConfigLoader.load();
        // Registered content: the cast particles named by the spell JSON.
        ModParticles.init();
        // The light placed by Lux and the projectile fired by bolt spells.
        com.magicboom.block.ModFluids.init();
        ModBlocks.init();
        com.magicboom.entity.ModSounds.init();
        ModEntities.init();
        // The eight wand plants: logs, planks, leaves, saplings, Echinacea, and branches.
        ModPlants.init();
        com.magicboom.block.BuildingBlocks.init();
        // The ground woods of the Regnum: black, blood, and ghost logs and leaves.
        com.magicboom.plant.ModDreadwood.init();
        // The black shrine's structure and piece types; where it generates is worldgen data.
        ModStructures.init();
        // Essence drops, dread tides and wandering wizards on the Regnum ground.
        com.magicboom.world.GroundEvents.init();
        com.magicboom.world.VillageRaids.init();
        // Spell books and the component that stores their selected spell.
        ModDataComponents.init();
        com.magicboom.item.WaterBottleRecipe.init();
        com.magicboom.book.BookUpgradeRecipe.init();
        com.magicboom.item.CrystalRecipe.init();
        ModItems.init();
        // School materials, uniforms, the quest board's item, and the school creatures' spawn eggs.
        SchoolItems.init();
        // The Magic Boom page of the creative menu.
        com.magicboom.item.ModCreativeTab.init();
        // The wand tables' menus.
        ModMenus.init();
        // Spell data is reloaded from data/magicboom/spells/ on every datapack reload.
        ReloadListenerRegistry.register(PackType.SERVER_DATA, new SpellDataLoader(), id(SpellDataLoader.DIRECTORY));
        // Spell books load after spells, so their entries can be checked against the loaded spells.
        ReloadListenerRegistry.register(PackType.SERVER_DATA, new SpellBookLoader(), id(SpellBookLoader.DIRECTORY),
                List.of(id(SpellDataLoader.DIRECTORY)));
        // Wand parts load after spells, so a part naming a missing spell can be reported.
        ReloadListenerRegistry.register(PackType.SERVER_DATA, new WandPartsLoader(), id(WandPartsLoader.DIRECTORY),
                List.of(id(SpellDataLoader.DIRECTORY)));
        // Live mana: loaded on join, regenerated every tick, saved on quit and world save.
        ManaService.init();
        // Payloads: the verbal cast request and the feedback and mana sync answers.
        MagicBoomNetwork.init();
        // Wards end on a timer that the effect itself keeps.
        WardEffect.init();
        ThornsEffect.init();
        com.magicboom.spell.effect.WaterWalkEffect.init();
        com.magicboom.spell.effect.AegisEffect.init();
        com.magicboom.spell.effect.LastStandEffect.init();
        com.magicboom.spell.effect.SanctuaryEffect.init();
        com.magicboom.spell.effect.HoldEffect.init();
        com.magicboom.spell.effect.TeleportEffect.init();
        // Pervenire's glide: its mob effect and the tick that ends it on landing.
        GlideEffect.init();
        // The Arcanum spells' marker effects (marked, confused, mirror ward) and Reddo's copies.
        ArcaneEffects.init();
        MirrorWard.init();
        // Capio's lent enchantments are taken back on time, on drop, and on join; Sinus closes on time.
        EnchantEffect.init();
        PocketEffect.init();
        // Operator commands under /magicboom.
        MagicBoomCommand.init();
        // The wizard level for the client's HUD, sent on join and on every change.
        WizardXp.init();
        // Spell kills give XP; harming villager-type creatures with spells costs forbidden points.
        SpellKills.init();
        // The daily dawn check of forbidden points.
        ForbiddenPoints.init();
        com.magicboom.progression.DreadFight.init();
        com.magicboom.spell.effect.ForbiddenEffects.init();
        // The Keeper's dialogue: his right-click, the screens, and the choices sent back.
        KeeperService.init();
        // The Island Guardian, who teaches Pervenire on the Regnum hub.
        GuardianService.init();
        // The void below the Regnum's islands sends players home; older hubs get the new parts.
        RegnumTravel.init();
        // The schools: their masters' quests, the uniform's bonuses, discovery, and creatures.
        MasterService.init();
        com.magicboom.progression.ModAdvancements.init();
        SchoolUniform.init();
        com.magicboom.item.SchoolArtifacts.init();
        com.magicboom.item.Talismans.init();
        com.magicboom.item.ForbiddenArmor.init();
        com.magicboom.config.Balance.init();
        com.magicboom.item.Accessories.init();
        SchoolSites.init();
        com.magicboom.world.LairChests.init();
        com.magicboom.arena.ArenaService.init();
        // Book contents, wand parts, and learned spells for the client's screens and tooltips.
        BookSync.init();
    }

    /**
     * Creates a resource location in the Magic Boom namespace.
     */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
