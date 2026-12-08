package com.magicboom.menu;

import com.magicboom.item.Accessories;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The four accessory slots over the player's inventory. */
public class AccessoryMenu extends AbstractContainerMenu {
    private static final int LEFT = 53;
    private static final int ROW_Y = 35;

    /** The client's side: the server's menu sync fills these slots. */
    public AccessoryMenu(int id, Inventory inventory) {
        this(id, inventory, new net.minecraft.world.SimpleContainer(Accessories.SIZE));
    }

    public AccessoryMenu(int id, Inventory inventory, Container accessories) {
        super(ModMenus.ACCESSORIES.get(), id);
        for (int slot = 0; slot < Accessories.SIZE; slot++) {
            addSlot(new Slot(accessories, slot, LEFT + slot * 18, ROW_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(Accessories.TAG);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        MenuSlots.addPlayerInventory(this::addSlot, inventory);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < Accessories.SIZE
                ? moveItemStackTo(stack, Accessories.SIZE, slots.size(), true)
                : moveItemStackTo(stack, 0, Accessories.SIZE, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive();
    }
}
