package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: the player's wizard level for the HUD.
 *
 * @param xpToNext XP the next level needs; 0 at the level cap
 */
public record WizardLevelSyncPayload(int level, int xp, int xpToNext) implements CustomPacketPayload {
    public static final Type<WizardLevelSyncPayload> TYPE = new Type<>(MagicBoom.id("wizard_level_sync"));

    public static final StreamCodec<ByteBuf, WizardLevelSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WizardLevelSyncPayload::level,
            ByteBufCodecs.VAR_INT, WizardLevelSyncPayload::xp,
            ByteBufCodecs.VAR_INT, WizardLevelSyncPayload::xpToNext,
            WizardLevelSyncPayload::new);

    @Override
    public Type<WizardLevelSyncPayload> type() {
        return TYPE;
    }
}
