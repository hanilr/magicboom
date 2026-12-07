package com.magicboom.wand;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Everything a wand stack remembers, stored in the {@code magicboom:wand} item component.
 *
 * @param durability    points left; the wand cannot cast at 0 ({@code docs/design.md} section 4)
 * @param maxDurability points a repair can restore up to
 * @param failedCasts   failed casts counted since the wand last lost a point
 * @param failThreshold failed casts that cost one point; 0 until it is rolled on the first failure
 * @param selected      the active spell: 0 size, 1 texture, 2 color
 */
public record WandState(int durability, int maxDurability, int failedCasts, int failThreshold, int selected) {
    public static final int SLOTS = 3;

    public static final Codec<WandState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("durability", Integer.MAX_VALUE).forGetter(WandState::durability),
            Codec.INT.optionalFieldOf("max_durability", com.magicboom.config.ServerConfig.DEFAULTS.wandDurability()).forGetter(WandState::maxDurability),
            Codec.INT.optionalFieldOf("failed_casts", 0).forGetter(WandState::failedCasts),
            Codec.INT.optionalFieldOf("fail_threshold", 0).forGetter(WandState::failThreshold),
            Codec.INT.optionalFieldOf("selected", 0).forGetter(WandState::selected)
    ).apply(instance, WandState::clamped));

    public static final StreamCodec<ByteBuf, WandState> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WandState::durability,
            ByteBufCodecs.VAR_INT, WandState::maxDurability,
            ByteBufCodecs.VAR_INT, WandState::failedCasts,
            ByteBufCodecs.VAR_INT, WandState::failThreshold,
            ByteBufCodecs.VAR_INT, WandState::selected,
            WandState::clamped);

    public WandState {
        if (maxDurability < 0 || durability < 0 || durability > maxDurability) {
            throw new IllegalArgumentException("durability must be 0-" + maxDurability + ": " + durability);
        }
        if (failedCasts < 0 || failThreshold < 0) {
            throw new IllegalArgumentException("failed casts and threshold must not be negative");
        }
        if (selected < 0 || selected >= SLOTS) {
            throw new IllegalArgumentException("selected must be 0-" + (SLOTS - 1) + ": " + selected);
        }
    }

    /**
     * Builds a state from saved or received numbers, pulling any out-of-range value back into
     * range, so a hand-edited or corrupt stack never fails to load.
     */
    static WandState clamped(int durability, int maxDurability, int failedCasts, int failThreshold, int selected) {
        int max = Math.max(0, maxDurability);
        return new WandState(Math.clamp(durability, 0, max), max, Math.max(0, failedCasts), Math.max(0, failThreshold),
                Math.clamp(selected, 0, SLOTS - 1));
    }

    /**
     * A new, undamaged wand with the first spell active and no threshold rolled yet.
     */
    public static WandState full(int maxDurability) {
        return new WandState(maxDurability, maxDurability, 0, 0, 0);
    }

    public WandState withSelected(int slot) {
        return new WandState(durability, maxDurability, failedCasts, failThreshold, slot);
    }

    public boolean broken() {
        return durability == 0;
    }
}
