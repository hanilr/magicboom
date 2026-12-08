package com.magicboom.client;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

/** A vanilla slider over a percent range, in steps of five. */
final class TuningSlider extends AbstractSliderButton {
    private final String key;
    private final int min;
    private final IntConsumer changed;
    private int percent;

    TuningSlider(int x, int y, int width, String key, int min, int percent, IntConsumer changed) {
        super(x, y, width, 16, Component.empty(), min >= 100 ? 1.0 : (percent - min) / (100.0 - min));
        this.key = key;
        this.min = min;
        this.percent = percent;
        this.changed = changed;
        updateMessage();
    }

    @Override
    protected void updateMessage() {
        setMessage(Component.translatable(key, percent));
    }

    @Override
    protected void applyValue() {
        int next = value >= 1.0 ? 100 : Math.clamp(min + (int) Math.round(value * (100 - min) / 5.0) * 5, min, 100);
        percent = next;
    }

    // One packet per drag: each change rewrites the held book, which makes it bob.
    @Override
    public void onRelease(double mouseX, double mouseY) {
        super.onRelease(mouseX, mouseY);
        changed.accept(percent);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean handled = super.keyPressed(keyCode, scanCode, modifiers);
        if (handled) {
            changed.accept(percent);
        }
        return handled;
    }
}
