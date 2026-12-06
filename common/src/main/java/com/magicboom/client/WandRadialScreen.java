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
    private static final int RADIUS = 56;
    private static final int LABEL_HALF_WIDTH = 46;
    private static final int LABEL_HALF_HEIGHT = 8;

    private static final int CENTRE_COLOUR = 0xC0101018;
    private static final int LABEL_COLOUR = 0xC0101018;
    private static final int LABEL_HOVER = 0xE0403050;
    private static final int LABEL_ACTIVE = 0xE07B3FA0;
    private static final int TEXT = 0xFFFFFF;
    private static final int TEXT_DIM = 0x808080;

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

        graphics.fill(centreX - 3, centreY - 3, centreX + 3, centreY + 3, CENTRE_COLOUR);
        graphics.drawCenteredString(font, getTitle(), centreX, centreY - RADIUS - 30, TEXT);

        List<Optional<WandDataSyncPayload.Part>> parts = parts(wand);
        for (int slot = 0; slot < WandState.SLOTS; slot++) {
            int x = centreX + RadialLayout.labelX(slot, RADIUS);
            int y = centreY + RadialLayout.labelY(slot, RADIUS);
            int background = slot == active ? LABEL_ACTIVE : slot == hovered ? LABEL_HOVER : LABEL_COLOUR;
            graphics.fill(x - LABEL_HALF_WIDTH, y - LABEL_HALF_HEIGHT, x + LABEL_HALF_WIDTH, y + LABEL_HALF_HEIGHT, background);
            Optional<WandDataSyncPayload.Part> part = parts.get(slot);
            Component name = part.<Component>map(WandItem::spellName).orElse(Component.literal("?"));
            // A variant counts as learned with its parent spell.
            boolean learned = part.map(found -> ClientBookData.hasLearned(found.baseSpell())).orElse(false);
            graphics.drawCenteredString(font, Component.literal((slot + 1) + " ").append(name), x, y - 4, learned ? TEXT : TEXT_DIM);
        }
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
