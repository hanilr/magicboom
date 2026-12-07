package com.magicboom.network;

import com.magicboom.MagicBoom;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Server to client: draw a spell. One packet per effect; the client builds all of its particles.
 *
 * @param impact   false when the spell is cast, true when its projectile lands
 * @param caster   the caster's entity id, or -1
 * @param from     where it starts (the caster's eyes), or the point of impact
 * @param to       where it is aimed
 * @param targets  entity ids the spell landed on, in order
 * @param radius   the spell's radius at the cast's power
 * @param duration ticks its lasting part stays
 */
public record SpellFxPayload(ResourceLocation spell, boolean impact, int caster, Vec3 from, Vec3 to, List<Integer> targets,
                             float radius, int duration) implements CustomPacketPayload {
    public static final Type<SpellFxPayload> TYPE = new Type<>(MagicBoom.id("spell_fx"));
    private static final int MAX_TARGETS = 32;

    public static final StreamCodec<RegistryFriendlyByteBuf, SpellFxPayload> STREAM_CODEC =
            StreamCodec.of((buffer, payload) -> payload.write(buffer), SpellFxPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(spell);
        buffer.writeBoolean(impact);
        buffer.writeInt(caster);
        buffer.writeVec3(from);
        buffer.writeVec3(to);
        int count = Math.min(targets.size(), MAX_TARGETS);
        buffer.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            buffer.writeVarInt(targets.get(i));
        }
        buffer.writeFloat(radius);
        buffer.writeVarInt(duration);
    }

    private static SpellFxPayload read(FriendlyByteBuf buffer) {
        ResourceLocation spell = buffer.readResourceLocation();
        boolean impact = buffer.readBoolean();
        int caster = buffer.readInt();
        Vec3 from = buffer.readVec3();
        Vec3 to = buffer.readVec3();
        int count = Math.min(buffer.readVarInt(), MAX_TARGETS);
        List<Integer> targets = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            targets.add(buffer.readVarInt());
        }
        return new SpellFxPayload(spell, impact, caster, from, to, targets, buffer.readFloat(), buffer.readVarInt());
    }

    @Override
    public Type<SpellFxPayload> type() {
        return TYPE;
    }
}
