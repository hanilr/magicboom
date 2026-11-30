package com.magicboom.network;

import com.magicboom.spell.cast.CastResult;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PayloadCodecTest {
    private static <T> T roundTrip(StreamCodec<ByteBuf, T> codec, T value) {
        ByteBuf buffer = Unpooled.buffer();
        codec.encode(buffer, value);
        T decoded = codec.decode(buffer);
        assertEquals(0, buffer.readableBytes(), "every written byte is read back");
        return decoded;
    }

    @Test
    void wandDataSurvivesTheWire() {
        WandDataSyncPayload payload = new WandDataSyncPayload(java.util.Map.of(
                "size_mini", new WandDataSyncPayload.Part(com.magicboom.MagicBoom.id("bolt"), com.magicboom.MagicBoom.id("bolt"), "Pessulus"),
                "color_red", new WandDataSyncPayload.Part(com.magicboom.MagicBoom.id("bolt_fire"), com.magicboom.MagicBoom.id("bolt"), "")));
        assertEquals(payload, roundTrip(WandDataSyncPayload.STREAM_CODEC, payload));
    }

    @Test
    void wandSelectionSurvivesTheWire() {
        SelectWandSpellPayload payload = new SelectWandSpellPayload(net.minecraft.world.InteractionHand.OFF_HAND, 2);
        assertEquals(payload, roundTrip(SelectWandSpellPayload.STREAM_CODEC, payload));
    }

    @Test
    void wizardLevelSurvivesTheWire() {
        WizardLevelSyncPayload payload = new WizardLevelSyncPayload(5, 120, 300);
        assertEquals(payload, roundTrip(WizardLevelSyncPayload.STREAM_CODEC, payload));
    }

    @Test
    void openDialogueSurvivesTheWire() {
        OpenDialoguePayload payload = new OpenDialoguePayload(42, "keeper", "join_offer", java.util.List.of("join", "refuse"));
        assertEquals(payload, roundTrip(OpenDialoguePayload.STREAM_CODEC, payload));
    }

    @Test
    void dialogueChoiceSurvivesTheWire() {
        DialogueChoicePayload payload = new DialogueChoicePayload(42, "join");
        assertEquals(payload, roundTrip(DialogueChoicePayload.STREAM_CODEC, payload));
    }

    @Test
    void tooManyDialogueOptionsAreRefused() {
        OpenDialoguePayload payload = new OpenDialoguePayload(1, "keeper", "taught",
                java.util.Collections.nCopies(OpenDialoguePayload.MAX_OPTIONS + 1, "leave"));
        assertThrows(RuntimeException.class, () -> OpenDialoguePayload.STREAM_CODEC.encode(Unpooled.buffer(), payload));
    }

    @Test
    void castSpellSurvivesTheWire() {
        CastSpellPayload payload = new CastSpellPayload("Pessulus");
        assertEquals(payload, roundTrip(CastSpellPayload.STREAM_CODEC, payload));
    }

    @Test
    void overlongIncantationIsRefused() {
        CastSpellPayload payload = new CastSpellPayload("a".repeat(CastSpellPayload.MAX_LENGTH + 1));
        assertThrows(RuntimeException.class, () -> CastSpellPayload.STREAM_CODEC.encode(Unpooled.buffer(), payload));
    }

    @Test
    void feedbackSurvivesTheWire() {
        SpellFeedbackPayload payload = new SpellFeedbackPayload(CastResult.ON_COOLDOWN, "Lux", 3);
        assertEquals(payload, roundTrip(SpellFeedbackPayload.STREAM_CODEC, payload));
    }

    @Test
    void everyResultSurvivesTheWire() {
        for (CastResult result : CastResult.values()) {
            SpellFeedbackPayload payload = new SpellFeedbackPayload(result, "", 0);
            assertEquals(payload, roundTrip(SpellFeedbackPayload.STREAM_CODEC, payload));
        }
    }

    @Test
    void manaSyncSurvivesTheWire() {
        ManaSyncPayload payload = new ManaSyncPayload(12.5, 10.0);
        assertEquals(payload, roundTrip(ManaSyncPayload.STREAM_CODEC, payload));
    }
}
