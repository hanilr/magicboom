package com.magicboom.mixin;

import com.magicboom.entity.MagicGolem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A jack o'lantern set on the crying obsidian shape wakes a magic golem ({@link MagicGolem}). */
@Mixin(CarvedPumpkinBlock.class)
public abstract class CarvedPumpkinMixin {
    @Inject(method = "onPlace", at = @At("TAIL"))
    private void magicboom$magicGolem(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved, CallbackInfo info) {
        if (!level.isClientSide() && state.is(Blocks.JACK_O_LANTERN) && !old.is(state.getBlock())) {
            MagicGolem.tryBuild(level, pos);
        }
    }
}
