package com.magicboom.client;

import com.magicboom.network.BookDataSyncPayload;
import com.magicboom.network.LearnedSpellsSyncPayload;
import com.magicboom.network.ManaSyncPayload;
import com.magicboom.network.SpellFeedbackPayload;
import com.magicboom.network.WandDataSyncPayload;
import com.magicboom.network.WizardLevelSyncPayload;
import com.magicboom.network.OpenDialoguePayload;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.Minecraft;

/**
 * Client receivers for the server-to-client payloads.
 */
public final class ClientNetwork {
    private ClientNetwork() {
    }

    public static void init() {
        NetworkManager.registerReceiver(NetworkManager.s2c(), ManaSyncPayload.TYPE, ManaSyncPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> ClientManaState.receive(payload.current(), payload.max(), net.minecraft.Util.getMillis())));
        NetworkManager.registerReceiver(NetworkManager.s2c(), SpellFeedbackPayload.TYPE, SpellFeedbackPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> CastFeedback.show(payload)));
        NetworkManager.registerReceiver(NetworkManager.s2c(), BookDataSyncPayload.TYPE, BookDataSyncPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> ClientBookData.updateBooks(payload)));
        NetworkManager.registerReceiver(NetworkManager.s2c(), LearnedSpellsSyncPayload.TYPE, LearnedSpellsSyncPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> ClientBookData.updateLearned(payload.spells())));
        NetworkManager.registerReceiver(NetworkManager.s2c(), WandDataSyncPayload.TYPE, WandDataSyncPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> ClientWandData.update(payload)));
        NetworkManager.registerReceiver(NetworkManager.s2c(), com.magicboom.network.ArmorDrainPayload.TYPE,
                com.magicboom.network.ArmorDrainPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> ManaHud.drain(payload.net())));
        NetworkManager.registerReceiver(NetworkManager.s2c(), com.magicboom.network.ArmorCostsPayload.TYPE,
                com.magicboom.network.ArmorCostsPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> ArmorAbilities.costs(payload)));
        NetworkManager.registerReceiver(NetworkManager.s2c(), com.magicboom.network.AccessoriesSyncPayload.TYPE,
                com.magicboom.network.AccessoriesSyncPayload.STREAM_CODEC, (payload, context) -> context.queue(() -> {
                    for (int slot = 0; slot < payload.items().size() && slot < com.magicboom.item.Accessories.SIZE; slot++) {
                        com.magicboom.item.Accessories.of(context.getPlayer()).setItem(slot, payload.items().get(slot));
                    }
                }));
        NetworkManager.registerReceiver(NetworkManager.s2c(), WizardLevelSyncPayload.TYPE, WizardLevelSyncPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> ClientWizardState.update(payload.level(), payload.xp(), payload.xpToNext())));
        NetworkManager.registerReceiver(NetworkManager.s2c(), com.magicboom.network.SpellFxPayload.TYPE, com.magicboom.network.SpellFxPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> com.magicboom.client.fx.SpellRecipes.play(payload)));
        com.magicboom.client.fx.WorldFx.init();
        NetworkManager.registerReceiver(NetworkManager.s2c(), com.magicboom.network.RuneTablePayload.TYPE, com.magicboom.network.RuneTablePayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
                    client.setScreen(new RuneScreen(payload, client.screen instanceof RuneScreen open ? open : null));
                }));
        NetworkManager.registerReceiver(NetworkManager.s2c(), com.magicboom.network.PactPayload.TYPE, com.magicboom.network.PactPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> net.minecraft.client.Minecraft.getInstance().setScreen(new PactScreen(payload.spells()))));
        NetworkManager.registerReceiver(NetworkManager.s2c(), com.magicboom.network.GuidePayload.TYPE, com.magicboom.network.GuidePayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> net.minecraft.client.Minecraft.getInstance().setScreen(new GuideScreen(payload.spells()))));
        NetworkManager.registerReceiver(NetworkManager.s2c(), OpenDialoguePayload.TYPE, OpenDialoguePayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> Minecraft.getInstance().setScreen(new DialogueScreen(payload))));
    }
}
