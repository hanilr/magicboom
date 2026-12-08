package com.magicboom.block;

import com.magicboom.data.PlayerDataStore;
import com.magicboom.item.ModItems;
import com.magicboom.item.SchoolItems;
import com.magicboom.spell.SpellSchool;
import com.magicboom.world.SchoolSite;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The school vault in a tower's basement ({@code docs/world.md} section 5.1): used with the
 * school's key it opens once for each player, who keeps the key and gets their own loot, a gold
 * spell book and 4–8 amethyst shards, two potions and a 10% growth potion ({@code docs/world.md}
 * section 8). The Arcanum and Ignis vaults exist so far; any other vault falls back to Arcanum.
 */
public class SchoolVaultBlock extends Block {
    /** Amethyst shards in the loot: from this many... */
    public static final int MIN_AMETHYST = com.magicboom.config.Balance.i("SchoolVaultBlock.MIN_AMETHYST", 4);
    /** ...to this many. */
    public static final int MAX_AMETHYST = com.magicboom.config.Balance.i("SchoolVaultBlock.MAX_AMETHYST", 8);

    public SchoolVaultBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        SpellSchool school = schoolAt(pos);
        if (!stack.is(keyFor(school))) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            open(serverPlayer, school, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** The school whose basement holds this vault, falling back to Arcanum elsewhere. */
    public static SpellSchool schoolAt(BlockPos pos) {
        for (SpellSchool school : SpellSchool.values()) {
            if (SchoolSite.of(school).map(site -> site.vaultPos().equals(pos)).orElse(false)) {
                return school;
            }
        }
        return SpellSchool.ARCANUM;
    }

    private static Item keyFor(SpellSchool school) {
        return switch (school) {
            case IGNIS -> SchoolItems.SCHOOL_KEY_IGNIS.get();
            case TERRA -> SchoolItems.SCHOOL_KEY_TERRA.get();
            case AER -> SchoolItems.SCHOOL_KEY_AER.get();
            case LUMEN -> SchoolItems.SCHOOL_KEY_LUMEN.get();
            case UMBRA -> SchoolItems.SCHOOL_KEY_UMBRA.get();
            default -> SchoolItems.SCHOOL_KEY_ARCANUM.get();
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(Component.translatable("message.magicboom.vault.locked"));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Opens the vault for the player: the loot the first time, a message after. Returns whether it
     * gave the loot.
     */
    public static boolean open(ServerPlayer player, SpellSchool school, BlockPos pos) {
        if (!PlayerDataStore.openVault(player.serverLevel(), player.getUUID(), school)) {
            player.sendSystemMessage(Component.translatable("message.magicboom.vault.empty"));
            return false;
        }
        int amethyst = MIN_AMETHYST + player.getRandom().nextInt(MAX_AMETHYST - MIN_AMETHYST + 1);
        give(player, new ItemStack(ModItems.GOLD_SPELL_BOOK.get()));
        give(player, new ItemStack(Items.AMETHYST_SHARD, amethyst));
        give(player, new ItemStack(ModItems.POTIO_MINOR.get()));
        give(player, new ItemStack(ModItems.POTIO_MAIOR.get()));
        if (player.getRandom().nextInt(10) == 0) {
            give(player, new ItemStack(ModItems.POTIO_GROWTH.get()));
        }
        player.serverLevel().playSound(null, pos, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 1.0F, 1.0F);
        player.sendSystemMessage(Component.translatable("message.magicboom.vault.opened"));
        return true;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack) && !stack.isEmpty()) {
            player.drop(stack, false);
        }
    }
}
