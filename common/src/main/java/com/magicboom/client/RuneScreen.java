package com.magicboom.client;

import com.magicboom.item.ModItems;
import com.magicboom.network.ApplyRunePayload;
import com.magicboom.network.RuneTablePayload;
import com.magicboom.rune.Rune;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** The rune table screen: learned spells on the left, the runes you carry on the right. */
public final class RuneScreen extends Screen {
    private static final int PANEL_WIDTH = 320;
    private static final int PANEL_HEIGHT = 200;
    private static final int LIST_WIDTH = 150;
    private static final int ROW = 13;
    private static final int PADDING = 8;
    private static final int RUNE_ROW = 34;

    private final RuneTablePayload data;
    private int chosen;
    private int scroll;

    public RuneScreen(RuneTablePayload data, RuneScreen previous) {
        super(Component.translatable("block.magicboom.rune_table"));
        this.data = data;
        if (previous != null) {
            chosen = Math.min(previous.chosen, Math.max(0, data.spells().size() - 1));
            scroll = previous.scroll;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int left() {
        return (width - PANEL_WIDTH) / 2;
    }

    private int top() {
        return (height - PANEL_HEIGHT) / 2;
    }

    private int rows() {
        return (PANEL_HEIGHT - PADDING * 3 - 10) / ROW;
    }

    private int carried(Rune rune) {
        return minecraft.player.getInventory().countItem(ModItems.RUNES.get(rune.ordinal()).get());
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        GuiStyle.panel(graphics, left(), top(), PANEL_WIDTH, PANEL_HEIGHT, GuiStyle.PANEL, GuiStyle.BORDER);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(font, title, left() + PADDING, top() + PADDING, GuiStyle.GOLD, false);
        if (data.spells().isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.magicboom.runes.none"), left() + PADDING, top() + 30, GuiStyle.DIM, false);
            return;
        }
        for (int row = 0; row < rows() && scroll + row < data.spells().size(); row++) {
            RuneTablePayload.Entry entry = data.spells().get(scroll + row);
            int y = top() + PADDING * 2 + 10 + row * ROW;
            if (scroll + row == chosen) {
                graphics.fill(left() + 4, y - 2, left() + LIST_WIDTH, y + ROW - 2, GuiStyle.SELECTED);
            }
            graphics.drawString(font, entry.name(), left() + PADDING, y, entry.rune() < 0 ? GuiStyle.TEXT : GuiStyle.LEARNED, false);
        }
        int x = left() + LIST_WIDTH + PADDING;
        for (Rune rune : Rune.values()) {
            int y = top() + PADDING * 2 + 10 + rune.ordinal() * RUNE_ROW;
            boolean set = data.spells().get(chosen).rune() == rune.ordinal();
            int count = carried(rune);
            graphics.fill(x - 4, y - 4, left() + PANEL_WIDTH - PADDING, y + RUNE_ROW - 6, set ? GuiStyle.SELECTED : GuiStyle.CARD);
            graphics.renderItem(new ItemStack(ModItems.RUNES.get(rune.ordinal()).get()), x, y + 4);
            graphics.drawString(font, Component.translatable("item.magicboom.rune_" + rune.getSerializedName()), x + 22, y,
                    set || count > 0 ? GuiStyle.TEXT : GuiStyle.DIM, false);
            graphics.drawString(font, set ? Component.translatable("screen.magicboom.runes.set")
                    : Component.translatable("screen.magicboom.runes.carried", count), x + 22, y + 12, GuiStyle.DIM, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double listY = mouseY - top() - PADDING * 2 - 8;
        if (mouseX >= left() && mouseX < left() + LIST_WIDTH && listY >= 0) {
            int index = scroll + (int) (listY / ROW);
            if (index < data.spells().size() && index < scroll + rows()) {
                chosen = index;
                return true;
            }
        }
        double runeY = mouseY - top() - PADDING * 2 - 6;
        if (!data.spells().isEmpty() && mouseX >= left() + LIST_WIDTH && mouseX < left() + PANEL_WIDTH && runeY >= 0) {
            int rune = (int) (runeY / RUNE_ROW);
            if (rune < Rune.values().length) {
                NetworkManager.sendToServer(new ApplyRunePayload(data.table(), data.spells().get(chosen).spell(), rune));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY) * 3, 0, Math.max(0, data.spells().size() - rows()));
        return true;
    }
}
