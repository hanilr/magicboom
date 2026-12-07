package com.magicboom.item;

import com.magicboom.network.GuidePayload;
import com.magicboom.network.MagicBoomNetwork;
import com.magicboom.spell.SpellRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Comparator;

/** The guide book: right-click to read how magic works and what every spell does. */
public class GuideBookItem extends Item {
    public GuideBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer reader) {
            MagicBoomNetwork.sendToPlayer(reader, pages());
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    /** Every loaded spell, grouped by school and then by name. */
    public static GuidePayload pages() {
        return new GuidePayload(SpellRegistry.INSTANCE.all().stream()
                .map(spell -> new GuidePayload.Entry(spell.id(), spell.displayName().orElse(""),
                        spell.school().getSerializedName(), spell.manaCost(), spell.cooldownTicks(), spell.forbidden()))
                .sorted(Comparator.comparing(GuidePayload.Entry::school).thenComparing(entry -> entry.spell().getPath()))
                .toList());
    }
}
