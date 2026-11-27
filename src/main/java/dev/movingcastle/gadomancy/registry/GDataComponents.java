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

    private GDataComponents() {
    }
}
