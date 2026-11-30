package dev.movingcastle.gadomancy.registry;

import dev.movingcastle.gadomancy.Gadomancy;
import com.leclowndu93150.thaumaturge.content.essentia.jar.JarItem;
import com.leclowndu93150.thaumaturge.content.golem.ItemSealPlacer;
import dev.movingcastle.gadomancy.item.AuraCore;
import dev.movingcastle.gadomancy.packager.PackageItem;
import dev.movingcastle.gadomancy.jar.MirroredJarItem;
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
            () -> new AuraCore(new Item.Properties().stacksTo(1).rarity(GRarity.SACRED.getValue())
                    .component(GDataComponents.CORE_TYPE.get(), AuraCore.Type.BLANK)));

    public static final DeferredItem<BlockItem> AURA_PYLON = ITEMS.registerSimpleBlockItem("aura_pylon", GBlocks.AURA_PYLON,
            new Item.Properties().rarity(GRarity.SACRED.getValue()));
    public static final DeferredItem<BlockItem> PYLON_PEAK = ITEMS.registerSimpleBlockItem("pylon_peak", GBlocks.PYLON_PEAK,
            new Item.Properties().rarity(Rarity.RARE));

    /** G2-1: the Silverwood golem's builder component (the original's golem infusion, split in two on the host, user Q3). */
    public static final DeferredItem<Item> SILVERWOOD_GOLEM_FRAME = ITEMS.registerSimpleItem("silverwood_golem_frame",
            new Item.Properties().rarity(Rarity.UNCOMMON));
    /** G2-1: the golem accessory that carries Golemic Shielding (user Q4); bound by the {@code thaumaturge:golem_accessory} data map. */
    public static final DeferredItem<Item> RUNIC_GOLEM_GIRDLE = ITEMS.registerSimpleItem("runic_golem_girdle",
            new Item.Properties().rarity(Rarity.RARE).stacksTo(1));

    // ---------------------------------------------------------------- G3-1: sticky jars and the mirrored jar

    /** The mirrored jar (original uncommon rarity). The network id travels in the {@code gadomancy:network_id} component. */
    public static final DeferredItem<MirroredJarItem> MIRRORED_JAR = ITEMS.register("mirrored_jar",
            () -> new MirroredJarItem(GBlocks.MIRRORED_JAR.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    /**
     * The sticky twins' items: never given out (not in the creative tab; a marked host jar places its twin through
     * {@code JarEvents}, which runs the twin's own {@code useOn}). They exist so the twin blocks have a {@code BlockItem} to place with.
     */
    public static final DeferredItem<JarItem> STICKY_JAR_NORMAL = ITEMS.register("sticky_jar_normal",
            () -> new JarItem(GBlocks.STICKY_JAR_NORMAL.get(), new Item.Properties()));
    public static final DeferredItem<JarItem> STICKY_JAR_VOID = ITEMS.register("sticky_jar_void",
            () -> new JarItem(GBlocks.STICKY_JAR_VOID.get(), new Item.Properties()));
    public static final DeferredItem<JarItem> STICKY_JAR_MIRRORED = ITEMS.register("sticky_jar_mirrored",
            () -> new JarItem(GBlocks.STICKY_JAR_MIRRORED.get(), new Item.Properties()));

    // ---------------------------------------------------------------- G3-2: the arcane dropper, the arcane packager and the packages

    public static final DeferredItem<BlockItem> ARCANE_DROPPER = ITEMS.registerSimpleBlockItem("arcane_dropper", GBlocks.ARCANE_DROPPER,
            new Item.Properties());
    public static final DeferredItem<BlockItem> ARCANE_PACKAGER = ITEMS.registerSimpleBlockItem("arcane_packager", GBlocks.ARCANE_PACKAGER,
            new Item.Properties());

    /** Leather package (original meta 0; the host's common loot bag look) and essentia package (meta 1; uncommon look); stack to 16 as TC4's loot bag. */
    public static final DeferredItem<PackageItem> ARCANE_PACKAGE = ITEMS.register("arcane_package",
            () -> new PackageItem(new Item.Properties().stacksTo(16), false, false));
    public static final DeferredItem<PackageItem> ARCANE_PACKAGE_ESSENTIA = ITEMS.register("arcane_package_essentia",
            () -> new PackageItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON), true, false));
    /** The packager's "disguise as loot bag" output: not in the creative tab, named as the host bag. */
    public static final DeferredItem<PackageItem> DISGUISED_PACKAGE = ITEMS.register("disguised_package",
            () -> new PackageItem(new Item.Properties().stacksTo(16), false, true));
    public static final DeferredItem<PackageItem> DISGUISED_PACKAGE_ESSENTIA = ITEMS.register("disguised_package_essentia",
            () -> new PackageItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON), true, true));

    // ---------------------------------------------------------------- G4-1: the Enervation Field Emitter

    public static final DeferredItem<BlockItem> ENERVATION_EMITTER = ITEMS.registerSimpleBlockItem("enervation_emitter", GBlocks.ENERVATION_EMITTER,
            new Item.Properties());

    // ---------------------------------------------------------------- G4-2: the Node Manipulator and the Randomization Focus (the pillars have no items)

    public static final DeferredItem<BlockItem> NODE_MANIPULATOR = ITEMS.registerSimpleBlockItem("node_manipulator", GBlocks.NODE_MANIPULATOR,
            new Item.Properties());
    public static final DeferredItem<BlockItem> RANDOMIZATION_FOCUS = ITEMS.registerSimpleBlockItem("randomization_focus", GBlocks.RANDOMIZATION_FOCUS,
            new Item.Properties());

    public static final DeferredItem<BlockItem> REDIRECTION_FOCUS = ITEMS.registerSimpleBlockItem("redirection_focus", GBlocks.REDIRECTION_FOCUS,
            new Item.Properties());

    // ---------------------------------------------------------------- G3-E1: the essentia golem seals (placers of the seals in GSeals)

    public static final DeferredItem<ItemSealPlacer> SEAL_ESSENTIA_DRAW = ITEMS.register("seal_essentia_draw",
            () -> new ItemSealPlacer(Gadomancy.id("essentia_draw"), new Item.Properties()));
    public static final DeferredItem<ItemSealPlacer> SEAL_ESSENTIA_FILL = ITEMS.register("seal_essentia_fill",
            () -> new ItemSealPlacer(Gadomancy.id("essentia_fill"), new Item.Properties()));

    // ---------------------------------------------------------------- G3-3: the Essentia Condenser and the Element of Darkness

    public static final DeferredItem<BlockItem> ESSENTIA_CONDENSER = ITEMS.registerSimpleBlockItem("essentia_condenser", GBlocks.ESSENTIA_CONDENSER,
            new Item.Properties().rarity(GRarity.SACRED.getValue()));
    public static final DeferredItem<dev.movingcastle.gadomancy.item.ElementOfDarknessItem> ELEMENT_OF_DARKNESS = ITEMS.register("element_of_darkness",
            () -> new dev.movingcastle.gadomancy.item.ElementOfDarknessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    // ---------------------------------------------------------------- G3-4: the Infusion Claw and the Book of Knowledge

    public static final DeferredItem<BlockItem> INFUSION_CLAW = ITEMS.registerSimpleBlockItem("infusion_claw", GBlocks.INFUSION_CLAW,
            new Item.Properties());
    public static final DeferredItem<dev.movingcastle.gadomancy.book.KnowledgeBookItem> KNOWLEDGE_BOOK = ITEMS.register("knowledge_book",
            () -> new dev.movingcastle.gadomancy.book.KnowledgeBookItem(GBlocks.KNOWLEDGE_BOOK.get(), new Item.Properties().rarity(GRarity.SACRED.getValue())));

    // ---------------------------------------------------------------- G5-1: the Ethereal Familiar

    /** A Curios necklace (the original's amulet bauble); the aspect and the augments are the {@code familiar_aspect} and {@code familiar_augments} components. */
    public static final DeferredItem<dev.movingcastle.gadomancy.familiar.EtherealFamiliarItem> ETHEREAL_FAMILIAR = ITEMS.register("ethereal_familiar",
            () -> new dev.movingcastle.gadomancy.familiar.EtherealFamiliarItem(new Item.Properties().stacksTo(1).rarity(GRarity.SACRED.getValue())));

    /** Items kept out of the creative tab. */
    public static boolean hidden(Object item) {
        return item == STICKY_JAR_NORMAL || item == STICKY_JAR_VOID || item == STICKY_JAR_MIRRORED
                || item == DISGUISED_PACKAGE || item == DISGUISED_PACKAGE_ESSENTIA
                || item == ETHEREAL_FAMILIAR; // the creative tab lists its five variants instead
    }

    private GItems() {
    }
}
