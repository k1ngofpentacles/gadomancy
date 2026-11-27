package dev.movingcastle.gadomancy.dropper;

import com.leclowndu93150.thaumaturge.content.crucible.BlockEntityCrucible;
import dev.movingcastle.gadomancy.registry.GBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * The dropper's block entity (original {@code TileArcaneDropper}). Its inventory is the item entities in a 3x3x3 box centred two blocks in
 * front of the open face, plus {@link #EMPTY_SLOTS} empty slots: inserting into an empty slot drops the stack at the open face, extracting
 * shrinks an item entity.
 *
 * <p><b>Cost.</b> The list of item entities is cached: it is refreshed at most once per game tick when something asks for it, and by the
 * ticker every 20 ticks (the original's refresh, which also updated comparators when the box held something now or before). An empty
 * box with nobody asking costs one entity query per 20 ticks.
 *
 * <p><b>Merge trick.</b> The original's {@code removedEntity} bookkeeping (put an entity back when a hopper's partial extract is followed by
 * an insert of the remainder) is not ported: this handler shrinks the entity's stack directly, which gives the same items.
 */
public final class ArcaneDropperEntity extends BlockEntity {
    public static final int EMPTY_SLOTS = 10;
    public static final int SLOT_LIMIT = 64;
    public static final int REFRESH_PERIOD = 20;
    private static final double HALF_BOX = 1.5;
    private static final int PICKUP_DELAY = 3;

    @Nullable
    private UUID owner;
    private final Handler handler = new Handler();
    private List<ItemEntity> items = new ArrayList<>();
    private long refreshedAt = Long.MIN_VALUE;
    private int count;
    private int lastSize;

    public ArcaneDropperEntity(BlockPos pos, BlockState state) {
        super(GBlocks.ARCANE_DROPPER_BE.get(), pos, state);
    }

    public IItemHandler handler() {
        return this.handler;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        this.setChanged();
    }

    @Nullable
    public UUID owner() {
        return this.owner;
    }

    public Direction facing() {
        return this.getBlockState().getValue(ArcaneDropperBlock.FACING);
    }

    /** The 3x3x3 box: centred two blocks in front, 1.5 each way. */
    public AABB box() {
        return boxOf(this.worldPosition, this.facing());
    }

    public static AABB boxOf(BlockPos pos, Direction facing) {
        double x = pos.getX() + facing.getStepX() * 2 + 0.5;
        double y = pos.getY() + facing.getStepY() * 2 + 0.5;
        double z = pos.getZ() + facing.getStepZ() * 2 + 0.5;
        return new AABB(x - HALF_BOX, y - HALF_BOX, z - HALF_BOX, x + HALF_BOX, y + HALF_BOX, z + HALF_BOX);
    }

    /** Where inserted items appear: the front face ({@code dropItem}: block centre + half a block outward, a quarter up from the floor). */
    public Vec3 dropPoint() {
        Direction side = this.facing();
        return new Vec3(this.worldPosition.getX() + 0.5 + side.getStepX() * 0.5, this.worldPosition.getY() + 0.25 + side.getStepY() * 0.5,
                this.worldPosition.getZ() + 0.5 + side.getStepZ() * 0.5);
    }

    // ------------------------------------------------------------------ cache

    private List<ItemEntity> items() {
        if (this.level != null && this.level.getGameTime() != this.refreshedAt) {
            this.refresh();
        } else {
            this.items.removeIf(ItemEntity::isRemoved);   // an entity picked up or merged since the cache was made
        }
        return this.items;
    }

    private void refresh() {
        this.items = new ArrayList<>(this.level.getEntitiesOfClass(ItemEntity.class, this.box(), e -> !e.isRemoved() && !e.getItem().isEmpty()));
        this.refreshedAt = this.level.getGameTime();
    }

    /** Comparator output of the handler (as {@code Container.calcRedstoneFromInventory}). */
    public int comparatorSignal() {
        return ItemHandlerHelper.calcRedstoneFromInventory(this.handler);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ArcaneDropperEntity be) {
        if (++be.count < REFRESH_PERIOD) {
            return;
        }
        be.count = 0;
        be.refresh();
        int size = be.items.size();
        if (size != 0 || be.lastSize != 0) {
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
        be.lastSize = size;
    }

    // ------------------------------------------------------------------ saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    // ------------------------------------------------------------------ the inventory

    private final class Handler implements IItemHandler {
        @Override
        public int getSlots() {
            return ArcaneDropperEntity.this.items().size() + EMPTY_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            List<ItemEntity> list = ArcaneDropperEntity.this.items();
            return slot >= 0 && slot < list.size() ? list.get(slot).getItem() : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return SLOT_LIMIT;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return true;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || slot < 0 || slot >= this.getSlots() || ArcaneDropperEntity.this.level == null) {
                return stack;
            }
            List<ItemEntity> list = ArcaneDropperEntity.this.items();
            if (slot < list.size()) {
                // merge into the entity already there (what a hopper does with a non-empty slot)
                ItemEntity entity = list.get(slot);
                ItemStack held = entity.getItem();
                if (!ItemStack.isSameItemSameComponents(held, stack)) {
                    return stack;
                }
                int room = Math.min(held.getMaxStackSize(), SLOT_LIMIT) - held.getCount();
                if (room <= 0) {
                    return stack;
                }
                int moved = Math.min(room, stack.getCount());
                if (!simulate) {
                    entity.setItem(held.copyWithCount(held.getCount() + moved));
                }
                return moved >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved);
            }
            ItemStack offered = stack.copyWithCount(Math.min(stack.getCount(), Math.min(stack.getMaxStackSize(), SLOT_LIMIT)));
            ItemStack left = stack.getCount() > offered.getCount() ? stack.copyWithCount(stack.getCount() - offered.getCount()) : ItemStack.EMPTY;
            if (simulate) {
                return left;
            }
            ItemStack toDrop = ArcaneDropperEntity.this.offerToCrucible(offered);
            if (!toDrop.isEmpty()) {
                ArcaneDropperEntity.this.drop(toDrop);
            }
            return left;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            List<ItemEntity> list = ArcaneDropperEntity.this.items();
            if (amount <= 0 || slot < 0 || slot >= list.size()) {
                return ItemStack.EMPTY;
            }
            ItemEntity entity = list.get(slot);
            if (entity.isRemoved() || entity.hasPickUpDelay()) {
                return ItemStack.EMPTY;
            }
            ItemStack held = entity.getItem();
            int taken = Math.min(amount, held.getCount());
            if (taken <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack out = held.copyWithCount(taken);
            if (!simulate) {
                if (taken >= held.getCount()) {
                    entity.discard();
                    list.remove(slot);
                } else {
                    entity.setItem(held.copyWithCount(held.getCount() - taken));
                }
            }
            return out;
        }
    }

    /**
     * Q8 (a): when the drop point lies in a crucible and the owner is online, the crucible gets the stack as that owner (the host's automation
     * path) and its crafted output comes out of the crucible as for a thrown item; only what it did not take is returned to be dropped.
     */
    private ItemStack offerToCrucible(ItemStack stack) {
        if (!(this.level instanceof ServerLevel server) || this.owner == null) {
            return stack;
        }
        if (!(server.getBlockEntity(BlockPos.containing(this.dropPoint())) instanceof BlockEntityCrucible crucible)) {
            return stack;
        }
        ServerPlayer player = null;
        for (ServerPlayer online : server.getServer().getPlayerList().getPlayers()) {   // online on this server, whatever level they stand in
            if (online.getUUID().equals(this.owner)) {
                player = online;
                break;
            }
        }
        if (player == null) {
            return stack;
        }
        // The host's smelt loop advances its index and lowers its count together, so one call takes about half the stack
        // (BlockEntityCrucible.attemptSmelt): call again while it keeps taking, so the whole stack goes in as one thrown stack would.
        ItemStack rest = stack.copy();
        while (!rest.isEmpty()) {
            int before = rest.getCount();
            ItemStack next = crucible.attemptSmeltForAutomation(rest, player, crucible::ejectItem, false);
            rest = next == null ? ItemStack.EMPTY : next;
            if (rest.getCount() >= before) {
                break;
            }
        }
        return rest;
    }

    private void drop(ItemStack stack) {
        Vec3 at = this.dropPoint();
        Direction side = this.facing();
        List<ItemEntity> list = this.items();   // before the new entity exists, so a refresh does not list it twice
        ItemEntity entity = new ItemEntity(this.level, at.x, at.y, at.z, stack.copy());
        entity.setDeltaMovement(side.getStepX() * 0.1, side.getStepY() * 0.1, side.getStepZ() * 0.1);
        entity.setPickUpDelay(PICKUP_DELAY);
        this.level.addFreshEntity(entity);
        list.add(entity);
    }
}
