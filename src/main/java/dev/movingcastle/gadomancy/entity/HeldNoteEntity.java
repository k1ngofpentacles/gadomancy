package dev.movingcastle.gadomancy.entity;

import dev.movingcastle.gadomancy.book.KnowledgeBookEntity;
import dev.movingcastle.gadomancy.registry.GEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The research note a Book of Knowledge holds (adapted from Gadomancy 1.7.10's {@code EntityPermNoClipItem}, LGPL): an item entity pinned
 * above the book, never despawning, picked up by a player after its pickup delay (60). It tells the book every second tick that it is
 * there; every eighth tick it checks the book is still a Book of Knowledge, otherwise it drops as a plain item and goes. Same shape as
 * {@link PylonCrystalEntity}.
 */
public final class HeldNoteEntity extends ItemEntity {
    public static final int PICKUP_DELAY = 60;
    private BlockPos master = BlockPos.ZERO;
    private boolean hasMaster;
    private Vec3 fixed;

    public HeldNoteEntity(EntityType<? extends ItemEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public HeldNoteEntity(Level level, Vec3 at, ItemStack stack, BlockPos master) {
        this(GEntities.HELD_NOTE.get(), level);
        this.master = master;
        this.hasMaster = true;
        this.fixed = at;
        this.setPos(at.x, at.y, at.z);
        this.setItem(stack);
        this.setDeltaMovement(Vec3.ZERO);
        this.setPickUpDelay(PICKUP_DELAY);
        this.setUnlimitedLifetime();
    }

    public BlockPos master() {
        return this.master;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isRemoved()) {
            return;
        }
        if (this.fixed == null) {
            this.fixed = this.position();
        }
        this.setDeltaMovement(Vec3.ZERO);
        this.setPos(this.fixed.x, this.fixed.y, this.fixed.z);
        if (this.level().isClientSide || !this.hasMaster) {
            return;
        }
        boolean holds = this.level().getBlockEntity(this.master) instanceof KnowledgeBookEntity m && m.canStillHoldItem();
        if ((this.tickCount & 1) == 0 && holds) {
            ((KnowledgeBookEntity) this.level().getBlockEntity(this.master)).informMaster(this);
        }
        if ((this.tickCount & 7) == 0 && !holds) {
            this.release();
        }
    }

    /** Becomes a plain item entity at the same place and goes. */
    public void release() {
        if (!this.level().isClientSide && !this.isRemoved()) {
            this.level().addFreshEntity(new ItemEntity(this.level(), this.getX(), this.getY(), this.getZ(), this.getItem().copy()));
            this.discard();
        }
    }

    /** Fire and explosions cannot hurt it (Thaumcraft's special item shrugs them off). */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.ON_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.hasMaster) {
            tag.putIntArray("Master", new int[] {this.master.getX(), this.master.getY(), this.master.getZ()});
        }
        if (this.fixed != null) {
            tag.putDouble("FixX", this.fixed.x);
            tag.putDouble("FixY", this.fixed.y);
            tag.putDouble("FixZ", this.fixed.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int[] m = tag.getIntArray("Master");
        if (m.length == 3) {
            this.master = new BlockPos(m[0], m[1], m[2]);
            this.hasMaster = true;
        }
        if (tag.contains("FixX")) {
            this.fixed = new Vec3(tag.getDouble("FixX"), tag.getDouble("FixY"), tag.getDouble("FixZ"));
        }
        this.setUnlimitedLifetime();
    }
}
