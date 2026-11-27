package dev.movingcastle.gadomancy.registry;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.entity.AuraCoreEntity;
import dev.movingcastle.gadomancy.entity.PylonCrystalEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Entity types. */
public final class GEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Gadomancy.MODID);

    /** An item entity (same size and tracking as the vanilla one) that attunes a blank Aura Core. */
    public static final DeferredHolder<EntityType<?>, EntityType<AuraCoreEntity>> AURA_CORE =
            ENTITY_TYPES.register("aura_core", () -> EntityType.Builder.<AuraCoreEntity>of(AuraCoreEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).eyeHeight(0.2125F).clientTrackingRange(6).updateInterval(20).build("aura_core"));

    /** The crystal a pylon column holds, pinned under the peak (original {@code EntityPermNoClipItem}). */
    public static final DeferredHolder<EntityType<?>, EntityType<PylonCrystalEntity>> PYLON_CRYSTAL =
            ENTITY_TYPES.register("pylon_crystal", () -> EntityType.Builder.<PylonCrystalEntity>of(PylonCrystalEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).eyeHeight(0.2125F).clientTrackingRange(6).updateInterval(20).build("pylon_crystal"));

    /** The research note a Book of Knowledge holds above itself (original {@code EntityPermNoClipItem}). */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.movingcastle.gadomancy.entity.HeldNoteEntity>> HELD_NOTE =
            ENTITY_TYPES.register("held_note", () -> EntityType.Builder.<dev.movingcastle.gadomancy.entity.HeldNoteEntity>of(
                    dev.movingcastle.gadomancy.entity.HeldNoteEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).eyeHeight(0.2125F).clientTrackingRange(6).updateInterval(20).build("held_note"));

    private GEntities() {
    }
}
