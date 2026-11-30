package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.api.recipe.IInfusionRecipe;
import com.leclowndu93150.thaumaturge.api.recipe.ResearchGated;
import dev.movingcastle.gadomancy.disguise.ArmorDisguiseRecipe;
import dev.movingcastle.gadomancy.disguise.Disguise;
import dev.movingcastle.gadomancy.disguise.DisguisePicks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

/**
 * Client glue of the armour disguise book pages (original {@code InfusionVisualDisguiseArmor}, Gadomancy 1.7.10, LGPL, credit Makeo and the
 * Gadomancy team): the armour list (built once, lazily: original {@code findArmorItems}), the research test (original {@code canSee}) and the
 * per-second cache of {@link DisguisePicks#pick}. Reached only through {@link DisguisePicks#display}, which the recipe calls on the render thread.
 *
 * <p>The research test: an item is seen when some recipe that makes it is ungated, or the player passes the gate of one that is (the host's
 * {@code ResearchGated.doesPassGate}, which reads the client's own knowledge, as the host's JEI page does), or no recipe makes it. The recipe
 * index is built once per recipe manager.
 */
public final class DisguiseDisplay implements DisguisePicks.Picker {
    private static final DisguiseDisplay INSTANCE = new DisguiseDisplay();

    private static List<ItemStack> armour;
    private RecipeManager indexedFor;
    private final Set<Item> open = new HashSet<>();
    private final Map<Item, List<ResearchGated>> gated = new HashMap<>();
    private long second = Long.MIN_VALUE;
    private final DisguisePicks.Pick[] cache = new DisguisePicks.Pick[2];

    private DisguiseDisplay() {
    }

    public static void register() {
        DisguisePicks.setPicker(INSTANCE);
    }

    /** Every item worn in a humanoid armour slot, the elytra aside (the port's own {@link Disguise#armourSlot}). */
    private static List<ItemStack> armour() {
        if (armour == null) {
            List<ItemStack> list = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                ItemStack stack = new ItemStack(item);
                if (Disguise.armourSlot(stack) != null) {
                    list.add(stack);
                }
            }
            armour = list;
        }
        return armour;
    }

    private void index(RecipeManager manager, net.minecraft.core.HolderLookup.Provider access) {
        indexedFor = manager;
        open.clear();
        gated.clear();
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            Recipe<?> recipe = holder.value();
            if (recipe instanceof ArmorDisguiseRecipe) {
                continue; // its own result is the display pick
            }
            ItemStack result;
            try {
                result = recipe instanceof IInfusionRecipe infusion ? infusion.resultItem() : recipe.getResultItem(access);
            } catch (RuntimeException e) {
                continue;
            }
            if (result == null || result.isEmpty()) {
                continue;
            }
            if (recipe instanceof ResearchGated g && g.researchGate().isPresent()) {
                gated.computeIfAbsent(result.getItem(), k -> new ArrayList<>(2)).add(g);
            } else {
                open.add(result.getItem());
            }
        }
    }

    private boolean canSee(ItemStack stack, Player player) {
        Item item = stack.getItem();
        if (open.contains(item)) {
            return true;
        }
        List<ResearchGated> gates = gated.get(item);
        if (gates == null) {
            return true;
        }
        for (ResearchGated g : gates) {
            if (g.doesPassGate(player)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public DisguisePicks.Pick current(boolean transparent) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return null;
        }
        long now = System.currentTimeMillis() / 1000L;
        if (now != second) {
            second = now;
            cache[0] = null;
            cache[1] = null;
        }
        int slot = transparent ? 1 : 0;
        if (cache[slot] == null) {
            RecipeManager manager = mc.level.getRecipeManager();
            if (indexedFor != manager) {
                index(manager, mc.level.registryAccess());
            }
            Player player = mc.player;
            cache[slot] = DisguisePicks.pick(now, armour(), s -> canSee(s, player), transparent);
        }
        return cache[slot];
    }
}
