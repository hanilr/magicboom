package com.magicboom.client;

import com.magicboom.network.SelectWandSpellPayload;
import com.magicboom.network.WandDataSyncPayload;
import com.magicboom.wand.WandItem;
import com.magicboom.wand.WandPart;
import com.magicboom.wand.WandState;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Optional;

/**
 * The wand's radial menu ({@code docs/design.md} section 4): its three spells around the screen
 * centre. Pointing at one and clicking, or pressing 1 to 3, makes it the active spell; the server
 * checks the choice. Spells the player has not learned are greyed out, since the wand cannot cast
 * them. The game keeps running behind it.
 */
public final class WandRadialScreen extends Screen {
    private static final int RADIUS = 72;
    private static final int CARD_HALF_WIDTH = 56;
    private static final int CARD_HALF_HEIGHT = 15;

    private final InteractionHand hand;

    public WandRadialScreen(InteractionHand hand, Component title) {
        super(title);
        this.hand = hand;
    }

    private Optional<ItemStack> heldWand() {
        ItemStack stack = Minecraft.getInstance().player == null ? ItemStack.EMPTY : Minecraft.getInstance().player.getItemInHand(hand);
        return stack.getItem() instanceof WandItem ? Optional.of(stack) : Optional.empty();
    }

    private static List<Optional<WandDataSyncPayload.Part>> parts(WandItem wand) {
        return List.of(
                ClientWandData.part(WandPart.key(WandPart.Kind.SIZE, wand.partName(WandPart.Kind.SIZE))),
                ClientWandData.part(WandPart.key(WandPart.Kind.TEXTURE, wand.partName(WandPart.Kind.TEXTURE))),
                ClientWandData.part(WandPart.key(WandPart.Kind.COLOR, wand.partName(WandPart.Kind.COLOR))));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Optional<ItemStack> held = heldWand();
        if (held.isEmpty()) {
            onClose();
            return;
        }
        WandItem wand = (WandItem) held.get().getItem();
        int active = WandItem.savedState(held.get()).map(WandState::selected).orElse(0);
        int centreX = width / 2;
        int centreY = height / 2;
        int hovered = RadialLayout.segment(mouseX - centreX, mouseY - centreY);

        graphics.fill(0, 0, width, height, 0x50000000);
        graphics.drawCenteredString(font, getTitle(), centreX, centreY - RADIUS - 36, GuiStyle.GOLD);
        GuiStyle.panel(graphics, centreX - 4, centreY - 4, 8, 8, GuiStyle.SELECTED, GuiStyle.GOLD);

        List<Optional<WandDataSyncPayload.Part>> parts = parts(wand);
        for (int slot = 0; slot < WandState.SLOTS; slot++) {
            int x = centreX + RadialLayout.labelX(slot, RADIUS);
            int y = centreY + RadialLayout.labelY(slot, RADIUS);
            int fill = slot == hovered ? GuiStyle.HOVER : slot == active ? GuiStyle.SELECTED : GuiStyle.CARD;
            int border = slot == hovered ? GuiStyle.TEXT : slot == active ? GuiStyle.GOLD : GuiStyle.BORDER;
            GuiStyle.panel(graphics, x - CARD_HALF_WIDTH, y - CARD_HALF_HEIGHT, 2 * CARD_HALF_WIDTH, 2 * CARD_HALF_HEIGHT, fill, border);
            Optional<WandDataSyncPayload.Part> part = parts.get(slot);
            Component name = part.<Component>map(WandItem::spellName).orElse(Component.literal("?"));
            // A variant counts as learned with its parent spell.
            boolean learned = part.map(found -> ClientBookData.hasLearned(found.baseSpell())).orElse(false);
            graphics.drawString(font, String.valueOf(slot + 1), x - CARD_HALF_WIDTH + 5, y - CARD_HALF_HEIGHT + 4, GuiStyle.GOLD);
            graphics.drawCenteredString(font, name, x, y - 4, learned ? GuiStyle.TEXT : GuiStyle.DIM);
        }
        // What the spell under the pointer (or the chosen one) does, below the wheel.
        int told = hovered >= 0 ? hovered : active;
        parts.get(told).ifPresent(part -> {
            int boxWidth = 220;
            Component description = Component.translatable(BookText.descriptionKey(part.baseSpell()));
            int boxHeight = font.wordWrapHeight(description, boxWidth - 12) + 10;
            int top = Math.min(height - boxHeight - 6, centreY + RADIUS / 2 + CARD_HALF_HEIGHT + 12);
            GuiStyle.panel(graphics, centreX - boxWidth / 2, top, boxWidth, boxHeight, GuiStyle.PANEL, GuiStyle.BORDER);
            graphics.drawWordWrap(font, description, centreX - boxWidth / 2 + 6, top + 6, boxWidth - 12, GuiStyle.DIM);
        });
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int slot = RadialLayout.segment(mouseX - width / 2.0, mouseY - height / 2.0);
            if (slot >= 0) {
                choose(slot);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode < GLFW.GLFW_KEY_1 + WandState.SLOTS) {
            choose(keyCode - GLFW.GLFW_KEY_1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void choose(int slot) {
        NetworkManager.sendToServer(new SelectWandSpellPayload(hand, slot));
        onClose();
    }

    // The world keeps running behind the menu, like the cast box.
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // No blur: the labels draw their own backgrounds.
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }
}
