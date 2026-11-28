package dev.movingcastle.gadomancy.compat.jade;

import dev.movingcastle.gadomancy.claw.InfusionClawBlock;
import dev.movingcastle.gadomancy.claw.InfusionClawEntity;
import dev.movingcastle.gadomancy.compat.JadeLines;
import dev.movingcastle.gadomancy.jar.GadoJarBlock;
import dev.movingcastle.gadomancy.jar.GadoJarEntity;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * The optional Jade plugin (G6-1): the Infusion Claw's owner and the mirrored jar's network name. Adapted from Gadomancy 1.0.7.3
 * {@code IntegrationWaila} (Makeo and the Gadomancy team, LGPL). This package is the only code in the mod that touches
 * {@code snownee.jade}; Jade finds the class by its {@link WailaPlugin} annotation, so the mod loads without Jade.
 *
 * <p>Each line is one component provider with its own UID, on by default and not required, so Jade lists a toggle for it
 * ({@code config.jade.plugin_gadomancy.<path>}). The data comes through Jade's server data providers (no packet of ours).
 */
@WailaPlugin
public final class GadomancyJadePlugin implements IWailaPlugin {
    static final ResourceLocation CLAW_UID = ResourceLocation.fromNamespaceAndPath("gadomancy", "infusion_claw");
    static final ResourceLocation JAR_UID = ResourceLocation.fromNamespaceAndPath("gadomancy", "mirrored_jar");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(ClawData.INSTANCE, InfusionClawEntity.class);
        registration.registerBlockDataProvider(JarData.INSTANCE, GadoJarEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(ClawLine.INSTANCE, InfusionClawBlock.class);
        registration.registerBlockComponent(JarLine.INSTANCE, GadoJarBlock.class);
    }

    enum ClawData implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return CLAW_UID;
        }

        @Override
        public boolean shouldRequestData(BlockAccessor accessor) {
            return accessor.getBlockEntity() instanceof InfusionClawEntity; // client-side check: the owner is not relied on to be synced
        }

        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof InfusionClawEntity claw) {
                JadeLines.writeClaw(tag, claw);
            }
        }
    }

    enum JarData implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return JAR_UID;
        }

        @Override
        public boolean shouldRequestData(BlockAccessor accessor) {
            return accessor.getBlockEntity() instanceof GadoJarEntity; // the id is sent only when set (appendServerData)
        }

        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof GadoJarEntity jar) {
                JadeLines.writeJar(tag, jar);
            }
        }
    }

    enum ClawLine implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return CLAW_UID;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            String owner = JadeLines.readOwner(accessor.getServerData());
            if (owner != null) {
                tooltip.add(JadeLines.ownerLine(owner));
            }
        }
    }

    enum JarLine implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return JAR_UID;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            UUID network = JadeLines.readNetwork(accessor.getServerData());
            if (network != null) {
                tooltip.add(JadeLines.networkLine(network));
            }
        }
    }
}
