package com.magicboom.client;

import com.magicboom.book.Tuning;
import com.magicboom.item.ModDataComponents;
import com.magicboom.item.SpellBookItem;
import com.magicboom.network.BookDataSyncPayload;
import com.magicboom.network.SelectBookSpellPayload;
import com.magicboom.network.TuneBookSpellPayload;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;

/**
 * The spell book screen ({@code docs/books.md} section 3): the book's spells on the left, the
 * selected spell's description, mana cost, cooldown, and cast level on the right. Clicking a row
 * selects that spell; the server checks the choice. The game keeps running behind it.
 */
public final class BookScreen extends Screen {
    private static final int PANEL_WIDTH = 340;
    private static final int LIST_WIDTH = 136;
    // The panel height and row sizes come from BookListLayout, which grows the panel with the list.
    private static final int ROW_HEIGHT = BookListLayout.ROW_HEIGHT;
    private static final int PADDING = BookListLayout.PADDING;
    // Room on the right of a row for the learned mark.
    private static final int MARK_WIDTH = 12;

    private final InteractionHand hand;
    private ResourceLocation selected;
    // Index of the first list row on screen; the list scrolls when the book holds more spells than fit.
    private int scroll;
    // The sliders on screen belong to this spell; they are rebuilt when another one is shown.
    private ResourceLocation slidersFor;
    private Tuning tuning = Tuning.FULL;

    public BookScreen(InteractionHand hand, Component title) {
        super(title);
        this.hand = hand;
    }

    /**
     * The spell book in the hand the screen was opened from, if it is still there.
     */
    private Optional<SpellBookItem> heldBook() {
        ItemStack stack = Minecraft.getInstance().player == null ? ItemStack.EMPTY : Minecraft.getInstance().player.getItemInHand(hand);
        if (!(stack.getItem() instanceof SpellBookItem item)) {
            return Optional.empty();
        }
        // Read every time, so the screen shows what the server accepted.
        selected = stack.get(ModDataComponents.SELECTED_SPELL.get());
        return Optional.of(item);
    }

    /**
     * What the server said the held book shows. Empty when the book left the hand, or when no data
     * arrived for it (its JSON failed to load, or the sync is still on its way).
     */
    private Optional<BookDataSyncPayload.Book> book() {
        return heldBook().flatMap(item -> ClientBookData.book(item.bookId()));
    }

    private List<BookDataSyncPayload.Entry> entries() {
        return book().map(BookDataSyncPayload.Book::entries).orElse(List.of());
    }

    /**
     * The entry shown on the right: the selected one if the book still has it, else the first,
     * matching what the book would cast.
     */
    private Optional<BookDataSyncPayload.Entry> shown() {
        List<BookDataSyncPayload.Entry> entries = entries();
        return entries.stream().filter(entry -> entry.spell().equals(selected)).findFirst()
                .or(() -> entries.stream().findFirst());
    }

    private int left() {
        return (width - PANEL_WIDTH) / 2;
    }

    private int panelHeight() {
        return BookListLayout.panelHeight(entries().size(), height);
    }

    private int top() {
        return (height - panelHeight()) / 2;
    }

    private int visibleRows() {
        return BookListLayout.visibleRows(panelHeight());
    }

    private int detailX() {
        return left() + PADDING * 2 + LIST_WIDTH + 4;
    }

    private void syncSliders() {
        Optional<BookDataSyncPayload.Entry> shown = shown();
        Optional<BookDataSyncPayload.Book> book = book().filter(found -> found.tier() >= Tuning.MIN_TIER);
        ResourceLocation wanted = book.isPresent() ? shown.map(BookDataSyncPayload.Entry::spell).orElse(null) : null;
        if (java.util.Objects.equals(wanted, slidersFor)) {
            return;
        }
        slidersFor = wanted;
        clearWidgets();
        tuning = Tuning.FULL;
        if (wanted == null) {
            return;
        }
        BookDataSyncPayload.Entry entry = shown.orElseThrow();
        double power = book.get().power(entry.castLevel());
        tuning = Minecraft.getInstance().player.getItemInHand(hand)
                .getOrDefault(ModDataComponents.BOOK_TUNING.get(), java.util.Map.<ResourceLocation, Tuning>of())
                .getOrDefault(wanted, Tuning.FULL).limit(entry.knobs(), power);
        int y = top() + panelHeight() - PADDING - 17 * Integer.bitCount(entry.knobs());
        for (int knob : new int[] {Tuning.POWER, Tuning.RANGE, Tuning.DURATION}) {
            if ((entry.knobs() & knob) == 0) {
                continue;
            }
            String name = knob == Tuning.POWER ? "power" : knob == Tuning.RANGE ? "range" : "duration";
            int value = knob == Tuning.POWER ? tuning.power() : knob == Tuning.RANGE ? tuning.range() : tuning.duration();
            int min = knob == Tuning.POWER ? Tuning.powerFloor(power) : Tuning.MIN_PERCENT;
            addRenderableWidget(new TuningSlider(detailX(), y, detailWidth(), "screen.magicboom.book.tune." + name, min, value, percent -> {
                tuning = new Tuning(knob == Tuning.POWER ? percent : tuning.power(), knob == Tuning.RANGE ? percent : tuning.range(),
                        knob == Tuning.DURATION ? percent : tuning.duration());
                NetworkManager.sendToServer(new TuneBookSpellPayload(hand, wanted, tuning));
            }));
            y += 17;
        }
    }

    private int detailWidth() {
        return PANEL_WIDTH - LIST_WIDTH - PADDING * 3 - 4;
    }

    @Override
    protected void init() {
        slidersFor = null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        syncSliders();
        super.render(graphics, mouseX, mouseY, partialTick);
        // The book left the hand (dropped, swapped): nothing left to show. A book without data
        // stays open and shows the empty message below.
        if (heldBook().isEmpty()) {
            onClose();
            return;
        }
        int left = left();
        int top = top();
        GuiStyle.panel(graphics, left, top, PANEL_WIDTH, panelHeight(), GuiStyle.PANEL, GuiStyle.BORDER);
        graphics.drawString(font, getTitle(), left + PADDING, top + PADDING, GuiStyle.GOLD);

        List<BookDataSyncPayload.Entry> entries = entries();
        if (entries.isEmpty()) {
            graphics.drawWordWrap(font, Component.translatable("screen.magicboom.book.empty"), left + PADDING,
                    top + PADDING + BookListLayout.HEADER_HEIGHT, PANEL_WIDTH - 2 * PADDING, GuiStyle.DIM);
            return;
        }
        Optional<BookDataSyncPayload.Entry> shown = shown();
        int rowTop = top + PADDING + BookListLayout.HEADER_HEIGHT;
        int rows = visibleRows();
        scroll = BookListLayout.clampScroll(scroll, entries.size(), rows);
        graphics.fill(left + PADDING, rowTop - 3, left + PANEL_WIDTH - PADDING, rowTop - 2, GuiStyle.LINE);
        for (int row = 0; row < rows && scroll + row < entries.size(); row++) {
            BookDataSyncPayload.Entry entry = entries.get(scroll + row);
            int x = left + PADDING;
            int y = rowTop + row * ROW_HEIGHT;
            boolean isShown = shown.isPresent() && shown.get().spell().equals(entry.spell());
            boolean hovered = mouseX >= x && mouseX < x + LIST_WIDTH && mouseY >= y && mouseY < y + ROW_HEIGHT;
            if (isShown || hovered) {
                graphics.fill(x, y, x + LIST_WIDTH, y + ROW_HEIGHT - 1, isShown ? GuiStyle.SELECTED : GuiStyle.HOVER);
            }
            if (isShown) {
                graphics.fill(x, y, x + 2, y + ROW_HEIGHT - 1, GuiStyle.GOLD);
            }
            // Long names are cut to the list column so they never run into the mark and the cost.
            String cost = String.valueOf(Math.round(entry.manaCost()));
            String name = font.plainSubstrByWidth(entry.displayName(), LIST_WIDTH - MARK_WIDTH - font.width(cost) - 10);
            graphics.drawString(font, name, x + 6, y + 3, isShown || hovered ? GuiStyle.TEXT : GuiStyle.DIM);
            graphics.drawString(font, cost, x + LIST_WIDTH - font.width(cost) - 3, y + 3, GuiStyle.MANA);
            if (ClientBookData.hasLearned(entry.spell())) {
                // A mark for spells that can also be cast verbally or with a wand.
                graphics.drawString(font, "✦", x + LIST_WIDTH - font.width(cost) - MARK_WIDTH - 2, y + 3, GuiStyle.LEARNED);
            }
        }
        if (entries.size() > rows) {
            // A scroll bar beside the list.
            int barX = left + PADDING + LIST_WIDTH + 2;
            int track = rows * ROW_HEIGHT;
            int thumb = Math.max(8, track * rows / entries.size());
            int at = rowTop + (track - thumb) * scroll / (entries.size() - rows);
            graphics.fill(barX, rowTop, barX + 2, rowTop + track, GuiStyle.LINE);
            graphics.fill(barX, at, barX + 2, at + thumb, GuiStyle.BORDER);
        }
        shown.ifPresent(entry -> renderDetails(graphics, entry, detailX(), rowTop));
        // The panel was drawn over the sliders super.render put down.
        children().forEach(child -> {
            if (child instanceof TuningSlider slider) {
                slider.render(graphics, mouseX, mouseY, partialTick);
            }
        });
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = BookListLayout.clampScroll(scroll - (int) Math.signum(scrollY), entries().size(), visibleRows());
        return true;
    }

    private void renderDetails(GuiGraphics graphics, BookDataSyncPayload.Entry entry, int x, int y) {
        int detailWidth = detailWidth();
        BookDataSyncPayload.Book book = book().orElseThrow();
        graphics.drawString(font, entry.displayName(), x, y + 2, GuiStyle.GOLD);
        int line = y + 14;
        if (ClientBookData.hasLearned(entry.spell())) {
            graphics.drawString(font, Component.translatable("screen.magicboom.book.learned"), x, line, GuiStyle.LEARNED);
            line += 11;
        }
        graphics.fill(x, line, x + detailWidth, line + 1, GuiStyle.LINE);
        line += 5;
        graphics.drawString(font, Component.translatable("screen.magicboom.book.mana", tuning.manaCost(entry.manaCost(), entry.knobs())), x, line, GuiStyle.MANA);
        line += 11;
        graphics.drawString(font, Component.translatable("screen.magicboom.book.cooldown", BookText.seconds((int) Math.round(entry.cooldownTicks()
                * com.magicboom.item.SchoolArtifacts.cooldownMultiplier(Minecraft.getInstance().player)))), x, line, GuiStyle.TEXT);
        line += 11;
        graphics.drawString(font, Component.translatable("screen.magicboom.book.cast_level",
                Component.translatable("screen.magicboom.book.level." + entry.castLevel().getSerializedName().toLowerCase(java.util.Locale.ROOT)),
                BookText.multiplier(book.power(entry.castLevel()) * tuning.power() / 100.0)), x, line, GuiStyle.TEXT);
        line += 13;
        graphics.fill(x, line, x + detailWidth, line + 1, GuiStyle.LINE);
        // Cut where the sliders begin.
        int bottom = top() + panelHeight() - PADDING - (slidersFor == null ? 0 : 17 * Integer.bitCount(entry.knobs()) + 3);
        graphics.enableScissor(x, line + 1, x + detailWidth, Math.max(line + 1, bottom));
        graphics.drawWordWrap(font, Component.translatable(BookText.descriptionKey(entry.spell())), x, line + 5, detailWidth, GuiStyle.DIM);
        graphics.disableScissor();
    }

    /** Up and down move through the spells without the mouse. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        List<BookDataSyncPayload.Entry> entries = entries();
        int step = keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN ? 1 : keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_UP ? -1 : 0;
        if (step != 0 && !entries.isEmpty()) {
            int index = shown().map(entries::indexOf).orElse(0);
            int next = Math.max(0, Math.min(entries.size() - 1, index + step));
            selected = entries.get(next).spell();
            NetworkManager.sendToServer(new SelectBookSpellPayload(hand, selected));
            scroll = BookListLayout.clampScroll(Math.max(next - visibleRows() + 1, Math.min(scroll, next)), entries.size(), visibleRows());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        List<BookDataSyncPayload.Entry> entries = entries();
        int x = left() + PADDING;
        int rowTop = top() + PADDING + BookListLayout.HEADER_HEIGHT;
        int rows = visibleRows();
        if (button == 0 && mouseX >= x && mouseX < x + LIST_WIDTH && mouseY >= rowTop && mouseY < rowTop + rows * ROW_HEIGHT) {
            int index = scroll + (int) ((mouseY - rowTop) / ROW_HEIGHT);
            if (index < entries.size()) {
                selected = entries.get(index).spell();
                NetworkManager.sendToServer(new SelectBookSpellPayload(hand, selected));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    // The world keeps running behind the screen, like the cast box.
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // No blur: the panel draws its own background.
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }
}
