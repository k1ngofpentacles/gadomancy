package dev.movingcastle.gadomancy.growing;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * What the original's {@code GrowingNodeBehavior} kept: per-aspect saturation, overall happiness, the last aspect fed and how many times in a row, and
 * whether the node is saturated for good. It is the data attachment on the host's node block entity ({@code registry/GAttachments.GROWING}): having it
 * is what makes a node growing. Saved with the block entity (NBT below), copied into the jar item's {@code growing_node} component and back.
 *
 * <p>Mutable, server side only: the client gets a bare marker (the stream codec writes one flag and builds an empty state). The transient fields are
 * the original's tile fields that were never saved ({@code ticksExisted}, the locked-on prey, the running vortex explosion).
 *
 * <p><b>Save bug fixed.</b> The original wrote the last-fed aspect under {@code lastFedAspect} and tested for the key {@code lastFed} when reading,
 * which it never wrote, so the feeding streak was forgotten on every reload ({@code GrowingNodeBehavior.java:275, 296-299}). Here one key, {@code lastFedAspect},
 * is both written and tested.
 */
public final class GrowingState {
    public static final Codec<GrowingState> CODEC = CompoundTag.CODEC.xmap(GrowingState::fromTag, GrowingState::toTag);
    /** Client side: a flag only (the behaviour runs on the server). Something must be written, or NeoForge sends nothing. */
    public static final StreamCodec<RegistryFriendlyByteBuf, GrowingState> MARKER_CODEC =
            StreamCodec.of((buf, state) -> buf.writeBoolean(true), buf -> {
                buf.readBoolean();
                return new GrowingState();
            });

    /** The original's {@code overallSaturated}. */
    public boolean saturated;
    /** The original's {@code overallHappiness}. */
    public double happiness;
    /** Aspect id to saturation, 0 to 110 and over (the original's {@code aspectSaturation}, insertion ordered). */
    public final Map<ResourceLocation, Double> saturation = new LinkedHashMap<>();
    @Nullable
    public ResourceLocation lastFed;
    public int lastFedRow;

    // transient: never saved, as the original's
    /** Ticks this node has been ticked since it loaded (the original's {@code ticksExisted}). */
    public int ticks;
    /** The node it is preying on (the original's {@code fixedNode}). */
    @Nullable
    public BlockPos prey;
    @Nullable
    public VortexExplosion explosion;

    public GrowingState() {
    }

    /** A copy of everything that is saved (not the transient fields). */
    public GrowingState copy() {
        return fromTag(toTag());
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("overallSaturated", saturated);
        tag.putDouble("overallHappiness", happiness);
        if (lastFed != null) {
            tag.putString("lastFedAspect", lastFed.toString());
            tag.putInt("lastFedRow", lastFedRow);
        }
        ListTag list = new ListTag();
        for (Map.Entry<ResourceLocation, Double> e : saturation.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putString("aspectName", e.getKey().toString());
            entry.putDouble("aspectSaturation", e.getValue());
            list.add(entry);
        }
        tag.put("saturationValues", list);
        return tag;
    }

    public static GrowingState fromTag(CompoundTag tag) {
        GrowingState s = new GrowingState();
        s.saturated = tag.getBoolean("overallSaturated");
        s.happiness = tag.getDouble("overallHappiness");
        if (tag.contains("lastFedAspect")) {
            s.lastFed = ResourceLocation.tryParse(tag.getString("lastFedAspect"));
            s.lastFedRow = tag.getInt("lastFedRow");
        }
        ListTag list = tag.getList("saturationValues", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(entry.getString("aspectName"));
            if (id != null) {
                s.saturation.put(id, entry.getDouble("aspectSaturation"));
            }
        }
        return s;
    }

    /** The aspect ids with a saturation entry, in order (for tests). */
    public List<ResourceLocation> aspects() {
        return new ArrayList<>(saturation.keySet());
    }
}
