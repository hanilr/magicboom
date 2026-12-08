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

    // The mana an armor wearer lost over the last second, as the server last said.
    private static float armorNet;

    private ManaHud() {
    }

    static void drain(float net) {
        armorNet = net;
    }

    public static void init() {
        ClientGuiEvent.RENDER_HUD.register(ManaHud::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui) {
            return;
        }
        // The bar stays up while any armor ability is awake.
        java.util.List<net.minecraft.world.entity.EquipmentSlot> awake = com.magicboom.item.ForbiddenArmor.SLOTS.stream()
                .filter(slot -> com.magicboom.item.ForbiddenArmor.isOn(minecraft.player, slot)).toList();
        boolean switched = com.magicboom.item.ForbiddenArmor.SLOTS.stream()
                .anyMatch(slot -> com.magicboom.item.ForbiddenArmor.isSwitchedOn(minecraft.player, slot));
        float alpha = !switched ? ClientManaState.alpha(Util.getMillis()) : 1.0F;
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
        if (!awake.isEmpty()) {
            renderArmor(graphics, minecraft, awake);
        } else if (switched) {
            graphics.drawString(minecraft.font, Component.translatable("hud.magicboom.armor.resting"), 4, 4, 0xFFFF9050, true);
        }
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

    /** Top left: the awake abilities, the mana left, what it loses a second, and how long it lasts. */
    private static void renderArmor(GuiGraphics graphics, Minecraft minecraft,
                                    java.util.List<net.minecraft.world.entity.EquipmentSlot> awake) {
        net.minecraft.network.chat.MutableComponent names = Component.empty();
        for (int i = 0; i < awake.size(); i++) {
            names.append(i == 0 ? "" : ", ").append(Component.translatable("screen.magicboom.armor." + awake.get(i).getName()));
        }
        float net = armorNet;
        Component time = net > 0.0F
                ? Component.translatable("hud.magicboom.armor.left", (int) Math.ceil(ClientManaState.current() / net))
                : Component.translatable("hud.magicboom.armor.holding");
        Component mana = Component.translatable("hud.magicboom.armor.mana", (int) ClientManaState.current(), (int) ClientManaState.max(),
                String.format(java.util.Locale.ROOT, "%+.1f", -net));
        graphics.drawString(minecraft.font, names, 4, 4, 0xFFD890F0, true);
        graphics.drawString(minecraft.font, mana, 4, 14, 0xFF80B0FF, true);
        graphics.drawString(minecraft.font, time, 4, 24, net > 0.0F && ClientManaState.current() / net < 4 ? 0xFFFF5050 : 0xFFFFFFFF, true);
    }

    private static int argb(int rgb, float alpha) {
        return (Math.round(alpha) & 0xFF) << 24 | rgb;
    }
}
