package dev.movingcastle.gadomancy.disguise;

import com.mojang.serialization.Codec;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

/**
 * G5-4: the {@code gadomancy:disguise} item component (the original's persistent {@code gadomancy.disguise} NBT on a worn piece, adapted from
 * Gadomancy 1.7.10 {@code InfusionDisguiseArmor.disguiseStack}, LGPL, credit Makeo and the Gadomancy team). The piece is the stack the wearer is
 * drawn in (count 1, its own components kept); an empty piece means "transparent" (the original's boolean {@code true}, an invisibility potion
 * merged into the armour).
 *
 * <p>Also the rules of what can be disguised (user Q8 a, 2026-11-28): anything worn in a humanoid armour slot, resolved the way the game resolves it
 * ({@link net.minecraft.world.entity.LivingEntity#getEquipmentSlotForItem}: the NeoForge stack override, then {@link Equipable}), so other mods'
 * armour, the turtle helmet, the carved pumpkin and mob heads count; the elytra is refused on both sides.
 */
public record Disguise(ItemStack piece) {
    /** The invisibility potion's result: the worn piece is not drawn at all. */
    public static final Disguise TRANSPARENT = new Disguise(ItemStack.EMPTY);

    public static final Codec<Disguise> CODEC = ItemStack.OPTIONAL_CODEC.xmap(Disguise::new, Disguise::piece);
    public static final StreamCodec<RegistryFriendlyByteBuf, Disguise> STREAM_CODEC = ItemStack.OPTIONAL_STREAM_CODEC.map(Disguise::new, Disguise::piece);

    public boolean transparent() {
        return piece.isEmpty();
    }

    // ItemStack has no value equality: the component needs it (two equal disguised pieces must stack-compare and sync as equal).
    @Override
    public boolean equals(Object o) {
        return o instanceof Disguise other && ItemStack.matches(piece, other.piece);
    }

    @Override
    public int hashCode() {
        return ItemStack.hashItemAndComponents(piece);
    }

    // ---------------------------------------------------------------- reads

    @Nullable
    public static Disguise of(ItemStack stack) {
        return stack.get(GDataComponents.DISGUISE.get());
    }

    public static boolean isDisguised(ItemStack stack) {
        return stack.has(GDataComponents.DISGUISE.get());
    }

    // ---------------------------------------------------------------- the rules

    /**
     * The humanoid armour slot a stack is worn in, or null (not wearable, the elytra, a hand item, a wolf armour). The same resolution as
     * {@code LivingEntity.getEquipmentSlotForItem} ({@code IItemStackExtension.getEquipmentSlot()} first, then {@link Equipable#get}), without an
     * entity (the recipe has none), so it skips the entity's {@code canUseSlot}.
     */
    @Nullable
    public static EquipmentSlot armourSlot(ItemStack stack) {
        if (stack.isEmpty() || isElytra(stack)) {
            return null;
        }
        EquipmentSlot slot = stack.getEquipmentSlot();
        if (slot == null) {
            Equipable equipable = Equipable.get(stack);
            slot = equipable == null ? null : equipable.getEquipmentSlot();
        }
        return slot != null && slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR ? slot : null;
    }

    /**
     * The elytra: the item itself or any {@link ElytraItem}. {@code canElytraFly} is not asked: it takes the wearer, which a recipe has not, and
     * other mods' implementations may not accept null. (A flight chestplate of another mod is therefore not refused.)
     */
    public static boolean isElytra(ItemStack stack) {
        return stack.is(Items.ELYTRA) || stack.getItem() instanceof ElytraItem;
    }

    /** A plain, splash or lingering potion item whose effects (its potion's or its custom ones) include invisibility: the original's {@code isInvisItem}. */
    public static boolean isInvisibilityPotion(ItemStack stack) {
        if (!(stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION))) {
            return false;
        }
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) {
            return false;
        }
        for (MobEffectInstance effect : contents.getAllEffects()) {
            if (effect.getEffect().is(MobEffects.INVISIBILITY)) {
                return true;
            }
        }
        return false;
    }

    /** The original's {@code isValidDisguise}: neither already disguised; an invisibility potion, or a piece for the same armour slot. */
    public static boolean canDisguise(ItemStack centre, ItemStack disguise) {
        EquipmentSlot slot = armourSlot(centre);
        if (slot == null || isDisguised(centre) || isDisguised(disguise)) {
            return false;
        }
        return isInvisibilityPotion(disguise) || armourSlot(disguise) == slot;
    }

    /** The disguise a matched disguise stack gives: the piece (count 1), or transparent for a potion. */
    public static Disguise from(ItemStack disguise) {
        return isInvisibilityPotion(disguise) ? TRANSPARENT : new Disguise(disguise.copyWithCount(1));
    }
}
