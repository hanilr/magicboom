package com.magicboom.client;

import com.magicboom.network.CastSpellPayload;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * The verbal cast box. It does not pause the game ({@code docs/design.md} section 2), accepts only
 * letters, sends the text on Enter, and closes on Enter or Escape.
 */
public final class CastScreen extends Screen {
    private static final int BOX_WIDTH = 160;
    private static final int BOX_HEIGHT = 20;

    private EditBox input;

    public CastScreen() {
        super(Component.translatable("screen.magicboom.cast"));
    }

    @Override
    protected void init() {
        int x = (width - BOX_WIDTH) / 2;
        int y = height / 2 + 20;
        input = new EditBox(font, x, y, BOX_WIDTH, BOX_HEIGHT, getTitle());
        input.setMaxLength(CastSpellPayload.MAX_LENGTH);
        input.setFilter(CastInput::accepts);
        input.setHint(Component.translatable("screen.magicboom.cast.hint"));
        addRenderableWidget(input);
        setInitialFocus(input);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            String text = input.getValue();
            if (CastInput.shouldSend(text)) {
                NetworkManager.sendToServer(new CastSpellPayload(text));
            }
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, getTitle(), width / 2, input.getY() - 12, 0xFFFFFF);
    }

    // The world keeps running behind the box; it is a quick action, not a menu.
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // No blur or dark backdrop, so the player still sees what is in front of them.
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }
}
