package dev.movingcastle.gadomancy.packager;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * What an Arcane Package holds (the original's compressed {@code items} byte array, here a plain list of stacks in a data component).
 * Value equality over the stacks, so two packages with the same contents stack as the original's did.
 */
public record PackageContents(List<ItemStack> stacks) {
    public static final PackageContents EMPTY = new PackageContents(List.of());
    public static final Codec<PackageContents> CODEC = ItemStack.CODEC.listOf().xmap(PackageContents::new, PackageContents::stacks);
    public static final StreamCodec<RegistryFriendlyByteBuf, PackageContents> STREAM_CODEC =
            ItemStack.LIST_STREAM_CODEC.map(PackageContents::new, PackageContents::stacks);

    public PackageContents {
        List<ItemStack> copy = new ArrayList<>(stacks.size());
        for (ItemStack stack : stacks) {
            copy.add(stack.copy());
        }
        stacks = List.copyOf(copy);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PackageContents o && ItemStack.listMatches(this.stacks, o.stacks);
    }

    @Override
    public int hashCode() {
        return ItemStack.hashStackList(this.stacks);
    }
}
