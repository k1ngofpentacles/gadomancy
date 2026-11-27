package dev.movingcastle.gadomancy.registry;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.item.AuraCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class GCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Gadomancy.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + Gadomancy.MODID))
            .icon(() -> AuraCore.stack(AuraCore.Type.AIR))
            .displayItems((params, out) -> {
                GItems.ITEMS.getEntries().forEach(item -> {
                    if (item != GItems.AURA_CORE) {
                        out.accept(item.get());
                    }
                });
                for (AuraCore.Type type : AuraCore.Type.values()) {
                    out.accept(AuraCore.stack(type));
                }
            })
            .build());

    private GCreativeTabs() {
    }
}
