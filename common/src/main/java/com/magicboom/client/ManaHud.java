package com.magicboom.client;

import dev.architectury.event.events.client.ClientGuiEvent;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The mana bar ({@code docs/systems.md} section 3): a thin bar in the style of the experience bar,
 * hidden until mana is spent and fading out three seconds after the last spend. Overcharge is
 * drawn as a lighter segment past the end of the bar. The server owns the value; this only draws
 * {@link ClientManaState}.
 */
public final class ManaHud {
    // Same size as the vanilla experience bar.
    private static final int WIDTH = 182;
    private static final int HEIGHT = 5;
    private static final int MARGIN = 4;

    private static final int BACKGROUND = 0x000000;
    private static final int BACKGROUND_ALPHA = 0xA0;
    private static final int FILL = 0x3B7BFF;
    private static final int OVERCHARGE = 0xA8C8FF;

    private ManaHud() {
    }

    public static void init() {
        ClientGuiEvent.RENDER_HUD.register(ManaHud::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui) {
            return;
        }
        float alpha = ClientManaState.alpha(Util.getMillis());
        if (alpha <= 0.0F) {
            return;
        }

        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();
        int x = switch (ClientConfigLoader.get().hudPosition()) {
            case TOP_LEFT, BOTTOM_LEFT -> MARGIN;
            case TOP_CENTER, BOTTOM_CENTER, ABOVE_HOTBAR -> (screenWidth - WIDTH) / 2;
        };
        int y = switch (ClientConfigLoader.get().hudPosition()) {
            case TOP_LEFT, TOP_CENTER -> MARGIN;
            case BOTTOM_LEFT -> screenHeight - MARGIN - HEIGHT;
            // Above the hearts, hunger, and armor rows.
            case BOTTOM_CENTER -> screenHeight - 56;
            // Over the experience bar while the mana bar is showing; the hearts sit directly
            // above the experience bar, so there is no free row there.
            case ABOVE_HOTBAR -> screenHeight - 29;
        };

        int filled = (int) Math.round(ClientManaState.fill() * WIDTH);
        int overcharge = (int) Math.round(ClientManaState.overchargeFill() * WIDTH);
        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, argb(BACKGROUND, BACKGROUND_ALPHA * alpha));
        graphics.fill(x, y, x + filled, y + HEIGHT, argb(FILL, 255 * alpha));
        if (overcharge > 0) {
            graphics.fill(x + WIDTH + 1, y, x + WIDTH + 1 + overcharge, y + HEIGHT, argb(OVERCHARGE, 255 * alpha));
        }
    }

    private static int argb(int rgb, float alpha) {
        return (Math.round(alpha) & 0xFF) << 24 | rgb;
    }
}
