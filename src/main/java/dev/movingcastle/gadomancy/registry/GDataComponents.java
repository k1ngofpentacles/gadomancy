package dev.movingcastle.gadomancy.registry;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.item.AuraCore;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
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

    private GDataComponents() {
    }
}
