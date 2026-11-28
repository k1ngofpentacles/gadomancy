package dev.movingcastle.gadomancy.mixin.client;

import com.leclowndu93150.thaumaturge.client.render.blockentity.NodeRenderState;
import com.leclowndu93150.thaumaturge.client.render.blockentity.NodeRenderer;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import dev.movingcastle.gadomancy.growing.GrowingNodes;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * G4-3 look: a growing node is drawn at 1.5 times a node's size (original {@code RenderTileExtendedNode}: the TC4 node renderer called with
 * size 1.5). The host draws every node from a render state its private {@code build} fills, with {@code size} 1 for a free node; no event or
 * API reaches that state. So for a free growing node the state's size is multiplied here, and the host's own layers, goggles rules and
 * energized look carry on from it. A jarred node is left alone (the original's jarred growing node looked like any jarred node).
 *
 * <p>Optional ({@code gadomancy.client.mixins.json}: not required, {@code defaultRequire} 0): if a host update moves the target, a growing
 * node is drawn at the plain size and nothing else changes. Re-check the target and the two fields on every host update.
 */
@Mixin(value = NodeRenderer.class, remap = false)
public abstract class NodeRendererMixin {
    private static final float GROWING_SIZE = 1.5F;

    @Inject(method = "build", at = @At("RETURN"), remap = false)
    private static void gadomancy$growingSize(BlockEntityNode node, float partialTicks, LocalPlayer player,
            CallbackInfoReturnable<NodeRenderState> cir) {
        NodeRenderState state = cir.getReturnValue();
        if (state != null && !state.jarred && GrowingNodes.isGrowing(node)) {
            state.size *= GROWING_SIZE;
        }
    }
}
