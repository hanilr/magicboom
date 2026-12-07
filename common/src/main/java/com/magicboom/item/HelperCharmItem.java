package com.magicboom.item;

import com.magicboom.entity.Helper;
import com.magicboom.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Calls a helper onto the clicked block; that spot becomes the middle of its work. */
public class HelperCharmItem extends Item {
    public HelperCharmItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!context.getLevel().isClientSide()) {
            BlockPos spot = context.getClickedPos().relative(context.getClickedFace());
            Helper helper = ModEntities.HELPER.get().create(context.getLevel());
            helper.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, context.getRotation(), 0.0F);
            helper.bind(spot);
            context.getLevel().addFreshEntity(helper);
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }
}
