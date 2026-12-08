package com.magicboom.entity;

import com.magicboom.MagicBoom;
import com.magicboom.npc.IslandGuardianEntity;
import com.magicboom.npc.KeeperEntity;
import com.magicboom.npc.SchoolMasterEntity;
import com.magicboom.npc.StillNpc;
import com.magicboom.spell.SpellSchool;
import dev.architectury.registry.level.entity.EntityAttributeRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.Optional;

/**
 * Magic Boom entities ({@code docs/registry.md} section 3).
 */
public final class ModEntities {
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(MagicBoom.MOD_ID, Registries.ENTITY_TYPE);

    public static final RegistrySupplier<EntityType<SpellProjectile>> SPELL_PROJECTILE = ENTITIES.register(
            "spell_projectile",
            () -> EntityType.Builder.<SpellProjectile>of(SpellProjectile::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build("spell_projectile"));

    // The Keeper is villager-sized and stays where the shrine put him.
    public static final RegistrySupplier<EntityType<KeeperEntity>> KEEPER = ENTITIES.register(
            "keeper",
            () -> EntityType.Builder.<KeeperEntity>of(KeeperEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .build("keeper"));

    // A wizard in a village on the Regnum's ground, the Keeper's size.
    public static final RegistrySupplier<EntityType<com.magicboom.npc.WizardVillagerEntity>> WIZARD_VILLAGER = ENTITIES.register(
            "wizard_villager",
            () -> EntityType.Builder.<com.magicboom.npc.WizardVillagerEntity>of(com.magicboom.npc.WizardVillagerEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .build("wizard_villager"));
    // The Island Guardian on the Regnum hub, the Keeper's size.
    public static final RegistrySupplier<EntityType<IslandGuardianEntity>> ISLAND_GUARDIAN = ENTITIES.register(
            "island_guardian",
            () -> EntityType.Builder.<IslandGuardianEntity>of(IslandGuardianEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .build("island_guardian"));

    public static final RegistrySupplier<EntityType<TrainingDummy>> TRAINING_DUMMY = ENTITIES.register(
            "training_dummy",
            () -> EntityType.Builder.<TrainingDummy>of(TrainingDummy::new, MobCategory.MISC)
                    .sized(0.6F, 1.9F)
                    .clientTrackingRange(10)
                    .build("training_dummy"));

    // Pullus' stand-in, a chicken's size.
    public static final RegistrySupplier<EntityType<PolymorphChicken>> POLYMORPH_CHICKEN = ENTITIES.register(
            "polymorph_chicken",
            () -> EntityType.Builder.<PolymorphChicken>of(PolymorphChicken::new, MobCategory.MISC)
                    .sized(0.4F, 0.7F)
                    .eyeHeight(0.644F)
                    .clientTrackingRange(10)
                    .build("polymorph_chicken"));

    // One end of a Porta pair, a player's size so anyone walking in touches it.
    public static final RegistrySupplier<EntityType<SpellPortal>> SPELL_PORTAL = ENTITIES.register(
            "spell_portal",
            () -> EntityType.Builder.<SpellPortal>of(SpellPortal::new, MobCategory.MISC)
                    .sized(0.8F, 2.0F)
                    .clientTrackingRange(8)
                    .updateInterval(20)
                    .noSummon()
                    .build("spell_portal"));

    // The Vigil turret, a small block on the ground.
    public static final RegistrySupplier<EntityType<Sentry>> SENTRY = ENTITIES.register(
            "sentry",
            () -> EntityType.Builder.<Sentry>of(Sentry::new, MobCategory.MISC)
                    .sized(0.6F, 0.9F)
                    .eyeHeight(0.6F)
                    .clientTrackingRange(8)
                    .build("sentry"));

    // The wolf Suetus calls, a wolf's size.
    public static final RegistrySupplier<EntityType<Familiar>> FAMILIAR = ENTITIES.register(
            "familiar",
            () -> EntityType.Builder.<Familiar>of(Familiar::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.85F)
                    .eyeHeight(0.68F)
                    .clientTrackingRange(8)
                    .build("familiar"));
    // The servant the helper charm calls, half a villager's size.
    public static final RegistrySupplier<EntityType<Helper>> HELPER = ENTITIES.register(
            "helper",
            () -> EntityType.Builder.<Helper>of(Helper::new, MobCategory.MISC)
                    .sized(0.4F, 1.0F)
                    .eyeHeight(0.85F)
                    .clientTrackingRange(8)
                    .build("helper"));
    // The Arcanum creatures: a golem-sized construct and a small flying wisp.
    public static final RegistrySupplier<EntityType<RuneConstruct>> RUNE_CONSTRUCT = ENTITIES.register(
            "rune_construct",
            () -> EntityType.Builder.<RuneConstruct>of(RuneConstruct::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.1F)
                    .eyeHeight(1.8F)
                    .clientTrackingRange(8)
                    .build("rune_construct"));

    public static final RegistrySupplier<EntityType<MirrorWisp>> MIRROR_WISP = ENTITIES.register(
            "mirror_wisp",
            () -> EntityType.Builder.<MirrorWisp>of(MirrorWisp::new, MobCategory.MONSTER)
                    .sized(0.6F, 0.8F)
                    .eyeHeight(0.4F)
                    .clientTrackingRange(8)
                    .build("mirror_wisp"));

    // The Thread Weaver, the Arcanum elite: a little taller than a player.
    public static final RegistrySupplier<EntityType<ThreadWeaver>> THREAD_WEAVER = ENTITIES.register(
            "thread_weaver",
            () -> EntityType.Builder.<ThreadWeaver>of(ThreadWeaver::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.2F)
                    .eyeHeight(1.9F)
                    .clientTrackingRange(8)
                    .build("thread_weaver"));

    // The Ignis creatures: a small flying imp, a fast hound, and the Flame Warden elite.
    public static final RegistrySupplier<EntityType<EmberImp>> EMBER_IMP = ENTITIES.register(
            "ember_imp",
            () -> EntityType.Builder.<EmberImp>of(EmberImp::new, MobCategory.MONSTER)
                    .sized(0.6F, 0.8F)
                    .eyeHeight(0.4F)
                    .clientTrackingRange(8)
                    .build("ember_imp"));

    public static final RegistrySupplier<EntityType<CinderHound>> CINDER_HOUND = ENTITIES.register(
            "cinder_hound",
            () -> EntityType.Builder.<CinderHound>of(CinderHound::new, MobCategory.MONSTER)
                    .sized(0.6F, 0.85F)
                    .eyeHeight(0.7F)
                    .clientTrackingRange(8)
                    .build("cinder_hound"));

    // The Flame Warden, the Ignis elite: the Thread Weaver's size.
    public static final RegistrySupplier<EntityType<FlameWarden>> FLAME_WARDEN = ENTITIES.register(
            "flame_warden",
            () -> EntityType.Builder.<FlameWarden>of(FlameWarden::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.2F)
                    .eyeHeight(1.9F)
                    .clientTrackingRange(8)
                    .build("flame_warden"));

    // Aetheron, the Arcanum boss: a tall floating figure.
    public static final RegistrySupplier<EntityType<Aetheron>> AETHERON = ENTITIES.register(
            "aetheron",
            () -> EntityType.Builder.<Aetheron>of(Aetheron::new, MobCategory.MONSTER)
                    .sized(1.0F, 3.0F)
                    .eyeHeight(2.6F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("aetheron"));

    // Pyraxis, the Ignis boss: a towering figure of living flame.
    public static final RegistrySupplier<EntityType<Pyraxis>> PYRAXIS = ENTITIES.register(
            "pyraxis",
            () -> EntityType.Builder.<Pyraxis>of(Pyraxis::new, MobCategory.MONSTER)
                    .sized(1.0F, 3.0F)
                    .eyeHeight(2.6F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("pyraxis"));

    // The Terra creatures: a low crawler, a boar-like beast, and the Stone Sentinel elite.
    public static final RegistrySupplier<EntityType<RootCrawler>> ROOT_CRAWLER = ENTITIES.register(
            "root_crawler",
            () -> EntityType.Builder.<RootCrawler>of(RootCrawler::new, MobCategory.MONSTER)
                    .sized(0.9F, 0.7F)
                    .eyeHeight(0.5F)
                    .clientTrackingRange(8)
                    .build("root_crawler"));

    public static final RegistrySupplier<EntityType<ThornBeast>> THORN_BEAST = ENTITIES.register(
            "thorn_beast",
            () -> EntityType.Builder.<ThornBeast>of(ThornBeast::new, MobCategory.MONSTER)
                    .sized(0.9F, 0.9F)
                    .eyeHeight(0.7F)
                    .clientTrackingRange(8)
                    .build("thorn_beast"));

    // The Stone Sentinel, the Terra elite: the Thread Weaver's size.
    public static final RegistrySupplier<EntityType<StoneSentinel>> STONE_SENTINEL = ENTITIES.register(
            "stone_sentinel",
            () -> EntityType.Builder.<StoneSentinel>of(StoneSentinel::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.3F)
                    .eyeHeight(2.0F)
                    .clientTrackingRange(8)
                    .build("stone_sentinel"));

    // Terramach, the Terra boss: a stone titan.
    public static final RegistrySupplier<EntityType<Terramach>> TERRAMACH = ENTITIES.register(
            "terramach",
            () -> EntityType.Builder.<Terramach>of(Terramach::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.6F)
                    .eyeHeight(3.2F)
                    .clientTrackingRange(10)
                    .build("terramach"));

    // The Aer creatures: a small flier, a fast flier, and the Tempest Herald elite.
    public static final RegistrySupplier<EntityType<GaleWisp>> GALE_WISP = ENTITIES.register(
            "gale_wisp",
            () -> EntityType.Builder.<GaleWisp>of(GaleWisp::new, MobCategory.MONSTER)
                    .sized(0.8F, 0.8F)
                    .eyeHeight(0.5F)
                    .clientTrackingRange(8)
                    .build("gale_wisp"));
    public static final RegistrySupplier<EntityType<StormFalcon>> STORM_FALCON = ENTITIES.register(
            "storm_falcon",
            () -> EntityType.Builder.<StormFalcon>of(StormFalcon::new, MobCategory.MONSTER)
                    .sized(0.7F, 0.6F)
                    .eyeHeight(0.4F)
                    .clientTrackingRange(8)
                    .build("storm_falcon"));
    public static final RegistrySupplier<EntityType<TempestHerald>> TEMPEST_HERALD = ENTITIES.register(
            "tempest_herald",
            () -> EntityType.Builder.<TempestHerald>of(TempestHerald::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.2F)
                    .eyeHeight(1.9F)
                    .clientTrackingRange(8)
                    .build("tempest_herald"));
    // Zephyros, the Aer boss: a screaming gale in a tall frame.
    public static final RegistrySupplier<EntityType<Zephyros>> ZEPHYROS = ENTITIES.register(
            "zephyros",
            () -> EntityType.Builder.<Zephyros>of(Zephyros::new, MobCategory.MONSTER)
                    .sized(1.2F, 3.2F)
                    .eyeHeight(2.9F)
                    .clientTrackingRange(10)
                    .build("zephyros"));
    // The Master of Currents in the Aer tower, the Keeper's size.
    public static final RegistrySupplier<EntityType<SchoolMasterEntity>> MASTER_AER = ENTITIES.register(
            "master_aer",
            () -> EntityType.Builder.<SchoolMasterEntity>of((type, level) -> new SchoolMasterEntity(type, level, SpellSchool.AER),
                            MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .build("master_aer"));
    // The Lumen creatures: a small flier, a dawn guard, and the Light Warden elite.
    public static final RegistrySupplier<EntityType<RadiantMoth>> RADIANT_MOTH = ENTITIES.register(
            "radiant_moth",
            () -> EntityType.Builder.<RadiantMoth>of(RadiantMoth::new, MobCategory.MONSTER)
                    .sized(0.8F, 0.8F)
                    .eyeHeight(0.5F)
                    .clientTrackingRange(8)
                    .build("radiant_moth"));
    public static final RegistrySupplier<EntityType<DawnSentinel>> DAWN_SENTINEL = ENTITIES.register(
            "dawn_sentinel",
            () -> EntityType.Builder.<DawnSentinel>of(DawnSentinel::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.7F)
                    .clientTrackingRange(8)
                    .build("dawn_sentinel"));
    public static final RegistrySupplier<EntityType<LightWarden>> LIGHT_WARDEN = ENTITIES.register(
            "light_warden",
            () -> EntityType.Builder.<LightWarden>of(LightWarden::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.2F)
                    .eyeHeight(1.9F)
                    .clientTrackingRange(8)
                    .build("light_warden"));
    // Solara, the Lumen boss: the First Light in a tall frame.
    public static final RegistrySupplier<EntityType<Solara>> SOLARA = ENTITIES.register(
            "solara",
            () -> EntityType.Builder.<Solara>of(Solara::new, MobCategory.MONSTER)
                    .sized(1.2F, 3.2F)
                    .eyeHeight(2.9F)
                    .clientTrackingRange(10)
                    .build("solara"));
    // The Master of Dawn in the Lumen tower, the Keeper's size.
    public static final RegistrySupplier<EntityType<SchoolMasterEntity>> MASTER_LUMEN = ENTITIES.register(
            "master_lumen",
            () -> EntityType.Builder.<SchoolMasterEntity>of((type, level) -> new SchoolMasterEntity(type, level, SpellSchool.LUMEN),
                            MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .build("master_lumen"));
    // The Umbra creatures: a walking shadow, a drifting wisp, and the Hollow Knight elite.
    public static final RegistrySupplier<EntityType<Shade>> SHADE = ENTITIES.register(
            "shade",
            () -> EntityType.Builder.<Shade>of(Shade::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.7F)
                    .clientTrackingRange(8)
                    .build("shade"));
    // The marauders: the cult that haunts the wizard villages (docs/world.md section 4.4).
    public static final RegistrySupplier<EntityType<DreadRaider.Marauder>> MARAUDER = stalker("marauder", DreadRaider.Marauder::new, 0.6F, 1.95F);
    public static final RegistrySupplier<EntityType<WildDragon>> WILD_DRAGON = ENTITIES.register("wild_dragon",
            () -> EntityType.Builder.<WildDragon>of(WildDragon::new, MobCategory.MONSTER).sized(6.5F, 4.5F).eyeHeight(3.0F)
                    .fireImmune().clientTrackingRange(10).build("wild_dragon"));
    public static final RegistrySupplier<EntityType<ElderGolem>> ELDER_GOLEM = ENTITIES.register("elder_golem",
            () -> EntityType.Builder.<ElderGolem>of(ElderGolem::new, MobCategory.MONSTER).sized(2.6F, 4.8F).eyeHeight(4.2F)
                    .clientTrackingRange(10).build("elder_golem"));
    public static final RegistrySupplier<EntityType<AncientBeast>> ANCIENT_BEAST = ENTITIES.register("ancient_beast",
            () -> EntityType.Builder.<AncientBeast>of(AncientBeast::new, MobCategory.MONSTER).sized(3.0F, 3.0F).eyeHeight(2.2F)
                    .clientTrackingRange(10).build("ancient_beast"));
    public static final RegistrySupplier<EntityType<PrimordialChimera>> PRIMORDIAL_CHIMERA = ENTITIES.register("primordial_chimera",
            () -> EntityType.Builder.<PrimordialChimera>of(PrimordialChimera::new, MobCategory.MONSTER).sized(6.0F, 6.5F).eyeHeight(5.0F)
                    .fireImmune().clientTrackingRange(12).build("primordial_chimera"));
    public static final RegistrySupplier<EntityType<Familiar>> RISEN_DEAD = ENTITIES.register("risen_dead",
            () -> EntityType.Builder.<Familiar>of(Familiar::new, MobCategory.CREATURE).sized(0.6F, 1.95F).clientTrackingRange(10).build("risen_dead"));
    public static final RegistrySupplier<EntityType<Familiar>> DEMON_SERVANT = ENTITIES.register("demon_servant",
            () -> EntityType.Builder.<Familiar>of(Familiar::new, MobCategory.CREATURE).sized(0.8F, 2.4F).fireImmune()
                    .clientTrackingRange(10).build("demon_servant"));
    public static final RegistrySupplier<EntityType<DreadRaider.Hexer>> HEXER = stalker("hexer", DreadRaider.Hexer::new, 0.6F, 1.95F);
    public static final RegistrySupplier<EntityType<DreadRaider.Warlord>> WARLORD = stalker("warlord", DreadRaider.Warlord::new, 0.7F, 2.1F);
    public static final RegistrySupplier<EntityType<MagicAnimals.Mooncalf>> MOONCALF = ENTITIES.register("mooncalf",
            () -> EntityType.Builder.<MagicAnimals.Mooncalf>of(MagicAnimals.Mooncalf::new, MobCategory.CREATURE).sized(0.9F, 1.4F).clientTrackingRange(10).build("mooncalf"));
    public static final RegistrySupplier<EntityType<MagicAnimals.EmberBoar>> EMBER_BOAR = ENTITIES.register("ember_boar",
            () -> EntityType.Builder.<MagicAnimals.EmberBoar>of(MagicAnimals.EmberBoar::new, MobCategory.CREATURE).sized(0.9F, 0.9F).clientTrackingRange(10).build("ember_boar"));
    public static final RegistrySupplier<EntityType<MagicAnimals.Glimmerfowl>> GLIMMERFOWL = ENTITIES.register("glimmerfowl",
            () -> EntityType.Builder.<MagicAnimals.Glimmerfowl>of(MagicAnimals.Glimmerfowl::new, MobCategory.CREATURE).sized(0.4F, 0.7F).clientTrackingRange(10).build("glimmerfowl"));
    public static final RegistrySupplier<EntityType<MagicGolem>> MAGIC_GOLEM = ENTITIES.register("magic_golem",
            () -> EntityType.Builder.<MagicGolem>of(MagicGolem::new, MobCategory.MISC).sized(1.4F, 2.7F).clientTrackingRange(10).build("magic_golem"));
    // One stalker for each ground forest, and the guardian of the cave ruins.
    public static final RegistrySupplier<EntityType<ForestStalker.Lurker>> LURKER = stalker("lurker", ForestStalker.Lurker::new, 0.6F, 1.95F);
    public static final RegistrySupplier<EntityType<ForestStalker.Reaver>> REAVER = stalker("reaver", ForestStalker.Reaver::new, 0.7F, 2.1F);
    public static final RegistrySupplier<EntityType<ForestStalker.Phantom>> PHANTOM = stalker("phantom", ForestStalker.Phantom::new, 0.6F, 1.95F);
    public static final RegistrySupplier<EntityType<ForestStalker.RuinWarden>> RUIN_WARDEN = stalker("ruin_warden", ForestStalker.RuinWarden::new, 0.9F, 2.6F);
    public static final RegistrySupplier<EntityType<GraveWisp>> GRAVE_WISP = ENTITIES.register(
            "grave_wisp",
            () -> EntityType.Builder.<GraveWisp>of(GraveWisp::new, MobCategory.MONSTER)
                    .sized(0.8F, 0.8F)
                    .eyeHeight(0.5F)
                    .clientTrackingRange(8)
                    .build("grave_wisp"));
    public static final RegistrySupplier<EntityType<HollowKnight>> HOLLOW_KNIGHT = ENTITIES.register(
            "hollow_knight",
            () -> EntityType.Builder.<HollowKnight>of(HollowKnight::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.2F)
                    .eyeHeight(1.9F)
                    .clientTrackingRange(8)
                    .build("hollow_knight"));
    // The enemy of the daily forbidden fight; all four tiers share it.
    public static final RegistrySupplier<EntityType<DreadEnemy>> DREAD_ENEMY = ENTITIES.register(
            "dread_enemy",
            () -> EntityType.Builder.<DreadEnemy>of(DreadEnemy::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.7F)
                    .clientTrackingRange(8)
                    .build("dread_enemy"));
    // Tenebris, the Umbra boss: the Hollow Crown in a tall frame.
    public static final RegistrySupplier<EntityType<Tenebris>> TENEBRIS = ENTITIES.register(
            "tenebris",
            () -> EntityType.Builder.<Tenebris>of(Tenebris::new, MobCategory.MONSTER)
                    .sized(1.2F, 3.2F)
                    .eyeHeight(2.9F)
                    .clientTrackingRange(10)
                    .build("tenebris"));
    // The Master of Ash in the Umbra tower, the Keeper's size.
    public static final RegistrySupplier<EntityType<SchoolMasterEntity>> MASTER_UMBRA = ENTITIES.register(
            "master_umbra",
            () -> EntityType.Builder.<SchoolMasterEntity>of((type, level) -> new SchoolMasterEntity(type, level, SpellSchool.UMBRA),
                            MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .build("master_umbra"));
    // The Master of Roots in the Terra tower, the Keeper's size.
    public static final RegistrySupplier<EntityType<SchoolMasterEntity>> MASTER_TERRA = ENTITIES.register(
            "master_terra",
            () -> EntityType.Builder.<SchoolMasterEntity>of((type, level) -> new SchoolMasterEntity(type, level, SpellSchool.TERRA),
                            MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .build("master_terra"));

    // The Master of Threads in the Arcanum tower, the Keeper's size.
    public static final RegistrySupplier<EntityType<SchoolMasterEntity>> MASTER_ARCANUM = ENTITIES.register(
            "master_arcanum",
            () -> EntityType.Builder.<SchoolMasterEntity>of((type, level) -> new SchoolMasterEntity(type, level, SpellSchool.ARCANUM),
                            MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .build("master_arcanum"));

    // The Master of Embers in the Ignis tower, the Keeper's size.
    public static final RegistrySupplier<EntityType<SchoolMasterEntity>> MASTER_IGNIS = ENTITIES.register(
            "master_ignis",
            () -> EntityType.Builder.<SchoolMasterEntity>of((type, level) -> new SchoolMasterEntity(type, level, SpellSchool.IGNIS),
                            MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .build("master_ignis"));

    /**
     * The master entity type of a school; empty for a school without a tower yet.
     */
    public static Optional<EntityType<? extends SchoolMasterEntity>> master(SpellSchool school) {
        return switch (school) {
            case ARCANUM -> Optional.of(MASTER_ARCANUM.get());
            case IGNIS -> Optional.of(MASTER_IGNIS.get());
            case TERRA -> Optional.of(MASTER_TERRA.get());
            case AER -> Optional.of(MASTER_AER.get());
            case LUMEN -> Optional.of(MASTER_LUMEN.get());
            case UMBRA -> Optional.of(MASTER_UMBRA.get());
            default -> Optional.empty();
        };
    }

    private ModEntities() {
    }

    /**
     * Where the Regnum's own creatures may spawn naturally (the Dread Depths, {@code docs/world.md}
     * section 4.3), in any light. The walkers need ground under them; the wisps and the imp fly.
     */
    private static <T extends net.minecraft.world.entity.monster.Monster> RegistrySupplier<EntityType<T>> stalker(
            String name, EntityType.EntityFactory<T> factory, float width, float height) {
        return ENTITIES.register(name, () -> EntityType.Builder.<T>of(factory, MobCategory.MONSTER)
                .sized(width, height).eyeHeight(height * 0.87F).clientTrackingRange(8).build(name));
    }

    private static void registerGroundSpawns() {
        walker(LURKER);
        walker(REAVER);
        walker(PHANTOM);
        walker(CINDER_HOUND);
        walker(ROOT_CRAWLER);
        walker(THORN_BEAST);
        walker(SHADE);
        walker(RUNE_CONSTRUCT);
        walker(HOLLOW_KNIGHT);
        flyer(GRAVE_WISP);
        flyer(EMBER_IMP);
        flyer(GALE_WISP);
        flyer(MIRROR_WISP);
    }

    /** Any light, and only one attempt in four goes through, so the ground is not crowded. */
    private static boolean rareSpawn(EntityType<? extends net.minecraft.world.entity.monster.Monster> type,
                                     net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.world.entity.MobSpawnType reason,
                                     net.minecraft.core.BlockPos pos, net.minecraft.util.RandomSource random) {
        return random.nextInt(4) == 0 && net.minecraft.world.entity.monster.Monster.checkAnyLightMonsterSpawnRules(type, level, reason, pos, random);
    }

    /** A lone hexer now and then walks the overworld's dark surface, hunting players. */
    private static void wildCasters() {
        dev.architectury.registry.level.entity.SpawnPlacementsRegistry.register(HEXER,
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> (reason != net.minecraft.world.entity.MobSpawnType.NATURAL || level.canSeeSky(pos))
                        && net.minecraft.world.entity.monster.Monster.checkMonsterSpawnRules(type, level, reason, pos, random));
        dev.architectury.registry.level.biome.BiomeModifications.addProperties(
                biome -> biome.hasTag(net.minecraft.tags.BiomeTags.IS_OVERWORLD),
                (biome, properties) -> properties.getSpawnProperties().addSpawn(net.minecraft.world.entity.MobCategory.MONSTER,
                        new net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData(HEXER.get(), 3, 1, 1)));
    }

    private static <T extends net.minecraft.world.entity.monster.Monster> void walker(RegistrySupplier<EntityType<T>> type) {
        dev.architectury.registry.level.entity.SpawnPlacementsRegistry.register(type,
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModEntities::rareSpawn);
    }

    private static <T extends net.minecraft.world.entity.monster.Monster> void flyer(RegistrySupplier<EntityType<T>> type) {
        dev.architectury.registry.level.entity.SpawnPlacementsRegistry.register(type,
                net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModEntities::rareSpawn);
    }

    public static void init() {
        ENTITIES.register();
        EntityAttributeRegistry.register(KEEPER, StillNpc::createAttributes);
        EntityAttributeRegistry.register(ISLAND_GUARDIAN, StillNpc::createAttributes);
        EntityAttributeRegistry.register(WIZARD_VILLAGER, com.magicboom.npc.WizardVillagerEntity::createAttributes);
        EntityAttributeRegistry.register(POLYMORPH_CHICKEN, net.minecraft.world.entity.animal.Chicken::createAttributes);
        EntityAttributeRegistry.register(SENTRY, Sentry::createAttributes);
        EntityAttributeRegistry.register(TRAINING_DUMMY, TrainingDummy::createAttributes);
        EntityAttributeRegistry.register(FAMILIAR, Familiar::createAttributes);
        EntityAttributeRegistry.register(RISEN_DEAD, Familiar::createAttributes);
        EntityAttributeRegistry.register(DEMON_SERVANT, Familiar::createAttributes);
        EntityAttributeRegistry.register(HELPER, Helper::createAttributes);
        EntityAttributeRegistry.register(RUNE_CONSTRUCT, RuneConstruct::createAttributes);
        EntityAttributeRegistry.register(MIRROR_WISP, MirrorWisp::createAttributes);
        EntityAttributeRegistry.register(THREAD_WEAVER, ThreadWeaver::createAttributes);
        EntityAttributeRegistry.register(EMBER_IMP, EmberImp::createAttributes);
        EntityAttributeRegistry.register(CINDER_HOUND, CinderHound::createAttributes);
        EntityAttributeRegistry.register(FLAME_WARDEN, FlameWarden::createAttributes);
        EntityAttributeRegistry.register(AETHERON, Aetheron::createAttributes);
        EntityAttributeRegistry.register(PYRAXIS, Pyraxis::createAttributes);
        EntityAttributeRegistry.register(MASTER_ARCANUM, StillNpc::createAttributes);
        EntityAttributeRegistry.register(MASTER_IGNIS, StillNpc::createAttributes);
        EntityAttributeRegistry.register(ROOT_CRAWLER, RootCrawler::createAttributes);
        EntityAttributeRegistry.register(THORN_BEAST, ThornBeast::createAttributes);
        EntityAttributeRegistry.register(STONE_SENTINEL, StoneSentinel::createAttributes);
        EntityAttributeRegistry.register(TERRAMACH, Terramach::createAttributes);
        EntityAttributeRegistry.register(MASTER_TERRA, StillNpc::createAttributes);
        EntityAttributeRegistry.register(GALE_WISP, GaleWisp::createAttributes);
        EntityAttributeRegistry.register(STORM_FALCON, StormFalcon::createAttributes);
        EntityAttributeRegistry.register(TEMPEST_HERALD, TempestHerald::createAttributes);
        EntityAttributeRegistry.register(ZEPHYROS, Zephyros::createAttributes);
        EntityAttributeRegistry.register(MASTER_AER, StillNpc::createAttributes);
        EntityAttributeRegistry.register(RADIANT_MOTH, RadiantMoth::createAttributes);
        EntityAttributeRegistry.register(DAWN_SENTINEL, DawnSentinel::createAttributes);
        EntityAttributeRegistry.register(LIGHT_WARDEN, LightWarden::createAttributes);
        EntityAttributeRegistry.register(SOLARA, Solara::createAttributes);
        EntityAttributeRegistry.register(MASTER_LUMEN, StillNpc::createAttributes);
        EntityAttributeRegistry.register(SHADE, Shade::createAttributes);
        EntityAttributeRegistry.register(MARAUDER, DreadRaider.Marauder::createAttributes);
        EntityAttributeRegistry.register(HEXER, DreadRaider.Hexer::createAttributes);
        wildCasters();
        EntityAttributeRegistry.register(WILD_DRAGON, WildDragon::createAttributes);
        EntityAttributeRegistry.register(ELDER_GOLEM, ElderGolem::createAttributes);
        EntityAttributeRegistry.register(ANCIENT_BEAST, AncientBeast::createAttributes);
        EntityAttributeRegistry.register(PRIMORDIAL_CHIMERA, PrimordialChimera::createAttributes);
        EntityAttributeRegistry.register(WARLORD, DreadRaider.Warlord::createAttributes);
        EntityAttributeRegistry.register(MOONCALF, net.minecraft.world.entity.animal.Cow::createAttributes);
        EntityAttributeRegistry.register(EMBER_BOAR, net.minecraft.world.entity.animal.Pig::createAttributes);
        EntityAttributeRegistry.register(GLIMMERFOWL, net.minecraft.world.entity.animal.Chicken::createAttributes);
        EntityAttributeRegistry.register(MAGIC_GOLEM, net.minecraft.world.entity.animal.IronGolem::createAttributes);
        dev.architectury.registry.level.entity.SpawnPlacementsRegistry.register(MOONCALF,
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP));
        dev.architectury.registry.level.entity.SpawnPlacementsRegistry.register(EMBER_BOAR,
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP));
        dev.architectury.registry.level.entity.SpawnPlacementsRegistry.register(GLIMMERFOWL,
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP));
        EntityAttributeRegistry.register(LURKER, ForestStalker.Lurker::createAttributes);
        EntityAttributeRegistry.register(REAVER, ForestStalker.Reaver::createAttributes);
        EntityAttributeRegistry.register(PHANTOM, ForestStalker.Phantom::createAttributes);
        EntityAttributeRegistry.register(RUIN_WARDEN, ForestStalker.RuinWarden::createAttributes);
        registerGroundSpawns();
        EntityAttributeRegistry.register(DREAD_ENEMY, DreadEnemy::createAttributes);
        EntityAttributeRegistry.register(GRAVE_WISP, GraveWisp::createAttributes);
        EntityAttributeRegistry.register(HOLLOW_KNIGHT, HollowKnight::createAttributes);
        EntityAttributeRegistry.register(TENEBRIS, Tenebris::createAttributes);
        EntityAttributeRegistry.register(MASTER_UMBRA, StillNpc::createAttributes);
    }
}
