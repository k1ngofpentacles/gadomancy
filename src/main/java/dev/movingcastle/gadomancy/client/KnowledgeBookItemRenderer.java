package dev.movingcastle.gadomancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * The Book of Knowledge as an item (original {@code ItemRenderTEKnowledgeBook}: the item is the tile's own open book, still). The
 * per-view placement is in the item model's display block ({@code tools/gen_g3_claw_book.py}).
 */
public final class KnowledgeBookItemRenderer extends BlockEntityWithoutLevelRenderer {
    private BookModel model;

    public KnowledgeBookItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (this.model == null) {
            this.model = KnowledgeBookRenderer.bookModel(Minecraft.getInstance().getEntityModels());
        }
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        KnowledgeBookRenderer.draw(this.model, pose, buffers, light, overlay, 0.1F, 0.9F);
        pose.popPose();
    }
}
