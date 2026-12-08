package com.magicboom.client;

import com.magicboom.world.RegnumHub;
import dev.architectury.event.events.client.ClientGuiEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The dream of a sleeper in the Regnum: as the eyes close, magic writing drifts across the dark from
 * every side, at random places, sizes and moments, until they wake.
 */
public final class DreamOverlay {
    private static final String[] WORDS = {"lux", "ignis", "umbra", "terra", "aer", "arcanum", "lumen", "porta", "vigil", "sinus",
            "reddo", "capio", "pervenire", "perturbo", "pullus", "somnium", "nox", "stella", "verbum", "anima"};
    // Minecraft's enchanting table glyphs.
    private static final Style GLYPHS = Style.EMPTY.withFont(ResourceLocation.withDefaultNamespace("alt"));
    private static final int[] COLORS = {0xC89BFF, 0xFF8AE0, 0x8AD8FF, 0xFFE9A0, 0xFFFFFF};
    private static final long EYES_SHUT_MILLIS = 2500;

    private static final List<Line> LINES = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static long fellAsleep;
    private static long lastFrame;

    /** One drifting line: where it starts, how it moves per second, and how long it lives. */
    private record Line(Component text, float x, float y, float dx, float dy, float size, int color, long born, long life) {
    }

    private DreamOverlay() {
    }

    public static void init() {
        ClientGuiEvent.RENDER_POST.register((screen, graphics, mouseX, mouseY, delta) -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (screen instanceof InBedChatScreen && minecraft.player != null && minecraft.level != null
                    && minecraft.level.dimension().equals(RegnumHub.REGNUM)) {
                render(graphics, minecraft);
            }
        });
    }

    private static void render(GuiGraphics graphics, Minecraft minecraft) {
        long now = net.minecraft.Util.getMillis();
        // A gap in frames means the last dream ended.
        if (now - lastFrame > 500) {
            fellAsleep = now;
            LINES.clear();
        }
        lastFrame = now;
        int width = graphics.guiWidth();
        // The bottom strip keeps the "Leave Bed" button and the chat in sight.
        int height = graphics.guiHeight() - 50;
        float shut = Mth.clamp((now - fellAsleep) / (float) EYES_SHUT_MILLIS, 0.0F, 1.0F);
        graphics.fill(0, 0, width, height, (int) (shut * 245) << 24 | 0x04010A);
        if (shut < 1.0F) {
            return;
        }
        if (RANDOM.nextInt(6) == 0 && LINES.size() < 60) {
            LINES.add(line(width, height, now));
        }
        for (Iterator<Line> iterator = LINES.iterator(); iterator.hasNext(); ) {
            Line line = iterator.next();
            float lived = (now - line.born()) / (float) line.life();
            if (lived >= 1.0F) {
                iterator.remove();
                continue;
            }
            int alpha = (int) (Mth.sin(lived * Mth.PI) * 235);
            if (alpha < 8) {
                continue;
            }
            float seconds = (now - line.born()) / 1000.0F;
            graphics.pose().pushPose();
            graphics.pose().translate(line.x() + line.dx() * seconds, line.y() + line.dy() * seconds, 0);
            graphics.pose().scale(line.size(), line.size(), 1.0F);
            int half = minecraft.font.width(line.text()) / 2;
            graphics.drawString(minecraft.font, line.text(), -half, -4, alpha << 24 | line.color(), false);
            graphics.pose().popPose();
        }
    }

    private static Line line(int width, int height, long now) {
        StringBuilder words = new StringBuilder(WORDS[RANDOM.nextInt(WORDS.length)]);
        for (int i = RANDOM.nextInt(3); i > 0; i--) {
            words.append(' ').append(WORDS[RANDOM.nextInt(WORDS.length)]);
        }
        int direction = RANDOM.nextInt(4);
        float speed = 15.0F + RANDOM.nextFloat() * 60.0F;
        float dx = direction == 0 ? speed : direction == 1 ? -speed : 0.0F;
        float dy = direction == 2 ? speed : direction == 3 ? -speed : 0.0F;
        return new Line(Component.literal(words.toString()).withStyle(GLYPHS), RANDOM.nextFloat() * width, RANDOM.nextFloat() * height,
                dx, dy, 0.6F + RANDOM.nextFloat() * RANDOM.nextFloat() * 2.8F, COLORS[RANDOM.nextInt(COLORS.length)], now,
                2000 + RANDOM.nextInt(3500));
    }
}
