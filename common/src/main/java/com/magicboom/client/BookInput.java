package com.magicboom.client;

import com.magicboom.item.SpellBookItem;
import com.magicboom.wand.WandItem;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.client.ClientRawInputEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * Opens the book screen, or the wand's radial menu, on sneak + use straight from the mouse click. Vanilla refuses to use an
 * item that is on cooldown before the item ever sees the click, so without this the screen could
 * not open while the selected spell cools down, and the player could not switch to a ready spell.
 */
public final class BookInput {
    private BookInput() {
    }

    public static void init() {
        ClientRawInputEvent.MOUSE_CLICKED_PRE.register(BookInput::onMouseClicked);
    }

    private static EventResult onMouseClicked(Minecraft minecraft, int button, int action, int modifiers) {
        if (action != GLFW.GLFW_PRESS || minecraft.screen != null || minecraft.player == null
                || !minecraft.player.isShiftKeyDown() || !minecraft.options.keyUse.matchesMouse(button)) {
            return EventResult.pass();
        }
        // The main hand wins, as for vanilla item use.
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = minecraft.player.getItemInHand(hand);
            // A wand in the main hand wins; an offhand book beside it is passive.
            if (stack.getItem() instanceof WandItem) {
                minecraft.setScreen(new WandRadialScreen(hand, stack.getHoverName()));
                return EventResult.interruptFalse();
            }
            if (stack.getItem() instanceof SpellBookItem && !SpellBookItem.isPassive(minecraft.player, hand)) {
                minecraft.setScreen(new BookScreen(hand, stack.getHoverName()));
                return EventResult.interruptFalse();
            }
        }
        return EventResult.pass();
    }
}
