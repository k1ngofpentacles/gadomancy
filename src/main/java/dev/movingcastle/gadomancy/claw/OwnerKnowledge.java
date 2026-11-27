package dev.movingcastle.gadomancy.claw;

import com.leclowndu93150.thaumaturge.content.research.PlayerKnowledge;
import dev.movingcastle.gadomancy.Gadomancy;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * An offline claw owner's research (user, g3 Q7 a): the host keeps it as the data attachment {@code thaumaturge:knowledge} on the player,
 * which NeoForge writes under {@code neoforge:attachments} in {@code <world>/playerdata/<uuid>.dat}. Read here with the host's own codec
 * (the category keys need registry access, hence {@link RegistryOps}). A missing or unreadable file is no research at all.
 */
public final class OwnerKnowledge {
    public static final String ATTACHMENTS = "neoforge:attachments";
    public static final String KEY = "thaumaturge:knowledge";

    private OwnerKnowledge() {
    }

    public static PlayerKnowledge read(MinecraftServer server, UUID owner) {
        Path file = server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(owner + ".dat");
        if (!Files.isRegularFile(file)) {
            return new PlayerKnowledge();
        }
        try {
            CompoundTag root = NbtIo.readCompressed(file, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
            PlayerKnowledge decoded = decode(server, root);
            return decoded != null ? decoded : new PlayerKnowledge();
        } catch (IOException | RuntimeException e) {
            Gadomancy.LOG.warn("Could not read the research of claw owner {}: {}", owner, e.toString());
            return new PlayerKnowledge();
        }
    }

    /** The knowledge attachment inside a player file's root tag, or null when the player has none. */
    @Nullable
    public static PlayerKnowledge decode(MinecraftServer server, CompoundTag root) {
        if (!root.contains(ATTACHMENTS, 10)) {
            return null;
        }
        CompoundTag attachments = root.getCompound(ATTACHMENTS);
        if (!attachments.contains(KEY, 10)) {
            return null;
        }
        RegistryOps<net.minecraft.nbt.Tag> ops = RegistryOps.create(NbtOps.INSTANCE, server.registryAccess());
        return PlayerKnowledge.CODEC.codec().parse(ops, attachments.getCompound(KEY)).result().orElse(null);
    }
}
