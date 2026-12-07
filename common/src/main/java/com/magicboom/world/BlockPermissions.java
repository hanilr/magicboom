package com.magicboom.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Whether a spell may use or change a block for a player. Vanilla rules come first (adventure mode,
 * spawn protection); then each loader asks its own block events, which is where land-claim mods
 * refuse access ({@code docs/balance.md} section 6). Spells that touch blocks go through here.
 */
public final class BlockPermissions {
    /**
     * The loader's side of the check. Each loader entry point installs its own.
     */
    public interface Hooks {
        /**
         * Whether the loader's "use block" event lets the player use the block that was hit.
         */
        boolean mayUse(ServerPlayer player, BlockHitResult hit);

        /**
         * Runs {@code place}, then asks the loader's "place block" event. When the event refuses,
         * the placement is undone and the result is false.
         */
        boolean place(ServerPlayer player, BlockPos pos, Direction face, Runnable place);

        /**
         * Whether the loader's "break block" event lets the player break the block at {@code pos}.
         */
        boolean mayBreak(ServerPlayer player, BlockPos pos);
    }

    // Used until a loader installs its hooks, and on a loader without such events: vanilla only.
    private static final Hooks VANILLA_ONLY = new Hooks() {
        @Override
        public boolean mayUse(ServerPlayer player, BlockHitResult hit) {
            return true;
        }

        @Override
        public boolean place(ServerPlayer player, BlockPos pos, Direction face, Runnable place) {
            place.run();
            return true;
        }

        @Override
        public boolean mayBreak(ServerPlayer player, BlockPos pos) {
            return true;
        }
    };

    private static Hooks hooks = VANILLA_ONLY;

    private BlockPermissions() {
    }

    public static void install(Hooks loaderHooks) {
        hooks = loaderHooks;
    }

    /**
     * Whether the player may use (open, toggle) the block that was hit.
     */
    public static boolean mayUse(ServerPlayer player, BlockHitResult hit) {
        return player.mayBuild() && player.serverLevel().mayInteract(player, hit.getBlockPos()) && hooks.mayUse(player, hit);
    }

    /**
     * Places a block for the player if allowed: the player may use the block that was hit and may
     * build at {@code pos}, and the loader's place event does not refuse it. Returns whether the
     * block was placed and kept.
     */
    public static boolean place(ServerPlayer player, BlockHitResult hit, BlockPos pos, Runnable place) {
        if (!mayUse(player, hit) || !player.serverLevel().mayInteract(player, pos)) {
            return false;
        }
        return hooks.place(player, pos, hit.getDirection(), place);
    }

    /**
     * Whether the player may break the block at {@code pos}: the player may build, the level allows
     * interaction there, and the loader's break event does not refuse it.
     */
    public static boolean mayBreak(ServerPlayer player, BlockPos pos) {
        return player.mayBuild() && player.serverLevel().mayInteract(player, pos)
                && (player.isCreative() || !LairChests.guarded(player.serverLevel(), pos)) && hooks.mayBreak(player, pos);
    }
}
