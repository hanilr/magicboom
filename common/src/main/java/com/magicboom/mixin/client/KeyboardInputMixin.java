package com.magicboom.mixin.client;

import com.magicboom.spell.effect.ArcaneEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Perturbo ({@code confuse}): while the local player is confused, forward and back and left and
 * right swap places. Players move on their own client, so this is where the keys are turned
 * around; the server only gives the effect.
 */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {
    @Inject(method = "tick", at = @At("TAIL"))
    private void magicboom$reverseWhenConfused(boolean slowDown, float slowDownFactor, CallbackInfo info) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !ArcaneEffects.isConfused(minecraft.player)) {
            return;
        }
        forwardImpulse = -forwardImpulse;
        leftImpulse = -leftImpulse;
        boolean wasUp = up;
        up = down;
        down = wasUp;
        boolean wasLeft = left;
        left = right;
        right = wasLeft;
    }
}
