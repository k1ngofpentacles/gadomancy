package dev.movingcastle.gadomancy.registry;

import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.content.essentia.item.ComponentEssentia;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import com.leclowndu93150.thaumaturge.content.essentia.storage.SingleAspectItemStorage;
import com.leclowndu93150.thaumaturge.registry.TTSoundTypes;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.condenser.CondenserPart;
import dev.movingcastle.gadomancy.condenser.EssentiaCondenserBlock;
import dev.movingcastle.gadomancy.condenser.EssentiaCondenserEntity;
import dev.movingcastle.gadomancy.book.KnowledgeBookBlock;
import dev.movingcastle.gadomancy.book.KnowledgeBookEntity;
import dev.movingcastle.gadomancy.claw.InfusionClawBlock;
import dev.movingcastle.gadomancy.claw.InfusionClawEntity;
import dev.movingcastle.gadomancy.dropper.ArcaneDropperBlock;
import dev.movingcastle.gadomancy.dropper.ArcaneDropperEntity;
import dev.movingcastle.gadomancy.emitter.EnervationEmitterBlock;
import dev.movingcastle.gadomancy.emitter.EnervationEmitterEntity;
import dev.movingcastle.gadomancy.packager.ArcanePackagerBlock;
import dev.movingcastle.gadomancy.packager.ArcanePackagerEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import dev.movingcastle.gadomancy.jar.GadoJarBlock;
import dev.movingcastle.gadomancy.jar.GadoJarEntity;
import dev.movingcastle.gadomancy.jar.JarKind;
import java.util.List;
import net.minecraft.world.level.ItemLike;
import dev.movingcastle.gadomancy.block.AuraPylonBlock;
import dev.movingcastle.gadomancy.block.AuraPylonBlockEntity;
import dev.movingcastle.gadomancy.block.PylonPeakBlock;
import dev.movingcastle.gadomancy.block.PylonPeakBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocks and block entities (the block items are in {@link GItems}). */
public final class GBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Gadomancy.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Gadomancy.MODID);

    /** Original: iron material, hardness 10, resistance 50, metal sound. */
    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(10.0F, 50.0F).sound(SoundType.METAL)
                .requiresCorrectToolForDrops().noOcclusion();
    }

    public static final DeferredBlock<AuraPylonBlock> AURA_PYLON = BLOCKS.register("aura_pylon", () -> new AuraPylonBlock(metal()));
    /** Light 10 always (original {@code getLightValue}, meta 1). */
    public static final DeferredBlock<PylonPeakBlock> PYLON_PEAK = BLOCKS.register("pylon_peak",
            () -> new PylonPeakBlock(metal().lightLevel(state -> 10)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AuraPylonBlockEntity>> AURA_PYLON_BE = BLOCK_ENTITIES.register("aura_pylon",
            () -> BlockEntityType.Builder.of(AuraPylonBlockEntity::new, AURA_PYLON.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PylonPeakBlockEntity>> PYLON_PEAK_BE = BLOCK_ENTITIES.register("pylon_peak",
            () -> BlockEntityType.Builder.of(PylonPeakBlockEntity::new, PYLON_PEAK.get()).build(null));

    // ---------------------------------------------------------------- G3-1: sticky jars and the mirrored jar

    /** The host jar's properties (hardness 0.3, jar sound), as its own registration. */
    private static BlockBehaviour.Properties jar() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.3F).sound(TTSoundTypes.JAR).noOcclusion();
    }

    /** The standing mirrored jar (original {@code BlockRemoteJar}). */
    public static final DeferredBlock<GadoJarBlock> MIRRORED_JAR = BLOCKS.register("mirrored_jar",
            () -> new GadoJarBlock(jar(), JarKind.MIRRORED, false));
    /** The sticky twins: they hang from the face they were placed against ({@code FACING}), drop the marked plain jar item. */
    public static final DeferredBlock<GadoJarBlock> STICKY_JAR_NORMAL = BLOCKS.register("sticky_jar_normal",
            () -> new GadoJarBlock(jar(), JarKind.NORMAL, true));
    public static final DeferredBlock<GadoJarBlock> STICKY_JAR_VOID = BLOCKS.register("sticky_jar_void",
            () -> new GadoJarBlock(jar(), JarKind.VOID, true));
    public static final DeferredBlock<GadoJarBlock> STICKY_JAR_MIRRORED = BLOCKS.register("sticky_jar_mirrored",
            () -> new GadoJarBlock(jar(), JarKind.MIRRORED, true));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GadoJarEntity>> MIRRORED_JAR_BE = jarEntity("mirrored_jar", MIRRORED_JAR);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GadoJarEntity>> STICKY_JAR_BE = jarEntity("sticky_jar_normal", STICKY_JAR_NORMAL);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GadoJarEntity>> STICKY_VOID_BE = jarEntity("sticky_jar_void", STICKY_JAR_VOID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GadoJarEntity>> STICKY_MIRRORED_BE = jarEntity("sticky_jar_mirrored", STICKY_JAR_MIRRORED);

    private static DeferredHolder<BlockEntityType<?>, BlockEntityType<GadoJarEntity>> jarEntity(String name, DeferredBlock<GadoJarBlock> block) {
        return BLOCK_ENTITIES.register(name, () -> BlockEntityType.Builder.of(GadoJarEntity::new, block.get()).build(null));
    }

    /** The block entity type of a jar block (the block asks for it: {@code AbstractBlockJar.jarType()}). */
    public static BlockEntityType<GadoJarEntity> jarEntity(JarKind kind, boolean sticky) {
        if (!sticky) {
            if (kind == JarKind.MIRRORED) {
                return MIRRORED_JAR_BE.get();
            }
            throw new IllegalArgumentException("only the mirrored jar has a standing Gadomancy block");
        }
        return switch (kind) {
            case NORMAL -> STICKY_JAR_BE.get();
            case VOID -> STICKY_VOID_BE.get();
            case MIRRORED -> STICKY_MIRRORED_BE.get();
        };
    }

    /** The four jar block entity types (renderers, capabilities and tests iterate this). */
    public static List<DeferredHolder<BlockEntityType<?>, BlockEntityType<GadoJarEntity>>> jarEntities() {
        return List.of(MIRRORED_JAR_BE, STICKY_JAR_BE, STICKY_VOID_BE, STICKY_MIRRORED_BE);
    }

    // ---------------------------------------------------------------- G3-2: the arcane dropper and the arcane packager

    /** Original: rock material, hardness 3.5 (the dropper) and 3.0 / resistance 25 (the stone machine the packager is); stone sound. */
    private static BlockBehaviour.Properties stone(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(hardness, resistance).sound(SoundType.STONE)
                .requiresCorrectToolForDrops().noOcclusion();
    }

    public static final DeferredBlock<ArcaneDropperBlock> ARCANE_DROPPER = BLOCKS.register("arcane_dropper",
            () -> new ArcaneDropperBlock(stone(3.5F, 10.0F)));
    public static final DeferredBlock<ArcanePackagerBlock> ARCANE_PACKAGER = BLOCKS.register("arcane_packager",
            () -> new ArcanePackagerBlock(stone(3.0F, 25.0F)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArcaneDropperEntity>> ARCANE_DROPPER_BE = BLOCK_ENTITIES.register("arcane_dropper",
            () -> BlockEntityType.Builder.of(ArcaneDropperEntity::new, ARCANE_DROPPER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArcanePackagerEntity>> ARCANE_PACKAGER_BE = BLOCK_ENTITIES.register("arcane_packager",
            () -> BlockEntityType.Builder.of(ArcanePackagerEntity::new, ARCANE_PACKAGER.get()).build(null));

    // ---------------------------------------------------------------- G3-3: the Essentia Condenser

    /** Original: wood material, hardness 5, resistance 20, axe; light 8 on the formed master only. */
    public static final DeferredBlock<EssentiaCondenserBlock> ESSENTIA_CONDENSER = BLOCKS.register("essentia_condenser",
            () -> new EssentiaCondenserBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(5.0F, 20.0F).sound(SoundType.WOOD)
                    .noOcclusion().lightLevel(state -> state.getValue(EssentiaCondenserBlock.PART) == CondenserPart.BOTTOM ? 8 : 0)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EssentiaCondenserEntity>> ESSENTIA_CONDENSER_BE = BLOCK_ENTITIES.register(
            "essentia_condenser", () -> BlockEntityType.Builder.of(EssentiaCondenserEntity::new, ESSENTIA_CONDENSER.get()).build(null));

    // ---------------------------------------------------------------- G3-4: the Infusion Claw and the Book of Knowledge

    /** Original: rock material, hardness 3.5; the host's arcane stone devices are about as hard. */
    public static final DeferredBlock<InfusionClawBlock> INFUSION_CLAW = BLOCKS.register("infusion_claw",
            () -> new InfusionClawBlock(stone(3.5F, 17.5F)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InfusionClawEntity>> INFUSION_CLAW_BE = BLOCK_ENTITIES.register(
            "infusion_claw", () -> BlockEntityType.Builder.of(InfusionClawEntity::new, INFUSION_CLAW.get()).build(null));

    /** Original: plant ("circuits") material, no hardness set, so it breaks at once; it is a small hovering book; light 8 ({@code getLightValue}). */
    public static final DeferredBlock<KnowledgeBookBlock> KNOWLEDGE_BOOK = BLOCKS.register("knowledge_book",
            () -> new KnowledgeBookBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(0.0F).sound(SoundType.WOOL).noOcclusion().lightLevel(s -> 8)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<KnowledgeBookEntity>> KNOWLEDGE_BOOK_BE = BLOCK_ENTITIES.register(
            "knowledge_book", () -> BlockEntityType.Builder.of(KnowledgeBookEntity::new, KNOWLEDGE_BOOK.get()).build(null));

    // ---------------------------------------------------------------- G4-1: the Enervation Field Emitter

    /** Original: rock material, hardness 3, resistance 25 (the stone machine); light = the field's range ({@code getLightValue}). */
    public static final DeferredBlock<EnervationEmitterBlock> ENERVATION_EMITTER = BLOCKS.register("enervation_emitter",
            () -> new EnervationEmitterBlock(stone(3.0F, 25.0F).lightLevel(state -> state.getValue(EnervationEmitterBlock.RANGE))));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnervationEmitterEntity>> ENERVATION_EMITTER_BE = BLOCK_ENTITIES.register(
            "enervation_emitter", () -> BlockEntityType.Builder.of(EnervationEmitterEntity::new, ENERVATION_EMITTER.get()).build(null));

    // ---------------------------------------------------------------- G4-2: the Node Manipulator

    /** Original: the stone device and the stone machine are both rock, hardness 3, resistance 25. */
    public static final DeferredBlock<dev.movingcastle.gadomancy.manipulator.NodeManipulatorBlock> NODE_MANIPULATOR = BLOCKS.register("node_manipulator",
            () -> new dev.movingcastle.gadomancy.manipulator.NodeManipulatorBlock(stone(3.0F, 25.0F)));
    public static final DeferredBlock<dev.movingcastle.gadomancy.manipulator.RandomizationFocusBlock> RANDOMIZATION_FOCUS = BLOCKS.register(
            "randomization_focus", () -> new dev.movingcastle.gadomancy.manipulator.RandomizationFocusBlock(stone(3.0F, 25.0F)));
    /** G4-4: the gate's focus (stone machine meta 3). */
    public static final DeferredBlock<dev.movingcastle.gadomancy.manipulator.RedirectionFocusBlock> REDIRECTION_FOCUS = BLOCKS.register(
            "redirection_focus", () -> new dev.movingcastle.gadomancy.manipulator.RedirectionFocusBlock(stone(3.0F, 25.0F)));
    public static final DeferredBlock<dev.movingcastle.gadomancy.manipulator.ManipulatorPillarBlock> MANIPULATOR_PILLAR = BLOCKS.register(
            "manipulator_pillar", () -> new dev.movingcastle.gadomancy.manipulator.ManipulatorPillarBlock(stone(3.0F, 25.0F)));
    public static final DeferredBlock<dev.movingcastle.gadomancy.manipulator.ManipulatorPillarTopBlock> MANIPULATOR_PILLAR_TOP = BLOCKS.register(
            "manipulator_pillar_top", () -> new dev.movingcastle.gadomancy.manipulator.ManipulatorPillarTopBlock(stone(3.0F, 25.0F)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.movingcastle.gadomancy.manipulator.NodeManipulatorEntity>> NODE_MANIPULATOR_BE =
            BLOCK_ENTITIES.register("node_manipulator", () -> BlockEntityType.Builder.of(dev.movingcastle.gadomancy.manipulator.NodeManipulatorEntity::new,
                    NODE_MANIPULATOR.get()).build(null));

    private GBlocks() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(GBlocks::capabilities);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        EssentiaCapabilities.registerConduit(event, AURA_PYLON_BE.get(), (be, side) -> be);
        // The same three registrations the host makes for its jars (TTCapabilities.jarCapabilities): tubes and storage on the connecting
        // face only (the host asks connectsOn, which GadoJarEntity answers for the jar's own top), the aspect container on every face.
        for (DeferredHolder<BlockEntityType<?>, BlockEntityType<GadoJarEntity>> holder : jarEntities()) {
            BlockEntityType<GadoJarEntity> type = holder.get();
            EssentiaCapabilities.registerConduit(event, type, (be, side) -> side != null && !be.connectsOn(side) ? null : be);
            event.registerBlockEntity(EssentiaCapabilities.STORAGE, type, (be, side) -> side != null && be.connectsOn(side) ? be.storage(side) : null);
            event.registerBlockEntity(AspectCapabilities.CONTAINER, type, (be, side) -> be);
        }
        // G3-3: the condenser's middle part answers as a conduit on its four sides (the BE decides per part and face) and as an aspect
        // source on any side (including null) for the infusion matrix and the essentia mirrors.
        EssentiaCapabilities.registerConduit(event, ESSENTIA_CONDENSER_BE.get(), (be, side) -> be);
        event.registerBlockEntity(AspectCapabilities.CONTAINER, ESSENTIA_CONDENSER_BE.get(),
                (be, side) -> be.part() == CondenserPart.MIDDLE ? be : null);
        // G3-4: the claw's wand slot for hoppers and pipes (any face but the bottom; the handler decides per face).
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, INFUSION_CLAW_BE.get(), (be, side) -> be.handler(side));
        // G3-2: the dropper's 3x3x3 box as an item handler on its three flat faces only; the packager's slots on the faces it names, and its
        // fabrico store on the top face only (the host's jar registrations, with the face test the host jar uses).
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ARCANE_DROPPER_BE.get(),
                (be, side) -> side != null && ArcaneDropperBlock.isFlatFace(be.getBlockState(), side) ? be.handler() : null);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ARCANE_PACKAGER_BE.get(),
                (be, side) -> side == null ? new InvWrapper(be) : new SidedInvWrapper(be, side));
        BlockEntityType<ArcanePackagerEntity> packager = ARCANE_PACKAGER_BE.get();
        EssentiaCapabilities.registerConduit(event, packager, (be, side) -> side != null && !be.connectsOn(side) ? null : be);
        event.registerBlockEntity(EssentiaCapabilities.STORAGE, packager, (be, side) -> side != null && be.connectsOn(side) ? be.storage(side) : null);
        event.registerBlockEntity(AspectCapabilities.CONTAINER, packager, (be, side) -> side == null || be.connectsOn(side) ? be : null);
        // G4-1: the emitter takes tubes and storage on its bottom face only (connectsOn), the aspect container as the packager's.
        BlockEntityType<EnervationEmitterEntity> emitter = ENERVATION_EMITTER_BE.get();
        EssentiaCapabilities.registerConduit(event, emitter, (be, side) -> side != null && !be.connectsOn(side) ? null : be);
        event.registerBlockEntity(EssentiaCapabilities.STORAGE, emitter, (be, side) -> side != null && be.connectsOn(side) ? be.storage(side) : null);
        event.registerBlockEntity(AspectCapabilities.CONTAINER, emitter, (be, side) -> side == null || be.connectsOn(side) ? be : null);
        // G4-2: the manipulator's wand slot for hoppers and pipes (insert only while formed; the handler decides).
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, NODE_MANIPULATOR_BE.get(), (be, side) -> be.handler(side));
        // The jar items' essentia (phials fill and drain a held jar; the host registers its two jar items the same way).
        ItemLike[] jarItems = {GItems.MIRRORED_JAR.get(), GItems.STICKY_JAR_NORMAL.get(), GItems.STICKY_JAR_VOID.get(), GItems.STICKY_JAR_MIRRORED.get()};
        event.registerItem(EssentiaCapabilities.CONTAINER, (stack, ctx) -> ComponentEssentia.jar(stack), jarItems);
        event.registerItem(EssentiaCapabilities.ITEM_STORAGE,
                (stack, ctx) -> new SingleAspectItemStorage(stack, ComponentEssentia::jar, AbstractBlockEntityJar.CAPACITY, false), jarItems);
    }
}
