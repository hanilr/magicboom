package com.magicboom.network;

import com.magicboom.item.SpellBookItem;
import com.magicboom.spell.SpellCaster;
import com.magicboom.wand.WandItem;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Registers the Magic Boom payloads on the common side. The client registers its receivers in
 * {@code client/ClientNetwork}, so this class never loads client-only code.
 */
public final class MagicBoomNetwork {
    private MagicBoomNetwork() {
    }

    public static void init() {
        // The only thing a client can ask for is a verbal cast; the server checks everything else.
        NetworkManager.registerReceiver(NetworkManager.c2s(), CastSpellPayload.TYPE, CastSpellPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player) {
                        SpellCaster.castVerbal(player, payload.text());
                    }
                }));

        // Setting a rune: the server re-checks the table, the spell and the rune item.
        NetworkManager.registerReceiver(NetworkManager.c2s(), ApplyRunePayload.TYPE, ApplyRunePayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player) {
                        com.magicboom.rune.RuneService.apply(player, payload.table(), payload.spell(), payload.rune());
                    }
                }));
        // Selecting a spell in a book: the server re-checks the hand and the book's contents.
        NetworkManager.registerReceiver(NetworkManager.c2s(), SelectBookSpellPayload.TYPE, SelectBookSpellPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player) {
                        SpellBookItem.select(player, payload.hand(), payload.spell());
                    }
                }));

        // Tuning a book spell: the server re-checks the book and clamps the numbers.
        NetworkManager.registerReceiver(NetworkManager.c2s(), TuneBookSpellPayload.TYPE, TuneBookSpellPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player) {
                        SpellBookItem.tune(player, payload.hand(), payload.spell(), payload.tuning());
                    }
                }));

        // Switching a forbidden armor ability: the server re-checks the piece and the lesson.
        NetworkManager.registerReceiver(NetworkManager.c2s(), ToggleArmorPayload.TYPE, ToggleArmorPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player && payload.slot() >= 0 && payload.slot() < 4) {
                        com.magicboom.item.ForbiddenArmor.toggle(player, com.magicboom.item.ForbiddenArmor.SLOTS.get(payload.slot()));
                    } else if (context.getPlayer() instanceof ServerPlayer player && payload.slot() == -1) {
                        var config = com.magicboom.config.ServerConfigLoader.get();
                        var costs = config.forbiddenArmor();
                        sendToPlayer(player, new ArmorCostsPayload((float) costs.sightMana(), (float) costs.flightMana(),
                                (float) costs.leapMana(), (float) costs.swiftMana()));
                    }
                }));
        NetworkManager.registerReceiver(NetworkManager.c2s(), TuneArmorPayload.TYPE, TuneArmorPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player && payload.slot() >= 0 && payload.slot() < 4) {
                        com.magicboom.item.ForbiddenArmor.tune(player, com.magicboom.item.ForbiddenArmor.SLOTS.get(payload.slot()),
                                payload.climb(), payload.percent());
                    }
                }));

        NetworkManager.registerReceiver(NetworkManager.c2s(), OpenAccessoriesPayload.TYPE, OpenAccessoriesPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player && !player.isSpectator()) {
                        player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, opener) ->
                                new com.magicboom.menu.AccessoryMenu(id, inventory, com.magicboom.item.Accessories.of(opener)),
                                net.minecraft.network.chat.Component.translatable("container.magicboom.accessories")));
                    }
                }));

        // Picking a spell in the wand's radial menu: the server re-checks the hand and the slot.
        NetworkManager.registerReceiver(NetworkManager.c2s(), SelectWandSpellPayload.TYPE, SelectWandSpellPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player) {
                        WandItem.select(player, payload.hand(), payload.index());
                    }
                }));

        // A dedicated server has no client receivers, so the server-to-client types are declared
        // here; on a client they are declared by the receivers in ClientNetwork.
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(SpellFeedbackPayload.TYPE, SpellFeedbackPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(ManaSyncPayload.TYPE, ManaSyncPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(BookDataSyncPayload.TYPE, BookDataSyncPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(LearnedSpellsSyncPayload.TYPE, LearnedSpellsSyncPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(WandDataSyncPayload.TYPE, WandDataSyncPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(WizardLevelSyncPayload.TYPE, WizardLevelSyncPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(OpenDialoguePayload.TYPE, OpenDialoguePayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(SpellFxPayload.TYPE, SpellFxPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(GuidePayload.TYPE, GuidePayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(PactPayload.TYPE, PactPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(RuneTablePayload.TYPE, RuneTablePayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(ArmorDrainPayload.TYPE, ArmorDrainPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(ArmorCostsPayload.TYPE, ArmorCostsPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(AccessoriesSyncPayload.TYPE, AccessoriesSyncPayload.STREAM_CODEC);
        }
    }

    /**
     * Sends a payload to one player, but only when the player's connection agreed to receive it.
     * A client without Magic Boom (or a fake test player) never negotiates the channel, and
     * sending anyway throws on NeoForge, which would crash the server tick.
     */
    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (NetworkManager.canPlayerReceive(player, payload.type())) {
            NetworkManager.sendToPlayer(player, payload);
        }
    }
}
