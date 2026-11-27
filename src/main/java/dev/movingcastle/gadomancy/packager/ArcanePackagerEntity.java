package dev.movingcastle.gadomancy.packager;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import dev.movingcastle.gadomancy.registry.GBlocks;
import dev.movingcastle.gadomancy.registry.GItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The arcane packager (original {@code TileArcanePackager}, a {@code TileJarFillable}): twelve slots (nine contents, leather, string,
 * output), an essentia store of fabrico only (at most 8) filled from a tube on the top face at twice a jar's suction, and the three
 * settings. It extends the host's jar block entity for the tube side (the original extended the TC4 jar the same way).
 *
 * <p><b>Idle cost.</b> Packing is event driven: starting (a rising redstone edge or auto-start) happens in {@link #setChanged()}, which every
 * change of contents, essentia or settings goes through, and in {@link #risingEdge()}. The ticker only counts {@code progress} while it is
 * 0..47 and otherwise leaves the host's self-fill (a counter and one comparison when the store is full).
 */
public final class ArcanePackagerEntity extends AbstractBlockEntityJar implements WorldlyContainer, MenuProvider {
    public static final ResourceKey<IAspect> ASPECT = TTAspects.FABRICO;
    public static final int CAPACITY = 8;
    public static final int ESSENTIA_COST = 4;
    public static final int PACK_TICKS = 47;
    public static final int SLOTS = 12;
    public static final int SLOT_LEATHER = 9;
    public static final int SLOT_STRING = 10;
    public static final int SLOT_OUTPUT = 11;
    /** Menu data: progress, settings bits, essentia amount. */
    public static final int DATA_SIZE = 3;

    private final NonNullList<ItemStack> contents = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private int progress = -1;
    private boolean autoStart;
    private boolean useEssentia;
    private boolean disguise;
    private boolean checking;

    public ArcanePackagerEntity(BlockPos pos, BlockState state) {
        super(GBlocks.ARCANE_PACKAGER_BE.get(), pos, state);
    }

    // ------------------------------------------------------------------ progress and settings

    /** -1 while idle, 0..47 while packing (the client counts it up to 46 itself; the server syncs on start and finish). */
    public int getProgress() {
        return this.progress;
    }

    public boolean autoStart() {
        return this.autoStart;
    }

    public boolean useEssentia() {
        return this.useEssentia;
    }

    public boolean disguise() {
        return this.disguise;
    }

    /** Settings bits as the original saved them: 1 auto-start, 2 essentia, 4 disguise. */
    public int settingsBits() {
        return (this.autoStart ? 1 : 0) | (this.useEssentia ? 2 : 0) | (this.disguise ? 4 : 0);
    }

    /** The menu's checkbox button ids 0-5 ({@code Container.enchantItem}): essentia on/off, auto-start on/off, disguise on/off. */
    public void applyButton(int id) {
        switch (id) {
            case 0 -> this.useEssentia = true;
            case 1 -> this.useEssentia = false;
            case 2 -> this.autoStart = true;
            case 3 -> this.autoStart = false;
            case 4 -> this.disguise = true;
            case 5 -> this.disguise = false;
            default -> {
                return;
            }
        }
        this.setChangedAndSync();
    }

    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> ArcanePackagerEntity.this.progress;
                case 1 -> ArcanePackagerEntity.this.settingsBits();
                default -> ArcanePackagerEntity.this.amount();
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_SIZE;
        }
    };

    // ------------------------------------------------------------------ the host's essentia store: fabrico only, 8, twice the suction

    @Override
    public int capacity() {
        return CAPACITY;
    }

    @Override
    protected boolean refuses(ResourceKey<IAspect> key) {
        return !ASPECT.equals(key) || super.refuses(key);
    }

    @Override
    protected int pullStrength() {
        return super.pullStrength() * 2;
    }

    @Override
    public int pullThreshold() {
        return super.pullThreshold() * 2;
    }

    /** The host's self-fill reads the filter field itself, so it is set before the first pull. */
    private void ensureFilter() {
        if (this.aspectFilterKey() == null) {
            this.setAspectFilter(ASPECT);
        }
    }

    // ------------------------------------------------------------------ ticking

    public static void tick(Level level, BlockPos pos, BlockState state, ArcanePackagerEntity be) {
        if (level.isClientSide()) {
            if (be.progress >= 0 && be.progress < 46) {
                be.progress++;
            }
            return;
        }
        be.ensureFilter();
        if (be.progress >= 0) {
            if (be.progress >= PACK_TICKS) {
                be.doPack();
                be.progress = -1;
                be.setChangedAndSync();
            } else {
                be.progress++;
            }
        }
        AbstractBlockEntityJar.serverTick(level, pos, state, be);
    }

    /** A rising edge on the redstone signal (the block calls this). */
    public void risingEdge() {
        if (this.canPack()) {
            this.progress = 0;
            this.setChangedAndSync();
        }
    }

    /** Any change (contents, essentia, settings) can make auto-start possible: the original polled every 5 ticks, this asks on the change. */
    @Override
    public void setChanged() {
        super.setChanged();
        if (!this.checking && this.level != null && !this.level.isClientSide() && this.autoStart && this.progress < 0 && this.canPack()) {
            this.checking = true;
            try {
                this.progress = 0;
                this.setChangedAndSync();
            } finally {
                this.checking = false;
            }
        }
    }

    public boolean canPack() {
        if (!this.contents.get(SLOT_OUTPUT).isEmpty()) {
            return false;
        }
        boolean any = false;
        for (int i = 0; i < 9; i++) {
            if (!this.contents.get(i).isEmpty()) {
                any = true;
                break;
            }
        }
        if (!any) {
            return false;
        }
        if (this.useEssentia) {
            return this.amount() >= ESSENTIA_COST;
        }
        return this.contents.get(SLOT_LEATHER).is(Items.LEATHER) && this.contents.get(SLOT_STRING).is(Items.STRING);
    }

    private void doPack() {
        if (!this.canPack() || !(this.level instanceof ServerLevel server)) {
            return;
        }
        List<ItemStack> in = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            if (!this.contents.get(i).isEmpty()) {
                in.add(this.contents.get(i));
            }
        }
        Optional<PackageContents> built = PackageItem.build(in, server.registryAccess());
        if (built.isPresent()) {
            Item item = this.disguise
                    ? (this.useEssentia ? GItems.DISGUISED_PACKAGE_ESSENTIA.get() : GItems.DISGUISED_PACKAGE.get())
                    : (this.useEssentia ? GItems.ARCANE_PACKAGE_ESSENTIA.get() : GItems.ARCANE_PACKAGE.get());
            ItemStack pack = new ItemStack(item);
            pack.set(dev.movingcastle.gadomancy.registry.GDataComponents.PACKAGE_CONTENTS.get(), built.get());
            if (this.useEssentia) {
                this.doTakeFromContainer(ASPECT, ESSENTIA_COST);
            } else {
                this.contents.get(SLOT_LEATHER).shrink(1);
                this.contents.get(SLOT_STRING).shrink(1);
            }
            for (int i = 0; i < 9; i++) {
                this.contents.set(i, ItemStack.EMPTY);
            }
            this.contents.set(SLOT_OUTPUT, pack);
            this.setChanged();
        } else {
            // overpressure: power 1, no fire, no block damage (original newExplosion(null, ..., 1.0F, false, false)), then the nine stacks drop on top
            server.explode(null, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5, 1.0F, false,
                    Level.ExplosionInteraction.NONE);
            for (int i = 0; i < 9; i++) {
                ItemStack stack = this.contents.get(i);
                if (!stack.isEmpty()) {
                    ItemEntity entity = new ItemEntity(server, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.8125,
                            this.worldPosition.getZ() + 0.5, stack);
                    entity.setDeltaMovement(server.random.nextFloat() * 0.7 - 0.35, server.random.nextFloat() * 0.7 - 0.35,
                            server.random.nextFloat() * 0.7 - 0.35);
                    server.addFreshEntity(entity);
                    this.contents.set(i, ItemStack.EMPTY);
                }
            }
            this.setChanged();
        }
    }

    // ------------------------------------------------------------------ saving and syncing

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.contents, registries);
        tag.putInt("Progress", this.progress);
        tag.putByte("Settings", (byte) this.settingsBits());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int i = 0; i < SLOTS; i++) {
            this.contents.set(i, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, this.contents, registries);
        this.progress = tag.contains("Progress") ? tag.getInt("Progress") : -1;
        int bits = tag.getByte("Settings");
        this.autoStart = (bits & 1) != 0;
        this.useEssentia = (bits & 2) != 0;
        this.disguise = (bits & 4) != 0;
    }

    /** The client needs progress and the settings, not the items (the menu syncs those). */
    @Override
    protected void writeClientData(CompoundTag output, HolderLookup.Provider registries) {
        super.writeClientData(output, registries);
        output.remove("Items");
    }

    // ------------------------------------------------------------------ menu

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.gadomancy.arcane_packager");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new PackagerMenu(id, inventory, this, this.data, this);
    }

    // ------------------------------------------------------------------ the container (twelve slots)

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean isEmpty() {
        return this.contents.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.contents.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack out = ContainerHelper.removeItem(this.contents, slot, amount);
        if (!out.isEmpty()) {
            this.setChanged();
        }
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.contents, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (stack.getCount() > this.getMaxStackSize()) {
            stack = stack.copyWithCount(this.getMaxStackSize());
        }
        this.contents.set(slot, stack);
        this.setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.level != null && this.level.getBlockEntity(this.worldPosition) == this
                && player.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        this.contents.clear();
        this.setChanged();
    }

    /** {@code isItemValidForSlot}: leather and string have their slots, the output takes nothing, the nine take anything. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_LEATHER) {
            return stack.is(Items.LEATHER);
        }
        if (slot == SLOT_STRING) {
            return stack.is(Items.STRING);
        }
        return slot != SLOT_OUTPUT;
    }

    private static final int[] FRONT = {9, 10, 0, 1, 2, 3, 4, 5, 6, 7, 8};
    private static final int[] BOTTOM = {11};
    private static final int[] NONE = {};

    /** The front face is the block's {@code FACING} (toward the placer): bottom the output, front the inputs, the rest nothing. */
    @Override
    public int[] getSlotsForFace(Direction side) {
        if (side == Direction.DOWN) {
            return BOTTOM;
        }
        return side == this.getBlockState().getValue(dev.movingcastle.gadomancy.packager.ArcanePackagerBlock.FACING) ? FRONT : NONE;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return !this.useEssentia || (slot != SLOT_LEATHER && slot != SLOT_STRING);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
    }

    /** Drops everything the slots hold (the original's {@code breakBlock}); the essentia is lost. */
    public void dropAll() {
        if (this.level != null) {
            net.minecraft.world.Containers.dropContents(this.level, this.worldPosition, this.contents);
        }
    }
}
