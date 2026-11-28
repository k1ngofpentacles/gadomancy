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
                    if (item != GItems.AURA_CORE && !GItems.hidden(item)) {
                        out.accept(item.get());
                    }
                });
                // G3-1: the sticky variants of the host's jars and ours (the marked items the sticky recipe makes).
                for (net.minecraft.world.item.Item jar : new net.minecraft.world.item.Item[] {
                        com.leclowndu93150.thaumaturge.registry.TTItems.JAR_NORMAL.get(),
                        com.leclowndu93150.thaumaturge.registry.TTItems.JAR_VOID.get(), GItems.MIRRORED_JAR.get()}) {
                    net.minecraft.world.item.ItemStack sticky = new net.minecraft.world.item.ItemStack(jar);
                    sticky.set(GDataComponents.STICKY.get(), net.minecraft.util.Unit.INSTANCE);
                    out.accept(sticky);
                }
                // G5-1: the original's five familiar variants (the plain item is kept out of the list above).
                dev.movingcastle.gadomancy.familiar.EtherealFamiliarItem.creativeVariants(params.holders()).forEach(out::accept);
                for (AuraCore.Type type : AuraCore.Type.values()) {
                    out.accept(AuraCore.stack(type));
                }
            })
            .build());

    private GCreativeTabs() {
    }
}
