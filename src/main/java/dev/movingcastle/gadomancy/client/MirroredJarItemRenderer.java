package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.client.model.JarItemSpecialRenderer;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaList;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * The mirrored jar as an item (original {@code ItemRenderRemoteJar}: the item is drawn by the block's own renderer). The host's jar item
 * renderer draws the block (our model, with the pot), the liquid and the label; an empty jar gets the mirror on its floor first, open
 * when the stack carries a network. The portal surface behind an open pane is drawn in the world only, not in inventory slots (it is a
 * world shader).
 */
public final class MirroredJarItemRenderer extends BlockEntityWithoutLevelRenderer {
    private final JarItemSpecialRenderer host = new JarItemSpecialRenderer();

    public MirroredJarItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        EssentiaList contents = stack.get(TTDataComponents.ESSENTIA_CONTENTS.get());
        if (contents == null || contents.isEmpty()) {
            boolean linked = stack.has(GDataComponents.NETWORK_ID.get());
            GadoJarRenderer.mirror(pose, buffers, light, linked, linked && context != ItemDisplayContext.GUI);
        }
        this.host.renderByItem(stack, context, pose, buffers, light, overlay);
    }
}
