package com.magicboom.client;

import com.magicboom.network.PactPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The dark altar's choice: one button for each forbidden spell still unlearned. */
public final class PactScreen extends Screen {
    private static final int WIDTH = 150;
    private static final int ROW = 24;

    private final List<PactPayload.Entry> spells;

    public PactScreen(List<PactPayload.Entry> spells) {
        super(Component.translatable("screen.magicboom.pact"));
        this.spells = spells;
    }

    private int top() {
        return Math.max(30, height / 2 - (spells.size() + 1) / 2 * ROW / 2);
    }

    @Override
    protected void init() {
        for (int i = 0; i < spells.size(); i++) {
            PactPayload.Entry spell = spells.get(i);
            addRenderableWidget(Button.builder(Component.literal(spell.name() + " (" + spell.points() + ")"), button -> {
                minecraft.player.connection.sendCommand("pact " + spell.spell());
                onClose();
            }).bounds(width / 2 - WIDTH - 4 + i % 2 * (WIDTH + 8), top() + i / 2 * ROW, WIDTH, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top() - 18, 0xB39DDB);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
