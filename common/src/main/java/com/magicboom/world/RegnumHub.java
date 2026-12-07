package com.magicboom.world;

import com.magicboom.MagicBoom;
import com.magicboom.arena.ArenaService;
import com.magicboom.arena.ArenaSite;
import com.magicboom.spell.SpellSchool;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * The Regnum Arcanum's fixed places ({@code docs/world.md} section 4): the six schools, each with
 * its arena, far apart from one another, and the forbidden district beside Umbra. There is no hub
 * any more (owner decision, 2026-12-06): a player arrives on a small platform of their own
 * ({@link RegnumArrivals}) and has to find the schools.
 *
 * <p>A school is placed the first time a player comes within {@link #PLACE_DISTANCE} blocks of it,
 * which is well outside the view distance, so nobody sees it appear; the placed schools are
 * remembered in the Regnum's own saved data.
 */
public final class RegnumHub {
    public static final ResourceKey<Level> REGNUM = ResourceKey.create(Registries.DIMENSION, MagicBoom.id("regnum"));
    /** The saved layout version: 13 is the one without a hub, with the schools spread out. */
    public static final int CURRENT_VERSION = 14;
    /** How near a player must come for a school (and its arena) to be placed. */
    public static final int PLACE_DISTANCE = 400;
    private static final String FILE_ID = "magicboom_regnum";

    private RegnumHub() {
    }

    /** Whether a player this far (in blocks, horizontally) from a school brings it into being. */
    public static boolean placesAt(double distance) {
        return distance <= PLACE_DISTANCE;
    }

    /**
     * Places every school that a player in the Regnum is near and that is not placed yet. Called
     * every few seconds.
     */
    public static void placeNear(ServerLevel regnum) {
        HubData data = data(regnum);
        for (SpellSchool school : SpellSchool.values()) {
            Optional<SchoolSite> site = SchoolSite.of(school);
            if (site.isEmpty() || data.placed.contains(school.getSerializedName())) {
                continue;
            }
            boolean near = false;
            for (ServerPlayer player : regnum.players()) {
                double dx = player.getX() - site.get().center().getX();
                double dz = player.getZ() - site.get().center().getZ();
                if (placesAt(Math.sqrt(dx * dx + dz * dz))) {
                    near = true;
                    break;
                }
            }
            if (near) {
                place(regnum, site.get());
                data.placed.add(school.getSerializedName());
                data.setDirty();
            }
        }
        // A school placed before the realms were painted gets its realm when a player comes near.
        for (SpellSchool school : SpellSchool.values()) {
            Optional<SchoolSite> site = SchoolSite.of(school);
            if (site.isPresent() && data.placed.contains(school.getSerializedName()) && !data.painted.contains(school.getSerializedName())
                    && regnum.players().stream().anyMatch(player -> placesAt(Math.hypot(player.getX() - site.get().center().getX(),
                            player.getZ() - site.get().center().getZ())))) {
                RealmBiomes.paint(regnum, site.get());
                data.painted.add(school.getSerializedName());
                data.setDirty();
            }
        }
        restockNear(regnum, data);
    }

    /** A school placed before its storage was filled is put right when a player comes near. */
    private static void restockNear(ServerLevel regnum, HubData data) {
        for (SpellSchool school : SpellSchool.values()) {
            Optional<SchoolSite> site = SchoolSite.of(school);
            if (site.isPresent() && data.placed.contains(school.getSerializedName()) && !data.stocked.contains(school.getSerializedName())
                    && regnum.players().stream().anyMatch(player -> placesAt(Math.hypot(player.getX() - site.get().center().getX(),
                            player.getZ() - site.get().center().getZ())))) {
                SchoolSites.restock(regnum, site.get());
                data.stocked.add(school.getSerializedName());
                data.setDirty();
            }
        }
    }

    /**
     * A little weather round each placed school, so a player who comes near feels whose land it is:
     * embers, leaves, clouds, light motes, souls, runes. Called every second.
     */
    public static void ambience(ServerLevel regnum) {
        HubData data = data(regnum);
        for (SpellSchool school : SpellSchool.values()) {
            Optional<SchoolSite> site = SchoolSite.of(school);
            if (site.isEmpty() || !data.placed.contains(school.getSerializedName())) {
                continue;
            }
            net.minecraft.core.BlockPos tower = site.get().center();
            boolean near = regnum.players().stream().anyMatch(player ->
                    Math.hypot(player.getX() - tower.getX(), player.getZ() - tower.getZ()) < 90);
            if (!near) {
                continue;
            }
            net.minecraft.core.particles.SimpleParticleType particle = switch (school) {
                case IGNIS -> net.minecraft.core.particles.ParticleTypes.FLAME;
                case TERRA -> net.minecraft.core.particles.ParticleTypes.FALLING_SPORE_BLOSSOM;
                case AER -> net.minecraft.core.particles.ParticleTypes.CLOUD;
                case LUMEN -> net.minecraft.core.particles.ParticleTypes.END_ROD;
                case UMBRA -> net.minecraft.core.particles.ParticleTypes.SOUL;
                default -> net.minecraft.core.particles.ParticleTypes.ENCHANT;
            };
            regnum.sendParticles(particle, tower.getX() + 0.5, tower.getY() + 6.0, tower.getZ() + 0.5, 30, 9.0, 6.0, 9.0, 0.02);
        }
    }

    /** Places one school with its arena (and the forbidden district for Umbra), regardless of the record. */
    public static void place(ServerLevel regnum, SchoolSite site) {
        RealmBiomes.paint(regnum, site);
        data(regnum).painted.add(site.school().getSerializedName());
        SchoolSites.place(regnum, site);
        data(regnum).stocked.add(site.school().getSerializedName());
        ArenaSite.of(site.school()).ifPresent(arena -> ArenaService.place(regnum, arena));
        if (site.school() == SpellSchool.UMBRA) {
            ForbiddenDistrict.placeIsland(regnum);
        }
    }

    /** Whether a school has been placed. */
    public static boolean isPlaced(ServerLevel regnum, SpellSchool school) {
        return data(regnum).placed.contains(school.getSerializedName());
    }

    /** Marks a school as placed without placing it (for tests that build a site themselves). */
    public static void markPlaced(ServerLevel regnum, SpellSchool school) {
        HubData data = data(regnum);
        data.placed.add(school.getSerializedName());
        data.setDirty();
    }

    private static HubData data(ServerLevel regnum) {
        return regnum.getDataStorage().computeIfAbsent(HubData.FACTORY, FILE_ID);
    }

    private static final class HubData extends SavedData {
        // No vanilla data fixer fits this file (see PlayerDataStore).
        static final SavedData.Factory<HubData> FACTORY = new SavedData.Factory<>(HubData::new, HubData::load, (DataFixTypes) null);

        final Set<String> placed = new HashSet<>();
        // Schools whose surroundings have been given their realm's biome.
        final Set<String> painted = new HashSet<>();

        // Schools whose storage is in order.
        final Set<String> stocked = new HashSet<>();

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("hub_version", CURRENT_VERSION);
            ListTag list = new ListTag();
            placed.forEach(name -> list.add(StringTag.valueOf(name)));
            tag.put("placed", list);
            ListTag paintedList = new ListTag();
            painted.forEach(name -> paintedList.add(StringTag.valueOf(name)));
            tag.put("painted", paintedList);
            ListTag stockedList = new ListTag();
            stocked.forEach(name -> stockedList.add(StringTag.valueOf(name)));
            tag.put("stocked", stockedList);
            return tag;
        }

        static HubData load(CompoundTag tag, HolderLookup.Provider registries) {
            HubData data = new HubData();
            // Older saves (a hub, schools around it) have no list: their schools come again, apart.
            tag.getList("placed", 8).forEach(entry -> data.placed.add(entry.getAsString()));
            tag.getList("painted", 8).forEach(entry -> data.painted.add(entry.getAsString()));
            tag.getList("stocked", 8).forEach(entry -> data.stocked.add(entry.getAsString()));
            return data;
        }
    }
}
