package com.magicboom.fabric;

import com.magicboom.world.BlockPermissions;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Fabric's side of {@link BlockPermissions}. Claim mods on Fabric guard both using and placing
 * blocks through {@link UseBlockCallback}, so a spell asks that event as if the player had
 * right-clicked the block; only an explicit FAIL refuses. Fabric has no separate place event.
 * Breaking asks {@link PlayerBlockBreakEvents#BEFORE}, which is where claim mods refuse it.
 */
final class FabricBlockPermissions implements BlockPermissions.Hooks {
    @Override
    public boolean mayUse(ServerPlayer player, BlockHitResult hit) {
        return UseBlockCallback.EVENT.invoker().interact(player, player.level(), InteractionHand.MAIN_HAND, hit) != InteractionResult.FAIL;
    }

    @Override
    public boolean place(ServerPlayer player, BlockPos pos, Direction face, Runnable place) {
        place.run();
        return true;
    }

    @Override
    public boolean mayBreak(ServerPlayer player, BlockPos pos) {
        return PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(player.level(), player, pos,
                player.level().getBlockState(pos), player.level().getBlockEntity(pos));
    }
}
