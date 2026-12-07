package com.magicboom.client;

import com.magicboom.menu.WandRepairMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * The wand repair table screen: {@code [ wand ] + [ planks ] => [ out ]} above the inventory
 * ({@code docs/systems.md} section 2). Drawn with flat placeholder fills until real art exists.
 */
public final class WandRepairScreen extends AbstractContainerScreen<WandRepairMenu> {
    public WandRepairScreen(WandRepairMenu menu, Inventory inventory, Component title) {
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
        graphics.drawString(font, "+", leftPos + menu.slots.get(0).x + 23, textY, TableBackground.SYMBOL, false);
        graphics.drawString(font, "=>", leftPos + menu.slots.get(1).x + 28, textY, TableBackground.SYMBOL, false);
    }

    @Override
    protected void renderLabels(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, GuiStyle.GOLD, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, GuiStyle.DIM, false);
    }
}
