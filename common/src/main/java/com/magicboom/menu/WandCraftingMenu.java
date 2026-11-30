package com.magicboom.menu;

import com.magicboom.block.ModBlocks;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.wand.WandParts;
import com.magicboom.wand.WandRecipe;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The wand crafting table ({@code docs/systems.md} section 1): size core, texture material, and
 * color material in three slots, the finished wand in the fourth. Taking the wand uses one of each
 * input. The table keeps nothing; inputs go back to the player when the menu closes.
 */
public class WandCraftingMenu extends AbstractContainerMenu {
    public static final int RESULT_SLOT = 3;
    private static final int INPUTS = 3;
    private static final int INVENTORY_START = 4;
    private static final int INVENTORY_END = INVENTORY_START + 36;

    // Slot positions inside the 176x166 screen: [ 1 ] + [ 2 ] + [ 3 ] => [ out ].
    static final int[] INPUT_X = {20, 56, 92};
    static final int RESULT_X = 144;
    static final int ROW_Y = 35;

    private final ContainerLevelAccess access;
    private final Container inputs = new SimpleContainer(INPUTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            WandCraftingMenu.this.slotsChanged(this);
        }
    };
    private final ResultContainer result = new ResultContainer();

    /**
     * The client's copy, opened by the server.
     */
    public WandCraftingMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public WandCraftingMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenus.WAND_CRAFTING.get(), id);
        this.access = access;
        for (int slot = 0; slot < INPUTS; slot++) {
            addSlot(new Slot(inputs, slot, INPUT_X[slot], ROW_Y));
        }
        addSlot(new Slot(result, 0, RESULT_X, ROW_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                for (int input = 0; input < INPUTS; input++) {
                    inputs.removeItem(input, 1);
                }
                super.onTake(player, stack);
            }
        });
        MenuSlots.addPlayerInventory(this::addSlot, inventory);
    }

    /**
     * Works the result out again on the server whenever an input changes; the client is told
     * through the normal slot sync.
     */
    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container == inputs) {
            access.execute((level, pos) -> result.setItem(0, WandRecipe.result(inputs.getItem(0), inputs.getItem(1),
                    inputs.getItem(2), WandParts.INSTANCE, ServerConfigLoader.get().wandDurability())));
        }
    }

    /**
     * Shift-click: the result crafts once into the inventory; an input goes back to the inventory;
     * an inventory item goes into the input slot of its kind.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        if (index == RESULT_SLOT) {
            ItemStack crafted = stack.copy();
            if (moveItemStackTo(stack, INVENTORY_START, INVENTORY_END, true)) {
                slot.onTake(player, crafted);
            }
            // Empty stops vanilla from repeating the move, so one shift-click crafts one wand.
            return ItemStack.EMPTY;
        }
        ItemStack original = stack.copy();
        if (index < INPUTS) {
            if (!moveItemStackTo(stack, INVENTORY_START, INVENTORY_END, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            int target = WandRecipe.slotFor(stack, WandParts.INSTANCE);
            if (target < 0 || !moveItemStackTo(stack, target, target + 1, false)) {
                return ItemStack.EMPTY;
            }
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
        return stillValid(access, player, ModBlocks.WAND_CRAFTING_TABLE.get());
    }
}
