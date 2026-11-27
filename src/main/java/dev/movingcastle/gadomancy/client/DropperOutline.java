package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.dropper.ArcaneDropperBlock;
import dev.movingcastle.gadomancy.dropper.ArcaneDropperEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;

/**
 * The 3x3x3 outline of the Arcane Dropper's box (original: hovering it with a wand that has no focus draws the area). It rides on the
 * block-highlight event, which only fires while a block is looked at, so there is no work at all when no wand is held.
 */
@EventBusSubscriber(modid = Gadomancy.MODID, value = Dist.CLIENT)
public final class DropperOutline {
    private DropperOutline() {
    }

    @SubscribeEvent
    public static void onHighlight(RenderHighlightEvent.Block event) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !holdsPlainWand(player)) {
            return;
        }
        BlockHitResult hit = event.getTarget();
        BlockPos pos = hit.getBlockPos();
        var state = player.level().getBlockState(pos);
        if (!(state.getBlock() instanceof ArcaneDropperBlock)) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        AABB box = ArcaneDropperEntity.boxOf(pos, state.getValue(ArcaneDropperBlock.FACING)).move(-cam.x, -cam.y, -cam.z);
        LevelRenderer.renderLineBox(event.getPoseStack(), event.getMultiBufferSource().getBuffer(RenderType.lines()), box, 0.6F, 0.9F, 1.0F, 0.8F);
    }

    /** A wand in either hand with no focus socketed (the host wand reports its focus through {@code socketedFocus}). */
    public static boolean holdsPlainWand(Player player) {
        return plain(player.getMainHandItem()) || plain(player.getOffhandItem());
    }

    private static boolean plain(ItemStack stack) {
        return stack.getItem() instanceof ItemWand wand && wand.socketedFocus(stack).isEmpty();
    }
}
