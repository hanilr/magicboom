package com.magicboom.item;

import com.magicboom.spell.SpellSchool;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * The school crystal set into a wand, a spell book or a uniform piece. While the item is held or
 * worn, that school's spells are stronger by {@link #PER_LEVEL} for each level, up to
 * {@link #MAX_BONUS} over everything the caster carries.
 */
public record Crystal(SpellSchool school, int level) {
    public static final int MAX_LEVEL = 3;
    public static final double PER_LEVEL = 0.05;
    public static final double MAX_BONUS = 0.5;

    public static final Codec<Crystal> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SpellSchool.CODEC.fieldOf("school").forGetter(Crystal::school),
            Codec.intRange(1, MAX_LEVEL).fieldOf("level").forGetter(Crystal::level)
    ).apply(instance, Crystal::new));
    public static final StreamCodec<ByteBuf, Crystal> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(index -> SpellSchool.values()[index], SpellSchool::ordinal), Crystal::school,
            ByteBufCodecs.VAR_INT, Crystal::level,
            Crystal::new);

    /** The power multiplier the caster's crystals give a spell of the school. */
    public static double power(LivingEntity caster, SpellSchool school) {
        double bonus = 0.0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = caster.getItemBySlot(slot);
            Crystal crystal = stack.get(ModDataComponents.CRYSTAL.get());
            if (crystal != null && crystal.school() == school) {
                bonus += crystal.level() * PER_LEVEL;
            }
        }
        return 1.0 + Math.min(MAX_BONUS, bonus);
    }
}
