package dev.movingcastle.gadomancy.jar;

import com.leclowndu93150.thaumaturge.content.essentia.jar.JarItem;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * The mirrored jar's item (original {@code ItemBlockRemoteJar}). Right-click a placed mirrored jar with it: the jar gets a new network
 * if it has none, and the item copies the jar's id (placing the item then joins that network, through the {@code network_id} component).
 * Sneak-use in the air clears the item's id. Extends the host's {@link JarItem} (contents bar, alembic scoop).
 */
public final class MirroredJarItem extends JarItem {
    public MirroredJarItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** The original's {@code onItemUseFirst}: link the item to the clicked mirrored jar. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof GadoJarEntity jar) || jar.kind() != JarKind.MIRRORED) {
            return InteractionResult.PASS;
        }
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            return InteractionResult.CONSUME;
        }
        if (!level.isClientSide()) {
            UUID current = stack.get(GDataComponents.NETWORK_ID.get());
            UUID jarId = jar.networkId();
            if (jarId == null) {
                player.displayClientMessage(Component.translatable("gadomancy.info.RemoteJar.new"), false);
                jarId = UUID.randomUUID();
                jar.setNetworkId(jarId);
                stack.set(GDataComponents.NETWORK_ID.get(), jarId);
            } else if (!jarId.equals(current)) {
                player.displayClientMessage(Component.translatable("gadomancy.info.RemoteJar.connected"), false);
                stack.set(GDataComponents.NETWORK_ID.get(), jarId);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Sneak-use in the air: forget the network. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && stack.has(GDataComponents.NETWORK_ID.get())) {
            if (!level.isClientSide()) {
                stack.remove(GDataComponents.NETWORK_ID.get());
                player.displayClientMessage(Component.translatable("gadomancy.info.RemoteJar.clear"), false);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        return super.use(level, player, hand);
    }
}
