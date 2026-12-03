package dev.movingcastle.gadomancy.claw;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.content.blockentity.AbstractSyncedBlockEntity;
import com.leclowndu93150.thaumaturge.content.research.PlayerKnowledge;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import dev.movingcastle.castlelib.shared.claw.ClawTarget;
import dev.movingcastle.castlelib.shared.claw.ClawTargets;
import dev.movingcastle.gadomancy.aura.VisCost;
import dev.movingcastle.gadomancy.registry.GBlocks;
import dev.movingcastle.gadomancy.registry.GMenus;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The Infusion Claw's block entity (adapted from Gadomancy 1.7.10's {@code TileInfusionClaw}, LGPL). One wand slot, the owner, the lock.
 *
 * <p>Timeline (server ticks after the rising edge, as the original): 0 the run starts ({@link #cooldown} = 440) and block event
 * {@value #EVENT_START} goes to clients; {@value #CLICK_AFTER} the click; 440 the run is over. The cooldown, the redstone state and the
 * owner research cache are not saved (the original did not save them either: a claw saved mid-run loses the pending click).
 *
 * <p><b>Block events for the chief's animation:</b> id {@value #EVENT_START} (param 0), handled in {@link #triggerEvent}, is "a run
 * started": on the client it sets {@link #getClientStartTick()} to the level's game time. {@link #isRunning()} on the client is then
 * "started and less than 440 ticks ago"; the 290-tick click, the side zaps (about tick 50) and the primal orb (about tick 250) are
 * for the renderer to time from the start tick. The wand stack is synced ({@link #getWand()}).
 */
public final class InfusionClawEntity extends AbstractSyncedBlockEntity implements Container, MenuProvider {
    public static final int EVENT_START = 0;
    public static final int RUN_TICKS = 440;
    /** The click happens when the cooldown reaches this (290 ticks after the edge). */
    public static final int CLICK_COOLDOWN = 150;
    public static final int CLICK_AFTER = RUN_TICKS - CLICK_COOLDOWN;
    /** The wand must hold this much of each primal after the cap modifier, in centivis (original {@code MAX_WAND_COST}). */
    public static final int GATE_CENTIVIS = 250;
    public static final UUID FAKE_UUID = UUID.fromString("b23c8c3f-d7bd-49b3-970a-8e86728bab82");
    private static final GameProfile PROFILE = new GameProfile(FAKE_UUID, "[gadomancy:claw]");

    @Nullable
    private UUID ownerId;
    private String ownerName = "";
    private ItemStack wand = ItemStack.EMPTY;
    private boolean locked;

    // not saved
    private int cooldown;
    @Nullable
    private Boolean redstone;
    private int comparatorTimer;
    private int lastComparator;
    @Nullable
    private PlayerKnowledge offlineCache;
    private long clientStart = -1L;

    public InfusionClawEntity(BlockPos pos, BlockState state) {
        super(GBlocks.INFUSION_CLAW_BE.get(), pos, state);
    }

    // ------------------------------------------------------------------ owner, lock, wand

    public boolean hasOwner() {
        return this.ownerId != null;
    }

    /** Other mods: use {@code ClawTargets.clawOwner}. Keep this public signature: Horizons 0.11.9 calls it directly. */
    @Nullable
    public UUID ownerId() {
        return this.ownerId;
    }

    public String ownerName() {
        return this.ownerName;
    }

    /** Original {@code setOwner}: a real player only (never a fake one). */
    public boolean setOwner(Player player) {
        if (this.level == null || this.level.isClientSide() || !(player instanceof ServerPlayer) || player instanceof FakePlayer) {
            return false;
        }
        this.ownerId = player.getUUID();
        this.ownerName = player.getGameProfile().getName();
        this.offlineCache = null;
        this.setChangedAndSync();
        return true;
    }

    /** Tests and tools: sets the owner without the real-player check. */
    public void setOwnerRaw(UUID id, String name) {
        this.ownerId = id;
        this.ownerName = name;
        this.offlineCache = null;
        this.setChangedAndSync();
    }

    public boolean isLocked() {
        return this.locked;
    }

    public void setLocked(boolean locked) {
        if (this.locked != locked) {
            this.locked = locked;
            this.setChangedAndSync();
        }
    }

    public ItemStack getWand() {
        return this.wand;
    }

    /** The wand the slot takes (original {@code func_94041_b}): a wand that is not a sceptre and has no socketed focus. */
    public static boolean validWand(ItemStack stack) {
        return stack.getItem() instanceof ItemWand item && !item.isSceptre(stack) && item.socketedFocus(stack).isEmpty();
    }

    // ------------------------------------------------------------------ running

    /** Server: a run is on. Client: a run started less than 440 ticks ago. */
    public boolean isRunning() {
        if (this.level == null) {
            return false;
        }
        if (this.level.isClientSide()) {
            return this.clientStart >= 0 && this.level.getGameTime() - this.clientStart < RUN_TICKS;
        }
        return this.cooldown > 0;
    }

    /** Client: the game time when block event {@value #EVENT_START} arrived, -1 when no run has been seen. For the chief's animation. */
    public long getClientStartTick() {
        return this.clientStart;
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == EVENT_START) {
            if (this.level != null && this.level.isClientSide()) {
                this.clientStart = this.level.getGameTime();
            }
            return true;
        }
        return super.triggerEvent(id, param);
    }

    /** Original {@code hasSufficientVis}: a wand that holds the gate of every primal after the cap modifier (a simulation, nothing spent). */
    public boolean hasSufficientVis() {
        return !this.wand.isEmpty() && VisCost.pay(this.wand, null, this.perPrimal(GATE_CENTIVIS), true);
    }

    private Map<ResourceKey<IAspect>, Integer> perPrimal(int centivis) {
        Map<ResourceKey<IAspect>, Integer> map = new HashMap<>();
        for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
            map.put(primal, centivis);
        }
        return map;
    }

    /** The block under the claw, if a target takes it (the comparator and the start check use this). */
    @Nullable
    private ClawTarget target() {
        return this.level == null ? null : ClawTargets.find(this.level, this.worldPosition.below());
    }

    /** Called by the block when a neighbour changed (server). Rising edge only; the previous state is seeded on the first tick. */
    public void updateRedstone(boolean now) {
        boolean rising = this.redstone != null && now && !this.redstone;
        this.redstone = now;
        if (rising) {
            this.startClick();
        }
    }

    /** Original {@code startClickBlock}: not running, an owner and a wand ({@code getClickBehavior}), a target for the block below, and (no vis cost or enough vis). */
    private void startClick() {
        if (!(this.level instanceof ServerLevel server) || this.isRunning() || this.ownerId == null || this.wand.isEmpty()) {
            return;
        }
        ClawTarget target = this.target();
        if (target == null || target.costsVis() && !this.hasSufficientVis()) {
            return;
        }
        this.cooldown = RUN_TICKS;
        server.blockEvent(this.worldPosition, this.getBlockState().getBlock(), EVENT_START, 0);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, InfusionClawEntity be) {
        if (level instanceof ServerLevel server) {
            be.tickServer(server);
        }
    }

    private void tickServer(ServerLevel level) {
        if (this.redstone == null) {
            this.redstone = level.hasNeighborSignal(this.worldPosition);
        }
        if (this.cooldown > 0) {
            this.cooldown--;
            if (this.cooldown == CLICK_COOLDOWN) {
                this.performClick(level);
            }
        }
        if (++this.comparatorTimer >= 20) {
            this.comparatorTimer = 0;
            int now = this.comparator();
            if (now != this.lastComparator) {
                this.lastComparator = now;
                level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
            }
        }
    }

    /** The signal the claw gives: its target's (matrix: 15 while crafting), else 0. */
    public int comparator() {
        ClawTarget target = this.target();
        return target == null || this.level == null ? 0 : target.comparatorOutput(this.level, this.worldPosition.below());
    }

    /** Original {@code performClickBlock}. */
    private void performClick(ServerLevel level) {
        BlockPos at = this.worldPosition.below();
        if (this.ownerId == null || this.wand.isEmpty() || level.getBlockState(at).isAir()) {
            return;
        }
        ClawTarget target = this.target();
        if (target == null) {
            return;
        }
        FakePlayer fake = FakePlayerFactory.get(level, PROFILE);
        this.loadResearch(level, fake);
        if (target.costsVis()) {
            if (!this.hasSufficientVis()) {
                return;
            }
            // original ItemFocusPrimal.getVisCost: each primal 50 + 50 x rand(5) centivis, spent before the click (cap modifier, no player discount)
            Map<ResourceKey<IAspect>, Integer> cost = new HashMap<>();
            for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
                cost.put(primal, 50 + level.random.nextInt(5) * 50);
            }
            VisCost.pay(this.wand, null, cost, false);
            this.setChangedAndSync();
        }
        fake.setPos(at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5);
        fake.setItemInHand(InteractionHand.MAIN_HAND, this.wand);
        boolean wasWorking = target.isWorking(level, at);
        target.click(level, at, this.wand, fake);
        if (!wasWorking && target.isWorking(level, at)) {
            target.addInstability(level, at, ClawInstability.of(this.wand));
        }
        fake.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        this.setChangedAndSync();
    }

    /**
     * Original {@code loadResearch}: the fake player takes the owner's research before every click. An online owner's is copied from the
     * live player; an offline owner's is read from the player file once and cached until the owner is seen online again.
     */
    private void loadResearch(ServerLevel level, FakePlayer fake) {
        PlayerKnowledge target = (PlayerKnowledge) PlayerResearchAccess.of(fake);
        ServerPlayer online = null;
        for (ServerPlayer candidate : level.getServer().getPlayerList().getPlayers()) {
            if (candidate.getUUID().equals(this.ownerId)) {
                online = candidate;
                break;
            }
        }
        if (online != null) {
            target.copyFrom((PlayerKnowledge) PlayerResearchAccess.of(online));
            this.offlineCache = null;
            return;
        }
        if (this.offlineCache == null) {
            this.offlineCache = OwnerKnowledge.read(level.getServer(), this.ownerId);
        }
        target.copyFrom(this.offlineCache);
    }

    // ------------------------------------------------------------------ saving and syncing

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.ownerId != null) {
            tag.putUUID("Owner", this.ownerId);
            tag.putString("OwnerName", this.ownerName);
        }
        if (!this.wand.isEmpty()) {
            tag.put("Wand", this.wand.save(registries));
        }
        tag.putBoolean("Locked", this.locked);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        this.ownerName = tag.getString("OwnerName");
        this.wand = tag.contains("Wand") ? ItemStack.parse(registries, tag.getCompound("Wand")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        this.locked = tag.getBoolean("Locked");
    }

    // ------------------------------------------------------------------ menu

    public static final int DATA_RUNNING = 0;
    public static final int DATA_LOCKED = 1;
    public static final int DATA_SIZE = 2;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == DATA_RUNNING ? (InfusionClawEntity.this.isRunning() ? 1 : 0) : InfusionClawEntity.this.locked ? 1 : 0;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_SIZE;
        }
    };

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.gadomancy.infusion_claw");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ClawMenu(id, inventory, this, this.data);
    }

    // ------------------------------------------------------------------ the one slot as a container (menu)

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return this.wand.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot == 0 ? this.wand : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot != 0 || this.wand.isEmpty() || this.isRunning()) {
            return ItemStack.EMPTY;
        }
        ItemStack out = this.wand.split(amount);
        this.setChangedAndSync();
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot != 0 || this.isRunning()) {
            return ItemStack.EMPTY;
        }
        ItemStack out = this.wand;
        this.wand = ItemStack.EMPTY;
        return out;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot == 0) {
            this.wand = stack;
            this.setChangedAndSync();
        }
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && !this.isRunning() && validWand(stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        this.wand = ItemStack.EMPTY;
    }

    // ------------------------------------------------------------------ the item handler (hoppers and pipes)

    /**
     * Original {@code canInsertItem} / {@code canExtractItem}: any face but the bottom; insert while not running and the wand fits the
     * slot; extract only when not locked or the wand is below the vis gate, and not while running.
     */
    public IItemHandler handler(@Nullable Direction side) {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return 1;
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return InfusionClawEntity.this.wand;
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                InfusionClawEntity be = InfusionClawEntity.this;
                if (slot != 0 || side == Direction.DOWN || stack.isEmpty() || !be.wand.isEmpty() || !be.canPlaceItem(0, stack)) {
                    return stack;
                }
                if (!simulate) {
                    be.wand = stack.copyWithCount(1);
                    be.setChangedAndSync();
                }
                return stack.getCount() > 1 ? stack.copyWithCount(stack.getCount() - 1) : ItemStack.EMPTY;
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                InfusionClawEntity be = InfusionClawEntity.this;
                if (slot != 0 || side == Direction.DOWN || be.wand.isEmpty() || be.isRunning() || be.locked && be.hasSufficientVis()) {
                    return ItemStack.EMPTY;
                }
                ItemStack out = be.wand;
                if (!simulate) {
                    be.wand = ItemStack.EMPTY;
                    be.setChangedAndSync();
                }
                return out;
            }

            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot == 0 && validWand(stack);
            }
        };
    }
}
