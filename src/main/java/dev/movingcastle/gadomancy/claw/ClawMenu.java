package dev.movingcastle.gadomancy.claw;

import dev.movingcastle.gadomancy.registry.GMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Infusion Claw's menu (original {@code ContainerInfusionClaw}): the wand slot at (80, 32), the player's inventory, and the lock
 * checkbox as menu buttons 0 (unlock) and 1 (lock). Nothing moves in or out of the slot while a run is on (the slot, shift-click). The
 * running flag and the lock reach the client through {@link ContainerData}.
 */
public final class ClawMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    /** Client side: a plain container and plain data, filled by the server's packets. */
    public ClawMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(1), new SimpleContainerData(InfusionClawEntity.DATA_SIZE));
    }

    public ClawMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(GMenus.CLAW.get(), id);
        checkContainerSize(container, 1);
        checkContainerDataCount(data, InfusionClawEntity.DATA_SIZE);
        this.container = container;
        this.data = data;
        this.addSlot(new Slot(container, 0, 80, 32) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return !ClawMenu.this.running() && InfusionClawEntity.validWand(stack);
            }

            @Override
            public boolean mayPickup(Player player) {
                return !ClawMenu.this.running();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
        this.addDataSlots(data);
    }

    public boolean running() {
        return this.data.get(InfusionClawEntity.DATA_RUNNING) != 0;
    }

    public boolean locked() {
        return this.data.get(InfusionClawEntity.DATA_LOCKED) != 0;
    }

    /** Original {@code enchantItem}: 1 locks, 0 unlocks. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if ((id == 0 || id == 1) && this.container instanceof InfusionClawEntity be) {
            be.setLocked(id == 1);
            return true;
        }
        return false;
    }

    /** Original shift-click: none while running; out of the slot to the inventory; in only a wand the slot takes. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (this.running()) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == 0) {
            if (!this.moveItemStackTo(stack, 1, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!this.slots.get(0).mayPlace(stack) || !this.moveItemStackTo(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }
}
