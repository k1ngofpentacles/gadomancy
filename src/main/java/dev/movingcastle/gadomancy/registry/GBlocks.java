package dev.movingcastle.gadomancy.registry;

import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import dev.movingcastle.gadomancy.Gadomancy;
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

    private GBlocks() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(GBlocks::capabilities);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        EssentiaCapabilities.registerConduit(event, AURA_PYLON_BE.get(), (be, side) -> be);
    }
}
