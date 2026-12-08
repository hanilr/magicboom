package com.magicboom.client;

import com.magicboom.network.OpenAccessoriesPayload;
import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The small button on the survival inventory that opens the accessory slots. */
public final class AccessoryButton {
    private AccessoryButton() {
    }

    public static void init() {
        ClientGuiEvent.INIT_POST.register((screen, access) -> {
            if (screen instanceof InventoryScreen inventory) {
                access.addRenderableWidget(new Corner(inventory));
            }
        });
    }

    private static final class Corner extends Button {
        private final InventoryScreen screen;

        Corner(InventoryScreen screen) {
            super(0, 0, 18, 18, Component.empty(), button -> NetworkManager.sendToServer(new OpenAccessoriesPayload()), DEFAULT_NARRATION);
            this.screen = screen;
            setTooltip(Tooltip.create(Component.translatable("container.magicboom.accessories")));
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            // Above the panel's top right corner, outside everything vanilla and other mods draw inside it.
            // Placed every frame: the recipe book moves the panel without opening the screen again.
            com.magicboom.mixin.client.ContainerScreenAccessor panel = (com.magicboom.mixin.client.ContainerScreenAccessor) screen;
            setPosition(panel.magicboom$leftPos() + panel.magicboom$imageWidth() - 18, panel.magicboom$topPos() - 19);
            super.renderWidget(graphics, mouseX, mouseY, partialTick);
            graphics.renderItem(new ItemStack(com.magicboom.item.SchoolItems.ARTIFACT_ARCANUM.get()), getX() + 1, getY() + 1);
        }
    }
}
