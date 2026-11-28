package dev.movingcastle.gadomancy.registry;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.item.AuraCore;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Item data components. */
public final class GDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Gadomancy.MODID);

    /** An Aura Core's type (the original's damage value); absent means blank. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AuraCore.Type>> CORE_TYPE =
            COMPONENTS.registerComponentType("core_type", b -> b.persistent(AuraCore.Type.CODEC)
                    .networkSynchronized(AuraCore.Type.STREAM_CODEC));

    /**
     * G3-1: the sticky mark (the original's {@code isStickyJar} NBT) on a host jar item or our mirrored jar item. A marked item places
     * the sticky twin block; a sticky twin drops the plain jar item with this mark.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> STICKY =
            COMPONENTS.registerComponentType("sticky", b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** G3-1: a mirrored jar's network id, on the item (kept on drop, as the original's {@code networkId} NBT) and in the block entity. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> NETWORK_ID =
            COMPONENTS.registerComponentType("network_id", b -> b.persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC));

    /** G3-2: the stacks inside an Arcane Package (original: the compressed {@code items} NBT bytes). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<dev.movingcastle.gadomancy.packager.PackageContents>> PACKAGE_CONTENTS =
            COMPONENTS.registerComponentType("package_contents", b -> b.persistent(dev.movingcastle.gadomancy.packager.PackageContents.CODEC)
                    .networkSynchronized(dev.movingcastle.gadomancy.packager.PackageContents.STREAM_CODEC));

    /**
     * G4-3: a growing node's saved state ({@code GrowingState.toTag()}) on a host node jar item. The host's ritual makes a jar of a growing node as of any
     * node; {@code GrowingNodes} puts the state on the jar's block entity, on the dropped item (beside the host's {@code NODE_DATA}) and back.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.nbt.CompoundTag>> GROWING_NODE =
            COMPONENTS.registerComponentType("growing_node", b -> b.persistent(net.minecraft.nbt.CompoundTag.CODEC)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.COMPOUND_TAG));

    /** G5-1: an Ethereal Familiar's aspect (the original's {@code aspect} NBT string): only its colour and its name in the tooltip. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.resources.ResourceLocation>> FAMILIAR_ASPECT =
            COMPONENTS.registerComponentType("familiar_aspect", b -> b.persistent(net.minecraft.resources.ResourceLocation.CODEC)
                    .networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC));

    /** G5-1: an Ethereal Familiar's augment levels (the original's {@code augments} NBT compound). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<dev.movingcastle.gadomancy.familiar.FamiliarAugments>> FAMILIAR_AUGMENTS =
            COMPONENTS.registerComponentType("familiar_augments", b -> b.persistent(dev.movingcastle.gadomancy.familiar.FamiliarAugments.CODEC)
                    .networkSynchronized(dev.movingcastle.gadomancy.familiar.FamiliarAugments.STREAM_CODEC));

    /** G5-4: an Armour Disguise on a worn piece (the original's {@code gadomancy.disguise} NBT): the piece it is drawn as, or transparent. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<dev.movingcastle.gadomancy.disguise.Disguise>> DISGUISE =
            COMPONENTS.registerComponentType("disguise", b -> b.persistent(dev.movingcastle.gadomancy.disguise.Disguise.CODEC)
                    .networkSynchronized(dev.movingcastle.gadomancy.disguise.Disguise.STREAM_CODEC));

    private GDataComponents() {
    }
}
