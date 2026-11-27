package dev.movingcastle.gadomancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.movingcastle.gadomancy.dropper.ArcaneDropperBlock;
import dev.movingcastle.gadomancy.dropper.ArcaneDropperEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * The two bellows inside the Arcane Dropper (original {@code RenderTileArcaneDropper}, LGPL), seen through its side windows. The
 * original drew Thaumcraft's bellows twice at 0.6 x 0.44 x 0.55 with a tile that had no world, which made them pump for ever in
 * time with the player's age ({@code TileBellowsRenderer}: sin(ticks / 8) x 0.3 + 0.7): kept. Here the host's own bellows models
 * are drawn by reference (its block model and its three moving parts, placed as its renderer places them); nothing of the host is
 * copied. The dropper's turn is the original's, the same one the block's baked models carry. Nothing ticks.
 */
public final class ArcaneDropperRenderer implements BlockEntityRenderer<ArcaneDropperEntity> {
    private static final ResourceLocation BELLOWS = ResourceLocation.fromNamespaceAndPath("thaumaturge", "bellows");
    private static final ModelResourceLocation BOTTOM = part("bottom_plank");
    private static final ModelResourceLocation TOP = part("top_plank");
    private static final ModelResourceLocation BAG = part("bag");

    private static final float HOST_FILL = 16.0F / 12.0F;

    private final RandomSource random = RandomSource.create();
    private BlockState bellows;

    public ArcaneDropperRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static ModelResourceLocation part(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("thaumaturge", "block/bellows/" + name));
    }

    /** The host's bellows facing north (its models' own orientation). */
    private BlockState bellowsState() {
        if (this.bellows == null) {
            Block block = BuiltInRegistries.BLOCK.get(BELLOWS);
            BlockState state = block.defaultBlockState();
            if (state.hasProperty(BlockStateProperties.FACING)) {
                state = state.setValue(BlockStateProperties.FACING, Direction.NORTH);
            }
            this.bellows = state;
        }
        return this.bellows;
    }

    @Override
    public void render(ArcaneDropperEntity dropper, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = dropper.getBlockState();
        Direction side = state.getValue(ArcaneDropperBlock.FACING);
        boolean flipped = state.getValue(ArcaneDropperBlock.FLIPPED);
        Entity camera = Minecraft.getInstance().getCameraEntity();
        float inflation = camera == null ? 1.0F : Mth.sin((camera.tickCount + partialTick) / 8.0F) * 0.3F + 0.7F;

        pose.pushPose();
        // The original's frame (:25-41): the model's origin is the middle of the block's floor, half a block down.
        pose.translate(0.5F, -0.5F, 0.5F);
        if (side == Direction.UP) {
            pose.mulPose(Axis.XP.rotationDegrees(180.0F));
            pose.translate(0.0F, -2.0F, 0.0F);
        } else if (side != Direction.DOWN) {
            pose.mulPose(new org.joml.Quaternionf().rotationAxis(-90.0F * Mth.DEG_TO_RAD, side.getStepZ(), 0.0F, -side.getStepX()));
            pose.translate(side.getStepX(), -1.0F, side.getStepZ());
        }
        if (flipped != (side == Direction.WEST || side == Direction.EAST)) {
            pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        }
        bellow(pose, buffers, light, overlay, inflation);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        bellow(pose, buffers, light, overlay, inflation);
        pose.popPose();
    }

    /** One bellows (:48-54). After the scale the frame is a bellows block's own space (0..1), as the host's models are made. */
    private void bellow(PoseStack pose, MultiBufferSource buffers, int light, int overlay, float s) {
        pose.pushPose();
        pose.translate(0.0F, 0.75F, 0.25F);
        pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        pose.translate(-0.05F, 0.03F, 0.0F);
        pose.scale(0.6F, 0.44F, 0.55F);
        // The host's bellows fills 12 of its block's 16 pixels where Thaumcraft's model filled the block: brought to the same size.
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.scale(HOST_FILL, HOST_FILL, HOST_FILL);
        pose.translate(-0.5F, -0.5F, -0.5F);
        Minecraft mc = Minecraft.getInstance();
        BlockState state = bellowsState();
        // The fixed middle board and nozzle (the host's block model), then the three parts as the host's renderer moves them.
        draw(mc.getBlockRenderer().getBlockModel(state), state, pose, buffers, light, overlay);
        pose.pushPose();
        pose.translate(0.0F, 0.5F, 0.0F);
        pose.translate(0.0F, (s + 0.1F) * -0.5F, 0.0F);
        pose.scale(1.0F, s + 0.1F, 1.0F);
        draw(mc.getModelManager().getModel(BAG), state, pose, buffers, light, overlay);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.0F, (1.0F - s) * -0.25F, 0.0F);
        draw(mc.getModelManager().getModel(TOP), state, pose, buffers, light, overlay);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.0F, (1.0F - s) * 0.25F, 0.0F);
        draw(mc.getModelManager().getModel(BOTTOM), state, pose, buffers, light, overlay);
        pose.popPose();
        pose.popPose();
    }

    private void draw(BakedModel model, BlockState state, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ModelBlockRenderer renderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        for (RenderType type : model.getRenderTypes(state, this.random, ModelData.EMPTY)) {
            renderer.renderModel(pose.last(), buffers.getBuffer(RenderTypeHelper.getEntityRenderType(type, false)), state, model,
                    1.0F, 1.0F, 1.0F, light, overlay, ModelData.EMPTY, type);
        }
    }
}
