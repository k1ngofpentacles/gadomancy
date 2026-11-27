package dev.movingcastle.gadomancy.jar;

import com.leclowndu93150.thaumaturge.content.essentia.smeltery.BlockEntityAlembic;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import dev.movingcastle.gadomancy.registry.GItems;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;

/**
 * Sticky placement and the two tooltip lines (G3-1).
 *
 * <p><b>Placement.</b> A host jar item (normal or void) or our mirrored jar item carrying {@code gadomancy:sticky} places the sticky
 * twin block instead. The host's {@code JarItem} is not ours to change, so this hooks {@link UseItemOnBlockEvent} in the
 * {@code ITEM_AFTER_BLOCK} phase (NeoForge fires it just before {@code Item.useOn}, after the clicked block has declined the item):
 * the twin's own {@code BlockItem.useOn} runs on the same context, so the real held stack is shrunk, its components (contents, label,
 * network id) are applied to the new block entity by vanilla's own path, sounds and replaceable-block rules apply, and the twin's
 * {@code getStateForPlacement} sets {@code FACING} to the face opposite the one clicked. No mixin. The twin skips NeoForge's
 * {@code onPlaceItemIntoWorld} wrapper (no {@code BlockEvent.EntityPlaceEvent}); {@code RightClickBlock} and the interact-position
 * checks of the server still ran before this point.
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class JarEvents {
    private JarEvents() {
    }

    /** The sticky twin's item for a marked item, or null if the item cannot be made sticky (Q1 a: warded jar, void jar, mirrored jar only). */
    public static Item twinOf(Item item) {
        if (item == TTItems.JAR_NORMAL.get()) {
            return GItems.STICKY_JAR_NORMAL.get();
        }
        if (item == TTItems.JAR_VOID.get()) {
            return GItems.STICKY_JAR_VOID.get();
        }
        if (item == GItems.MIRRORED_JAR.get()) {
            return GItems.STICKY_JAR_MIRRORED.get();
        }
        return null;
    }

    public static boolean isSticky(ItemStack stack) {
        return stack.has(GDataComponents.STICKY.get());
    }

    @SubscribeEvent
    public static void onUseOn(UseItemOnBlockEvent event) {
        if (event.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_AFTER_BLOCK) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!isSticky(stack)) {
            return;
        }
        Item twin = twinOf(stack.getItem());
        if (twin == null) {
            return;
        }
        Player player = event.getPlayer();
        if (player != null && !player.getAbilities().mayBuild) {
            return;
        }
        // The host jar item scoops from an alembic it is used on; leave that to it.
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof BlockEntityAlembic) {
            return;
        }
        InteractionResult result = twin.useOn(event.getUseOnContext());
        event.cancelWithResult(switch (result) {
            case SUCCESS -> ItemInteractionResult.SUCCESS;
            case CONSUME -> ItemInteractionResult.CONSUME;
            case CONSUME_PARTIAL -> ItemInteractionResult.CONSUME_PARTIAL;
            default -> ItemInteractionResult.FAIL;
        });
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (isSticky(stack) && twinOf(stack.getItem()) != null) {
            event.getToolTip().add(Component.translatable("gadomancy.lore.stickyjar").withStyle(ChatFormatting.GRAY));
        }
        UUID network = stack.get(GDataComponents.NETWORK_ID.get());
        if (network != null) {
            event.getToolTip().add(Component.translatable("gadomancy.lore.remotejar", JarNames.generateName(network)));
        }
    }
}
