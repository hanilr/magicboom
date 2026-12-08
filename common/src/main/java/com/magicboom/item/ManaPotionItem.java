package com.magicboom.item;

import com.magicboom.data.PlayerDataStore;
import com.magicboom.mana.ManaPool;
import com.magicboom.mana.ManaService;
import com.magicboom.spell.effect.ArcaneEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * The four mana potions ({@code docs/balance.md} section 4), drunk like vanilla potions.
 */
public final class ManaPotionItem extends Item {
    /** Growth potions a player can ever drink, so maximum mana stays bounded. */
    public static final int GROWTH_LIMIT = com.magicboom.config.Balance.i("ManaPotionItem.GROWTH_LIMIT", 5);
    private static final int SURGE_TICKS = com.magicboom.config.Balance.i("ManaPotionItem.SURGE_TICKS", 200);
    private static final int DRINK_TICKS = com.magicboom.config.Balance.i("ManaPotionItem.DRINK_TICKS", 32);

    // shortcut: the restore ratios are constants, move them to the server config if packs need to tune them.
    public enum Kind {
        MINOR(com.magicboom.config.Balance.d("ManaPotionItem.MINOR", 0.5)), MAIOR(com.magicboom.config.Balance.d("ManaPotionItem.MAIOR", 1.0)), ELIXIR(com.magicboom.config.Balance.d("ManaPotionItem.ELIXIR", 1.5)), GROWTH(0.0);

        private final double ratio;

        Kind(double ratio) {
            this.ratio = ratio;
        }
    }

    private final Kind kind;

    public ManaPotionItem(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer server && kind == Kind.GROWTH && grownOut(server)) {
            server.displayClientMessage(Component.translatable("message.magicboom.potion.grown_out"), true);
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) {
            return stack;
        }
        if (kind == Kind.GROWTH) {
            if (grownOut(player)) {
                return stack;
            }
            PlayerDataStore.drinkGrowthPotion(player.serverLevel(), player.getUUID());
            ManaService.refreshMax(player);
        } else {
            ManaPool pool = ManaService.get(player);
            // Only the elixir goes past the maximum, and no potion takes overcharge away.
            double filled = kind == Kind.ELIXIR ? pool.max() * kind.ratio
                    : Math.min(pool.max(), pool.current() + pool.max() * kind.ratio);
            ManaService.set(player, Math.max(pool.current(), filled));
            if (kind == Kind.ELIXIR) {
                player.addEffect(new MobEffectInstance(ArcaneEffects.MANA_SURGE, SURGE_TICKS));
            }
        }
        if (player.hasInfiniteMaterials()) {
            return stack;
        }
        return ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE), false);
    }

    private static boolean grownOut(ServerPlayer player) {
        return PlayerDataStore.get(player.serverLevel(), player.getUUID()).growthPotionsUsed() >= GROWTH_LIMIT;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return DRINK_TICKS;
    }
}
