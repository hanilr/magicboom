package com.magicboom.mixin;

import com.magicboom.world.RegnumHub;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A night slept through in the Regnum ends the night at home too: the Regnum has no clock of its own. */
@Mixin(ServerLevel.class)
public abstract class RegnumWakeMixin {
    @Inject(method = "wakeUpAllPlayers", at = @At("HEAD"))
    private void magicboom$morning(CallbackInfo callback) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (level.dimension().equals(RegnumHub.REGNUM) && level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
            ServerLevel home = level.getServer().overworld();
            long next = home.getDayTime() + 24000L;
            home.setDayTime(next - next % 24000L);
        }
    }
}
