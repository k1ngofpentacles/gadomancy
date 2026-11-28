package dev.movingcastle.gadomancy.registry;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.golem.CarriedEssentia;
import dev.movingcastle.gadomancy.growing.GrowingState;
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

    /**
     * G4-3: a growing node's state, on the host's node block entity (and on a host jar node that holds one). Having it is what makes a node growing. Saved
     * with the block entity; the client gets a bare marker only (its stream codec), so {@code GrowingNodes.isGrowing} answers on both sides.
     * NeoForge sends it with the chunk (initial sync) and again whenever the attachment is set or removed.
     */
    public static final Supplier<AttachmentType<GrowingState>> GROWING = ATTACHMENTS.register("growing",
            () -> AttachmentType.builder(GrowingState::new)
                    .serialize(GrowingState.CODEC)
                    .sync(GrowingState.MARKER_CODEC)
                    .build());

    private GAttachments() {
    }
}
