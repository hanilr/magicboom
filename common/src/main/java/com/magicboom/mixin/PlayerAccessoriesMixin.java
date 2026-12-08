package com.magicboom.mixin;

import com.magicboom.item.Accessories;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives every player the accessory slots: held, saved with the player and dropped on death. */
@Mixin(Player.class)
public abstract class PlayerAccessoriesMixin implements Accessories.Holder {
    @Unique
    private final SimpleContainer magicboom$slots = new SimpleContainer(Accessories.SIZE);

    @Unique
    private net.minecraft.nbt.ListTag magicboom$pocketItems = new net.minecraft.nbt.ListTag();

    @Override
    public net.minecraft.nbt.ListTag magicboom$pocket() {
        return magicboom$pocketItems;
    }

    @Override
    public void magicboom$pocket(net.minecraft.nbt.ListTag items) {
        magicboom$pocketItems = items;
    }

    @Override
    public SimpleContainer magicboom$accessories() {
        return magicboom$slots;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void magicboom$save(CompoundTag tag, CallbackInfo callback) {
        Accessories.save((Player) (Object) this, tag);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void magicboom$load(CompoundTag tag, CallbackInfo callback) {
        Accessories.load((Player) (Object) this, tag);
    }

    @Inject(method = "dropEquipment", at = @At("TAIL"))
    private void magicboom$drop(CallbackInfo callback) {
        Player player = (Player) (Object) this;
        if (!player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            Accessories.drop(player);
        }
    }
}
