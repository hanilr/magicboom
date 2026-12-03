package com.magicboom.neoforge;

import com.magicboom.world.BlockPermissions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * NeoForge's side of {@link BlockPermissions}: a spell asks the same events a right-click and a block
 * placement post, which is where claim mods refuse access. A refused placement is rolled back from
 * the snapshot taken before it. Breaking asks {@link BlockEvent.BreakEvent}, the event claims cancel.
 */
final class NeoForgeBlockPermissions implements BlockPermissions.Hooks {
    @Override
    public boolean mayUse(ServerPlayer player, BlockHitResult hit) {
        return !NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, hit.getBlockPos(), hit))
                .isCanceled();
    }

    @Override
    public boolean place(ServerPlayer player, BlockPos pos, Direction face, Runnable place) {
        BlockSnapshot before = BlockSnapshot.create(player.level().dimension(), player.level(), pos);
        place.run();
        if (EventHooks.onBlockPlace(player, before, face)) {
            before.restore();
            return false;
        }
        return true;
    }

    @Override
    public boolean mayBreak(ServerPlayer player, BlockPos pos) {
        return !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(player.level(), pos,
                player.level().getBlockState(pos), player)).isCanceled();
    }
}
