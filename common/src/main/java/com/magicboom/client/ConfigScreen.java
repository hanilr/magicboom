package com.magicboom.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * The mod's settings screen, opened from the loader's mod list. Only the player's own display
 * settings are here; the server's rules stay in its file.
 */
public final class ConfigScreen extends Screen {
    private final Screen parent;

    public ConfigScreen(Screen parent) {
        super(Component.translatable("screen.magicboom.config"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addRenderableWidget(CycleButton.<HudPosition>builder(position ->
                        Component.translatable("hud.magicboom.position." + position.getSerializedName()))
                .withValues(HudPosition.values())
                .withInitialValue(ClientConfigLoader.get().hudPosition())
                .create(width / 2 - 110, height / 2 - 20, 220, 20, Component.translatable("screen.magicboom.config.hud"),
                        (button, position) -> ClientConfigLoader.save(new ClientConfig(position))));
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width / 2 - 75, height / 2 + 12, 150, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 48, GuiStyle.GOLD);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
