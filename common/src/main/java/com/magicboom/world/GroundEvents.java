package com.magicboom.world;

import com.magicboom.entity.ModEntities;
import com.magicboom.item.ModItems;
import com.magicboom.npc.WizardRole;
import com.magicboom.npc.WizardVillagerEntity;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * What happens on the Regnum's ground besides the weather of its biomes ({@code docs/world.md}
 * section 4.3): creatures sometimes drop dread essence; now and then a **dread tide** rises and
 * more of them come for every player on the ground; and a **wandering wizard** sets up camp for a
 * while. All of it is in memory only, so a restart simply starts the timers again.
 */
public final class GroundEvents {
    /** Players below this height in the Regnum are on its ground. */
    public static final int GROUND_Y = 66;
    /** Chance that a creature of the ground drops essence. */
    public static final float ESSENCE_CHANCE = com.magicboom.config.Balance.f("GroundEvents.ESSENCE_CHANCE", 0.3F);
    /** A tide lasts 90 seconds; one comes every 20 to 40 minutes. */
    public static final int TIDE_TICKS = 90 * 20;
    private static final int TIDE_MIN_WAIT = 20 * 60 * 20;
    private static final int TIDE_MAX_WAIT = 40 * 60 * 20;
    /** A wanderer stays five minutes; one comes every 8 to 16 minutes (if anyone is on the ground). */
    public static final int WANDERER_TICKS = 5 * 60 * 20;
    private static final int WANDERER_MIN_WAIT = 8 * 60 * 20;
    private static final int WANDERER_MAX_WAIT = 16 * 60 * 20;

    private static final List<Supplier<? extends EntityType<? extends Monster>>> TIDE_MOBS = List.of(
            ModEntities.SHADE, ModEntities.CINDER_HOUND, ModEntities.ROOT_CRAWLER, ModEntities.THORN_BEAST,
            ModEntities.GRAVE_WISP, ModEntities.RUNE_CONSTRUCT);

    private static final ServerBossEvent TIDE_BAR = new ServerBossEvent(Component.translatable("event.magicboom.dread_tide"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    private static long nextTide;
    private static long tideEnds;
    private static long nextWanderer;
    private static boolean forceTide;
    private static boolean forceWanderer;

    private GroundEvents() {
    }

    /** Whether a creature of this kind dying here drops essence: the mod's own monsters, on the ground. */
    public static boolean dropsEssence(boolean modMonster, boolean inRegnum, double y) {
        return modMonster && inRegnum && y < GROUND_Y;
    }

    /** For {@code /magicboom world tide}: the next check starts a tide for players on the ground. */
    public static void forceTide() {
        forceTide = true;
    }

    /** For {@code /magicboom world wanderer}: the next check sets up a wandering wizard. */
    public static void forceWanderer() {
        forceWanderer = true;
    }

    public static void init() {
        EntityEvent.LIVING_DEATH.register((entity, source) -> {
            if (entity instanceof Monster && !entity.level().isClientSide()
                    && dropsEssence("magicboom".equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace()),
                    entity.level().dimension() == RegnumHub.REGNUM, entity.getY())
                    && entity.getRandom().nextFloat() < ESSENCE_CHANCE) {
                entity.spawnAtLocation(new ItemStack(ModItems.DREAD_ESSENCE.get()));
            }
            return EventResult.pass();
        });
        TickEvent.SERVER_POST.register(GroundEvents::tick);
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            TIDE_BAR.removeAllPlayers();
            nextTide = 0;
            tideEnds = 0;
            nextWanderer = 0;
        });
    }

    private static void tick(MinecraftServer server) {
        ServerLevel regnum = server.getLevel(RegnumHub.REGNUM);
        if (regnum == null || server.getTickCount() % 20 != 0) {
            return;
        }
        long now = regnum.getGameTime();
        List<ServerPlayer> below = regnum.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.getY() < GROUND_Y).toList();
        RandomSource random = regnum.getRandom();
        if (nextTide == 0) {
            nextTide = now + TIDE_MIN_WAIT + random.nextInt(TIDE_MAX_WAIT - TIDE_MIN_WAIT);
            nextWanderer = now + WANDERER_MIN_WAIT + random.nextInt(WANDERER_MAX_WAIT - WANDERER_MIN_WAIT);
        }
        if (below.isEmpty()) {
            TIDE_BAR.removeAllPlayers();
            return;
        }
        if (tideEnds > now) {
            below.forEach(TIDE_BAR::addPlayer);
            TIDE_BAR.setProgress((tideEnds - now) / (float) TIDE_TICKS);
            if ((tideEnds - now) % 100 < 20) {
                for (ServerPlayer player : below) {
                    summonNear(regnum, player, random);
                }
            }
        } else {
            TIDE_BAR.removeAllPlayers();
            if (now >= nextTide || forceTide) {
                forceTide = false;
                tideEnds = now + TIDE_TICKS;
                nextTide = tideEnds + TIDE_MIN_WAIT + random.nextInt(TIDE_MAX_WAIT - TIDE_MIN_WAIT);
                below.forEach(p -> {
                    p.displayClientMessage(Component.translatable("event.magicboom.dread_tide.rises"), true);
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.WARDEN_NEARBY_CLOSER, net.minecraft.sounds.SoundSource.AMBIENT, 1.0F, 0.6F);
                });
            }
        }
        if (now >= nextWanderer || forceWanderer) {
            forceWanderer = false;
            nextWanderer = now + WANDERER_MIN_WAIT + random.nextInt(WANDERER_MAX_WAIT - WANDERER_MIN_WAIT);
            ServerPlayer host = below.get(random.nextInt(below.size()));
            BlockPos spot = findFloor(regnum, host.blockPosition().offset(random.nextInt(11) + 12, 0, random.nextInt(11) + 12));
            if (spot != null) {
                WizardVillagerEntity wizard = ModEntities.WIZARD_VILLAGER.get().create(regnum);
                if (wizard != null) {
                    wizard.setRole(WizardRole.WANDERER);
                    wizard.setLifetime(WANDERER_TICKS);
                    wizard.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                    regnum.addFreshEntity(wizard);
                    host.displayClientMessage(Component.translatable("event.magicboom.wanderer"), false);
                    host.playNotifySound(net.minecraft.sounds.SoundEvents.WANDERING_TRADER_REAPPEARED, net.minecraft.sounds.SoundSource.NEUTRAL, 1.0F, 0.8F);
                }
            }
        }
    }

    /** Brings one creature of the tide near a player, 14 to 26 blocks off, on a floor. */
    private static void summonNear(ServerLevel level, ServerPlayer player, RandomSource random) {
        if (level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(40.0), mob -> mob instanceof Monster).size() >= 10) {
            return;
        }
        double angle = random.nextDouble() * Math.PI * 2.0;
        double distance = 14 + random.nextInt(13);
        BlockPos spot = findFloor(level, BlockPos.containing(player.getX() + Math.cos(angle) * distance, player.getY(), player.getZ() + Math.sin(angle) * distance));
        if (spot != null) {
            TIDE_MOBS.get(random.nextInt(TIDE_MOBS.size())).get().spawn(level, spot, MobSpawnType.EVENT);
        }
    }

    /** A spot with a solid block under it and two free blocks over it, within 8 blocks up or down of the given one. */
    static BlockPos findFloor(ServerLevel level, BlockPos near) {
        for (int dy = 8; dy >= -8; dy--) {
            BlockPos pos = near.offset(0, dy, 0);
            if (level.isLoaded(pos) && level.getBlockState(pos.below()).isSolid() && level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir()) {
                return pos;
            }
        }
        return null;
    }
}
