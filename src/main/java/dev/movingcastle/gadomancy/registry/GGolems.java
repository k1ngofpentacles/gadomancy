package dev.movingcastle.gadomancy.registry;

import com.leclowndu93150.thaumaturge.api.golems.parts.GolemMaterial;
import com.leclowndu93150.thaumaturge.registry.TTGolemTraits;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import dev.movingcastle.gadomancy.Gadomancy;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * G2-1: Gadomancy's golem parts on the host's registries. The Silverwood material (the original's {@code SilverwoodGolemType}):
 * host numbers 1:1 against the host's own scale (user, Q1): health 6 and armour 4, damage 1, trait light (speed fast). The material
 * has no carry, upgrade or regeneration fields on the host; the original's upgrade count is dropped (Q2).
 */
public final class GGolems {
    public static final DeferredRegister<GolemMaterial> MATERIALS = DeferredRegister.create(GolemMaterial.REGISTRY_KEY, Gadomancy.MODID);

    /** Silverwood golem: made at the golem builder from the Silverwood Golem Frame (the infusion's result, Q3). */
    public static final DeferredHolder<GolemMaterial, GolemMaterial> SILVERWOOD = MATERIALS.register("silverwood",
            () -> new GolemMaterial(
                    List.of(Gadomancy.id("golem_silverwood")),
                    ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/block/plank_silverwood.png"),
                    0xDED0B1,
                    6,
                    4,
                    1,
                    () -> new ItemStack(GItems.SILVERWOOD_GOLEM_FRAME.get()),
                    () -> new ItemStack(TTItems.MECHANISM_SIMPLE.get()),
                    List.of(TTGolemTraits.LIGHT)));

    private GGolems() {
    }
}
