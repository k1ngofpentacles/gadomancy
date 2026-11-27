package dev.movingcastle.gadomancy.packager;

import dev.movingcastle.gadomancy.registry.GMenus;
import javax.annotation.Nullable;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The packager's menu (original {@code ContainerArcanePackager}): nine content slots in a 3x3 grid, leather, string and the output, then the
 * player's inventory. The checkboxes are menu buttons 0-5 (essentia on/off, auto-start on/off, disguise on/off); progress, settings and
 * the essentia amount reach the client through {@link ContainerData}.
 */
public final class PackagerMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;
    @Nullable
    private final ArcanePackagerEntity be;

    /** Client side: a plain container and plain data, filled by the server's packets. */
    public PackagerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(ArcanePackagerEntity.SLOTS), new SimpleContainerData(ArcanePackagerEntity.DATA_SIZE), null);
    }

    public PackagerMenu(int id, Inventory inventory, Container container, ContainerData data, @Nullable ArcanePackagerEntity be) {
        super(GMenus.PACKAGER.get(), id);
        checkContainerSize(container, ArcanePackagerEntity.SLOTS);
        checkContainerDataCount(data, ArcanePackagerEntity.DATA_SIZE);
        this.container = container;
        this.data = data;
        this.be = be;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new Slot(container, col + row * 3, 16 + 18 * col, 42 + row * 23));
            }
        }
        this.addSlot(new FilteredSlot(container, ArcanePackagerEntity.SLOT_LEATHER, 95, 33));
        this.addSlot(new FilteredSlot(container, ArcanePackagerEntity.SLOT_STRING, 113, 33));
        this.addSlot(new FilteredSlot(container, ArcanePackagerEntity.SLOT_OUTPUT, 160, 64));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 16 + col * 18, 151 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 16 + col * 18, 209));
        }
        this.addDataSlots(data);
    }

    private static final class FilteredSlot extends Slot {
        private final Container filter;
        private final int index;

        FilteredSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
            this.filter = container;
            this.index = index;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return this.filter.canPlaceItem(this.index, stack);
        }
    }

    public int progress() {
        return this.data.get(0);
    }

    public boolean useEssentia() {
        return (this.data.get(1) & 2) != 0;
    }

    public boolean autoStart() {
        return (this.data.get(1) & 1) != 0;
    }

    public boolean disguise() {
        return (this.data.get(1) & 4) != 0;
    }

    public int essentia() {
        return this.data.get(2);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.be == null || id < 0 || id > 5) {
            return false;
        }
        this.be.applyButton(id);
        return true;
    }

    /** Original shift-click rules: out of the packager to the inventory; in, leather and string to their slots while they have room, the rest to the nine. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int size = ArcanePackagerEntity.SLOTS;
        if (index < size) {
            if (!this.moveItemStackTo(stack, size, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            int special = stack.is(Items.LEATHER) ? ArcanePackagerEntity.SLOT_LEATHER
                    : stack.is(Items.STRING) ? ArcanePackagerEntity.SLOT_STRING : -1;
            if (special != -1 && (this.container.getItem(special).isEmpty() || this.container.getItem(special).getCount() < 64)) {
                this.moveItemStackTo(stack, special, special + 1, false);
                if (stack.isEmpty()) {
                    slot.setByPlayer(ItemStack.EMPTY);
                } else {
                    slot.setChanged();
                }
                return ItemStack.EMPTY;
            }
            if (!this.moveItemStackTo(stack, 0, size - 3, false)) {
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
