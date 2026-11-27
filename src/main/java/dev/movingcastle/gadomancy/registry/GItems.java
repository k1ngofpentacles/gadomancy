package dev.movingcastle.gadomancy.registry;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.item.AuraCore;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Items. */
public final class GItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Gadomancy.MODID);

    /** Moved from Concilium's phase 6c; the type is the {@code core_type} component, blank when absent. */
    public static final DeferredItem<AuraCore> AURA_CORE = ITEMS.register("aura_core",
            () -> new AuraCore(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)
                    .component(GDataComponents.CORE_TYPE.get(), AuraCore.Type.BLANK)));

    public static final DeferredItem<BlockItem> AURA_PYLON = ITEMS.registerSimpleBlockItem("aura_pylon", GBlocks.AURA_PYLON,
            new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<BlockItem> PYLON_PEAK = ITEMS.registerSimpleBlockItem("pylon_peak", GBlocks.PYLON_PEAK,
            new Item.Properties().rarity(Rarity.RARE));

    /** G2-1: the Silverwood golem's builder component (the original's golem infusion, split in two on the host, user Q3). */
    public static final DeferredItem<Item> SILVERWOOD_GOLEM_FRAME = ITEMS.registerSimpleItem("silverwood_golem_frame",
            new Item.Properties().rarity(Rarity.UNCOMMON));
    /** G2-1: the golem accessory that carries Golemic Shielding (user Q4); bound by the {@code thaumaturge:golem_accessory} data map. */
    public static final DeferredItem<Item> RUNIC_GOLEM_GIRDLE = ITEMS.registerSimpleItem("runic_golem_girdle",
            new Item.Properties().rarity(Rarity.RARE).stacksTo(1));

    private GItems() {
    }
}
