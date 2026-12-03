package dev.movingcastle.gadomancy;

import dev.movingcastle.gadomancy.golem.GolemShieldEvents;
import dev.movingcastle.gadomancy.network.AchromaticPayload;
import dev.movingcastle.gadomancy.registry.GGolems;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import dev.movingcastle.gadomancy.registry.GBlocks;
import dev.movingcastle.gadomancy.registry.GCreativeTabs;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import dev.movingcastle.gadomancy.registry.GEntities;
import dev.movingcastle.gadomancy.registry.GItems;
import dev.movingcastle.gadomancy.registry.GMobEffects;
import dev.movingcastle.gadomancy.registry.GRecipes;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Gadomancy (Makeo and the Gadomancy team, LGPL) ported to NeoForge 1.21.1 on top of Thaumaturge.
 * G1 is the aura: the Aura Cores, the Aura Pylon and the aura effects (the open table in {@code registry/GAuraEffects}).
 */
@Mod(Gadomancy.MODID)
public final class Gadomancy {
    public static final String MODID = "gadomancy";
    public static final Logger LOG = LoggerFactory.getLogger("Gadomancy");

    public Gadomancy(IEventBus modBus) {
        GDataComponents.COMPONENTS.register(modBus);
        GBlocks.register(modBus);
        GItems.ITEMS.register(modBus);
        GRecipes.SERIALIZERS.register(modBus);
        dev.movingcastle.gadomancy.registry.GMenus.MENUS.register(modBus);
        GEntities.ENTITY_TYPES.register(modBus);
        GCreativeTabs.TABS.register(modBus);
        GMobEffects.MOB_EFFECTS.register(modBus);
        GAuraEffects.register(modBus);
        modBus.addListener(AchromaticPayload::register);
        modBus.addListener(dev.movingcastle.gadomancy.manipulator.AncientStonesPack::onAddPackFinders);
        modBus.addListener(dev.movingcastle.gadomancy.network.ManipulatorFxPayload::register);
        modBus.addListener(dev.movingcastle.gadomancy.network.GrowingNodeFxPayload::register);
        modBus.addListener(dev.movingcastle.gadomancy.network.FamiliarBoltPayload::register);
        GGolems.MATERIALS.register(modBus);
        dev.movingcastle.gadomancy.registry.GAttachments.ATTACHMENTS.register(modBus);
        // G3-4: the host matrix is the claw's first (default) target; other mods append theirs at their own setup.
        // The target list lives in Castle Lib since the split (0.18.0); the owner lookup is the claw block entity above the target.
        dev.movingcastle.castlelib.shared.claw.ClawTargets.register(new dev.movingcastle.gadomancy.claw.MatrixClawTarget());
        dev.movingcastle.castlelib.shared.claw.ClawTargets.register(new dev.movingcastle.gadomancy.claw.SalisClawTarget());
        dev.movingcastle.castlelib.shared.claw.ClawTargets.setOwnerLookup((level, pos) ->
                level.getBlockEntity(pos.above()) instanceof dev.movingcastle.gadomancy.claw.InfusionClawEntity c ? c.ownerId() : null);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(GolemShieldEvents::registerAccessory));
        // G5-1: the Curios validator that admits the Ethereal Familiar to the necklace slot (it is deliberately not in the curios:necklace tag).
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(dev.movingcastle.gadomancy.familiar.FamiliarEvents::registerValidator));
        // G5-2: the original's "any one of the four elements" rule for Arc Amplification and Sensitivity Boost (host unlock conditions, both sides).
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(dev.movingcastle.gadomancy.familiar.FamiliarResearch::register));
        // G5-2: built-in data packs that restore the add-on aspects of two research entries when the add-on is loaded.
        modBus.addListener((net.neoforged.neoforge.event.AddPackFindersEvent event) -> {
            dev.movingcastle.castlelib.shared.aspect.AddonAspectPacks.add(event, MODID, "thaumadditions", "resourcepacks/addon_thaumadditions", "Gadomancy: Thaumic Additions aspects");
            dev.movingcastle.castlelib.shared.aspect.AddonAspectPacks.add(event, MODID, "forbiddenmagic", "resourcepacks/addon_forbiddenmagic", "Gadomancy: Forbidden Magic aspects");
        });
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
