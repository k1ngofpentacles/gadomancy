package dev.movingcastle.gadomancy.compat;

import dev.movingcastle.gadomancy.claw.InfusionClawEntity;
import dev.movingcastle.gadomancy.jar.GadoJarEntity;
import dev.movingcastle.gadomancy.jar.JarNames;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/**
 * The text and server-data helpers behind the two Jade lines (G6-1). Jade-free on purpose: only {@code compat.jade.GadomancyJadePlugin}
 * and its providers touch {@code snownee.jade}; this class is plain Minecraft, so it loads (and the tests reach it) without Jade.
 *
 * <p>Adapted from Gadomancy 1.0.7.3 {@code IntegrationWaila} (Makeo and the Gadomancy team, LGPL): the claw's owner line and the
 * remote jar's network line.
 */
public final class JadeLines {
    public static final String OWNER_KEY = "gadomancy.info.InfusionClaw.waila";
    public static final String NETWORK_KEY = "gadomancy.lore.remotejar";
    /** Server-data keys (Jade merges every provider's tag into one, so they are namespaced). */
    public static final String TAG_OWNER = "gadomancy_claw_owner";
    public static final String TAG_NETWORK = "gadomancy_jar_network";

    private JadeLines() {
    }

    /** "Owner:" then the name: the original joined both into one string after the label's §7, so the name is gray too. */
    public static Component ownerLine(String name) {
        return Component.translatable(OWNER_KEY).append(Component.literal(" " + name).withStyle(ChatFormatting.GRAY));
    }

    public static Component networkLine(UUID id) {
        return Component.translatable(NETWORK_KEY, JarNames.generateName(id));
    }

    /** Server side: writes the claw's owner name when it has one. */
    public static void writeClaw(CompoundTag tag, InfusionClawEntity claw) {
        if (claw.hasOwner() && !claw.ownerName().isEmpty()) {
            tag.putString(TAG_OWNER, claw.ownerName());
        }
    }

    /** Client side: the owner name from the server data, or null (no line). */
    @Nullable
    public static String readOwner(CompoundTag tag) {
        return tag.contains(TAG_OWNER) && !tag.getString(TAG_OWNER).isEmpty() ? tag.getString(TAG_OWNER) : null;
    }

    /** Server side: writes the network id of a mirrored jar. */
    public static void writeJar(CompoundTag tag, GadoJarEntity jar) {
        UUID id = jar.networkId();
        if (id != null) {
            tag.putUUID(TAG_NETWORK, id);
        }
    }

    @Nullable
    public static UUID readNetwork(CompoundTag tag) {
        return tag.hasUUID(TAG_NETWORK) ? tag.getUUID(TAG_NETWORK) : null;
    }
}
