package dev.movingcastle.gadomancy;

import dev.movingcastle.gadomancy.registry.GBlocks;
import dev.movingcastle.gadomancy.registry.GCreativeTabs;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import dev.movingcastle.gadomancy.registry.GEntities;
import dev.movingcastle.gadomancy.registry.GItems;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Gadomancy (Makeo and the Gadomancy team, LGPL) ported to NeoForge 1.21.1 on top of Thaumaturge.
 * G1 is the aura: the Aura Cores (this cycle), then the Aura Pylon and the aura effects.
 */
@Mod(Gadomancy.MODID)
public final class Gadomancy {
    public static final String MODID = "gadomancy";
    public static final Logger LOG = LoggerFactory.getLogger("Gadomancy");

    public Gadomancy(IEventBus modBus) {
        GDataComponents.COMPONENTS.register(modBus);
        GBlocks.register(modBus);
        GItems.ITEMS.register(modBus);
        GEntities.ENTITY_TYPES.register(modBus);
        GCreativeTabs.TABS.register(modBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
