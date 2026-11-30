package com.magicboom.client;

import com.magicboom.item.SpellBookItem;
import com.magicboom.wand.WandItem;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.client.ClientRawInputEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.Optional;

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
        ItemStack main = minecraft.player.getMainHandItem();
        ItemStack off = minecraft.player.getOffhandItem();
        Optional<Target> target = target(held(main), held(off));
        if (target.isEmpty()) {
            return EventResult.pass();
        }
        InteractionHand hand = target.get().hand;
        ItemStack stack = hand == InteractionHand.MAIN_HAND ? main : off;
        minecraft.setScreen(target.get().wand
                ? new WandRadialScreen(hand, stack.getHoverName())
                : new BookScreen(hand, stack.getHoverName()));
        return EventResult.interruptFalse();
    }

    /**
     * What a hand holds, as far as this click is concerned.
     */
    enum Held {
        WAND, BOOK, OTHER, EMPTY
    }

    /**
     * Which screen a sneak + use click opens.
     */
    enum Target {
        MAIN_WAND(InteractionHand.MAIN_HAND, true),
        MAIN_BOOK(InteractionHand.MAIN_HAND, false),
        OFF_WAND(InteractionHand.OFF_HAND, true),
        OFF_BOOK(InteractionHand.OFF_HAND, false);

        final InteractionHand hand;
        final boolean wand;

        Target(InteractionHand hand, boolean wand) {
            this.hand = hand;
            this.wand = wand;
        }
    }

    private static Held held(ItemStack stack) {
        if (stack.isEmpty()) {
            return Held.EMPTY;
        }
        if (stack.getItem() instanceof WandItem) {
            return Held.WAND;
        }
        return stack.getItem() instanceof SpellBookItem ? Held.BOOK : Held.OTHER;
    }

    /**
     * The main hand wins, as for vanilla item use; a book beside a main-hand wand is passive. The
     * offhand is only reached when the main hand is empty, so any other main-hand item (a block to
     * place while sneaking) keeps its own use.
     */
    static Optional<Target> target(Held main, Held off) {
        return switch (main) {
            case WAND -> Optional.of(Target.MAIN_WAND);
            case BOOK -> Optional.of(Target.MAIN_BOOK);
            case OTHER -> Optional.empty();
            case EMPTY -> switch (off) {
                case WAND -> Optional.of(Target.OFF_WAND);
                case BOOK -> Optional.of(Target.OFF_BOOK);
                default -> Optional.empty();
            };
        };
    }
}
