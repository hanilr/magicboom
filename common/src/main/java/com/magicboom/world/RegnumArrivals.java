package com.magicboom.world;

import com.magicboom.block.ModBlocks;
import com.magicboom.entity.ModEntities;
import com.magicboom.npc.IslandGuardianEntity;
import com.magicboom.spell.SpellSchool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Where a shrine portal leads in the Regnum ({@code docs/world.md} sections 3 and 4): there is no
 * hub, so each portal gets a small floating platform of its own at a random spot, with a return
 * portal, the Island Guardian and, the first time a player comes, a chest holding a compass that
 * points to the Arcanum school. Like a Nether portal, a portal keeps leading to the same platform.
 */
public final class RegnumArrivals {
    /** Platforms are put at this height, level with the schools' islands. */
    public static final int Y = 100;
    /** How far from the world's origin a platform may be (a square, in blocks each way). */
    public static final int SPREAD = 450;
    /** The platform's radius. */
    public static final int RADIUS = 7;
    /** A platform keeps this far (in blocks) from every school and arena center. */
    public static final int CLEARANCE = 150;
    private static final String FILE_ID = "magicboom_regnum_arrivals";

    private RegnumArrivals() {
    }

    /**
     * A spot for a new platform, worked out from a seed: random within {@link #SPREAD}, and at
     * least {@link #CLEARANCE} from every school and arena. {@code attempt} gives a new roll when
     * the spot turns out to be taken.
     */
    public static BlockPos choose(long seed, int attempt) {
        RandomSource random = RandomSource.create(seed + attempt * 7919L);
        for (int tries = 0; tries < 50; tries++) {
            int x = random.nextInt(2 * SPREAD + 1) - SPREAD;
            int z = random.nextInt(2 * SPREAD + 1) - SPREAD;
            if (clearOfSchools(x, z)) {
                return new BlockPos(x, Y, z);
            }
        }
        return new BlockPos(0, Y, 0);
    }

    public static boolean clearOfSchools(int x, int z) {
        for (SpellSchool school : SpellSchool.values()) {
            Optional<SchoolSite> site = SchoolSite.of(school);
            if (site.isPresent() && distance(x, z, site.get().center()) < CLEARANCE) {
                return false;
            }
            Optional<com.magicboom.arena.ArenaSite> arena = com.magicboom.arena.ArenaSite.of(school);
            if (arena.isPresent() && distance(x, z, arena.get().center()) < CLEARANCE) {
                return false;
            }
        }
        return true;
    }

    private static double distance(int x, int z, BlockPos at) {
        return Math.hypot(x - at.getX(), z - at.getZ());
    }

    /** The compass of the arrival chest: it points at the Arcanum school's tower. */
    public static ItemStack compass() {
        return compass(SpellSchool.ARCANUM);
    }

    /** The guide that lies beside the compass: how to find the schools. */
    public static ItemStack guide() {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        List<net.minecraft.server.network.Filterable<Component>> pages = new java.util.ArrayList<>();
        for (int page = 1; page <= 3; page++) {
            pages.add(net.minecraft.server.network.Filterable.passThrough(Component.translatable("book.magicboom.guide.page" + page)));
        }
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new net.minecraft.world.item.component.WrittenBookContent(
                net.minecraft.server.network.Filterable.passThrough("Guide to the Regnum"),
                "The Keeper", 0, pages, true));
        return book;
    }

    /** A compass that points at a school's tower in the Regnum (the next school of a mastered one). */
    public static ItemStack compass(SpellSchool school) {
        ItemStack compass = new ItemStack(Items.COMPASS);
        BlockPos tower = SchoolSite.of(school).orElse(SchoolSite.ARCANUM).center();
        compass.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(RegnumHub.REGNUM, tower)), false));
        compass.set(DataComponents.CUSTOM_NAME, Component.translatable("item.magicboom.compass." + school.getSerializedName()));
        return compass;
    }

    /** The school a master sends a player to after theirs: Arcanum, Terra, Aer, Lumen, Ignis, then hidden Umbra. */
    public static Optional<SpellSchool> next(SpellSchool school) {
        return switch (school) {
            case ARCANUM -> Optional.of(SpellSchool.TERRA);
            case TERRA -> Optional.of(SpellSchool.AER);
            case AER -> Optional.of(SpellSchool.LUMEN);
            case LUMEN -> Optional.of(SpellSchool.IGNIS);
            case IGNIS -> Optional.of(SpellSchool.UMBRA);
            default -> Optional.empty();
        };
    }

    /**
     * Where a player stands on arrival through this portal (the platform's middle), building the
     * platform first if the portal has none yet, and putting the compass chest there for a player
     * who has not had one.
     */
    public static BlockPos arrive(ServerLevel regnum, GlobalPos portal, ServerPlayer player) {
        ArrivalData data = regnum.getDataStorage().computeIfAbsent(ArrivalData.FACTORY, FILE_ID);
        String key = portal.dimension().location() + "|" + portal.pos().getX() + "," + portal.pos().getY() + "," + portal.pos().getZ();
        BlockPos center = data.platforms.get(key);
        if (center == null) {
            long seed = regnum.getSeed() ^ portal.pos().asLong() * 31L;
            int attempt = 0;
            center = choose(seed, attempt);
            while (!isFree(regnum, center) && attempt < 20) {
                center = choose(seed, ++attempt);
            }
            build(regnum, center);
            data.platforms.put(key, center);
            data.setDirty();
        }
        if (data.chested.add(player.getUUID().toString())) {
            giveCompassChest(regnum, center);
            data.setDirty();
        }
        regnum.playSound(null, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5,
                com.magicboom.entity.ModSounds.PORTAL_ARRIVE.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.0F);
        return center.above();
    }

    /** Whether the air around a platform spot is empty (no island in the way). */
    private static boolean isFree(ServerLevel regnum, BlockPos center) {
        for (int[] offset : new int[][] {{0, 0}, {RADIUS, 0}, {-RADIUS, 0}, {0, RADIUS}, {0, -RADIUS}}) {
            for (int dy = -6; dy <= 8; dy += 7) {
                if (!regnum.getBlockState(center.offset(offset[0], dy, offset[1])).isAir()) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The platform: a disc of blackstone brick on an upside-down cone, the return portal on its north side, lanterns, the Guardian. */
    public static void build(ServerLevel regnum, BlockPos center) {
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                double distance = Math.hypot(dx, dz);
                if (distance > RADIUS + 0.4) {
                    continue;
                }
                regnum.setBlock(center.offset(dx, 0, dz), (distance > RADIUS - 1.5 ? Blocks.POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int down = 1; down <= RADIUS; down++) {
                    if (distance <= RADIUS - down * 0.9) {
                        regnum.setBlock(center.offset(dx, -down, dz), (down % 2 == 0 ? Blocks.BLACKSTONE : Blocks.DEEPSLATE).defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
                for (int up = 1; up <= 8; up++) {
                    regnum.setBlock(center.offset(dx, up, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        PortalFrame.Frame gate = gate(center);
        PortalBuilder.build(regnum, gate);
        RegnumPortals.fill(regnum, gate);
        for (int[] spot : new int[][] {{-5, 4}, {5, 4}, {-5, -2}, {5, -2}}) {
            regnum.setBlock(center.offset(spot[0], 1, spot[1]), Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        IslandGuardianEntity guardian = ModEntities.ISLAND_GUARDIAN.get().create(regnum);
        if (guardian != null) {
            guardian.moveTo(center.getX() + 3.5, center.getY() + 1.0, center.getZ() + 2.5, 90.0F, 0.0F);
            guardian.setYHeadRot(90.0F);
            regnum.addFreshEntity(guardian);
        }
    }

    /** The return portal of the platform at this center: on its north side, facing the middle. */
    public static PortalFrame.Frame gate(BlockPos center) {
        return new PortalFrame.Frame(center.offset(-2, 0, -5), Direction.Axis.X);
    }

    /** A chest west of the middle with a compass in it, unless it already holds one. */
    public static void giveCompassChest(ServerLevel regnum, BlockPos center) {
        BlockPos chestPos = center.offset(-3, 1, 2);
        if (!regnum.getBlockState(chestPos).is(Blocks.CHEST)) {
            regnum.setBlock(chestPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
        }
        if (regnum.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            Container container = chest;
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                if (container.getItem(slot).is(Items.COMPASS)) {
                    return;
                }
            }
            container.setItem(13, compass());
            container.setItem(11, guide());
            chest.setChanged();
        }
    }

    /** A small platform to stand on at this spot, for the ascent pad: a dais with a lantern. Returns where to stand. */
    public static BlockPos lift(ServerLevel regnum, int x, int z) {
        BlockPos center = new BlockPos(x, Y, z);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.hypot(dx, dz) <= 3.4) {
                    regnum.setBlock(center.offset(dx, 0, dz), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
                    for (int up = 1; up <= 4; up++) {
                        regnum.setBlock(center.offset(dx, up, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        regnum.setBlock(center.offset(2, 1, 2), Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
        return center.above();
    }

    private static final class ArrivalData extends SavedData {
        static final SavedData.Factory<ArrivalData> FACTORY = new SavedData.Factory<>(ArrivalData::new, ArrivalData::load, (DataFixTypes) null);

        final Map<String, BlockPos> platforms = new HashMap<>();
        final Set<String> chested = new HashSet<>();

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            platforms.forEach((key, pos) -> {
                CompoundTag entry = new CompoundTag();
                entry.putString("portal", key);
                entry.putLong("pos", pos.asLong());
                list.add(entry);
            });
            tag.put("platforms", list);
            ListTag players = new ListTag();
            chested.forEach(id -> players.add(StringTag.valueOf(id)));
            tag.put("chested", players);
            return tag;
        }

        static ArrivalData load(CompoundTag tag, HolderLookup.Provider registries) {
            ArrivalData data = new ArrivalData();
            tag.getList("platforms", 10).forEach(entry -> {
                CompoundTag compound = (CompoundTag) entry;
                data.platforms.put(compound.getString("portal"), BlockPos.of(compound.getLong("pos")));
            });
            tag.getList("chested", 8).forEach(entry -> data.chested.add(entry.getAsString()));
            return data;
        }
    }
}
