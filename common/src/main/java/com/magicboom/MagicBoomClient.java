package com.magicboom;

import com.magicboom.block.ModBlocks;
import com.magicboom.plant.ModPlants;
import com.magicboom.client.BookInput;
import com.magicboom.client.GlideMotion;
import com.magicboom.client.KeeperRenderer;
import dev.architectury.registry.client.rendering.RenderTypeRegistry;
import net.minecraft.client.renderer.RenderType;
import com.magicboom.client.BookScreen;
import com.magicboom.client.CastKeys;
import com.magicboom.client.ClientBookData;
import com.magicboom.client.ClientConfigLoader;
import com.magicboom.client.ClientManaState;
import com.magicboom.client.ClientNetwork;
import com.magicboom.client.ClientWandData;
import com.magicboom.client.ClientWizardState;
import com.magicboom.client.WandCraftingScreen;
import com.magicboom.client.WandRadialScreen;
import com.magicboom.client.WandRepairScreen;
import com.magicboom.menu.ModMenus;
import dev.architectury.platform.Platform;
import dev.architectury.registry.menu.MenuRegistry;
import com.magicboom.item.ModItems;
import com.magicboom.wand.WandItem;
import dev.architectury.registry.client.rendering.ColorHandlerRegistry;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Item;
import com.magicboom.client.ManaHud;
import dev.architectury.event.events.client.ClientPlayerEvent;
import net.minecraft.client.Minecraft;
import com.magicboom.client.ClientParticles;
import com.magicboom.client.PolymorphChickenRenderer;
import com.magicboom.client.SchoolRenderers;
import com.magicboom.client.FamiliarRenderer;
import com.magicboom.client.SentryRenderer;
import com.magicboom.client.SpellProjectileRenderer;
import com.magicboom.entity.ModEntities;
import com.magicboom.item.SpellBookItem;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;

/**
 * Client-only entry point. Each loader calls it once on the physical client, after
 * {@link MagicBoom#init()}; nothing here may run on a dedicated server.
 */
public final class MagicBoomClient {
    private MagicBoomClient() {
    }

    public static void init() {
        // Display settings first, since the HUD reads them.
        ClientConfigLoader.load();
        ClientNetwork.init();
        ClientParticles.init();
        // Pervenire keeps the glider's speed; players move on their own client.
        GlideMotion.init();
        CastKeys.init();
        com.magicboom.client.ArmorAbilities.init();
        com.magicboom.client.AccessoryButton.init();
        com.magicboom.client.DreamOverlay.init();
        ManaHud.init();
        // Sneak + right-click with a spell book opens its selection screen, from the raw click
        // (works while the book is on cooldown) and from item use (a keyboard-bound use key).
        BookInput.init();
        SpellBookItem.screenOpener = (hand, stack) -> Minecraft.getInstance().setScreen(new BookScreen(hand, stack.getHoverName()));
        // The same click on a wand opens its radial menu (BookInput handles the raw click too).
        WandItem.screenOpener = (hand, stack) -> Minecraft.getInstance().setScreen(new WandRadialScreen(hand, stack.getHoverName()));
        // A new connection starts with a hidden, empty bar until the server sends mana.
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> {
            ClientManaState.reset();
            ClientBookData.reset();
            ClientWandData.reset();
            ClientWizardState.reset();
        });
        // Wand tooltips name the spells from the synced wand parts; the tip layer takes the
        // wand's color (layer 1 of the generated item models).
        WandItem.partLookup = ClientWandData::part;
        for (RegistrySupplier<Item> wand : ModItems.WANDS) {
            // A dyed uniform's icon takes the dye; undyed it keeps its colors (DyedUniformMixin).
            net.minecraft.core.registries.BuiltInRegistries.ITEM.stream()
                    .filter(item -> item.getDescriptionId().startsWith("item.magicboom.uniform_")
                            && !item.getDescriptionId().contains("forbidden"))
                    .forEach(uniform -> ColorHandlerRegistry.registerItemColors(
                            (stack, layer) -> net.minecraft.world.item.component.DyedItemColor.getOrDefault(stack, -1), uniform));
            ColorHandlerRegistry.registerItemColors((stack, layer) -> layer == 1 && stack.getItem() instanceof WandItem item
                    ? FastColor.ARGB32.opaque(item.color().tint()) : -1, wand);
        }
        EntityRendererRegistry.register(ModEntities.SPELL_PROJECTILE, SpellProjectileRenderer::new);
        EntityRendererRegistry.register(ModEntities.KEEPER, KeeperRenderer::new);
        EntityRendererRegistry.register(ModEntities.ISLAND_GUARDIAN, KeeperRenderer.Guardian::new);
        EntityRendererRegistry.register(ModEntities.WIZARD_VILLAGER, KeeperRenderer.Wizard::new);
        EntityRendererRegistry.register(ModEntities.MAGIC_GOLEM, com.magicboom.client.MagicCreatureRenderers.Golem::new);
        EntityRendererRegistry.register(ModEntities.MOONCALF, com.magicboom.client.MagicCreatureRenderers.Mooncalf::new);
        EntityRendererRegistry.register(ModEntities.EMBER_BOAR, com.magicboom.client.MagicCreatureRenderers.EmberBoar::new);
        EntityRendererRegistry.register(ModEntities.GLIMMERFOWL, com.magicboom.client.MagicCreatureRenderers.Glimmerfowl::new);
        // The Arcanum spells' entities: Pullus' chicken, Porta's ends (particles only), and Vigil.
        EntityRendererRegistry.register(ModEntities.POLYMORPH_CHICKEN, PolymorphChickenRenderer::new);
        EntityRendererRegistry.register(ModEntities.SPELL_PORTAL, net.minecraft.client.renderer.entity.NoopRenderer::new);
        EntityRendererRegistry.register(ModEntities.SENTRY, com.magicboom.client.CreatureBody.of("sentry"));
        EntityRendererRegistry.register(ModEntities.TRAINING_DUMMY, com.magicboom.client.CreatureBody.of("training_dummy"));
        EntityRendererRegistry.register(ModEntities.FAMILIAR, FamiliarRenderer::new);
        EntityRendererRegistry.register(ModEntities.RISEN_DEAD, com.magicboom.client.ServantRenderer::dead);
        EntityRendererRegistry.register(ModEntities.DEMON_SERVANT, com.magicboom.client.ServantRenderer::demon);
        // The Arcanum school: its two creatures and its master.
        EntityRendererRegistry.register(ModEntities.RUNE_CONSTRUCT, com.magicboom.client.CreatureBody.of("rune_construct"));
        EntityRendererRegistry.register(ModEntities.THREAD_WEAVER, com.magicboom.client.CreatureBody.of("thread_weaver"));
        EntityRendererRegistry.register(ModEntities.AETHERON, com.magicboom.client.CreatureBody.of("aetheron"));
        EntityRendererRegistry.register(ModEntities.MIRROR_WISP, com.magicboom.client.CreatureBody.of("mirror_wisp"));
        EntityRendererRegistry.register(ModEntities.MASTER_ARCANUM, SchoolRenderers.Master::new);
        // The Ignis school: its two normal creatures, its elite, its boss, and its master.
        EntityRendererRegistry.register(ModEntities.EMBER_IMP, com.magicboom.client.CreatureBody.of("ember_imp"));
        EntityRendererRegistry.register(ModEntities.CINDER_HOUND, com.magicboom.client.CreatureBody.of("cinder_hound"));
        EntityRendererRegistry.register(ModEntities.FLAME_WARDEN, com.magicboom.client.CreatureBody.of("flame_warden"));
        EntityRendererRegistry.register(ModEntities.PYRAXIS, com.magicboom.client.CreatureBody.of("pyraxis"));
        EntityRendererRegistry.register(ModEntities.MASTER_IGNIS, SchoolRenderers.Master::new);
        // The Terra school: its two normal creatures, its elite, its boss, and its master.
        EntityRendererRegistry.register(ModEntities.ROOT_CRAWLER, com.magicboom.client.CreatureBody.of("root_crawler"));
        EntityRendererRegistry.register(ModEntities.THORN_BEAST, com.magicboom.client.CreatureBody.of("thorn_beast"));
        EntityRendererRegistry.register(ModEntities.STONE_SENTINEL, com.magicboom.client.CreatureBody.of("stone_sentinel"));
        EntityRendererRegistry.register(ModEntities.TERRAMACH, com.magicboom.client.CreatureBody.of("terramach"));
        EntityRendererRegistry.register(ModEntities.MASTER_TERRA, SchoolRenderers.Master::new);
        // The Aer school: its two normal creatures, its elite, its boss, and its master.
        EntityRendererRegistry.register(ModEntities.GALE_WISP, com.magicboom.client.CreatureBody.of("gale_wisp"));
        EntityRendererRegistry.register(ModEntities.STORM_FALCON, com.magicboom.client.CreatureBody.of("storm_falcon"));
        EntityRendererRegistry.register(ModEntities.TEMPEST_HERALD, com.magicboom.client.CreatureBody.of("tempest_herald"));
        EntityRendererRegistry.register(ModEntities.ZEPHYROS, com.magicboom.client.CreatureBody.of("zephyros"));
        EntityRendererRegistry.register(ModEntities.MASTER_AER, SchoolRenderers.Master::new);
        // The Lumen school: its two normal creatures, its elite, its boss, and its master.
        EntityRendererRegistry.register(ModEntities.RADIANT_MOTH, com.magicboom.client.CreatureBody.of("radiant_moth"));
        EntityRendererRegistry.register(ModEntities.DAWN_SENTINEL, com.magicboom.client.CreatureBody.of("dawn_sentinel"));
        EntityRendererRegistry.register(ModEntities.LIGHT_WARDEN, com.magicboom.client.CreatureBody.of("light_warden"));
        EntityRendererRegistry.register(ModEntities.SOLARA, com.magicboom.client.CreatureBody.of("solara"));
        EntityRendererRegistry.register(ModEntities.MASTER_LUMEN, SchoolRenderers.Master::new);
        // The Umbra school: its two normal creatures, its elite, its boss, and its master.
        EntityRendererRegistry.register(ModEntities.DREAD_ENEMY, com.magicboom.client.CreatureBody.of("dread_enemy"));
        EntityRendererRegistry.register(ModEntities.SHADE, com.magicboom.client.CreatureBody.of("shade"));
        EntityRendererRegistry.register(ModEntities.MARAUDER, context -> new SchoolRenderers.RaiderRenderer<>(context, "marauder", 1.0F));
        EntityRendererRegistry.register(ModEntities.WILD_DRAGON, com.magicboom.client.LairBossRenderers::dragon);
        EntityRendererRegistry.register(ModEntities.ELDER_GOLEM, com.magicboom.client.LairBossRenderers::golem);
        EntityRendererRegistry.register(ModEntities.ANCIENT_BEAST, com.magicboom.client.LairBossRenderers::beast);
        EntityRendererRegistry.register(ModEntities.PRIMORDIAL_CHIMERA, com.magicboom.client.LairBossRenderers::chimera);
        EntityRendererRegistry.register(ModEntities.HEXER, com.magicboom.client.HexerRenderer::new);
        EntityRendererRegistry.register(ModEntities.WARLORD, context -> new SchoolRenderers.RaiderRenderer<>(context, "warlord", 1.2F));
        dev.architectury.registry.client.level.entity.EntityModelLayerRegistry.register(com.magicboom.client.StalkerModel.LAYER, com.magicboom.client.StalkerModel::createLayer);
        EntityRendererRegistry.register(ModEntities.LURKER, context -> new SchoolRenderers.StalkerRenderer<>(context, "lurker", 1.0F));
        EntityRendererRegistry.register(ModEntities.REAVER, context -> new SchoolRenderers.StalkerRenderer<>(context, "reaver", 1.1F));
        EntityRendererRegistry.register(ModEntities.PHANTOM, context -> new SchoolRenderers.StalkerRenderer<>(context, "phantom", 1.0F));
        EntityRendererRegistry.register(ModEntities.RUIN_WARDEN, context -> new SchoolRenderers.StalkerRenderer<>(context, "ruin_warden", 1.35F));
        EntityRendererRegistry.register(ModEntities.HELPER, com.magicboom.client.KeeperRenderer.Servant::new);
        EntityRendererRegistry.register(ModEntities.GRAVE_WISP, com.magicboom.client.CreatureBody.of("grave_wisp"));
        EntityRendererRegistry.register(ModEntities.HOLLOW_KNIGHT, com.magicboom.client.CreatureBody.of("hollow_knight"));
        EntityRendererRegistry.register(ModEntities.TENEBRIS, com.magicboom.client.CreatureBody.of("tenebris"));
        EntityRendererRegistry.register(ModEntities.MASTER_UMBRA, SchoolRenderers.Master::new);
        dev.architectury.event.events.client.ClientTooltipEvent.ITEM.register((stack, lines, context, flag) -> {
            com.magicboom.item.Crystal crystal = stack.get(com.magicboom.item.ModDataComponents.CRYSTAL.get());
            if (crystal != null) {
                lines.add(net.minecraft.network.chat.Component.translatable("tooltip.magicboom.crystal",
                        net.minecraft.network.chat.Component.translatable("school.magicboom." + crystal.school().getSerializedName()),
                        crystal.level()).withStyle(net.minecraft.ChatFormatting.AQUA));
            }
        });
        // Fluids have no block model to carry a render type, so both loaders need this.
        // At setup: NeoForge has not registered the fluids yet while this runs.
        dev.architectury.event.events.client.ClientLifecycleEvent.CLIENT_SETUP.register(minecraft -> {
            com.magicboom.block.ModFluids.SOURCE.values().forEach(fluid -> RenderTypeRegistry.register(RenderType.translucent(), fluid.get()));
            com.magicboom.block.ModFluids.FLOWING.values().forEach(fluid -> RenderTypeRegistry.register(RenderType.translucent(), fluid.get()));
        });
        // The portal surface is see-through. NeoForge reads this from the block model's
        // render_type; Fabric needs it registered here.
        if (Platform.isFabric()) {
            RenderTypeRegistry.register(RenderType.translucent(), ModBlocks.REGNUM_PORTAL.get());
            ModPlants.LEAVES.values().forEach(leaves -> RenderTypeRegistry.register(RenderType.cutoutMipped(), leaves.get()));
            ModPlants.SAPLINGS.values().forEach(sapling -> RenderTypeRegistry.register(RenderType.cutout(), sapling.get()));
            RenderTypeRegistry.register(RenderType.cutout(), ModPlants.ECHINACEA.get());
            RenderTypeRegistry.register(RenderType.cutout(), com.magicboom.block.ModBlocks.BANNER_ARCANUM.get());
            RenderTypeRegistry.register(RenderType.cutout(), ModPlants.POTTED_ECHINACEA.get());
            for (String wood : com.magicboom.plant.ModDreadwood.WOODS) {
                RenderTypeRegistry.register(RenderType.cutoutMipped(), com.magicboom.plant.ModDreadwood.leaves(wood));
                RenderTypeRegistry.register(RenderType.cutout(), com.magicboom.plant.ModDreadwood.sapling(wood));
            }
        }
        // On Fabric the menu types exist by now; NeoForge registers the screens from its own
        // event in MagicBoomNeoForgeClient, because they are not registered yet at this point.
        if (Platform.isFabric()) {
            registerMenuScreens();
        }
    }

    /**
     * Ties each wand table menu to its screen. Call once the menu types are registered.
     */
    public static void registerMenuScreens() {
        MenuRegistry.registerScreenFactory(ModMenus.WAND_CRAFTING.get(), WandCraftingScreen::new);
        MenuRegistry.registerScreenFactory(ModMenus.WAND_REPAIR.get(), WandRepairScreen::new);
        MenuRegistry.registerScreenFactory(ModMenus.ACCESSORIES.get(), com.magicboom.client.AccessoryScreen::new);
    }
}
