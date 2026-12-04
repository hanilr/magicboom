package com.magicboom.arena;

import com.magicboom.MagicBoom;
import com.magicboom.block.ArenaAltarBlock;
import com.magicboom.block.ModBlocks;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.entity.Aetheron;
import com.magicboom.entity.ModEntities;
import com.magicboom.item.SchoolItems;
import com.magicboom.mana.ManaService;
import com.magicboom.spell.SpellSchool;
import com.magicboom.world.RegnumHub;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The server side of the school arenas ({@code docs/combat.md}, {@code docs/world.md} sections 11
 * and 13; M7c design): placing the arena island and its bridge, starting a fight at the altar,
 * running it each tick through {@link ArenaFight}, the seal on the arch, the rift pads, and the
 * credit when the boss falls.
 *
 * <p>Every creature a fight spawns carries the arena's entity tag ({@link #belongsTo}), so the fight
 * counts only its own and removes them when it fails. A fight is never saved: after a restart the
 * arena loads resting or idle ({@link ArenaData}) and the creatures left from a stopped fight are
 * removed the next time the arena ticks while no fight runs.
 *
 * <p>When the boss dies, every living player inside the arena gets the credit: the boss in their
 * boss kills (the Trial of Mastery), the arena in their cleared areas (+{@link #FIRST_CLEAR_MAX_MANA}
 * max mana the first time), and, on their first kill of the boss, the school's artifact.
 */
public final class ArenaService {
    /** Ticks a player waits before a rift pad throws them again (2 s). */
    public static final int RIFT_WAIT = 40;
    /** Max mana a player's first clear of an arena gives ({@code docs/world.md} section 11). */
    public static final int FIRST_CLEAR_MAX_MANA = 1;
    // The share of Rune Constructs in a wave; the rest are Mirror Wisps.
    private static final double CONSTRUCT_SHARE = 0.6;
    // A Mirror Wisp appears this far above the floor.
    private static final int WISP_HEIGHT = 2;
    // How far above the walls a fight's creature may fly before it is sent back.
    private static final int LEASH_HEIGHT = 3;
    // How often an idle arena looks for creatures left from a stopped fight.
    private static final int CLEANUP_INTERVAL = 20;
    private static final int RIFT_TRIES = 16;
    private static final String TAG_PREFIX = MagicBoom.MOD_ID + ".arena.";

    // Each arena's fight; an arena missing here is idle. Server thread only.
    private static final Map<ArenaSite, ArenaFight> FIGHTS = new HashMap<>();
    // When each player may be thrown by a rift again (game time). Server thread only.
    private static final Map<UUID, Long> RIFT_READY = new HashMap<>();

    private ArenaService() {
    }

    public static void init() {
        ArenaAltarBlock.useHandler = ArenaService::useAltar;
        TickEvent.SERVER_POST.register(ArenaService::serverTick);
        PlayerEvent.PLAYER_QUIT.register(player -> RIFT_READY.remove(player.getUUID()));
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            FIGHTS.clear();
            RIFT_READY.clear();
        });
    }

    /**
     * Places an arena's island and its bridge to the school. Called once per world by the hub's
     * versioned placement ({@link com.magicboom.world.RegnumHub}).
     */
    public static void place(ServerLevel regnum, ArenaSite site) {
        StructurePlaceSettings settings = new StructurePlaceSettings();
        StructureTemplate bridge = regnum.getStructureManager().getOrCreate(site.bridge().template());
        bridge.placeInWorld(regnum, site.bridge().templateOrigin(), site.bridge().templateOrigin(), settings,
                regnum.getRandom(), Block.UPDATE_CLIENTS);
        StructureTemplate arena = regnum.getStructureManager().getOrCreate(site.template());
        arena.placeInWorld(regnum, site.origin(), site.origin(), settings, regnum.getRandom(), Block.UPDATE_CLIENTS);
    }

    /** The arena's current fight (idle when none has run). */
    public static ArenaFight fight(ArenaSite site) {
        return FIGHTS.getOrDefault(site, ArenaFight.IDLE);
    }

    /** Whether a creature was spawned by this arena's fight. */
    public static boolean belongsTo(Mob mob, ArenaSite site) {
        return mob.getTags().contains(tag(site));
    }

    private static String tag(ArenaSite site) {
        return TAG_PREFIX + site.center().asLong();
    }

    // --- Starting -------------------------------------------------------------------------------

    private static void useAltar(ServerPlayer player, BlockPos pos) {
        if (!player.level().dimension().equals(RegnumHub.REGNUM)) {
            return;
        }
        for (SpellSchool school : SpellSchool.values()) {
            ArenaSite.of(school).filter(site -> site.altar().equals(pos)).ifPresent(site -> start(player, site));
        }
    }

    /**
     * The altar used: starts the fight when the arena may start one, and seals the arch. Returns
     * whether it started; otherwise the player is told why not.
     */
    public static boolean start(ServerPlayer player, ArenaSite site) {
        ServerLevel level = player.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            player.sendSystemMessage(Component.translatable("message.magicboom.arena.peaceful"));
            return false;
        }
        ArenaFight fight = fight(site);
        long now = level.getGameTime();
        if (fight.running()) {
            player.sendSystemMessage(Component.translatable("message.magicboom.arena.busy"));
            return false;
        }
        if (!fight.canStart(now, !fighters(level, site).isEmpty())) {
            player.sendSystemMessage(Component.translatable("message.magicboom.arena.resting"));
            return false;
        }
        // Creatures a stopped fight left behind would otherwise count for this one.
        removeCreatures(level, site);
        FIGHTS.put(site, fight.start(now));
        seal(level, site, true);
        level.playSound(null, site.altar(), SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.6F, 1.4F);
        tell(level, site, Component.translatable("message.magicboom.arena.start"));
        return true;
    }

    /** Jumps a fight straight to the boss, spawning him on the next tick. For GameTests. */
    public static void startBoss(ServerLevel level, ArenaSite site, long now) {
        ArenaFight fight = fight(site);
        FIGHTS.put(site, new ArenaFight(ArenaFight.Stage.BOSS, ArenaFight.WAVES, now, 0, fight.clearedAt()));
        seal(level, site, true);
    }

    /**
     * Ends whatever the arena is doing: its creatures are removed, the rifts closed, the arch
     * opened, and the arena is idle.
     */
    public static void reset(ServerLevel level, ArenaSite site) {
        removeCreatures(level, site);
        closeRifts(level, site);
        seal(level, site, false);
        FIGHTS.put(site, ArenaFight.IDLE);
    }

    /**
     * Clears what a stopped fight may have left in an arena that is not fighting: its creatures,
     * the seal on the arch, and the rift pads. Runs when the arena first loads after a start and
     * every second while it is idle or resting.
     */
    public static void cleanUp(ServerLevel level, ArenaSite site) {
        removeCreatures(level, site);
        closeRifts(level, site);
        seal(level, site, false);
    }

    /**
     * A tick of a fight whose arena is not loaded (nobody is near): it counts as empty, nothing
     * spawns or advances, and the fight fails after {@link ArenaFight#EMPTY_FAIL_TICKS} ticks. What
     * it leaves is cleared once the arena loads again ({@link #cleanUp}).
     */
    public static void tickUnloaded(ArenaSite site) {
        ArenaFight fight = fight(site);
        if (fight.running()) {
            FIGHTS.put(site, fight.absent().next());
        }
    }

    // --- Running --------------------------------------------------------------------------------

    private static void serverTick(MinecraftServer server) {
        ServerLevel regnum = server.getLevel(RegnumHub.REGNUM);
        if (regnum == null) {
            return;
        }
        for (SpellSchool school : SpellSchool.values()) {
            Optional<ArenaSite> site = ArenaSite.of(school);
            if (site.isEmpty()) {
                continue;
            }
            // An arena whose chunks are not all loaded (nobody near) cannot count its creatures: its
            // fight only counts the time toward failing.
            if (!loaded(regnum, site.get())) {
                tickUnloaded(site.get());
                continue;
            }
            if (!FIGHTS.containsKey(site.get())) {
                FIGHTS.put(site.get(), data(regnum).fightOnLoad(site.get().areaId()));
                cleanUp(regnum, site.get());
            }
            tick(regnum, site.get(), regnum.getGameTime());
        }
    }

    /**
     * One tick of the arena's fight at the given game time. The server tick runs the real arenas;
     * GameTests call it directly with a stand-in arena and their own times.
     */
    public static void tick(ServerLevel level, ArenaSite site, long now) {
        ArenaFight fight = fight(site);
        if (!fight.running()) {
            if (fight.stage() == ArenaFight.Stage.RESTING) {
                FIGHTS.put(site, fight.tick(now, !fighters(level, site).isEmpty(), 0).next());
            }
            if (now % CLEANUP_INTERVAL == 0) {
                cleanUp(level, site);
            }
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            // Peaceful removes monsters, which must not count as a clear.
            tell(level, site, Component.translatable("message.magicboom.arena.failed"));
            reset(level, site);
            return;
        }
        List<ServerPlayer> fighters = fighters(level, site);
        List<Mob> creatures = creatures(level, site);
        leash(level, site, creatures);
        int left = creatures.size();
        ArenaFight.Step step = fight.tick(now, !fighters.isEmpty(), left);
        FIGHTS.put(site, step.next());
        step.spawn().ifPresent(spawn -> spawn(level, site, spawn, step.next()));
        switch (step.event()) {
            case FAILED -> {
                tell(level, site, Component.translatable("message.magicboom.arena.failed"));
                removeCreatures(level, site);
                closeRifts(level, site);
                seal(level, site, false);
            }
            case CLEARED -> {
                closeRifts(level, site);
                seal(level, site, false);
                if (site.equals(ArenaSite.of(site.school()).orElse(null))) {
                    data(level).setLastClear(site.areaId(), now);
                }
                tell(level, site, Component.translatable("message.magicboom.arena.cleared"));
                for (ServerPlayer player : fighters) {
                    credit(player, site);
                }
            }
            case NONE -> {
            }
        }
    }

    private static void spawn(ServerLevel level, ArenaSite site, ArenaFight.Spawn spawn, ArenaFight fight) {
        RandomSource random = level.getRandom();
        switch (spawn.kind()) {
            case WAVE -> {
                List<BlockPos> spots = new ArrayList<>(site.waveSpawns());
                Collections.shuffle(spots, new java.util.Random(random.nextLong()));
                for (int i = 0; i < spawn.count(); i++) {
                    boolean construct = random.nextDouble() < CONSTRUCT_SHARE;
                    BlockPos spot = spots.get(i % spots.size());
                    if (construct) {
                        add(level, site, ModEntities.RUNE_CONSTRUCT.get(), spot);
                    } else {
                        add(level, site, ModEntities.MIRROR_WISP.get(), spot.above(WISP_HEIGHT));
                    }
                }
                tell(level, site, Component.translatable("message.magicboom.arena.wave", fight.wave(), ArenaFight.WAVES));
            }
            case ELITE -> {
                add(level, site, ModEntities.THREAD_WEAVER.get(), site.bossSpawn());
                tell(level, site, Component.translatable("message.magicboom.arena.elite"));
            }
            case BOSS -> {
                Aetheron boss = add(level, site, ModEntities.AETHERON.get(), site.bossSpawn());
                if (boss != null) {
                    boss.setArena(site, site.bossSpawn());
                }
                level.playSound(null, site.bossSpawn(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0F, 1.2F);
                tell(level, site, Component.translatable("message.magicboom.arena.boss"));
            }
        }
    }

    private static <T extends Mob> T add(ServerLevel level, ArenaSite site, EntityType<T> type, BlockPos at) {
        T mob = type.create(level);
        if (mob == null) {
            return null;
        }
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        mob.setPersistenceRequired();
        mob.addTag(tag(site));
        level.addFreshEntity(mob);
        return mob;
    }

    /**
     * Sends a fight's creature back to the floor when it has flown over the walls or been knocked
     * out of the arena, so it neither ends its stage early nor stays behind for good. Aetheron keeps
     * himself in.
     */
    private static void leash(ServerLevel level, ArenaSite site, List<Mob> creatures) {
        List<BlockPos> spots = site.waveSpawns();
        for (Mob mob : creatures) {
            double dx = mob.getX() - (site.center().getX() + 0.5);
            double dz = mob.getZ() - (site.center().getZ() + 0.5);
            boolean out = Math.sqrt(dx * dx + dz * dz) > ArenaSite.FLOOR_RADIUS + 0.5
                    || mob.getY() < site.floorY() || mob.getY() > site.floorY() + ArenaSite.WALL_HEIGHT + LEASH_HEIGHT;
            if (out && !(mob instanceof Aetheron)) {
                BlockPos spot = spots.get(level.getRandom().nextInt(spots.size()));
                double up = mob.isNoGravity() ? WISP_HEIGHT : 0.0;
                mob.teleportTo(spot.getX() + 0.5, spot.getY() + up, spot.getZ() + 0.5);
            }
        }
    }

    /** Whether every chunk under the arena has its entities loaded. */
    private static boolean loaded(ServerLevel level, ArenaSite site) {
        net.minecraft.world.phys.AABB area = site.area();
        for (int cx = ((int) Math.floor(area.minX)) >> 4; cx <= ((int) Math.floor(area.maxX)) >> 4; cx++) {
            for (int cz = ((int) Math.floor(area.minZ)) >> 4; cz <= ((int) Math.floor(area.maxZ)) >> 4; cz++) {
                if (!level.areEntitiesLoaded(ChunkPos.asLong(cx, cz))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static List<Mob> creatures(ServerLevel level, ArenaSite site) {
        return level.getEntitiesOfClass(Mob.class, site.area(), mob -> mob.isAlive() && belongsTo(mob, site));
    }

    private static void removeCreatures(ServerLevel level, ArenaSite site) {
        creatures(level, site).forEach(Mob::discard);
    }

    /** The living players inside the arena (not on the ledge, not spectators). */
    private static List<ServerPlayer> fighters(ServerLevel level, ArenaSite site) {
        return level.players().stream()
                .filter(player -> player.isAlive() && !player.isSpectator() && site.inside(player.position()))
                .toList();
    }

    /** Tells everyone at the arena, ledge included. */
    private static void tell(ServerLevel level, ArenaSite site, Component message) {
        level.players().stream()
                .filter(player -> site.area().contains(player.position()))
                .forEach(player -> player.sendSystemMessage(message));
    }

    private static void credit(ServerPlayer player, ArenaSite site) {
        ServerLevel level = player.serverLevel();
        ResourceLocation boss = MagicBoom.id("aetheron");
        boolean firstKill = PlayerDataStore.addBossKill(level, player.getUUID(), boss);
        if (PlayerDataStore.addClearedArea(level, player.getUUID(), site.areaId())) {
            PlayerData data = PlayerDataStore.get(level, player.getUUID());
            PlayerDataStore.setMaxManaBonus(level, player.getUUID(), data.maxManaBonus() + FIRST_CLEAR_MAX_MANA);
            ManaService.refreshMax(player);
            player.sendSystemMessage(Component.translatable("message.magicboom.arena.first_clear"));
        }
        if (firstKill) {
            ItemStack artifact = new ItemStack(SchoolItems.ARTIFACT_ARCANUM.get());
            if (!player.getInventory().add(artifact) && !artifact.isEmpty()) {
                player.drop(artifact, false);
            }
            player.sendSystemMessage(Component.translatable("message.magicboom.arena.artifact"));
        }
    }

    // --- The arch and the rifts -----------------------------------------------------------------

    private static void seal(ServerLevel level, ArenaSite site, boolean closed) {
        BlockState state = closed ? Blocks.PURPLE_STAINED_GLASS.defaultBlockState() : Blocks.AIR.defaultBlockState();
        for (BlockPos pos : site.arch()) {
            BlockState now = level.getBlockState(pos);
            if (closed ? now.isAir() : now.is(Blocks.PURPLE_STAINED_GLASS)) {
                level.setBlock(pos, state, Block.UPDATE_ALL);
            }
        }
    }

    /**
     * Turns the arena's rift spots into rift pads, from the boss's second phase on.
     */
    public static void openRifts(ServerLevel level, ArenaSite site) {
        for (BlockPos spot : site.riftSpots()) {
            level.setBlock(spot, ModBlocks.ARENA_RIFT.get().defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    private static void closeRifts(ServerLevel level, ArenaSite site) {
        for (BlockPos spot : site.riftSpots()) {
            if (level.getBlockState(spot).is(ModBlocks.ARENA_RIFT.get())) {
                level.setBlock(spot, Blocks.PURPUR_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    /**
     * A rift pad throws the player to a random free spot on the arena floor, at most once every
     * {@link #RIFT_WAIT} ticks per player. Returns whether it moved them.
     */
    public static boolean rift(ServerPlayer player, ArenaSite site) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Long ready = RIFT_READY.get(player.getUUID());
        if (ready != null && now < ready) {
            return false;
        }
        RandomSource random = player.getRandom();
        for (int attempt = 0; attempt < RIFT_TRIES; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = 2.0 + random.nextDouble() * (ArenaSite.FLOOR_RADIUS - 3);
            BlockPos feet = site.center().offset((int) Math.round(Math.cos(angle) * distance), 1,
                    (int) Math.round(Math.sin(angle) * distance));
            if (feet.closerThan(player.blockPosition(), 2.0) || !level.getBlockState(feet.below()).isSolid()
                    || !level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                    || !level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
                continue;
            }
            level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
            player.teleportTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
            level.playSound(null, feet, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
            RIFT_READY.put(player.getUUID(), now + RIFT_WAIT);
            return true;
        }
        return false;
    }

    private static ArenaData data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(ArenaData.FACTORY, ArenaData.FILE_ID);
    }
}
