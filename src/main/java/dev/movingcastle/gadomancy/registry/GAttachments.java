package dev.movingcastle.gadomancy.registry;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.golem.CarriedEssentia;
import java.util.function.Supplier;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** G3-E1: data attachments. */
public final class GAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Gadomancy.MODID);

    /** The essentia a host golem carries: saved with the golem, synced to its trackers by NeoForge (no payload of ours). */
    public static final Supplier<AttachmentType<CarriedEssentia>> CARRIED_ESSENTIA = ATTACHMENTS.register("carried_essentia",
            () -> AttachmentType.builder(() -> CarriedEssentia.PLACEHOLDER)
                    .serialize(CarriedEssentia.CODEC)
                    .sync(CarriedEssentia.STREAM_CODEC)
                    .build());

    private GAttachments() {
    }
}
