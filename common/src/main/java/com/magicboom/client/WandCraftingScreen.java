package com.magicboom.client;

import com.magicboom.menu.WandCraftingMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * The wand crafting table screen: {@code [ 1 ] + [ 2 ] + [ 3 ] => [ out ]} above the inventory
 * ({@code docs/systems.md} section 1). Drawn with flat placeholder fills until real art exists.
 */
public final class WandCraftingScreen extends AbstractContainerScreen<WandCraftingMenu> {
    public WandCraftingScreen(WandCraftingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        TableBackground.draw(graphics, leftPos, topPos, imageWidth, imageHeight, menu.slots);
        int textY = topPos + 39;
        for (int input = 0; input < 2; input++) {
            Slot slot = menu.slots.get(input);
            graphics.drawString(font, "+", leftPos + slot.x + 23, textY, TableBackground.SYMBOL, false);
        }
        graphics.drawString(font, "=>", leftPos + menu.slots.get(2).x + 26, textY, TableBackground.SYMBOL, false);
    }

    @Override
    protected void renderLabels(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, GuiStyle.GOLD, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, GuiStyle.DIM, false);
    }
}
