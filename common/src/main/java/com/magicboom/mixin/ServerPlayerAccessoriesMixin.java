package com.magicboom.mixin;

import com.magicboom.item.Accessories;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Carries the accessory slots over to the new player body, whenever the inventory goes too. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerAccessoriesMixin {
    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void magicboom$keep(ServerPlayer old, boolean alive, CallbackInfo callback) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        Accessories.copyPocket(old, player);
        if (alive || old.isSpectator() || player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            Accessories.copy(old, player);
        }
    }
}
