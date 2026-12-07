package com.magicboom.client;

import dev.architectury.event.events.client.ClientGuiEvent;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The mana bar ({@code docs/systems.md} section 3): a thin bar in the style of the experience bar,
 * hidden until mana is spent and fading out three seconds after the last spend. Overcharge is
 * drawn as a lighter segment past the end of the bar. The wizard level ({@code Lv N}) and a 1-pixel
 * line of XP toward the next level show with it. The server owns the values; this only draws
 * {@link ClientManaState} and {@link ClientWizardState}.
 */
public final class ManaHud {
    private static final int BACKGROUND = 0x000000;
    private static final int BACKGROUND_ALPHA = 0xA0;
    private static final int FILL = 0x3B7BFF;
    private static final int OVERCHARGE = 0xA8C8FF;
    private static final int XP = 0x80FF20;
    private static final int LABEL = 0xFFFFFF;
    // The font treats an alpha below 4 as opaque, so a nearly faded label is skipped instead.
    private static final float MIN_TEXT_ALPHA = 4.0F / 255.0F;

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

        // The position rules, including why each spot was chosen, live in HudLayout.
        HudLayout.Bar bar = HudLayout.place(ClientConfigLoader.get().hudPosition(), graphics.guiWidth(), graphics.guiHeight());
        int x = bar.x();
        int y = bar.y();
        int width = bar.width();
        int height = bar.height();

        int filled = (int) Math.round(ClientManaState.fill(Util.getMillis()) * width);
        int overcharge = (int) Math.round(ClientManaState.overchargeFill() * width);
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, argb(BACKGROUND, BACKGROUND_ALPHA * alpha));
        graphics.fill(x, y, x + filled, y + height, argb(FILL, 255 * alpha));
        if (overcharge > 0) {
            graphics.fill(x + width + 1, y, x + width + 1 + overcharge, y + height, argb(OVERCHARGE, 255 * alpha));
        }
        renderLevel(graphics, minecraft, bar, alpha);
    }

    /**
     * The level label and the XP line, fading with the bar. Nothing shows before the server has
     * sent a level.
     */
    private static void renderLevel(GuiGraphics graphics, Minecraft minecraft, HudLayout.Bar bar, float alpha) {
        int level = ClientWizardState.level();
        if (level <= 0) {
            return;
        }
        int lineY = HudLayout.xpLineY(bar);
        int xpWidth = Math.round(ClientWizardState.xpFill() * bar.width());
        graphics.fill(bar.x(), lineY, bar.x() + xpWidth, lineY + 1, argb(XP, 255 * alpha));
        if (alpha >= MIN_TEXT_ALPHA) {
            HudLayout.Label label = HudLayout.label(bar);
            graphics.drawString(minecraft.font, Component.translatable("hud.magicboom.level", level), label.x(), label.y(),
                    argb(LABEL, 255 * alpha), true);
        }
    }

    private static int argb(int rgb, float alpha) {
        return (Math.round(alpha) & 0xFF) << 24 | rgb;
    }
}
