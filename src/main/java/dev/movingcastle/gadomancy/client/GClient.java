package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.item.AuraCore;
import dev.movingcastle.gadomancy.registry.GBlocks;
import dev.movingcastle.gadomancy.registry.GEntities;
import dev.movingcastle.gadomancy.registry.GItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Client-only registration. */
@EventBusSubscriber(modid = Gadomancy.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GClient {
    private GClient() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(GEntities.AURA_CORE.get(), ItemEntityRenderer::new);
        event.registerEntityRenderer(GEntities.PYLON_CRYSTAL.get(), PylonCrystalRenderer::new);
        // G3-4: the note a Book of Knowledge holds is a plain item entity to look at (the floating book itself is the chief's renderer).
        event.registerEntityRenderer(GEntities.HELD_NOTE.get(), ItemEntityRenderer::new);
        // G3-1: one renderer for the four jar block entities (liquid, label, brace and lid extension turned onto the face a sticky jar
        // hangs from; the mirror pane inside an empty mirrored jar). The host registers its own renderer for its three types only.
        for (var type : GBlocks.jarEntities()) {
            event.registerBlockEntityRenderer(type.get(), GadoJarRenderer::new);
        }
        // G3-2: the bellows pumping inside the dropper, and the packager's piston.
        event.registerBlockEntityRenderer(GBlocks.ARCANE_DROPPER_BE.get(), ArcaneDropperRenderer::new);
        event.registerBlockEntityRenderer(GBlocks.ARCANE_PACKAGER_BE.get(), ArcanePackagerRenderer::new);
        // G3-3: the void orb in the condenser's middle block.
        event.registerBlockEntityRenderer(GBlocks.ESSENTIA_CONDENSER_BE.get(), CondenserRenderer::new);
        // G3-4: the claw's plates, wand, zaps and orb (its block model is empty), and the floating book.
        event.registerBlockEntityRenderer(GBlocks.INFUSION_CLAW_BE.get(), ClawRenderer::new);
        event.registerBlockEntityRenderer(GBlocks.KNOWLEDGE_BOOK_BE.get(), KnowledgeBookRenderer::new);
        // G4-2: the wand floating over a formed node manipulator.
        event.registerBlockEntityRenderer(GBlocks.NODE_MANIPULATOR_BE.get(), NodeManipulatorRenderer::new);
        // G4-1: the essentia in the emitter's small jar (the glass is in the block model).
        event.registerBlockEntityRenderer(GBlocks.ENERVATION_EMITTER_BE.get(), EmitterRenderer::new);
    }

    // G5-2 look: the Ethereal Familiar's orbiting wisp is FamiliarRenderer (a Curios renderer, registered in clientSetup), its item icon is
    // FamiliarItemRenderer (itemRenderers below). The server bolt still starts at the wearer + 1.22 up (familiar/FamiliarBolts): the wisp's
    // place is a client-only function of time, and the bolt arrives from the server as a host effect packet, so it does not start on the wisp.

    /** G3-4: the claw's seven plate models, drawn by {@link ClawRenderer}. */
    @SubscribeEvent
    public static void extraModels(net.neoforged.neoforge.client.event.ModelEvent.RegisterAdditional event) {
        ClawRenderer.PARTS.forEach(event::register);
    }

    /** G3-2: the packager's screen. */
    @SubscribeEvent
    public static void screens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
        event.register(dev.movingcastle.gadomancy.registry.GMenus.PACKAGER.get(), PackagerScreen::new);
        event.register(dev.movingcastle.gadomancy.registry.GMenus.CLAW.get(), ClawScreen::new);
    }

    /** The mirrored jar item is drawn by code, like the host's jar items (liquid, label, and the mirror while it is empty). */
    @SubscribeEvent
    public static void itemRenderers(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new MirroredJarItemRenderer();
                }
                return this.renderer;
            }
        }, GItems.MIRRORED_JAR.get());
        // G3-4: the Book of Knowledge item is the open book.
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new KnowledgeBookItemRenderer();
                }
                return this.renderer;
            }
        }, GItems.KNOWLEDGE_BOOK.get());
        // G5-2: the Ethereal Familiar's icon is its wisp.
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new FamiliarItemRenderer();
                }
                return this.renderer;
            }
        }, GItems.ETHEREAL_FAMILIAR.get());
    }

    /** The core layer takes its aspect's colour (original: getColorFromItemStack pass 0); the border stays untinted. */
    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> {
            var type = AuraCore.type(stack);
            if (tint != 0 || type.isBlank()) {
                return 0xFFFFFFFF;
            }
            var level = Minecraft.getInstance().level;
            if (level != null) {
                var holder = Aspects.resolve(level, type.primal());
                if (holder != null) {
                    return 0xFF000000 | holder.value().color();
                }
            }
            return type.fallbackColor();
        }, GItems.AURA_CORE.get());
        // The Runic Golem Girdle is the host's fancy belt texture tinted toward the runic shield's blue (art rule: same item type, tint).
        event.register((stack, tint) -> RUNIC_BLUE, GItems.RUNIC_GOLEM_GIRDLE.get());
        // Original ItemElement.getColorFromItemStack: EnumElementType.DARKNESS has render colour 0, so the icon is drawn black.
        event.register((stack, tint) -> 0xFF000000, GItems.ELEMENT_OF_DARKNESS.get());
    }

    private static final int RUNIC_BLUE = 0xFF8FB4FF;

    /** Selects the blank model (animated blank core art) from the item model's overrides. */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(GItems.AURA_CORE.get(), Gadomancy.id("blank"),
                (stack, level, entity, seed) -> AuraCore.type(stack).isBlank() ? 1.0F : 0.0F));
        // GP4: the two book-display recipes answer a display value on the render thread only; the armour pages' pick comes from DisguiseDisplay.
        event.enqueueWork(() -> {
            dev.movingcastle.gadomancy.DisplayHooks.setRenderThreadTest(com.mojang.blaze3d.systems.RenderSystem::isOnRenderThread);
            DisguiseDisplay.register();
        });
        // G5-2: the worn familiar (Curios renderer on every rendered wearer).
        event.enqueueWork(() -> top.theillusivec4.curios.api.client.CuriosRendererRegistry.register(GItems.ETHEREAL_FAMILIAR.get(), FamiliarRenderer::new));
    }
}
