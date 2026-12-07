package com.magicboom.world;

import com.magicboom.MagicBoom;
import com.magicboom.entity.DreadRaider;
import com.magicboom.entity.ModEntities;
import com.magicboom.item.ModItems;
import com.magicboom.npc.WizardVillagerEntity;
import com.magicboom.wand.WandColor;
import com.magicboom.wand.WandItem;
import com.magicboom.wand.WandSize;
import com.magicboom.wand.WandTexture;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The marauders' war on the wizard villages ({@code docs/world.md} section 4.4): the haunting and the
 * raid. All of it is in memory only, like {@link GroundEvents}, so a restart starts the timers again.
 *
 * <ul>
 *   <li><b>Patrols.</b> While a player stands in a village, now and then (8 to 14 minutes) a small
 *   patrol of marauders walks in from the edge of the village and attacks the player.</li>
 *   <li><b>The dread omen.</b> Killing the warlord of a camp leaves its killer with the omen for 30
 *   minutes.</li>
 *   <li><b>The raid.</b> A player with the omen who enters a village (or any player when a raid is
 *   forced) starts a raid there: three waves, the last with a warlord. The raiders come from 26 to 34
 *   blocks out and walk to the square. While it lasts the village's wizards will not trade. Clearing
 *   all three waves rewards the players near with essence and emeralds and keeps patrols away from the
 *   village for half an hour; if twelve minutes pass, or no player is left, the survivors loot the
 *   village and vanish.</li>
 * </ul>
 */
public final class VillageRaids {
    public static final int OMEN_TICKS = 30 * 60 * 20;
    public static final int WAVES = 3;
    public static final int RAID_LIMIT_TICKS = 12 * 60 * 20;
    /** A wave comes this long after the last one fell. */
    public static final int WAVE_PAUSE_TICKS = 5 * 20;
    private static final int PATROL_MIN_WAIT = 8 * 60 * 20;
    private static final int PATROL_MAX_WAIT = 14 * 60 * 20;
    private static final int CALM_TICKS = 30 * 60 * 20;
    private static final int HERO_TICKS = 48000;
    // How long a raid goes on with no player alive near it: the players' fall ends it.
    private static final int EMPTY_TICKS = 2 * 20;
    private static final double SIEGE_MARGIN = 10.0;
    private static final ResourceKey<Structure> VILLAGE = ResourceKey.create(Registries.STRUCTURE, MagicBoom.id("wizard_village"));

    private static final Map<UUID, Long> OMENS = new HashMap<>();
    private static final Map<BlockPos, Raid> RAIDS = new HashMap<>();
    private static final Map<BlockPos, Long> NEXT_PATROL = new HashMap<>();
    private static final Map<BlockPos, Long> CALM_UNTIL = new HashMap<>();
    private static boolean forceRaid;
    private static boolean forcePatrol;

    private VillageRaids() {
    }

    /** One raid under way. */
    private static final class Raid {
        final BlockPos center;
        final ServerBossEvent bar = new ServerBossEvent(Component.translatable("event.magicboom.dread_raid"),
                BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        final List<UUID> raiders = new ArrayList<>();
        final long started;
        final int radius;
        final List<UUID> wizards = new ArrayList<>();
        boolean onlyYou;
        int wave;
        int spawned;
        long clearedAt = -1;
        long emptySince = -1;

        Raid(BlockPos center, int radius, long started) {
            this.center = center;
            this.radius = radius;
            this.started = started;
        }
    }

    /** A village found at a spot: its middle and how far its ground reaches. */
    public record Village(BlockPos center, int radius) {
    }

    /** How many {marauders, hexers, warlords} a wave has for this many players (more players, more marauders, up to four more). */
    public static int[] composition(int wave, int players) {
        int extra = Math.min(Math.max(players - 1, 0), 4);
        return switch (wave) {
            case 1 -> new int[] {3 + extra, 0, 0};
            case 2 -> new int[] {3 + extra, 2, 0};
            default -> new int[] {4 + extra, 2, 1};
        };
    }

    // --- Commands and hooks ---

    /** For {@code /magicboom world raid}: the next check starts a raid in a village with a player in it. */
    public static void forceRaid() {
        forceRaid = true;
    }

    /** For {@code /magicboom world patrol}: the next check sends a patrol to a village with a player in it. */
    public static void forcePatrol() {
        forcePatrol = true;
    }

    public static void grantOmen(ServerPlayer player) {
        OMENS.put(player.getUUID(), player.level().getGameTime() + OMEN_TICKS);
        player.displayClientMessage(Component.translatable("event.magicboom.dread_omen"), false);
    }

    public static boolean hasOmen(ServerPlayer player) {
        Long until = OMENS.get(player.getUUID());
        return until != null && until > player.level().getGameTime();
    }

    /** Whether a raid is on within sight of this spot: the wizards there will not trade. */
    public static boolean underSiege(BlockPos pos) {
        for (Raid raid : RAIDS.values()) {
            double range = raid.radius + SIEGE_MARGIN;
            if (raid.center.distSqr(pos) <= range * range) {
                return true;
            }
        }
        return false;
    }

    public static boolean raidAt(BlockPos center) {
        return RAIDS.containsKey(center);
    }

    public static void init() {
        TickEvent.SERVER_POST.register(VillageRaids::tick);
        LifecycleEvent.SERVER_STOPPED.register(server -> reset());
    }

    static void reset() {
        RAIDS.values().forEach(raid -> raid.bar.removeAllPlayers());
        RAIDS.clear();
        OMENS.clear();
        NEXT_PATROL.clear();
        CALM_UNTIL.clear();
        forceRaid = false;
        forcePatrol = false;
    }

    /** The middle of the village this spot is in, if any. */
    public static Optional<Village> villageAt(ServerLevel level, BlockPos pos) {
        Structure village = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(VILLAGE);
        if (village == null) {
            return Optional.empty();
        }
        StructureStart start = level.structureManager().getStructureWithPieceAt(pos, village);
        if (!start.isValid()) {
            return Optional.empty();
        }
        return start.getPieces().stream().filter(WizardVillagePiece.class::isInstance)
                .map(piece -> new Village(((WizardVillagePiece) piece).ground(), ((WizardVillagePiece) piece).radius())).findFirst();
    }

    // --- The tick ---

    private static void tick(MinecraftServer server) {
        ServerLevel regnum = server.getLevel(RegnumHub.REGNUM);
        if (regnum == null || server.getTickCount() % 20 != 0) {
            return;
        }
        long now = regnum.getGameTime();
        RandomSource random = regnum.getRandom();
        boolean raidForced = forceRaid;
        boolean patrolForced = forcePatrol;
        for (ServerPlayer player : regnum.players()) {
            if (!player.isAlive() || player.isSpectator() || player.getY() >= GroundEvents.GROUND_Y) {
                continue;
            }
            Optional<Village> village = villageAt(regnum, player.blockPosition());
            if (village.isEmpty()) {
                continue;
            }
            BlockPos center = village.get().center();
            int radius = village.get().radius();
            if (RAIDS.containsKey(center)) {
                continue;
            }
            if (raidForced || hasOmen(player)) {
                OMENS.remove(player.getUUID());
                raidForced = false;
                start(regnum, center, radius, now);
                continue;
            }
            long due = NEXT_PATROL.computeIfAbsent(center, c -> now + PATROL_MIN_WAIT + random.nextInt(PATROL_MAX_WAIT - PATROL_MIN_WAIT));
            boolean calm = CALM_UNTIL.getOrDefault(center, 0L) > now;
            if (patrolForced || (now >= due && !calm)) {
                patrolForced = false;
                NEXT_PATROL.put(center, now + PATROL_MIN_WAIT + random.nextInt(PATROL_MAX_WAIT - PATROL_MIN_WAIT));
                patrol(regnum, center, radius, player, random);
            }
        }
        forceRaid = false;
        forcePatrol = false;
        for (Iterator<Raid> it = RAIDS.values().iterator(); it.hasNext(); ) {
            if (tickRaid(regnum, it.next(), now)) {
                it.remove();
            }
        }
    }

    // --- Patrols ---

    /** Two or three marauders, and a hexer now and then, walk in from the edge of the village. */
    static void patrol(ServerLevel level, BlockPos center, int radius, ServerPlayer target, RandomSource random) {
        int marauders = 2 + random.nextInt(2);
        int hexers = random.nextInt(2);
        spawnRing(level, center, radius, marauders, hexers, 0, false);
        target.displayClientMessage(Component.translatable("event.magicboom.dread_patrol"), true);
    }

    // --- Raids ---

    /** Starts a raid at a village; returns the raid's first wave size. For tests too. */
    public static int start(ServerLevel level, BlockPos center, int radius, long now) {
        Raid raid = new Raid(center, radius, now);
        RAIDS.put(center, raid);
        for (WizardVillagerEntity wizard : level.getEntitiesOfClass(WizardVillagerEntity.class,
                new net.minecraft.world.phys.AABB(center).inflate(radius + 2.0, 14.0, radius + 2.0))) {
            raid.wizards.add(wizard.getUUID());
        }
        level.players().stream().filter(p -> p.distanceToSqr(vec(center)) < 100.0 * 100.0).forEach(p -> {
            raid.bar.addPlayer(p);
            p.displayClientMessage(Component.translatable("event.magicboom.dread_raid.begins"), false);
        });
        return nextWave(level, raid);
    }

    private static net.minecraft.world.phys.Vec3 vec(BlockPos pos) {
        return net.minecraft.world.phys.Vec3.atCenterOf(pos);
    }

    private static List<ServerPlayer> near(ServerLevel level, BlockPos center, double range) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.distanceToSqr(vec(center)) <= range * range).toList();
    }

    private static int nextWave(ServerLevel level, Raid raid) {
        raid.wave++;
        raid.clearedAt = -1;
        int[] comp = composition(raid.wave, Math.max(1, near(level, raid.center, 40.0).size()));
        List<DreadRaider> spawned = spawnRing(level, raid.center, raid.radius, comp[0], comp[1], comp[2], true);
        spawned.forEach(raider -> raid.raiders.add(raider.getUUID()));
        raid.spawned = spawned.size();
        raid.bar.setName(Component.translatable("event.magicboom.dread_raid.wave", raid.wave, WAVES));
        raid.bar.setProgress(1.0F);
        for (ServerPlayer player : near(level, raid.center, 60.0)) {
            level.playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 4.0F, 0.9F);
        }
        return comp[0] + comp[1] + comp[2];
    }

    /** Spawns raiders 26 to 34 blocks from the center, each rallying to it. */
    private static List<DreadRaider> spawnRing(ServerLevel level, BlockPos center, int radius, int marauders, int hexers, int warlords, boolean persistent) {
        List<DreadRaider> out = new ArrayList<>();
        RandomSource random = level.getRandom();
        double start = random.nextDouble() * Math.PI * 2.0;
        int total = marauders + hexers + warlords;
        for (int i = 0; i < total; i++) {
            EntityType<? extends DreadRaider> type = i < warlords ? ModEntities.WARLORD.get()
                    : i < warlords + hexers ? ModEntities.HEXER.get() : ModEntities.MARAUDER.get();
            // Spread over about a quarter of the ring, so they arrive as a band.
            double angle = start + i * 0.18 + random.nextDouble() * 0.1;
            double distance = radius + 8 + random.nextInt(9);
            BlockPos spot = GroundEvents.findFloor(level, BlockPos.containing(center.getX() + Math.cos(angle) * distance, center.getY() + 1,
                    center.getZ() + Math.sin(angle) * distance));
            if (spot == null) {
                continue;
            }
            DreadRaider raider = type.spawn(level, spot, MobSpawnType.EVENT);
            if (raider != null) {
                raider.setRally(center);
                if (persistent) {
                    raider.setPersistenceRequired();
                }
                out.add(raider);
            }
        }
        return out;
    }

    /** One second of a raid; true when it is over. */
    private static boolean tickRaid(ServerLevel level, Raid raid, long now) {
        raid.raiders.removeIf(id -> {
            Entity entity = level.getEntity(id);
            return entity == null || !entity.isAlive();
        });
        for (ServerPlayer player : level.players()) {
            boolean close = player.distanceToSqr(vec(raid.center)) <= 100.0 * 100.0;
            if (close) {
                raid.bar.addPlayer(player);
            } else {
                raid.bar.removePlayer(player);
            }
        }
        if (raid.spawned > 0) {
            raid.bar.setProgress(Math.min(1.0F, raid.raiders.size() / (float) raid.spawned));
        }
        boolean anyone = !near(level, raid.center, raid.radius + 50.0).isEmpty();
        raid.emptySince = anyone ? -1 : (raid.emptySince < 0 ? now : raid.emptySince);
        if (raid.emptySince >= 0 && now - raid.emptySince >= EMPTY_TICKS) {
            lose(level, raid, "event.magicboom.dread_raid.fallen");
            return true;
        }
        if (now - raid.started > RAID_LIMIT_TICKS) {
            lose(level, raid, "event.magicboom.dread_raid.lost");
            return true;
        }
        // When the last wizard falls the raid turns on the players alone.
        if (!raid.onlyYou && !raid.wizards.isEmpty() && raid.wizards.stream().noneMatch(id -> alive(level, id))) {
            raid.onlyYou = true;
            raid.bar.setColor(BossEvent.BossBarColor.PURPLE);
            for (ServerPlayer player : near(level, raid.center, raid.radius + 60.0)) {
                player.displayClientMessage(Component.translatable("event.magicboom.dread_raid.only_you"), false);
            }
        }
        if (raid.raiders.isEmpty()) {
            if (raid.clearedAt < 0) {
                raid.clearedAt = now;
            }
            if (raid.wave >= WAVES) {
                win(level, raid, now);
                return true;
            }
            if (now - raid.clearedAt >= WAVE_PAUSE_TICKS) {
                nextWave(level, raid);
            }
        }
        return false;
    }

    private static boolean alive(ServerLevel level, UUID id) {
        Entity entity = level.getEntity(id);
        return entity != null && entity.isAlive();
    }

    /** A random wand: any size, texture and color there is. */
    public static ItemStack randomWand(RandomSource random) {
        WandSize[] sizes = WandSize.values();
        WandTexture[] textures = WandTexture.values();
        WandColor[] colors = WandColor.values();
        return WandItem.of(sizes[random.nextInt(sizes.length)], textures[random.nextInt(textures.length)], colors[random.nextInt(colors.length)])
                .map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    private static void win(ServerLevel level, Raid raid, long now) {
        for (ServerPlayer player : near(level, raid.center, raid.radius + 46.0)) {
            player.displayClientMessage(Component.translatable("event.magicboom.dread_raid.won"), false);
            giveOrDrop(player, new ItemStack(ModItems.DREAD_ESSENCE.get(), 4 + level.getRandom().nextInt(3)));
            giveOrDrop(player, new ItemStack(Items.EMERALD, 3 + level.getRandom().nextInt(3)));
            // The bonus, a random wand, and last of all the totem that undoes a death.
            giveOrDrop(player, randomWand(level.getRandom()));
            giveOrDrop(player, new ItemStack(Items.TOTEM_OF_UNDYING));
            // The village's thanks: the wizards sell cheaper while this lasts.
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.HERO_OF_THE_VILLAGE, HERO_TICKS, 0, false, false, true));
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        CALM_UNTIL.put(raid.center, now + CALM_TICKS);
        raid.bar.removeAllPlayers();
    }

    private static void lose(ServerLevel level, Raid raid, String message) {
        for (ServerPlayer player : level.players()) {
            if (raid.bar.getPlayers().contains(player)) {
                player.displayClientMessage(Component.translatable(message), false);
            }
        }
        for (UUID id : raid.raiders) {
            Entity entity = level.getEntity(id);
            if (entity != null) {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, entity.getX(), entity.getY() + 1.0, entity.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
                entity.discard();
            }
        }
        raid.bar.removeAllPlayers();
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** For tests: runs one second of the raid at this village now; true when it is over (and forgotten). */
    public static boolean tickRaidAt(ServerLevel level, BlockPos center) {
        Raid raid = RAIDS.get(center);
        if (raid == null) {
            return true;
        }
        boolean over = tickRaid(level, raid, level.getGameTime() + (raid.clearedAt >= 0 ? WAVE_PAUSE_TICKS : 0));
        if (over) {
            RAIDS.remove(center);
        }
        return over;
    }

    /** For tests: runs one second of the raid at this village as of the game time given; true when it is over (and forgotten). */
    public static boolean tickRaidAt(ServerLevel level, BlockPos center, long now) {
        Raid raid = RAIDS.get(center);
        if (raid == null) {
            return true;
        }
        boolean over = tickRaid(level, raid, now);
        if (over) {
            RAIDS.remove(center);
        }
        return over;
    }

    /** For tests: how many raiders the current wave of this village's raid brought. */
    public static int spawnedAt(BlockPos center) {
        Raid raid = RAIDS.get(center);
        return raid == null ? 0 : raid.spawned;
    }

    /** For tests: the current wave of the raid at this village, 0 when there is none. */
    public static int waveAt(BlockPos center) {
        Raid raid = RAIDS.get(center);
        return raid == null ? 0 : raid.wave;
    }

    /** For tests: forgets everything. */
    public static void clear() {
        reset();
    }
}
