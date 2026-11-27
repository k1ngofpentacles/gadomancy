package dev.movingcastle.gadomancy.book;

import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectContainer;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.content.blockentity.AbstractSyncedBlockEntity;
import com.leclowndu93150.thaumaturge.content.research.note.ItemResearchNote;
import com.leclowndu93150.thaumaturge.content.research.note.ResearchNoteData;
import com.leclowndu93150.thaumaturge.content.research.note.ResearchNotes;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import dev.movingcastle.gadomancy.condenser.AspectSourceScan;
import dev.movingcastle.gadomancy.entity.HeldNoteEntity;
import dev.movingcastle.gadomancy.registry.GBlocks;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Book of Knowledge's block entity (adapted from Gadomancy 1.7.10's {@code TileKnowledgeBook}, LGPL). It pulls in an unfinished
 * research note dropped nearby, holds it (as a {@link HeldNoteEntity}) above the book, and, fed cognitio essentia from a source within
 * four blocks, fills in the note's aspects one roll at a time until the host marks the note complete. It never awards research: the
 * finished note stays hovering for a player to take.
 *
 * <p><b>Block events for the chief's renderers:</b> id {@value #EVENT_FINISHED} (param 0), handled in {@link #triggerEvent}, is "the
 * note just completed" (the sparkle spread, 32 blocks in the original). The floating book's pose needs {@link #isResearchingWithCognitio()}
 * (the runes, the page turns), which is synced to clients and pushed only when it changes.
 */
public final class KnowledgeBookEntity extends AbstractSyncedBlockEntity {
    public static final int EVENT_FINISHED = 4;
    /** Original {@code MULTIPLIER}: a work-set entry is {@code max(10, amount x 4)} progress steps. */
    public static final int WORK_MULTIPLIER = 4;
    public static final int WORK_MINIMUM = 10;
    public static final int COGNITIO_PER_ASPECT = 150;
    public static final int SOURCE_RANGE = 4;

    private ItemStack note = ItemStack.EMPTY;
    private final Map<ResourceLocation, Integer> work = new LinkedHashMap<>();
    private int cognitio;
    private boolean researching;

    // not saved
    private int ticks;
    private int sinceInform;
    @Nullable
    private UUID latched;
    @Nullable
    private UUID heldId;
    private boolean statusChecked;
    @Nullable
    private List<BlockPos> sources;
    private int sourcesTick;
    private int shelves;
    private int shelvesTick = -1000;
    private int lastComparator;
    private boolean lastFlag;
    private boolean clientFlag;
    /** Tests only: every roll succeeds. */
    public boolean forceRoll;

    public KnowledgeBookEntity(BlockPos pos, BlockState state) {
        super(GBlocks.KNOWLEDGE_BOOK_BE.get(), pos, state);
    }

    // ------------------------------------------------------------------ state for readers

    public ItemStack heldNote() {
        return this.note;
    }

    public boolean isResearching() {
        return this.researching;
    }

    public int cognitio() {
        return this.cognitio;
    }

    /** Test and tool access: sets the cognitio ticks directly. */
    public void setCognitio(int ticks) {
        this.cognitio = ticks;
        this.refresh();
    }

    /** The remaining progress steps per aspect id (a copy). */
    public Map<ResourceLocation, Integer> workSet() {
        return new LinkedHashMap<>(this.work);
    }

    /** Client-readable: researching and cognitio above zero (synced when it changes). For the chief's floating book. */
    public boolean isResearchingWithCognitio() {
        if (this.level != null && this.level.isClientSide()) {
            return this.clientFlag;
        }
        return this.researching && this.cognitio > 0;
    }

    /** Original {@code getComparatorOutput}: 0 idle, 15 researching with cognitio, 1 researching without. */
    public int comparator() {
        return !this.researching ? 0 : this.cognitio > 0 ? 15 : 1;
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == EVENT_FINISHED) {
            if (this.level != null && this.level.isClientSide()) {
                dev.movingcastle.gadomancy.client.BookFx.noteFinished(this.level, this.worldPosition); // the chief's sparkle spread
            }
            return true;
        }
        return super.triggerEvent(id, param);
    }

    // ------------------------------------------------------------------ ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, KnowledgeBookEntity be) {
        if (level instanceof ServerLevel server) {
            be.tickServer(server);
        }
    }

    private void tickServer(ServerLevel level) {
        this.ticks++;
        if (this.note.isEmpty()) {
            // efficiency (project rule): the idle search runs every 10 ticks, a found note is then tracked every tick
            if (this.latched == null && this.ticks % 10 == 0) {
                this.search(level);
            }
            if (this.latched != null) {
                this.pull(level);
            }
            return;
        }
        if (++this.sinceInform > 8) {
            // original informItemRemoval: nobody told us the note is still there, a player took it
            this.forget();
            return;
        }
        if (!this.researching && !this.statusChecked) {
            this.statusChecked = true;
            this.beginResearch(level);
        }
        if (this.researching) {
            this.researchTick(level);
        }
    }

    // ------------------------------------------------------------------ taking in a note

    private Vec3 centre(double dy) {
        return new Vec3(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + dy, this.worldPosition.getZ() + 0.5);
    }

    /** True for an item the book wants: a research note, not complete, whose entry the registry knows. */
    public static boolean wantsNote(ServerLevel level, ItemStack stack) {
        if (!(stack.getItem() instanceof ItemResearchNote)) {
            return false;
        }
        ResearchNoteData data = ResearchNotes.dataOf(stack);
        return data != null && !data.complete() && entry(level, data.entry()) != null;
    }

    @Nullable
    private static IResearchEntry entry(ServerLevel level, ResourceLocation id) {
        return level.registryAccess().lookupOrThrow(IResearchEntry.REGISTRY_KEY)
                .get(ResourceKey.create(IResearchEntry.REGISTRY_KEY, id)).map(Holder::value).orElse(null);
    }

    /** Original: the entities within 8.5 of (centre, +0.4); the nearest to (centre, +0.9) is latched. */
    private void search(ServerLevel level) {
        Vec3 box = this.centre(0.4);
        AABB area = new AABB(box.x - 0.5, box.y - 0.5, box.z - 0.5, box.x + 0.5, box.y + 0.5, box.z + 0.5).inflate(8.0);
        Vec3 dummy = this.centre(0.9);
        ItemEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, area, x -> !(x instanceof HeldNoteEntity) && wantsNote(level, x.getItem()))) {
            double d = e.position().distanceToSqr(dummy);
            if (d <= bestDistance) {
                bestDistance = d;
                best = e;
            }
        }
        if (best != null) {
            this.latched = best.getUUID();
        }
    }

    /** Original {@code applyMovementVectors} and the pick-up at distance below 1.0 from (centre, +0.9). */
    private void pull(ServerLevel level) {
        if (!(level.getEntity(this.latched) instanceof ItemEntity e) || e.isRemoved() || !wantsNote(level, e.getItem())) {
            this.release(level);
            return;
        }
        Vec3 dummy = this.centre(0.9);
        if (e.position().distanceTo(dummy) < 1.0) {
            ItemStack one = e.getItem().copyWithCount(1);
            e.getItem().shrink(1);
            if (e.getItem().isEmpty()) {
                e.discard();
            } else {
                e.noPhysics = false;
            }
            this.latched = null;
            this.note = one;
            this.statusChecked = false;
            this.sinceInform = 0;
            Vec3 at = this.centre(0.7);
            HeldNoteEntity held = new HeldNoteEntity(level, at, one.copy(), this.worldPosition);
            this.heldId = held.getUUID();
            level.addFreshEntity(held);
            this.setChanged();
            return;
        }
        e.noPhysics = true;
        Vec3 d = this.centre(0.5).subtract(e.position()).scale(1.0 / 15.0);
        double s = d.length();
        if (s < 1.0 && s > 1.0E-9) {
            double k = (1.0 - s) * (1.0 - s);
            Vec3 unit = d.scale(1.0 / s);
            e.setDeltaMovement(e.getDeltaMovement().add(unit.x * k * 0.15, unit.y * k * 0.25, unit.z * k * 0.15));
            e.hasImpulse = true;
        }
    }

    private void release(ServerLevel level) {
        if (this.latched != null && level.getEntity(this.latched) instanceof ItemEntity e) {
            e.noPhysics = false;
        }
        this.latched = null;
    }

    /** Called by the {@link HeldNoteEntity} every second tick: it is still there, with this stack. */
    public void informMaster(HeldNoteEntity held) {
        this.sinceInform = 0;
        this.heldId = held.getUUID();
        if (this.note.isEmpty() || !ItemStack.matches(this.note, held.getItem())) {
            this.note = held.getItem().copy();
            this.statusChecked = false;
            this.setChanged();
        }
    }

    /** Original {@code canStillHoldItem}: always true; only losing the block entity releases the note. */
    public boolean canStillHoldItem() {
        return true;
    }

    /** Original {@code informItemRemoval}. */
    private void forget() {
        this.note = ItemStack.EMPTY;
        this.heldId = null;
        this.work.clear();
        this.researching = false;
        this.statusChecked = false;
        this.setChanged();
        this.refresh();
    }

    // ------------------------------------------------------------------ researching

    /** Original {@code beginResearch}: the entry's note aspects, each {@code max(10, amount x 4)}. */
    private void beginResearch(ServerLevel level) {
        ResearchNoteData data = ResearchNotes.dataOf(this.note);
        if (data == null || data.complete()) {
            return;
        }
        IResearchEntry entry = entry(level, data.entry());
        if (entry == null) {
            return;
        }
        this.work.clear();
        for (AspectInstance instance : ResearchNotes.anchors(level.registryAccess(), entry).entries()) {
            ResourceKey<IAspect> key = instance.aspect().unwrapKey().orElse(null);
            if (key != null) {
                this.work.put(key.location(), Math.max(WORK_MINIMUM, instance.amount() * WORK_MULTIPLIER));
            }
        }
        this.researching = !this.work.isEmpty();
        this.setChanged();
        this.refresh();
    }

    /** Original per-tick body: drain cognitio, then roll {@code nextInt(max(0, 200 - S) + 100) == 0} while it lasts. */
    public void researchTick(ServerLevel level) {
        this.drainCognitio(level);
        if (this.cognitio > 0) {
            int chance = Math.max(0, 200 - this.shelves(level)) + 100;
            if (this.forceRoll || level.random.nextInt(chance) == 0) {
                this.progress(level);
            }
        }
        this.refresh();
    }

    private void drainCognitio(ServerLevel level) {
        if (this.cognitio <= 0) {
            this.searchCognitio(level);
        } else {
            this.cognitio--;
            if (this.cognitio <= 40) {
                this.searchCognitio(level);
            }
        }
    }

    /** Original {@code searchForCognitio}: only every 32nd tick; the first source within range 4 that gives one cognitio gives 150 ticks. */
    private void searchCognitio(ServerLevel level) {
        if ((this.ticks & 31) != 0) {
            return;
        }
        if (this.sources == null || this.ticks - this.sourcesTick >= 100) {
            this.sources = AspectSourceScan.scan(level, this.worldPosition, SOURCE_RANGE, be -> false);
            this.sourcesTick = this.ticks;
        }
        Holder<IAspect> cognitio = Aspects.resolve(level, TTAspects.COGNITIO);
        for (BlockPos at : this.sources) {
            IAspectContainer source = level.getCapability(AspectCapabilities.CONTAINER, at, null);
            if (source != null && source.drain(cognitio, 1)) {
                if (level.getBlockEntity(at) != null) {
                    level.getBlockEntity(at).setChanged();
                }
                this.cognitio += COGNITIO_PER_ASPECT;
                this.setChanged();
                return;
            }
        }
        this.sources = null; // a miss: rescan on the next try
    }

    /** Original {@code doResearchProgress}: one step off a uniformly random remaining aspect; an empty set finishes the note. */
    public void progress(ServerLevel level) {
        if (this.work.isEmpty()) {
            return;
        }
        List<ResourceLocation> keys = new ArrayList<>(this.work.keySet());
        ResourceLocation pick = keys.get(level.random.nextInt(keys.size()));
        int left = this.work.get(pick) - 1;
        if (left <= 0) {
            this.work.remove(pick);
        } else {
            this.work.put(pick, left);
        }
        this.setChanged();
        if (this.work.isEmpty()) {
            this.finish(level);
        }
    }

    /** Original {@code finishResearch}: the note becomes the host's complete note and keeps hovering. */
    private void finish(ServerLevel level) {
        ResearchNoteData data = ResearchNotes.dataOf(this.note);
        this.researching = false;
        this.work.clear();
        if (data != null) {
            ItemStack done = this.note.copy();
            done.set(TTDataComponents.RESEARCH_NOTE.get(), data.asComplete());
            done.set(TTDataComponents.NOTE_COMPLETE.get(), true);
            this.note = done;
            if (this.heldId != null && level.getEntity(this.heldId) instanceof HeldNoteEntity held) {
                held.setItem(done.copy());
            }
        }
        this.statusChecked = true;
        level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), EVENT_FINISHED, 0);
        this.setChanged();
        this.refresh();
    }

    // ------------------------------------------------------------------ bookshelves

    /**
     * The shelf count {@code S} (user, g3 Q3 a; user, g3-4 Q3 a): each block's enchanting power in the 9 x 9 x 7 box around the book
     * (the host's {@code getEnchantPowerBonus}: a vanilla bookshelf 1, modded boosters by their own power), plus 2 for every Book of
     * Knowledge in it, this one included. One method, so a different answer is one change.
     */
    public static int shelfPower(LevelReader level, BlockPos origin) {
        float power = 0.0F;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -4; x <= 4; x++) {
            for (int y = -3; y <= 3; y++) {
                for (int z = -4; z <= 4; z++) {
                    p.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    BlockState state = level.getBlockState(p);
                    if (state.is(GBlocks.KNOWLEDGE_BOOK.get())) {
                        power += 2.0F;
                    } else if (!state.isAir()) {
                        power += state.getEnchantPowerBonus(level, p);
                    }
                }
            }
        }
        return (int) power;
    }

    /** The cached count, rescanned every 100 ticks or after {@link #invalidateShelves()}. */
    public int shelves(ServerLevel level) {
        if (this.ticks - this.shelvesTick >= 100) {
            this.shelves = shelfPower(level, this.worldPosition);
            this.shelvesTick = this.ticks;
        }
        return this.shelves;
    }

    public void invalidateShelves() {
        this.shelvesTick = -1000 - this.ticks;
    }

    // ------------------------------------------------------------------ comparator and client flag

    private void refresh() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        boolean flag = this.researching && this.cognitio > 0;
        if (flag != this.lastFlag) {
            this.lastFlag = flag;
            this.syncToClient();
        }
        int c = this.comparator();
        if (c != this.lastComparator) {
            this.lastComparator = c;
            this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
        }
    }

    // ------------------------------------------------------------------ saving and syncing

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.work.isEmpty()) {
            ListTag list = new ListTag();
            for (Map.Entry<ResourceLocation, Integer> e : this.work.entrySet()) {
                CompoundTag t = new CompoundTag();
                t.putString("Id", e.getKey().toString());
                t.putInt("N", e.getValue());
                list.add(t);
            }
            tag.put("Work", list);
        }
        tag.putInt("Cognitio", this.cognitio);
        tag.putBoolean("Researching", this.researching);
        if (!this.note.isEmpty()) {
            tag.put("Note", this.note.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.work.clear();
        for (Tag t : tag.getList("Work", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            this.work.put(ResourceLocation.parse(c.getString("Id")), c.getInt("N"));
        }
        this.cognitio = tag.getInt("Cognitio");
        this.researching = tag.getBoolean("Researching");
        this.note = tag.contains("Note") ? ItemStack.parse(registries, tag.getCompound("Note")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        this.statusChecked = this.researching || !this.note.isEmpty() && this.work.isEmpty();
        this.lastFlag = this.researching && this.cognitio > 0;
        this.lastComparator = this.comparator();
        this.clientFlag = tag.getBoolean("ResCog");
    }

    /** The client needs one flag. */
    @Override
    protected void writeClientData(CompoundTag output, HolderLookup.Provider registries) {
        output.putBoolean("ResCog", this.researching && this.cognitio > 0);
    }
}
