package com.magicboom.menu;

import com.magicboom.MagicBoom;
import com.magicboom.block.ModBlocks;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.item.ModDataComponents;
import com.magicboom.wand.WandItem;
import com.magicboom.wand.WandRepair;
import com.magicboom.wand.WandState;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The wand repair table ({@code docs/systems.md} section 2): a wand and wand plant planks in, the
 * repaired wand out. Taking it uses one plank per restored point. The table keeps nothing; inputs
 * go back to the player when the menu closes.
 */
public class WandRepairMenu extends AbstractContainerMenu {
    /** The planks the table takes: those of the eight wand plants (owner decision, 2026-11-30). */
    public static final TagKey<Item> WAND_PLANKS = TagKey.create(Registries.ITEM, MagicBoom.id("wand_planks"));

    public static final int RESULT_SLOT = 2;
    private static final int WAND_SLOT = 0;
    private static final int PLANK_SLOT = 1;
    private static final int INVENTORY_START = 3;
    private static final int INVENTORY_END = INVENTORY_START + 36;

    // Slot positions inside the 176x166 screen: [ wand ] + [ planks ] => [ out ].
    static final int WAND_X = 38;
    static final int PLANK_X = 74;
    static final int RESULT_X = 126;
    static final int ROW_Y = 35;

    private final ContainerLevelAccess access;
    private final Container inputs = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            WandRepairMenu.this.slotsChanged(this);
        }
    };
    private final ResultContainer result = new ResultContainer();

    /**
     * The client's copy, opened by the server.
     */
    public WandRepairMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public WandRepairMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenus.WAND_REPAIR.get(), id);
        this.access = access;
        addSlot(new Slot(inputs, WAND_SLOT, WAND_X, ROW_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof WandItem;
            }
        });
        addSlot(new Slot(inputs, PLANK_SLOT, PLANK_X, ROW_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(WAND_PLANKS);
            }
        });
        addSlot(new Slot(result, 0, RESULT_X, ROW_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                ItemStack wand = inputs.getItem(WAND_SLOT);
                int used = WandRepair.planksUsed(WandItem.state(wand, ServerConfigLoader.get()), inputs.getItem(PLANK_SLOT).getCount());
                inputs.removeItem(PLANK_SLOT, used);
                inputs.removeItem(WAND_SLOT, 1);
                super.onTake(player, stack);
            }
        });
        MenuSlots.addPlayerInventory(this::addSlot, inventory);
    }

    /**
     * Works the repaired wand out again on the server whenever an input changes.
     */
    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container == inputs) {
            access.execute((level, pos) -> result.setItem(0, repairedWand()));
        }
    }

    private ItemStack repairedWand() {
        ItemStack wand = inputs.getItem(WAND_SLOT);
        ItemStack planks = inputs.getItem(PLANK_SLOT);
        if (!(wand.getItem() instanceof WandItem) || !planks.is(WAND_PLANKS)) {
            return ItemStack.EMPTY;
        }
        WandState state = WandItem.state(wand, ServerConfigLoader.get());
        if (WandRepair.planksUsed(state, planks.getCount()) == 0) {
            return ItemStack.EMPTY;
        }
        ItemStack repaired = wand.copyWithCount(1);
        repaired.set(ModDataComponents.WAND.get(), WandRepair.repaired(state, planks.getCount()));
        return repaired;
    }

    /**
     * Shift-click: the result goes into the inventory; an input goes back to the inventory; a wand
     * or planks from the inventory go into their slot.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        if (index == RESULT_SLOT) {
            ItemStack repaired = stack.copy();
            if (moveItemStackTo(stack, INVENTORY_START, INVENTORY_END, true)) {
                slot.onTake(player, repaired);
            }
            return ItemStack.EMPTY;
        }
        ItemStack original = stack.copy();
        if (index < RESULT_SLOT) {
            if (!moveItemStackTo(stack, INVENTORY_START, INVENTORY_END, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, WAND_SLOT, PLANK_SLOT + 1, false)) {
            return ItemStack.EMPTY;
        }
        slot.setChanged();
        return original;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, inputs));
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.WAND_REPAIR_TABLE.get());
    }
}
