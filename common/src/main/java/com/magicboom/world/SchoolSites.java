package com.magicboom.world;

import com.magicboom.MagicBoom;
import com.magicboom.config.ServerConfig;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.entity.ModEntities;
import com.magicboom.mana.ManaService;
import com.magicboom.npc.SchoolMasterEntity;
import com.magicboom.progression.WizardXp;
import com.magicboom.quest.SchoolQuest;
import com.magicboom.spell.SpellSchool;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;

/**
 * The schools standing in the Regnum: placing their island, tower, and bridge (once, with the hub,
 * see {@link RegnumHub}), the master standing in the tower, discovering a school by entering its
 * tower, and the creatures that live on its island and bridge ({@code docs/world.md} section 11,
 * spawning).
 *
 * <p>The master is not placed with the blocks: an entity added to a chunk whose entities have not
 * loaded yet can be lost. Instead, whenever a player is near a tower whose master's chunk has its
 * entities loaded and no master stands in the tower, one is put in his chamber; so he is also back
 * after an operator removed him.
 *
 * <p>Creatures are kept up by a small spawner rather than by the biome: every five seconds, for each
 * player on a school's island or bridge (outside the tower), up to {@link #CREATURE_CAP} of the
 * school's creatures are kept within {@link #COUNT_RADIUS} blocks, each new one placed
 * {@link #MIN_SPAWN_DISTANCE}–{@link #MAX_SPAWN_DISTANCE} blocks away on the island top or the bridge
 * deck, never in the tower; one in twenty is the school's elite, while none is alive on the site
 * (M7c). Nothing spawns in peaceful.
 */
public final class SchoolSites {
    public static final int CREATURE_CAP = 6;
    public static final double COUNT_RADIUS = 32.0;
    public static final int MIN_SPAWN_DISTANCE = 16;
    public static final int MAX_SPAWN_DISTANCE = 28;
    // How often the spawner and the discovery check run, in ticks.
    private static final int SPAWN_INTERVAL = 100;
    private static final int DISCOVERY_INTERVAL = 20;
    // Spots tried per player each time the spawner runs.
    private static final int SPAWN_TRIES = 8;
    // The first normal creature's share of new creatures (Cinder Hound and Rune Construct); the
    // rest are the other normal (Ember Imp and Mirror Wisp).
    private static final double FIRST_NORMAL_SHARE = 0.6;
    // The elite's share of new creatures on a site (docs/world.md section 11: elites appear
    // rarely, 5% of spawns), at most one alive on a site; the rest split as above.
    public static final double ELITE_SHARE = 0.05;

    /**
     * One kind of creature the spawner places: its entity type, its share of the normal roll (unused
     * for the elite, whose share is the table's), and how many blocks above the ground it appears.
     */
    public record CreatureKind(EntityType<? extends Mob> type, double share, int height) {
    }

    /** The creatures of one school: the elite and its share, and the normal kinds in pick order. */
    public record SpawnTable(CreatureKind elite, double eliteShare, List<CreatureKind> normals) {
        /**
         * Picks a new creature from a roll in [0, 1): the elite below {@link #eliteShare()} unless
         * one is alive on the site, then the normal kinds in their shares.
         */
        public CreatureKind pick(double roll, boolean eliteAlive) {
            if (roll < eliteShare && !eliteAlive) {
                return elite;
            }
            double rest = (roll - eliteShare) / (1.0 - eliteShare);
            double cumulative = 0.0;
            for (CreatureKind kind : normals) {
                cumulative += kind.share();
                if (rest < cumulative) {
                    return kind;
                }
            }
            return normals.get(normals.size() - 1);
        }
    }

    // A player this close to a tower (squared) has its master put back when he is missing.
    private static final double MASTER_WATCH_DISTANCE_SQR = 64.0 * 64.0;
    // Nothing spawns on this many blocks of the bridge next to the hub.
    private static final int HUB_GAP = 16;
    // A flying creature appears this far above the ground (plus one).
    private static final int FLYING_HEIGHT = 2;

    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/schools");

    private SchoolSites() {
    }

    public static void init() {
        TickEvent.SERVER_POST.register(SchoolSites::tick);
        BlockEvent.BREAK.register((level, pos, state, player, xp) ->
                isProtected(level, pos, player) ? EventResult.interruptFalse() : EventResult.pass());
    }

    /**
     * Whether the player may not break this block: anything on a school's site (island, tower, or
     * bridge) or its arena in the Regnum, for anyone but a creative player. The towers hold blocks that must not
     * be taken (the roof's beacon, the quest board) and the bridges are the way there.
     */
    public static boolean isProtected(net.minecraft.world.level.Level level, BlockPos pos, ServerPlayer player) {
        if (player.isCreative() || !level.dimension().equals(RegnumHub.REGNUM)) {
            return false;
        }
        for (SpellSchool school : SpellSchool.values()) {
            Optional<SchoolSite> site = SchoolSite.of(school);
            if (site.isPresent() && site.get().protects(pos)) {
                return true;
            }
            // The school's arena island and its bridge are protected the same way (M7c).
            if (com.magicboom.arena.ArenaSite.of(school).filter(arena -> arena.protects(pos)).isPresent()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Places a school's island, tower, and bridge. Called once per world by the hub's versioned
     * placement; the master comes with {@link #ensureMaster}.
     */
    public static void place(ServerLevel regnum, SchoolSite site) {
        StructurePlaceSettings settings = new StructurePlaceSettings();
        StructureTemplate school = regnum.getStructureManager().getOrCreate(site.template());
        school.placeInWorld(regnum, site.origin(), site.origin(), settings, regnum.getRandom(), Block.UPDATE_CLIENTS);
        // Placing a template outside world generation leaves its data markers as structure blocks;
        // the master's marker only shows where his chamber is (SchoolSite.masterSpot).
        for (StructureTemplate.StructureBlockInfo marker : school.filterBlocks(site.origin(), settings, Blocks.STRUCTURE_BLOCK)) {
            regnum.setBlock(marker.pos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        // The Ignis bridge lands on the island's south-west rim, so it is laid after the island and
        // takes the rim block it meets; the Arcanum bridge stays outside its island either way.
        placeBridge(regnum, site, settings);
    }

    /**
     * Places a school's bridge: an axis-aligned bridge from its template, a diagonal one block by
     * block along its segment (M8).
     */
    private static void placeBridge(ServerLevel regnum, SchoolSite site, StructurePlaceSettings settings) {
        Bridge bridge = site.bridge();
        if (bridge.templated()) {
            placeTemplate(regnum, bridge.template(), bridge.templateOrigin(), settings);
            return;
        }
        layBridge(regnum, bridge, bridgePalette(site.school()));
    }

    /** The blocks a diagonal bridge is laid from, by school. */
    private static BridgePalette bridgePalette(SpellSchool school) {
        return switch (school) {
            case ARCANUM -> new BridgePalette(Blocks.PURPLE_CONCRETE, Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE);
            case IGNIS -> new BridgePalette(Blocks.RED_CONCRETE, Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE);
            case AER -> new BridgePalette(Blocks.YELLOW_CONCRETE, Blocks.SANDSTONE, Blocks.QUARTZ_BRICKS);
            case LUMEN -> new BridgePalette(Blocks.WHITE_CONCRETE, Blocks.QUARTZ_BLOCK, Blocks.SMOOTH_QUARTZ);
            case UMBRA -> new BridgePalette(Blocks.BLACK_CONCRETE, Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_DEEPSLATE);
            default -> throw new IllegalArgumentException("No bridge palette for " + school);
        };
    }

    private record BridgePalette(Block deckCenter, Block deckSide, Block wall) {
    }

    /**
     * Lays a diagonal bridge along its segment: a 3-wide deck, low walls on both sides, and a soul
     * lantern on each wall every eight blocks, in the school's palette.
     */
    private static void layBridge(ServerLevel level, Bridge bridge, BridgePalette palette) {
        BlockPos start = bridge.start();
        BlockPos end = bridge.end();
        int dx = end.getX() - start.getX();
        int dz = end.getZ() - start.getZ();
        int steps = Math.max(Math.abs(dx), Math.abs(dz));
        if (steps == 0) {
            return;
        }
        boolean alongZ = Math.abs(dz) >= Math.abs(dx);
        int y = start.getY();
        for (int step = 0; step <= steps; step++) {
            int x = start.getX() + (int) Math.round((double) dx * step / steps);
            int z = start.getZ() + (int) Math.round((double) dz * step / steps);
            for (int offset = -1; offset <= 1; offset++) {
                int deckX = alongZ ? x + offset : x;
                int deckZ = alongZ ? z : z + offset;
                level.setBlock(new BlockPos(deckX, y, deckZ),
                        (offset == 0 ? palette.deckCenter() : palette.deckSide()).defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int up = 1; up <= 2; up++) {
                    level.setBlock(new BlockPos(deckX, y + up, deckZ), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            for (int side = -2; side <= 2; side += 4) {
                int wallX = alongZ ? x + side : x;
                int wallZ = alongZ ? z : z + side;
                level.setBlock(new BlockPos(wallX, y, wallZ), palette.wall().defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(new BlockPos(wallX, y + 1, wallZ), palette.wall().defaultBlockState(), Block.UPDATE_CLIENTS);
                if (step % 8 == 4) {
                    level.setBlock(new BlockPos(wallX, y + 2, wallZ), Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /**
     * Puts the vault in a tower placed before it existed (hub version 3).
     */
    public static void placeVault(ServerLevel regnum, SchoolSite site) {
        regnum.setBlock(site.vaultPos(), com.magicboom.block.ModBlocks.SCHOOL_VAULT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void placeTemplate(ServerLevel regnum, net.minecraft.resources.ResourceLocation id, BlockPos origin,
                                      StructurePlaceSettings settings) {
        StructureTemplate template = regnum.getStructureManager().getOrCreate(id);
        template.placeInWorld(regnum, origin, origin, settings, regnum.getRandom(), Block.UPDATE_CLIENTS);
    }

    /**
     * Puts the school's master in his chamber when the tower stands, its entities are loaded, and no
     * master is in it. Returns whether one was placed.
     */
    public static boolean ensureMaster(ServerLevel regnum, SchoolSite site) {
        BlockPos pos = site.masterSpot();
        if (!regnum.areEntitiesLoaded(ChunkPos.asLong(pos)) || !regnum.isPositionEntityTicking(pos)
                || !regnum.getBlockState(pos.below()).isSolid()) {
            return false;
        }
        if (!regnum.getEntitiesOfClass(SchoolMasterEntity.class, site.tower()).isEmpty()) {
            return false;
        }
        Optional<EntityType<? extends SchoolMasterEntity>> type = ModEntities.master(site.school());
        if (type.isEmpty()) {
            LOGGER.warn("No master entity for {}", site.school().getSerializedName());
            return false;
        }
        SchoolMasterEntity master = type.get().create(regnum);
        if (master == null) {
            return false;
        }
        // He faces the stairs he is reached by, toward the east.
        master.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, -90.0F, 0.0F);
        master.setYHeadRot(-90.0F);
        return regnum.addFreshEntity(master);
    }

    private static void tick(MinecraftServer server) {
        ServerLevel regnum = server.getLevel(RegnumHub.REGNUM);
        if (regnum == null || regnum.players().isEmpty()) {
            return;
        }
        int now = server.getTickCount();
        for (SpellSchool school : SpellSchool.values()) {
            Optional<SchoolSite> site = SchoolSite.of(school);
            if (site.isEmpty()) {
                continue;
            }
            if (now % DISCOVERY_INTERVAL == 0) {
                if (regnum.players().stream().anyMatch(player -> player.distanceToSqr(site.get().center().getCenter()) < MASTER_WATCH_DISTANCE_SQR)) {
                    ensureMaster(regnum, site.get());
                }
                for (ServerPlayer player : regnum.players()) {
                    if (!player.isSpectator() && site.get().inTower(player.getX(), player.getY(), player.getZ())) {
                        discover(player, school);
                    }
                }
            }
            if (now % SPAWN_INTERVAL == 0 && regnum.getDifficulty() != Difficulty.PEACEFUL) {
                for (ServerPlayer player : regnum.players()) {
                    keepCreatures(regnum, site.get(), player);
                }
            }
        }
    }

    /**
     * The first time a player enters a school's tower: +2 max mana, the discovery XP, and a
     * message ({@code docs/world.md} section 5). Returns whether it was the first time.
     */
    public static boolean discover(ServerPlayer player, SpellSchool school) {
        ServerLevel level = player.serverLevel();
        if (!PlayerDataStore.discover(level, player.getUUID(), school)) {
            return false;
        }
        ServerConfig config = ServerConfigLoader.get();
        PlayerData data = PlayerDataStore.get(level, player.getUUID());
        PlayerDataStore.setMaxManaBonus(level, player.getUUID(), data.maxManaBonus() + config.schoolDiscoveryMaxMana());
        ManaService.refreshMax(player);
        WizardXp.grant(player, config.xpDiscoverSchool());
        player.sendSystemMessage(Component.translatable("message.magicboom.school.discovered",
                Component.translatable("school.magicboom." + school.getSerializedName())));
        return true;
    }

    /**
     * The school's creatures as an entity type tag ({@code magicboom:school_mobs/<school>}).
     */
    public static TagKey<EntityType<?>> creatures(SpellSchool school) {
        return TagKey.create(Registries.ENTITY_TYPE, SchoolQuest.chain(school)
                .map(SchoolQuest.Chain::mobs)
                .orElse(MagicBoom.id("school_mobs/" + school.getSerializedName())));
    }

    /**
     * The creatures of a school: its elite and normal kinds, with their shares and spawn heights.
     */
    public static SpawnTable spawnTable(SpellSchool school) {
        return switch (school) {
            case ARCANUM -> new SpawnTable(
                    new CreatureKind(ModEntities.THREAD_WEAVER.get(), 0.0, 1),
                    ELITE_SHARE,
                    List.of(new CreatureKind(ModEntities.RUNE_CONSTRUCT.get(), FIRST_NORMAL_SHARE, 1),
                            new CreatureKind(ModEntities.MIRROR_WISP.get(), 1.0 - FIRST_NORMAL_SHARE, 1 + FLYING_HEIGHT)));
            case IGNIS -> new SpawnTable(
                    new CreatureKind(ModEntities.FLAME_WARDEN.get(), 0.0, 1),
                    ELITE_SHARE,
                    List.of(new CreatureKind(ModEntities.CINDER_HOUND.get(), FIRST_NORMAL_SHARE, 1),
                            new CreatureKind(ModEntities.EMBER_IMP.get(), 1.0 - FIRST_NORMAL_SHARE, 1 + FLYING_HEIGHT)));
            case TERRA -> new SpawnTable(
                    new CreatureKind(ModEntities.STONE_SENTINEL.get(), 0.0, 1),
                    ELITE_SHARE,
                    List.of(new CreatureKind(ModEntities.ROOT_CRAWLER.get(), FIRST_NORMAL_SHARE, 1),
                            new CreatureKind(ModEntities.THORN_BEAST.get(), 1.0 - FIRST_NORMAL_SHARE, 1)));
            case AER -> new SpawnTable(
                    new CreatureKind(ModEntities.TEMPEST_HERALD.get(), 0.0, 1),
                    ELITE_SHARE,
                    List.of(new CreatureKind(ModEntities.GALE_WISP.get(), FIRST_NORMAL_SHARE, 1 + FLYING_HEIGHT),
                            new CreatureKind(ModEntities.STORM_FALCON.get(), 1.0 - FIRST_NORMAL_SHARE, 1 + FLYING_HEIGHT)));
            case LUMEN -> new SpawnTable(
                    new CreatureKind(ModEntities.LIGHT_WARDEN.get(), 0.0, 1),
                    ELITE_SHARE,
                    List.of(new CreatureKind(ModEntities.RADIANT_MOTH.get(), FIRST_NORMAL_SHARE, 1 + FLYING_HEIGHT),
                            new CreatureKind(ModEntities.DAWN_SENTINEL.get(), 1.0 - FIRST_NORMAL_SHARE, 1)));
            case UMBRA -> new SpawnTable(
                    new CreatureKind(ModEntities.HOLLOW_KNIGHT.get(), 0.0, 1),
                    ELITE_SHARE,
                    List.of(new CreatureKind(ModEntities.SHADE.get(), FIRST_NORMAL_SHARE, 1),
                            new CreatureKind(ModEntities.GRAVE_WISP.get(), 1.0 - FIRST_NORMAL_SHARE, 1 + FLYING_HEIGHT)));
            default -> throw new IllegalArgumentException("No creatures for " + school);
        };
    }

    /**
     * Spawns creatures around a player on the site until there are enough near them. Returns how
     * many it spawned.
     */
    public static int keepCreatures(ServerLevel level, SchoolSite site, ServerPlayer player) {
        if (player.isSpectator() || !onSite(site, player.getX(), player.getZ()) || site.inTower(player.getX(), player.getY(), player.getZ())
                || Math.abs(player.getY() - site.floorY()) > 24) {
            return 0;
        }
        TagKey<EntityType<?>> tag = creatures(site.school());
        SpawnTable table = spawnTable(site.school());
        int near = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(COUNT_RADIUS),
                mob -> mob.isAlive() && mob.getType().is(tag)).size();
        int spawned = 0;
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < SPAWN_TRIES && near + spawned < CREATURE_CAP; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = MIN_SPAWN_DISTANCE + random.nextDouble() * (MAX_SPAWN_DISTANCE - MIN_SPAWN_DISTANCE);
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
            if (!onSite(site, x + 0.5, z + 0.5) || site.inTower(x + 0.5, site.floorY() + 1.0, z + 0.5)
                    || nearHub(site, x + 0.5, z + 0.5)) {
                continue;
            }
            BlockPos ground = new BlockPos(x, site.floorY(), z);
            if (level.getBlockState(ground).getCollisionShape(level, ground).isEmpty()) {
                continue;
            }
            boolean eliteAlive = !level.getEntitiesOfClass(Mob.class, site.area(),
                    mob -> mob.getType() == table.elite().type()).isEmpty();
            CreatureKind kind = table.pick(random.nextDouble(), eliteAlive);
            Mob mob = kind.type().create(level);
            if (mob == null) {
                continue;
            }
            BlockPos at = ground.above(kind.height());
            mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(mob)) {
                continue;
            }
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
            level.addFreshEntity(mob);
            spawned++;
        }
        return spawned;
    }

    /**
     * Whether a spot on the bridge is within {@link #HUB_GAP} blocks of its hub end, where nothing
     * spawns, so creatures do not appear at the edge of the hub.
     */
    private static boolean nearHub(SchoolSite site, double x, double z) {
        return site.bridge().nearEnd(RegnumHub.CENTER, x, z, HUB_GAP);
    }

    private static boolean onSite(SchoolSite site, double x, double z) {
        return site.onIsland(x, z) || site.onBridge(x, z);
    }

    /** The school creatures' entity types, for tests. */
    public static List<EntityType<? extends Mob>> creatureTypes(SpellSchool school) {
        SpawnTable table = spawnTable(school);
        List<EntityType<? extends Mob>> types = new java.util.ArrayList<>();
        types.add(table.elite().type());
        for (CreatureKind kind : table.normals()) {
            types.add(kind.type());
        }
        return List.copyOf(types);
    }
}
