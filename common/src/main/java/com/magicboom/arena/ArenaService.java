package com.magicboom.arena;

import com.magicboom.MagicBoom;
import com.magicboom.block.ArenaAltarBlock;
import com.magicboom.block.ModBlocks;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.entity.ModEntities;
import com.magicboom.entity.SchoolBoss;
import com.magicboom.item.SchoolItems;
import com.magicboom.mana.ManaService;
import com.magicboom.spell.SpellSchool;
import com.magicboom.world.RegnumHub;
import com.magicboom.world.SchoolSites;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
    public static final int RIFT_WAIT = com.magicboom.config.Balance.i("ArenaService.RIFT_WAIT", 40);
    /** Max mana a player's first clear of an arena gives ({@code docs/world.md} section 11). */
    public static final int FIRST_CLEAR_MAX_MANA = com.magicboom.config.Balance.i("ArenaService.FIRST_CLEAR_MAX_MANA", 1);
    /** Ticks between Terra quicksand slowdowns (0.5 s). */
    public static final int QUICKSAND_INTERVAL = com.magicboom.config.Balance.i("ArenaService.QUICKSAND_INTERVAL", 10);
    /** Ticks between the Aer gust vents' bursts (8 s). */
    public static final int GUST_INTERVAL = com.magicboom.config.Balance.i("ArenaService.GUST_INTERVAL", 160);
    /** Ticks between the Lumen flash lamps' flashes (8 s). */
    public static final int FLASH_INTERVAL = com.magicboom.config.Balance.i("ArenaService.FLASH_INTERVAL", 160);
    /** Reach of a flash lamp, in blocks. */
    public static final double FLASH_RANGE = com.magicboom.config.Balance.d("ArenaService.FLASH_RANGE", 3.0);
    /** How long a flash blinds (3 s). */
    public static final int FLASH_BLIND_TICKS = com.magicboom.config.Balance.i("ArenaService.FLASH_BLIND_TICKS", 60);
    /** Ticks between the Umbra shadow pools' drains (1 s). */
    public static final int SHADOW_INTERVAL = com.magicboom.config.Balance.i("ArenaService.SHADOW_INTERVAL", 20);
    /** Reach of a shadow pool, in blocks. */
    public static final double SHADOW_RANGE = com.magicboom.config.Balance.d("ArenaService.SHADOW_RANGE", 2.0);
    /** How much mana a shadow pool drains each time. */
    public static final double SHADOW_DRAIN = com.magicboom.config.Balance.d("ArenaService.SHADOW_DRAIN", 1.0);
    /** Reach of a gust vent, in blocks. */
    public static final double GUST_RANGE = com.magicboom.config.Balance.d("ArenaService.GUST_RANGE", 3.0);
    /** How hard a gust throws a player away from the arena's center. */
    public static final double GUST_THROW = com.magicboom.config.Balance.d("ArenaService.GUST_THROW", 1.3);
    /** Reach of a quicksand patch, in blocks. */
    public static final double QUICKSAND_RANGE = com.magicboom.config.Balance.d("ArenaService.QUICKSAND_RANGE", 2.0);
    /** How long a quicksand slowdown lasts (2 s). */
    public static final int QUICKSAND_SLOW_TICKS = com.magicboom.config.Balance.i("ArenaService.QUICKSAND_SLOW_TICKS", 40);
    /** Ticks between Ignis lava vent eruptions (8 s). */
    public static final int VENT_INTERVAL = com.magicboom.config.Balance.i("ArenaService.VENT_INTERVAL", 160);
    /** Reach of an erupting lava vent, in blocks. */
    public static final double VENT_RANGE = com.magicboom.config.Balance.d("ArenaService.VENT_RANGE", 2.0);
    /** Damage dealt by an erupting lava vent. */
    public static final float VENT_DAMAGE = com.magicboom.config.Balance.f("ArenaService.VENT_DAMAGE", 3.0F);
    /** Fire duration from an erupting lava vent (2 s). */
    public static final int VENT_FIRE_TICKS = com.magicboom.config.Balance.i("ArenaService.VENT_FIRE_TICKS", 40);
    // How far above the walls a fight's creature may fly before it is sent back.
    private static final int LEASH_HEIGHT = 3;
    // How often an idle arena looks for creatures left from a stopped fight.
    private static final int CLEANUP_INTERVAL = 20;
    private static final int RIFT_TRIES = 16;
    private static final String TAG_PREFIX = MagicBoom.MOD_ID + ".arena.";

    private record RiftKey(UUID player, ArenaSite site) {
    }

    // Each arena's fight; an arena missing here is idle. Server thread only.
    private static final Map<ArenaSite, ArenaFight> FIGHTS = new HashMap<>();
    // When each player may be thrown by a rift again (game time), per arena. Server thread only.
    private static final Map<RiftKey, Long> RIFT_READY = new HashMap<>();

    private ArenaService() {
    }

    public static void init() {
        ArenaAltarBlock.useHandler = ArenaService::useAltar;
        TickEvent.SERVER_POST.register(ArenaService::serverTick);
        dev.architectury.event.events.common.EntityEvent.LIVING_HURT.register(ArenaService::onHurt);
        PlayerEvent.PLAYER_QUIT.register(player -> RIFT_READY.keySet().removeIf(key -> key.player().equals(player.getUUID())));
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

    /**
     * A fight's creature is hurt only by spells of the arena's own school (owner decision, 2026-12-06):
     * blows, arrows and other schools' spells do nothing. Fire, falls and the like still count.
     */
    private static dev.architectury.event.EventResult onHurt(net.minecraft.world.entity.LivingEntity victim,
                                                              net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (!(victim instanceof Mob mob) || victim.level().isClientSide() || !(source.getEntity() instanceof net.minecraft.world.entity.player.Player)) {
            return dev.architectury.event.EventResult.pass();
        }
        for (ArenaSite site : FIGHTS.keySet()) {
            if (!belongsTo(mob, site)) {
                continue;
            }
            com.magicboom.spell.SpellSchool school = site.school();
            if (com.magicboom.spell.effect.SpellDamage.isSpell(source) && com.magicboom.spell.effect.SpellDamage.currentSchool() == school) {
                return dev.architectury.event.EventResult.pass();
            }
            if (source.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
                player.displayClientMessage(Component.translatable("message.magicboom.arena.school_only",
                        Component.translatable("school.magicboom." + school.getSerializedName())), true);
            }
            return dev.architectury.event.EventResult.interruptFalse();
        }
        return dev.architectury.event.EventResult.pass();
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
        closeHazards(level, site);
        seal(level, site, false);
        FIGHTS.put(site, ArenaFight.IDLE);
    }

    /**
     * Clears what a stopped fight may have left in an arena that is not fighting: its creatures,
     * the seal on the arch, and the hazard pads. Runs when the arena first loads after a start and
     * every second while it is idle or resting.
     */
    public static void cleanUp(ServerLevel level, ArenaSite site) {
        removeCreatures(level, site);
        closeHazards(level, site);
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
        if (step.next().running() && theme(site).hazard() == ArenaTheme.Hazard.VENTS && now % VENT_INTERVAL == 0
                && ventsOpen(level, site)) {
            eruptVents(level, site);
        }
        if (step.next().running() && theme(site).hazard() == ArenaTheme.Hazard.QUICKSAND && now % QUICKSAND_INTERVAL == 0) {
            sinkInQuicksand(level, site);
        }
        if (step.next().running() && theme(site).hazard() == ArenaTheme.Hazard.GUSTS && now % GUST_INTERVAL == 0) {
            blowGusts(level, site);
        }
        if (step.next().running() && theme(site).hazard() == ArenaTheme.Hazard.FLASHES && now % FLASH_INTERVAL == 0) {
            flash(level, site);
        }
        if (step.next().running() && theme(site).hazard() == ArenaTheme.Hazard.SHADOWS && now % SHADOW_INTERVAL == 0) {
            drainShadows(level, site);
        }
        switch (step.event()) {
            case FAILED -> {
                tell(level, site, Component.translatable("message.magicboom.arena.failed"));
                removeCreatures(level, site);
                closeHazards(level, site);
                seal(level, site, false);
            }
            case CLEARED -> {
                closeHazards(level, site);
                seal(level, site, false);
                if (site.equals(ArenaSite.of(site.school()).orElse(null))) {
                    data(level).setLastClear(site.areaId(), now);
                }
                tell(level, site, schoolMessage(site, "cleared"));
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
        ArenaTheme theme = theme(site);
        switch (spawn.kind()) {
            case WAVE -> {
                List<BlockPos> spots = new ArrayList<>(site.waveSpawns());
                Collections.shuffle(spots, new java.util.Random(random.nextLong()));
                for (int i = 0; i < spawn.count(); i++) {
                    SchoolSites.CreatureKind kind = theme.pickWave(random.nextDouble());
                    BlockPos spot = spots.get(i % spots.size());
                    add(level, site, kind.type(), spot.above(kind.height()));
                }
                tell(level, site, Component.translatable("message.magicboom.arena.wave", fight.wave(), ArenaFight.WAVES));
            }
            case ELITE -> {
                add(level, site, theme.elite().get(), site.bossSpawn());
                tell(level, site, schoolMessage(site, "elite"));
            }
            case BOSS -> {
                Mob boss = add(level, site, theme.boss().get(), site.bossSpawn());
                if (boss instanceof SchoolBoss schoolBoss) {
                    schoolBoss.setArena(site, site.bossSpawn());
                }
                level.playSound(null, site.bossSpawn(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0F, 1.2F);
                tell(level, site, schoolMessage(site, "boss"));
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
     * out of the arena, so it neither ends its stage early nor stays behind for good. Bosses keep
     * themselves in.
     */
    private static void leash(ServerLevel level, ArenaSite site, List<Mob> creatures) {
        List<BlockPos> spots = site.waveSpawns();
        int flyingHeight = theme(site).flyingHeight();
        for (Mob mob : creatures) {
            double dx = mob.getX() - (site.center().getX() + 0.5);
            double dz = mob.getZ() - (site.center().getZ() + 0.5);
            double ceiling = site.floorY() + ArenaSite.WALL_HEIGHT + LEASH_HEIGHT + flyingHeight;
            if (mob.getY() > ceiling && mob.getY() <= ceiling + 40 && !(mob instanceof SchoolBoss)) {
                // A flyer that climbed too high comes down where it is, instead of vanishing and reappearing.
                mob.setDeltaMovement(mob.getDeltaMovement().x, -0.3, mob.getDeltaMovement().z);
                mob.hurtMarked = true;
                continue;
            }
            boolean out = Math.sqrt(dx * dx + dz * dz) > ArenaSite.FLOOR_RADIUS + 0.5
                    || mob.getY() < site.floorY() || mob.getY() > ceiling + 40;
            if (out && !(mob instanceof SchoolBoss)) {
                BlockPos spot = spots.get(level.getRandom().nextInt(spots.size()));
                double up = mob.isNoGravity() ? flyingHeight : 0.0;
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
        ArenaTheme theme = theme(site);
        boolean firstKill = PlayerDataStore.addBossKill(level, player.getUUID(), theme.bossId());
        if (PlayerDataStore.addClearedArea(level, player.getUUID(), site.areaId())) {
            PlayerData data = PlayerDataStore.get(level, player.getUUID());
            PlayerDataStore.setMaxManaBonus(level, player.getUUID(), data.maxManaBonus() + FIRST_CLEAR_MAX_MANA);
            ManaService.refreshMax(player);
            player.sendSystemMessage(Component.translatable("message.magicboom.arena.first_clear"));
        }
        if (firstKill) {
            ItemStack artifact = new ItemStack(theme.artifact().get());
            if (!player.getInventory().add(artifact) && !artifact.isEmpty()) {
                player.drop(artifact, false);
            }
            player.sendSystemMessage(schoolMessage(site, "artifact"));
        }
    }

    // --- The arch and the hazards ---------------------------------------------------------------

    private static void seal(ServerLevel level, ArenaSite site, boolean closed) {
        Block sealBlock = theme(site).seal();
        BlockState state = closed ? sealBlock.defaultBlockState() : Blocks.AIR.defaultBlockState();
        for (BlockPos pos : site.arch()) {
            BlockState now = level.getBlockState(pos);
            if (closed ? now.isAir() : now.is(sealBlock)) {
                level.setBlock(pos, state, Block.UPDATE_ALL);
            }
        }
    }

    /**
     * Turns the arena's hazard spots into its phase-2 hazard (rift pads or lava vents).
     */
    public static void openHazards(ServerLevel level, ArenaSite site) {
        BlockState hazard = theme(site).hazardBlock().get().defaultBlockState();
        for (BlockPos spot : site.hazardSpots()) {
            level.setBlock(spot, hazard, Block.UPDATE_ALL);
        }
    }

    /** Alias for {@link #openHazards(ServerLevel, ArenaSite)}. */
    public static void openRifts(ServerLevel level, ArenaSite site) {
        openHazards(level, site);
    }

    private static void closeHazards(ServerLevel level, ArenaSite site) {
        ArenaTheme theme = theme(site);
        Block hazard = theme.hazardBlock().get();
        BlockState restore = theme.floorRestore().defaultBlockState();
        for (BlockPos spot : site.hazardSpots()) {
            if (level.getBlockState(spot).is(hazard)) {
                level.setBlock(spot, restore, Block.UPDATE_ALL);
            }
        }
    }

    /**
     * Slows every player within {@link #QUICKSAND_RANGE} blocks of an open quicksand patch for
     * {@link #QUICKSAND_SLOW_TICKS} ticks; the tick refreshes it while they stay.
     */
    public static void sinkInQuicksand(ServerLevel level, ArenaSite site) {
        double rangeSqr = QUICKSAND_RANGE * QUICKSAND_RANGE;
        for (BlockPos spot : site.hazardSpots()) {
            if (!level.getBlockState(spot).is(ModBlocks.ARENA_QUICKSAND.get())) {
                continue;
            }
            double x = spot.getX() + 0.5;
            double y = spot.getY() + 1.0;
            double z = spot.getZ() + 0.5;
            level.sendParticles(ParticleTypes.CRIT, x, y, z, 2, 0.8, 0.1, 0.8, 0.01);
            for (ServerPlayer player : level.players()) {
                if (player.isAlive() && !player.isSpectator() && player.distanceToSqr(x, y, z) <= rangeSqr) {
                    player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, QUICKSAND_SLOW_TICKS, 1, true, false, true));
                }
            }
        }
    }

    /**
     * Every open gust vent throws the players within {@link #GUST_RANGE} blocks of it outward,
     * away from the arena's center.
     */
    public static int blowGusts(ServerLevel level, ArenaSite site) {
        double rangeSqr = GUST_RANGE * GUST_RANGE;
        int thrown = 0;
        for (BlockPos spot : site.hazardSpots()) {
            if (!level.getBlockState(spot).is(ModBlocks.ARENA_GUST.get())) {
                continue;
            }
            double x = spot.getX() + 0.5;
            double y = spot.getY() + 1.0;
            double z = spot.getZ() + 0.5;
            level.sendParticles(ParticleTypes.CLOUD, x, y, z, 24, 0.8, 0.3, 0.8, 0.15);
            for (ServerPlayer player : level.players()) {
                if (!player.isAlive() || player.isSpectator() || player.distanceToSqr(x, y, z) > rangeSqr) {
                    continue;
                }
                net.minecraft.world.phys.Vec3 away = player.position()
                        .subtract(site.center().getX() + 0.5, player.getY(), site.center().getZ() + 0.5);
                away = away.lengthSqr() < 1.0E-4 ? new net.minecraft.world.phys.Vec3(1.0, 0.0, 0.0) : away.normalize();
                player.setDeltaMovement(away.x * GUST_THROW, 0.45, away.z * GUST_THROW);
                player.hurtMarked = true;
                thrown++;
            }
        }
        return thrown;
    }

    /** Every open flash lamp blinds the players within {@link #FLASH_RANGE} blocks of it. */
    public static int flash(ServerLevel level, ArenaSite site) {
        double rangeSqr = FLASH_RANGE * FLASH_RANGE;
        int blinded = 0;
        for (BlockPos spot : site.hazardSpots()) {
            if (!level.getBlockState(spot).is(ModBlocks.ARENA_FLASH.get())) {
                continue;
            }
            double x = spot.getX() + 0.5;
            double y = spot.getY() + 1.0;
            double z = spot.getZ() + 0.5;
            level.sendParticles(ParticleTypes.END_ROD, x, y, z, 30, 0.8, 0.5, 0.8, 0.1);
            for (ServerPlayer player : level.players()) {
                if (player.isAlive() && !player.isSpectator() && player.distanceToSqr(x, y, z) <= rangeSqr) {
                    player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.BLINDNESS, FLASH_BLIND_TICKS, 0, true, false, true));
                    blinded++;
                }
            }
        }
        return blinded;
    }

    /** Every open shadow pool drains mana from the players within {@link #SHADOW_RANGE} blocks of it. */
    public static int drainShadows(ServerLevel level, ArenaSite site) {
        double rangeSqr = SHADOW_RANGE * SHADOW_RANGE;
        int drained = 0;
        for (BlockPos spot : site.hazardSpots()) {
            if (!level.getBlockState(spot).is(ModBlocks.ARENA_SHADOW.get())) {
                continue;
            }
            double x = spot.getX() + 0.5;
            double y = spot.getY() + 1.0;
            double z = spot.getZ() + 0.5;
            level.sendParticles(ParticleTypes.SOUL, x, y, z, 4, 0.8, 0.1, 0.8, 0.01);
            for (ServerPlayer player : level.players()) {
                if (player.isAlive() && !player.isSpectator() && player.distanceToSqr(x, y, z) <= rangeSqr) {
                    com.magicboom.mana.ManaService.set(player,
                            Math.max(0.0, com.magicboom.mana.ManaService.get(player).current() - SHADOW_DRAIN));
                    drained++;
                }
            }
        }
        return drained;
    }

    private static boolean ventsOpen(ServerLevel level, ArenaSite site) {
        for (BlockPos spot : site.hazardSpots()) {
            if (level.getBlockState(spot).is(ModBlocks.ARENA_VENT.get())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Erupts every open lava vent in the arena: players within {@link #VENT_RANGE} blocks take
     * {@link #VENT_DAMAGE} fire damage and {@link #VENT_FIRE_TICKS} ticks of fire.
     */
    public static void eruptVents(ServerLevel level, ArenaSite site) {
        double rangeSqr = VENT_RANGE * VENT_RANGE;
        for (BlockPos spot : site.hazardSpots()) {
            if (!level.getBlockState(spot).is(ModBlocks.ARENA_VENT.get())) {
                continue;
            }
            double x = spot.getX() + 0.5;
            double y = spot.getY() + 1.0;
            double z = spot.getZ() + 0.5;
            level.sendParticles(ParticleTypes.LAVA, x, y, z, 6, 0.3, 0.4, 0.3, 0.02);
            level.sendParticles(ParticleTypes.FLAME, x, y, z, 10, 0.4, 0.4, 0.4, 0.03);
            level.playSound(null, spot, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 1.0F, 0.9F);
            for (ServerPlayer player : level.players()) {
                if (!player.isAlive() || player.isSpectator()) {
                    continue;
                }
                if (player.distanceToSqr(x, y, z) <= rangeSqr && player.hurt(level.damageSources().inFire(), VENT_DAMAGE)) {
                    player.igniteForTicks(VENT_FIRE_TICKS);
                }
            }
        }
    }

    /**
     * A rift pad throws the player to a random free spot on the arena floor, at most once every
     * {@link #RIFT_WAIT} ticks per player and arena. Returns whether it moved them.
     */
    public static boolean rift(ServerPlayer player, ArenaSite site) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        RiftKey key = new RiftKey(player.getUUID(), site);
        Long ready = RIFT_READY.get(key);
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
            RIFT_READY.put(key, now + RIFT_WAIT);
            return true;
        }
        return false;
    }

    private static ArenaTheme theme(ArenaSite site) {
        return ArenaTheme.of(site.school()).orElse(ArenaTheme.ARCANUM);
    }

    private static Component schoolMessage(ArenaSite site, String part) {
        return Component.translatable("message.magicboom.arena." + site.school().getSerializedName() + "." + part);
    }

    private static ArenaData data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(ArenaData.FACTORY, ArenaData.FILE_ID);
    }
}
