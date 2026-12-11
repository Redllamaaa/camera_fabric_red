package org.redllamaaa.camera.gui;

import org.redllamaaa.camera.CameraMod;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class AlbumInventoryContainer extends AbstractContainerMenu {

    private static final int ALBUM_SIZE = 54;

    private final Container albumInventory;

    public AlbumInventoryContainer(int id, Container playerInventory, Container albumInventory) {
        super(CameraMod.ALBUM_INVENTORY_CONTAINER, id);
        this.albumInventory = albumInventory;

        for (int x = 0; x < 6; x++) {
            for (int y = 0; y < 9; y++) {
                addSlot(new AlbumSlot(albumInventory, y + x * 9, 8 + y * 18, 18 + x * 18));
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 198, Slot.Section.HOTBAR));
        }
    }

    public AlbumInventoryContainer(int id, Container playerInventory) {
        this(id, playerInventory, new SimpleContainer(ALBUM_SIZE));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack result = stack.copy();
        boolean moved = index < ALBUM_SIZE
                ? moveItemStackTo(stack, ALBUM_SIZE, slots.size(), true)
                : moveItemStackTo(stack, 0, ALBUM_SIZE, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return albumInventory.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        albumInventory.stopOpen(player);
    }
}
