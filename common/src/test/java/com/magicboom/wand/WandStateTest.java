package com.magicboom.wand;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WandStateTest {
    @Test
    void survivesTheSaveCodec() {
        WandState state = new WandState(2, 3, 4, 5, 1);
        assertEquals(state, WandState.CODEC.parse(JsonOps.INSTANCE,
                WandState.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow()).getOrThrow());
    }

    @Test
    void survivesTheWire() {
        WandState state = new WandState(0, 3, 2, 0, 2);
        ByteBuf buffer = Unpooled.buffer();
        WandState.STREAM_CODEC.encode(buffer, state);
        assertEquals(state, WandState.STREAM_CODEC.decode(buffer));
        assertEquals(0, buffer.readableBytes());
    }

    @Test
    void fullStartsUnrolled() {
        WandState state = WandState.full(3);
        assertEquals(new WandState(3, 3, 0, 0, 0), state);
    }

    @Test
    void selectionIsOneOfThreeSlots() {
        assertThrows(IllegalArgumentException.class, () -> new WandState(3, 3, 0, 0, 3));
        assertThrows(IllegalArgumentException.class, () -> new WandState(4, 3, 0, 0, 0));
    }

    @Test
    void withSelectedKeepsTheRest() {
        assertEquals(new WandState(1, 3, 2, 5, 2), new WandState(1, 3, 2, 5, 0).withSelected(2));
    }
}
