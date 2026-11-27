package dev.movingcastle.gadomancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.movingcastle.gadomancy.book.KnowledgeBookEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The floating Book of Knowledge (original {@code RenderTileKnowledgeBook} and {@code TileKnowledgeBook.FloatingBookAttributes}, LGPL):
 * vanilla's enchanting-table book by reference (its model layer and texture), open, bobbing a fifth of a block above the pedestal's
 * top, turning to the nearest player within three blocks and leafing through its pages, drifting round when nobody is near.
 *
 * <p>The original stepped the book's pose in the tile's client tick. The book has no client ticker here: the pose is stepped from the
 * renderer, once per game tick the book is on screen (it catches up three ticks at most after being out of sight), and the research
 * effects ({@link BookFx#researching}) ride on the same step, so a book nobody looks at costs nothing.
 */
public final class KnowledgeBookRenderer implements BlockEntityRenderer<KnowledgeBookEntity> {
    /** The original's FloatingBookAttributes, vanilla's enchanting-table fields under their modern names. */
    private static final class Pose {
        long last = Long.MIN_VALUE;
        int time;
        float flip;
        float oFlip;
        float flipT;
        float flipA;
        float open;
        float rot;
        float oRot;
        float tRot;
    }

    private static final Map<KnowledgeBookEntity, Pose> POSES = new WeakHashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();

    private final BookModel model;

    public KnowledgeBookRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new BookModel(context.bakeLayer(ModelLayers.BOOK));
    }

    @Override
    public void render(KnowledgeBookEntity book, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = book.getLevel();
        if (level == null) {
            return;
        }
        Pose p = POSES.computeIfAbsent(book, k -> new Pose());
        long now = level.getGameTime();
        if (p.last == Long.MIN_VALUE || now - p.last > 3L) {
            p.last = now - 1L;
        }
        while (p.last < now) {
            p.last++;
            step(p, level, book.getBlockPos());
            if (book.isResearchingWithCognitio()) {
                BookFx.researching(level, book.getBlockPos(), p.last);
            }
        }
        float time = p.time + partialTick;
        float turn = Mth.wrapDegrees((p.rot - p.oRot) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        float flip = Mth.lerp(partialTick, p.oFlip, p.flip);
        pose.pushPose();
        pose.translate(0.5F, 0.2F + Mth.sin(time * 0.1F) * 0.03F, 0.5F);
        pose.mulPose(Axis.YP.rotation(-(p.oRot + turn * partialTick)));
        draw(this.model, pose, buffers, light, overlay, Mth.frac(flip + 0.25F) * 1.6F - 0.3F, Mth.frac(flip + 0.75F) * 1.6F - 0.3F);
        pose.popPose();
    }

    /** The open book lying back at 80 degrees, as the original drew it (fixed flutter 45, open 0.9). */
    static void draw(BookModel model, PoseStack pose, MultiBufferSource buffers, int light, int overlay, float leftPage, float rightPage) {
        pose.mulPose(Axis.ZP.rotationDegrees(80.0F));
        model.setupAnim(45.0F, Mth.clamp(leftPage, 0.0F, 1.0F), Mth.clamp(rightPage, 0.0F, 1.0F), 0.9F);
        VertexConsumer buffer = EnchantTableRenderer.BOOK_LOCATION.buffer(buffers, RenderType::entitySolid);
        model.renderToBuffer(pose, buffer, light, overlay, -1);
    }

    static BookModel bookModel(EntityModelSet models) {
        return new BookModel(models.bakeLayer(ModelLayers.BOOK));
    }

    /** Original updateFloatingBook (the enchanting table's own tick), one game tick. */
    private static void step(Pose p, Level level, BlockPos pos) {
        p.oRot = p.rot;
        Player player = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3.0, false);
        if (player != null) {
            p.tRot = (float) Mth.atan2(player.getZ() - (pos.getZ() + 0.5), player.getX() - (pos.getX() + 0.5));
            p.open += 0.1F;
            if (p.open < 0.5F || RANDOM.nextInt(40) == 0) {
                float was = p.flipT;
                do {
                    p.flipT += RANDOM.nextInt(4) - RANDOM.nextInt(4);
                } while (was == p.flipT);
            }
        } else {
            p.tRot += 0.02F;
            p.open -= 0.1F;
        }
        p.rot = wrap(p.rot);
        p.tRot = wrap(p.tRot);
        p.rot += wrap(p.tRot - p.rot) * 0.4F;
        p.open = Mth.clamp(p.open, 0.0F, 1.0F);
        p.time++;
        p.oFlip = p.flip;
        float f = Mth.clamp((p.flipT - p.flip) * 0.4F, -0.2F, 0.2F);
        p.flipA += (f - p.flipA) * 0.9F;
        p.flip += p.flipA;
    }

    private static float wrap(float radians) {
        while (radians >= Mth.PI) {
            radians -= Mth.TWO_PI;
        }
        while (radians < -Mth.PI) {
            radians += Mth.TWO_PI;
        }
        return radians;
    }
}
