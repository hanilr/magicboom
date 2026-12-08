package com.magicboom.mixin;

import com.magicboom.config.Balance;
import com.magicboom.world.RegnumHub;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sleep in the Regnum is deep: it takes three times as long as at home, and is spent dreaming. */
@Mixin(Player.class)
public abstract class RegnumSleepMixin {
    @Unique
    private static final int magicboom$DREAM_TICKS = Balance.i("Regnum.SLEEP_TICKS", 300);
    // Vanilla's own sleep counter stops at 100, so the dream is counted here.
    @Unique
    private int magicboom$asleep;

    @Inject(method = "tick", at = @At("TAIL"))
    private void magicboom$count(CallbackInfo callback) {
        magicboom$asleep = ((Player) (Object) this).isSleeping() ? magicboom$asleep + 1 : 0;
    }

    @Inject(method = "isSleepingLongEnough", at = @At("HEAD"), cancellable = true)
    private void magicboom$longer(CallbackInfoReturnable<Boolean> result) {
        Player player = (Player) (Object) this;
        if (player.level().dimension().equals(RegnumHub.REGNUM)) {
            result.setReturnValue(player.isSleeping() && magicboom$asleep >= magicboom$DREAM_TICKS);
        }
    }
}
