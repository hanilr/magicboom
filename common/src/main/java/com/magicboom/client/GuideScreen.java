package com.magicboom.client;

import com.magicboom.network.GuidePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * The guide book screen: chapters and then every spell on the left, the chosen page on the right.
 * Both sides scroll with the mouse wheel. The game keeps running behind it.
 */
public final class GuideScreen extends Screen {
    /** The text chapters, in reading order; each has a title and a body in the language file. */
    public static final List<String> CHAPTERS = List.of("start", "mana", "voice", "books", "wands", "schools", "crystals", "runes", "rituals", "servants", "forbidden");

    private static final int PANEL_WIDTH = 380;
    private static final int PANEL_HEIGHT = 220;
    private static final int LIST_WIDTH = 124;
    private static final int ROW = 13;
    private static final int PADDING = 8;
    private static final int LINE = 10;

    private final List<GuidePayload.Entry> spells;
    private int chosen;
    private int listScroll;
    private int textScroll;

    public GuideScreen(List<GuidePayload.Entry> spells) {
        super(Component.translatable("item.magicboom.guide_book"));
        this.spells = spells;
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
        return (PANEL_HEIGHT - PADDING * 2) / ROW;
    }

    private int count() {
        return CHAPTERS.size() + spells.size();
    }

    private String title(int index) {
        if (index < CHAPTERS.size()) {
            return I18n.get("guide.magicboom." + CHAPTERS.get(index) + ".title");
        }
        GuidePayload.Entry entry = spells.get(index - CHAPTERS.size());
        return entry.incantation().isEmpty() ? entry.spell().getPath() : entry.incantation();
    }

    private List<FormattedCharSequence> page() {
        List<Component> parts = new ArrayList<>();
        if (chosen < CHAPTERS.size()) {
            parts.add(Component.translatable("guide.magicboom." + CHAPTERS.get(chosen) + ".text"));
        } else {
            GuidePayload.Entry entry = spells.get(chosen - CHAPTERS.size());
            parts.add(Component.translatable(entry.spell().toLanguageKey("spell", "desc")));
            parts.add(Component.empty());
            if (!entry.school().isEmpty()) {
                parts.add(Component.translatable("guide.magicboom.spell.school",
                        Component.translatable("school.magicboom." + entry.school())));
            }
            parts.add(Component.translatable("guide.magicboom.spell.mana", entry.manaCost()));
            parts.add(Component.translatable("guide.magicboom.spell.cooldown", entry.cooldownTicks() / 20));
            parts.add(entry.incantation().isEmpty()
                    ? Component.translatable("guide.magicboom.spell.silent")
                    : Component.translatable("guide.magicboom.spell.say", entry.incantation()));
            if (entry.forbidden()) {
                parts.add(Component.translatable("guide.magicboom.spell.forbidden"));
            }
        }
        List<FormattedCharSequence> lines = new ArrayList<>();
        int wrap = PANEL_WIDTH - LIST_WIDTH - PADDING * 3;
        for (Component part : parts) {
            if (part.getString().isEmpty()) {
                lines.add(FormattedCharSequence.EMPTY);
            } else {
                lines.addAll(font.split((FormattedText) part, wrap));
            }
        }
        return lines;
    }

    private int textRows() {
        return (PANEL_HEIGHT - PADDING * 2 - LINE * 2) / LINE;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        GuiStyle.panel(graphics, left(), top(), PANEL_WIDTH, PANEL_HEIGHT, GuiStyle.PANEL, GuiStyle.BORDER);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        for (int row = 0; row < rows() && listScroll + row < count(); row++) {
            int index = listScroll + row;
            int y = top() + PADDING + row * ROW;
            if (index == chosen) {
                graphics.fill(left() + 4, y - 2, left() + LIST_WIDTH, y + ROW - 2, GuiStyle.SELECTED);
            }
            graphics.drawString(font, font.plainSubstrByWidth(title(index), LIST_WIDTH - PADDING * 2), left() + PADDING, y,
                    index < CHAPTERS.size() ? GuiStyle.GOLD : GuiStyle.TEXT, false);
        }
        int x = left() + LIST_WIDTH + PADDING;
        graphics.drawString(font, title(chosen), x, top() + PADDING, GuiStyle.GOLD, false);
        List<FormattedCharSequence> lines = page();
        for (int row = 0; row < textRows() && textScroll + row < lines.size(); row++) {
            graphics.drawString(font, lines.get(textScroll + row), x, top() + PADDING + LINE * 2 + row * LINE, GuiStyle.TEXT, false);
        }
        if (textScroll + textRows() < lines.size()) {
            graphics.drawString(font, "\u25BC", left() + PANEL_WIDTH - PADDING * 2, top() + PANEL_HEIGHT - PADDING - 8, GuiStyle.DIM, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int row = (int) (mouseY - top() - PADDING + 2) / ROW;
        if (mouseX >= left() && mouseX < left() + LIST_WIDTH && mouseY >= top() + PADDING - 2 && row < rows()
                && listScroll + row < count()) {
            chosen = listScroll + row;
            textScroll = 0;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = (int) -Math.signum(scrollY);
        if (mouseX < left() + LIST_WIDTH) {
            listScroll = Mth.clamp(listScroll + step * 3, 0, Math.max(0, count() - rows()));
        } else {
            textScroll = Mth.clamp(textScroll + step, 0, Math.max(0, page().size() - textRows()));
        }
        return true;
    }
}
