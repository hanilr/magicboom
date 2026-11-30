package com.magicboom.client;

import com.magicboom.item.ModDataComponents;
import com.magicboom.item.SpellBookItem;
import com.magicboom.network.BookDataSyncPayload;
import com.magicboom.network.SelectBookSpellPayload;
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
    private static final int PANEL_WIDTH = 300;
    private static final int LIST_WIDTH = 110;
    // The panel height and row sizes come from BookListLayout, which grows the panel with the list.
    private static final int ROW_HEIGHT = BookListLayout.ROW_HEIGHT;
    private static final int PADDING = BookListLayout.PADDING;
    // Room on the right of a row for the learned mark.
    private static final int MARK_WIDTH = 12;

    private static final int PANEL_COLOUR = 0xE0101018;
    private static final int ROW_HOVER = 0x40FFFFFF;
    private static final int ROW_SELECTED = 0x607B3FA0;
    private static final int TEXT = 0xFFFFFF;
    private static final int TEXT_DIM = 0xA0A0A0;
    private static final int LEARNED = 0x7FD17F;

    private final InteractionHand hand;
    private ResourceLocation selected;
    // Index of the first list row on screen; the list scrolls when the book holds more spells than fit.
    private int scroll;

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
        if (selected == null) {
            selected = stack.get(ModDataComponents.SELECTED_SPELL.get());
        }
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

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        // The book left the hand (dropped, swapped): nothing left to show. A book without data
        // stays open and shows the empty message below.
        if (heldBook().isEmpty()) {
            onClose();
            return;
        }
        int left = left();
        int top = top();
        graphics.fill(left, top, left + PANEL_WIDTH, top + panelHeight(), PANEL_COLOUR);
        graphics.drawString(font, getTitle(), left + PADDING, top + PADDING, TEXT);

        List<BookDataSyncPayload.Entry> entries = entries();
        if (entries.isEmpty()) {
            graphics.drawWordWrap(font, Component.translatable("screen.magicboom.book.empty"), left + PADDING,
                    top + PADDING + BookListLayout.HEADER_HEIGHT, PANEL_WIDTH - 2 * PADDING, TEXT_DIM);
            return;
        }
        Optional<BookDataSyncPayload.Entry> shown = shown();
        int rowTop = top + PADDING + BookListLayout.HEADER_HEIGHT;
        int rows = visibleRows();
        scroll = BookListLayout.clampScroll(scroll, entries.size(), rows);
        for (int row = 0; row < rows && scroll + row < entries.size(); row++) {
            BookDataSyncPayload.Entry entry = entries.get(scroll + row);
            int y = rowTop + row * ROW_HEIGHT;
            boolean isShown = shown.isPresent() && shown.get().spell().equals(entry.spell());
            boolean hovered = mouseX >= left + PADDING && mouseX < left + PADDING + LIST_WIDTH && mouseY >= y && mouseY < y + ROW_HEIGHT;
            if (isShown || hovered) {
                graphics.fill(left + PADDING, y, left + PADDING + LIST_WIDTH, y + ROW_HEIGHT, isShown ? ROW_SELECTED : ROW_HOVER);
            }
            // Long names are cut to the list column so they never run into the learned mark.
            String name = font.plainSubstrByWidth(entry.displayName(), LIST_WIDTH - MARK_WIDTH - 3);
            graphics.drawString(font, name, left + PADDING + 3, y + 3, TEXT);
            if (ClientBookData.hasLearned(entry.spell())) {
                // A mark for spells that can also be cast verbally or with a wand.
                graphics.drawString(font, "✦", left + PADDING + LIST_WIDTH - 10, y + 3, LEARNED);
            }
        }
        if (scroll > 0) {
            graphics.drawString(font, "\u25B2", left + PADDING + LIST_WIDTH - 9, rowTop - 10, TEXT_DIM);
        }
        if (scroll + rows < entries.size()) {
            graphics.drawString(font, "\u25BC", left + PADDING + LIST_WIDTH - 9, rowTop + rows * ROW_HEIGHT + 1, TEXT_DIM);
        }
        shown.ifPresent(entry -> renderDetails(graphics, entry, left + PADDING * 2 + LIST_WIDTH, rowTop));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = BookListLayout.clampScroll(scroll - (int) Math.signum(scrollY), entries().size(), visibleRows());
        return true;
    }

    private void renderDetails(GuiGraphics graphics, BookDataSyncPayload.Entry entry, int x, int y) {
        int detailWidth = PANEL_WIDTH - LIST_WIDTH - PADDING * 3;
        BookDataSyncPayload.Book book = book().orElseThrow();
        graphics.drawString(font, entry.displayName(), x, y, TEXT);
        int line = y + 14;
        graphics.drawWordWrap(font, Component.translatable(BookText.descriptionKey(entry.spell())), x, line, detailWidth, TEXT_DIM);
        line += font.wordWrapHeight(Component.translatable(BookText.descriptionKey(entry.spell())), detailWidth) + 8;
        graphics.drawString(font, Component.translatable("screen.magicboom.book.mana", entry.manaCost()), x, line, TEXT);
        line += 11;
        graphics.drawString(font, Component.translatable("screen.magicboom.book.cooldown", BookText.seconds(entry.cooldownTicks())), x, line, TEXT);
        line += 11;
        graphics.drawString(font, Component.translatable("screen.magicboom.book.cast_level",
                Component.translatable("screen.magicboom.book.level." + entry.castLevel().getSerializedName().toLowerCase(java.util.Locale.ROOT)),
                BookText.multiplier(book.power(entry.castLevel()))), x, line, TEXT);
        line += 11;
        if (ClientBookData.hasLearned(entry.spell())) {
            graphics.drawString(font, Component.translatable("screen.magicboom.book.learned"), x, line, LEARNED);
        }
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
