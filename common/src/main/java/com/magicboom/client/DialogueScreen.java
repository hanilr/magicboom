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
    private static final int PANEL_WIDTH = 340;
    private static final int PORTRAIT = 76;
    private static final int OPTION_HEIGHT = 18;
    private static final int GAP = 3;
    private static final int PADDING = 10;
    private static final int TEXT_WIDTH = PANEL_WIDTH - PORTRAIT - 2 * PADDING;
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
        lines = MultiLineLabel.create(font, text, TEXT_WIDTH);

        int y = top() + PADDING + textBlock() + PADDING;
        int number = 1;
        for (String option : dialogue.options()) {
            Component label = Component.literal(number++ + ".  ").append(Component.translatable("dialogue.magicboom.option." + option));
            addRenderableWidget(new Option(left() + PORTRAIT + PADDING, y, TEXT_WIDTH, label, button -> choose(option)));
            y += OPTION_HEIGHT + GAP;
        }
    }

    private int left() {
        return (width - PANEL_WIDTH) / 2;
    }

    /** The name and the spoken lines. */
    private int textBlock() {
        return font.lineHeight + 6 + lines.getLineCount() * (font.lineHeight + 1);
    }

    private int panelHeight() {
        return Math.max(PORTRAIT + 2 * PADDING, textBlock() + dialogue.options().size() * (OPTION_HEIGHT + GAP) + 3 * PADDING);
    }

    private int top() {
        return Math.max(4, height - panelHeight() - 12);
    }

    /** The number keys answer too. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        int index = keyCode - org.lwjgl.glfw.GLFW.GLFW_KEY_1;
        if (index >= 0 && index < dialogue.options().size()) {
            choose(dialogue.options().get(index));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** An answer: a flat row that lights up, left aligned so a list of them reads at a glance. */
    private final class Option extends Button {
        Option(int x, int y, int width, Component message, OnPress press) {
            super(x, y, width, OPTION_HEIGHT, message, press, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean lit = isHoveredOrFocused();
            GuiStyle.panel(graphics, getX(), getY(), getWidth(), getHeight(), lit ? GuiStyle.SELECTED : GuiStyle.CARD,
                    lit ? GuiStyle.GOLD : GuiStyle.BORDER);
            graphics.drawString(font, getMessage(), getX() + 8, getY() + 5, lit ? GuiStyle.TEXT : GuiStyle.DIM);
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
        // The panel first, so the answers (drawn by super) lie on top of it.
        int left = left();
        int top = top();
        GuiStyle.panel(graphics, left, top, PANEL_WIDTH, panelHeight(), GuiStyle.PANEL, GuiStyle.BORDER);
        GuiStyle.panel(graphics, left + PADDING, top + PADDING, PORTRAIT - PADDING, PORTRAIT, GuiStyle.CARD, GuiStyle.BORDER);
        if (Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getEntity(dialogue.npcEntityId()) instanceof net.minecraft.world.entity.LivingEntity speaker) {
            net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(graphics,
                    left + PADDING + 1, top + PADDING + 1, left + PORTRAIT - 1, top + PADDING + PORTRAIT - 1, 32, 0.1F, mouseX, mouseY, speaker);
        }
        int textX = left + PORTRAIT + PADDING;
        graphics.drawString(font, title, textX, top + PADDING, GuiStyle.GOLD);
        graphics.fill(textX, top + PADDING + font.lineHeight + 2, textX + TEXT_WIDTH, top + PADDING + font.lineHeight + 3, GuiStyle.LINE);
        lines.renderLeftAligned(graphics, textX, top + PADDING + font.lineHeight + 6, font.lineHeight + 1, GuiStyle.TEXT);
        super.render(graphics, mouseX, mouseY, partialTick);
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
