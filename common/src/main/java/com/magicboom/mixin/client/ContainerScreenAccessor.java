package com.magicboom.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
    @Accessor("leftPos")
    int magicboom$leftPos();

    @Accessor("topPos")
    int magicboom$topPos();

    @Accessor("imageWidth")
    int magicboom$imageWidth();
}
