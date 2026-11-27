package dev.movingcastle.gadomancy.packager;

import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import dev.movingcastle.gadomancy.registry.GItems;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * The Arcane Package (original {@code ItemArcanePackage}, meta 0 = leather, meta 1 = essentia) and its disguise as a loot bag
 * ({@code ItemFakeLootbag}): one class, four registered items. Using it drops every stack at the player's position (item entities, not the
 * inventory) with the host loot bag's coins sound and consumes one.
 */
public final class PackageItem extends Item {
    /** The original's limit on the compressed contents ({@code MAX_PACKAGE_SIZE}). */
    public static final int MAX_PACKAGE_SIZE = 65536;

    private final boolean essentia;
    private final boolean disguised;

    public PackageItem(Properties properties, boolean essentia, boolean disguised) {
        super(properties);
        this.essentia = essentia;
        this.disguised = disguised;
    }

    public boolean essentia() {
        return this.essentia;
    }

    public boolean disguised() {
        return this.disguised;
    }

    /** A disguised package is named as the host loot bag it imitates (leather: common, essentia: uncommon), as the original's fake bag is. */
    @Override
    public String getDescriptionId() {
        return this.disguised ? "item.thaumaturge.loot_bag_" + (this.essentia ? "uncommon" : "common") : "item.gadomancy.arcane_package";
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!this.disguised) {
            tooltip.add(Component.translatable("gadomancy.info.ArcanePackage"));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            for (ItemStack content : contentsOf(held)) {
                level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY(), player.getZ(), content.copy()));
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), TTSounds.COINS.get(), SoundSource.PLAYERS, 0.75F, 1.0F);
        }
        held.shrink(1);
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
    }

    // ------------------------------------------------------------------ contents

    public static List<ItemStack> contentsOf(ItemStack stack) {
        return stack.getOrDefault(GDataComponents.PACKAGE_CONTENTS.get(), PackageContents.EMPTY).stacks();
    }

    private static boolean isPackage(ItemStack stack) {
        return stack.is(GItems.ARCANE_PACKAGE.get()) || stack.is(GItems.ARCANE_PACKAGE_ESSENTIA.get());
    }

    private static boolean isPackageOrDisguise(ItemStack stack) {
        return stack.getItem() instanceof PackageItem;
    }

    /**
     * The original's {@code setContents}: merge the stacks (as {@code InventoryUtils.insertStack} into a scratch inventory: same item and
     * components up to the stack limit), then refuse when a packed package itself holds a package (the original compares only the real
     * package item, so a disguised one inside is fine), or when the serialised contents compress to more than {@link #MAX_PACKAGE_SIZE}.
     * Empty when the package cannot be made (the packager then blows).
     *
     * <p>The merged stacks keep slot order; the original sorted them by the hash of their NBT, which has no gameplay meaning.
     */
    public static Optional<PackageContents> build(List<ItemStack> items, HolderLookup.Provider registries) {
        List<ItemStack> merged = new ArrayList<>();
        for (ItemStack in : items) {
            if (in.isEmpty()) {
                continue;
            }
            ItemStack rest = in.copy();
            for (ItemStack into : merged) {
                if (rest.isEmpty()) {
                    break;
                }
                if (ItemStack.isSameItemSameComponents(into, rest)) {
                    int move = Math.min(rest.getCount(), into.getMaxStackSize() - into.getCount());
                    if (move > 0) {
                        into.grow(move);
                        rest.shrink(move);
                    }
                }
            }
            if (!rest.isEmpty()) {
                merged.add(rest);
            }
        }
        for (ItemStack stack : merged) {
            if (isPackageOrDisguise(stack)) {
                for (ItemStack packed : contentsOf(stack)) {
                    if (isPackage(packed)) {
                        return Optional.empty();
                    }
                }
            }
        }
        if (compressedSize(merged, registries) > MAX_PACKAGE_SIZE) {
            return Optional.empty();
        }
        return Optional.of(new PackageContents(merged));
    }

    /** Size of the contents as the original stored them: the stack list in one compound, compressed. {@code Integer.MAX_VALUE} when it cannot be written. */
    public static int compressedSize(List<ItemStack> stacks, HolderLookup.Provider registries) {
        try {
            Tag list = ItemStack.CODEC.listOf().encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), stacks)
                    .getOrThrow(IllegalStateException::new);
            CompoundTag compound = new CompoundTag();
            compound.put("data", list);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            NbtIo.writeCompressed(compound, out);
            return out.size();
        } catch (IOException | RuntimeException e) {
            return Integer.MAX_VALUE;
        }
    }
}
