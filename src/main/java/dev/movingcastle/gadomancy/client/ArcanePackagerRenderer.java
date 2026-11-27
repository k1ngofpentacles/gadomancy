package dev.movingcastle.gadomancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.packager.ArcanePackagerBlock;
import dev.movingcastle.gadomancy.packager.ArcanePackagerEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Arcane Packager's piston (original {@code RenderTileArcanePackager} and {@code ModelPackagerPiston}, LGPL): a plate and a
 * rod that press down 3/16 of a block over 40 ticks of packing and lift again over the last five. The body is the block's static
 * model; this draws the two moving boxes only, with the original's matrices and model boxes. While idle the original drew the
 * piston at progress -1, a hair above its seat, with the rod set one pixel lower (the "cut" model, used under 1/16 of travel so
 * the rod does not show through the lid): kept. Nothing ticks here; the block entity counts its own progress.
 */
public final class ArcanePackagerRenderer implements BlockEntityRenderer<ArcanePackagerEntity> {
    private static final ResourceLocation TEXTURE = Gadomancy.id("textures/block/packager_piston.png");
    private static final float TRAVEL = 0.1875F;

    private final ModelPart plate;
    private final ModelPart rod;
    private final ModelPart rodCut;

    public ArcanePackagerRenderer(BlockEntityRendererProvider.Context context) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("plate", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(0.0F, 0.0F, 0.0F, 10.0F, 2.0F, 10.0F),
                PartPose.offset(-5.0F, 16.0F, -5.0F));
        root.addOrReplaceChild("rod", CubeListBuilder.create().texOffs(41, 0).mirror().addBox(0.0F, 0.0F, 0.0F, 4.0F, 4.0F, 4.0F),
                PartPose.offset(-2.0F, 12.0F, -2.0F));
        root.addOrReplaceChild("rod_cut", CubeListBuilder.create().texOffs(41, 1).mirror().addBox(0.0F, 0.0F, 0.0F, 4.0F, 4.0F, 4.0F),
                PartPose.offset(-2.0F, 13.0F, -2.0F));
        ModelPart baked = LayerDefinition.create(mesh, 64, 32).bakeRoot();
        this.plate = baked.getChild("plate");
        this.rod = baked.getChild("rod");
        this.rodCut = baked.getChild("rod_cut");
    }

    /** The piston's travel in blocks for a progress value (original :27-34), smoothed between ticks. */
    static float offset(int progress, float partialTick) {
        float p = progress < 0 || progress >= 46 ? progress : progress + partialTick;
        if (p <= 40.0F) {
            return p / 40.0F * TRAVEL;
        }
        return TRAVEL - Mth.clamp((p - 41.0F) / 5.0F, 0.0F, 1.0F) * TRAVEL;
    }

    @Override
    public void render(ArcanePackagerEntity packager, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        // The original's tile facing 0..3 is north, west, south, east.
        int facing = switch (packager.getBlockState().getValue(ArcanePackagerBlock.FACING)) {
            case WEST -> 1;
            case SOUTH -> 2;
            case EAST -> 3;
            default -> 0;
        };
        float offset = offset(packager.getProgress(), partialTick);
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(180.0F));
        pose.translate(0.5F, -1.5F, -0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F * facing + 270.0F));
        pose.translate(0.0F, offset, 0.0F);
        var out = buffers.getBuffer(RenderType.entityCutout(TEXTURE));
        this.plate.render(pose, out, light, overlay);
        (offset < 0.0625F ? this.rodCut : this.rod).render(pose, out, light, overlay);
        pose.popPose();
    }
}
