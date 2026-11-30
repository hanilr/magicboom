package com.magicboom.client;

import com.magicboom.network.DialogueChoicePayload;
import com.magicboom.network.OpenDialoguePayload;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/**
 * An NPC's dialogue ({@code docs/dialogue.md}): the speaker's name, the stage's lines with the
 * player's name filled in, and one button per option along the bottom of the screen. The game keeps
 * running behind it. A choice goes to the server, which answers with the next screen; "leave" also
 * closes this one. Walking away from the speaker closes it too.
 */
public final class DialogueScreen extends Screen {
    private static final int PANEL_WIDTH = 320;
    private static final int BUTTON_WIDTH = 96;
    private static final int BUTTON_HEIGHT = 20;
    private static final int GAP = 6;
    private static final int PADDING = 8;
    private static final double MAX_DISTANCE = 6.5;
    private static final String LEAVE = "leave";

    private final OpenDialoguePayload dialogue;
    private MultiLineLabel lines = MultiLineLabel.EMPTY;

    public DialogueScreen(OpenDialoguePayload dialogue) {
        super(Component.translatable("entity.magicboom." + dialogue.npc()));
        this.dialogue = dialogue;
    }

    @Override
    protected void init() {
        String player = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getName().getString() : "";
        Component text = Component.translatable("dialogue.magicboom." + dialogue.npc() + "." + dialogue.stage(), player);
        lines = MultiLineLabel.create(font, text, PANEL_WIDTH - 2 * PADDING);

        int count = dialogue.options().size();
        int rowWidth = count * BUTTON_WIDTH + (count - 1) * GAP;
        int x = (width - rowWidth) / 2;
        int y = height - BUTTON_HEIGHT - 2 * PADDING;
        for (String option : dialogue.options()) {
            addRenderableWidget(Button.builder(Component.translatable("dialogue.magicboom.option." + option), button -> choose(option))
                    .bounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT)
                    .build());
            x += BUTTON_WIDTH + GAP;
        }
    }

    private void choose(String option) {
        NetworkManager.sendToServer(new DialogueChoicePayload(dialogue.npcEntityId(), option));
        if (LEAVE.equals(option)) {
            onClose();
        }
    }

    @Override
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            onClose();
            return;
        }
        // A speaker that is gone (a fallen shrine's Keeper) leaves his last line on screen.
        Entity speaker = minecraft.level.getEntity(dialogue.npcEntityId());
        if (speaker != null && minecraft.player.distanceTo(speaker) > MAX_DISTANCE) {
            onClose();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int textHeight = lines.getLineCount() * font.lineHeight;
        int panelHeight = font.lineHeight + GAP + textHeight + 2 * PADDING;
        int left = (width - PANEL_WIDTH) / 2;
        int top = height - BUTTON_HEIGHT - 3 * PADDING - panelHeight;
        graphics.fill(left, top, left + PANEL_WIDTH, top + panelHeight, 0xC0101018);
        graphics.renderOutline(left, top, PANEL_WIDTH, panelHeight, 0xFF7B3FA0);
        graphics.drawString(font, title, left + PADDING, top + PADDING, 0xFFC99CE8);
        lines.renderLeftAligned(graphics, left + PADDING, top + PADDING + font.lineHeight + GAP, font.lineHeight, 0xFFFFFFFF);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // No dimming: the world stays visible behind the speaker's words.
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
