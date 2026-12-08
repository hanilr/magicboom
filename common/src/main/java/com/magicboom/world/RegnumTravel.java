package com.magicboom.world;

import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Where a Regnum portal takes a player ({@code docs/world.md} sections 3 and 13). A shrine portal
 * in the overworld leads every player who joined the Keeper to the hub's arrival point and
 * remembers the portal they used; the hub's return gate sends them back in front of that portal,
 * or to the world spawn when there is none. Other entities never pass. A player who falls into the
 * Regnum's void takes the same way back, with half their health.
 */
public final class RegnumTravel {
    /** Ticks a survival player stands in the portal before travelling; one second, like a nether portal's feel. */
    public static final int TRANSITION_TICKS = 20;

    /** Below this height a player in the Regnum has fallen through the ground (the ground reaches down to about y -10). */
    public static final int VOID_Y = com.magicboom.config.Balance.i("RegnumTravel.VOID_Y", -48);

    private RegnumTravel() {
    }

    /**
     * Watches for players falling into the Regnum's void, upgrades an older hub, and forgets
     * launch pad cooldowns when the server stops.
     */
    public static void init() {
        TickEvent.SERVER_POST.register(server -> {
            ServerLevel regnum = server.getLevel(RegnumHub.REGNUM);
            if (regnum == null) {
                return;
            }
            if (server.getTickCount() % 100 == 0) {
                RegnumHub.placeNear(regnum);
            }
            if (server.getTickCount() % 20 == 0) {
                RegnumHub.ambience(regnum);
            }
            for (ServerPlayer player : List.copyOf(regnum.players())) {
                if (player.isAlive() && voidReturnApplies(player.getY(), player.isCreative() || player.isSpectator())) {
                    returnFromVoid(regnum, player);
                }
            }
        });
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            com.magicboom.block.AscentPadBlock.clear();
        });
    }

    /**
     * Whether a player at this height in the Regnum is caught by the void: below {@link #VOID_Y},
     * unless they are in creative or spectator mode.
     */
    public static boolean voidReturnApplies(double y, boolean creativeOrSpectator) {
        return y < VOID_Y && !creativeOrSpectator;
    }

    /**
     * Sends a player who fell into the void back like the return gate does, with at most half
     * their health (owner decision, 2026-11-30) and no fall damage. Returns the trip taken.
     */
    public static DimensionTransition returnFromVoid(ServerLevel regnum, ServerPlayer player) {
        DimensionTransition trip = leave(regnum, player);
        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        if (player.changeDimension(trip) == null) {
            return trip;
        }
        player.resetFallDistance();
        player.setHealth(Math.min(player.getHealth(), player.getMaxHealth() / 2.0F));
        player.displayClientMessage(Component.translatable("message.magicboom.void.returned"), true);
        return trip;
    }

    /**
     * The trip from a portal block, or {@code null} for no trip. A player who has not joined the
     * Keeper is told so and nudged back out of the portal.
     */
    @Nullable
    public static DimensionTransition destination(ServerLevel level, Entity entity, BlockPos portalPos) {
        if (!(entity instanceof ServerPlayer player)) {
            return null;
        }
        if (level.dimension() == Level.OVERWORLD) {
            return toHub(level, player, portalPos);
        }
        if (level.dimension() == RegnumHub.REGNUM) {
            return leave(level, player);
        }
        return null;
    }

    private static DimensionTransition toHub(ServerLevel level, ServerPlayer player, BlockPos portalPos) {
        PlayerData data = PlayerDataStore.get(level, player.getUUID());
        if (!data.joinedKeeper()) {
            player.displayClientMessage(Component.translatable("message.magicboom.portal.not_joined"), true);
            nudgeOut(player, portalPos);
            return null;
        }
        ServerLevel regnum = level.getServer().getLevel(RegnumHub.REGNUM);
        if (regnum == null) {
            return null;
        }
        PlayerDataStore.setLastPortal(level, player.getUUID(), GlobalPos.of(level.dimension(), portalPos.immutable()));
        // One platform per portal, found by the frame's corner so every cell of the frame leads to it.
        BlockPos frameKey = PortalFrame.find(portalPos, pos -> RegnumPortals.cell(level, pos))
                .map(PortalFrame.Frame::bottomLeft).orElse(portalPos).immutable();
        BlockPos arrival = RegnumArrivals.arrive(regnum, GlobalPos.of(level.dimension(), frameKey), player);
        // Facing north, toward the return portal.
        return new DimensionTransition(regnum, Vec3.atBottomCenterOf(arrival), Vec3.ZERO, 180.0F, 0.0F,
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    /**
     * The trip back through the hub's return gate: in front of the last shrine portal the player
     * entered, or to the world spawn when there is none.
     */
    public static DimensionTransition leave(ServerLevel regnum, ServerPlayer player) {
        Optional<GlobalPos> last = PlayerDataStore.get(regnum, player.getUUID()).lastPortal();
        ServerLevel target = last.map(pos -> regnum.getServer().getLevel(pos.dimension())).orElse(null);
        if (last.isPresent() && target != null) {
            BlockPos exit = exitBeside(target, last.get().pos());
            return new DimensionTransition(target, Vec3.atBottomCenterOf(exit), Vec3.ZERO, player.getYRot(), 0.0F,
                    DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
        }
        ServerLevel overworld = regnum.getServer().overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        BlockPos ground = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn);
        return new DimensionTransition(overworld, Vec3.atBottomCenterOf(ground), Vec3.ZERO, player.getYRot(), 0.0F,
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    /**
     * A free two-block-high spot right beside the portal, on the shrine's side when that side is
     * free, so the player does not land back inside the portal. Falls back to the portal block.
     */
    static BlockPos exitBeside(ServerLevel level, BlockPos portalPos) {
        Optional<PortalFrame.Frame> frame = PortalFrame.find(portalPos, pos -> RegnumPortals.cell(level, pos));
        Direction.Axis axis = frame.map(PortalFrame.Frame::axis).orElse(Direction.Axis.X);
        BlockPos bottom = frame.map(found -> found.at(2, 1)).orElse(portalPos);
        Direction[] sides = axis == Direction.Axis.X
                ? new Direction[] {Direction.NORTH, Direction.SOUTH}
                : new Direction[] {Direction.WEST, Direction.EAST};
        Optional<ShrineRecord> shrine = frame.flatMap(found -> ShrineRegistry.get(level.getServer()).findByFrame(found));
        if (shrine.isPresent()) {
            BlockPos keeper = shrine.get().keeperPos();
            int toward = axis == Direction.Axis.X ? Integer.compare(keeper.getZ(), bottom.getZ()) : Integer.compare(keeper.getX(), bottom.getX());
            if (toward > 0) {
                sides = new Direction[] {sides[1], sides[0]};
            }
        }
        for (Direction side : sides) {
            BlockPos spot = bottom.relative(side);
            if (level.getBlockState(spot).getCollisionShape(level, spot).isEmpty()
                    && level.getBlockState(spot.above()).getCollisionShape(level, spot.above()).isEmpty()) {
                return spot;
            }
        }
        return bottom;
    }

    private static void nudgeOut(ServerPlayer player, BlockPos portalPos) {
        Vec3 away = player.position().subtract(Vec3.atCenterOf(portalPos)).multiply(1.0, 0.0, 1.0);
        if (away.lengthSqr() < 1.0E-4) {
            away = player.getLookAngle().reverse().multiply(1.0, 0.0, 1.0);
        }
        Vec3 push = away.normalize().scale(0.6).add(0.0, 0.2, 0.0);
        player.setDeltaMovement(push);
        player.hurtMarked = true;
    }
}
