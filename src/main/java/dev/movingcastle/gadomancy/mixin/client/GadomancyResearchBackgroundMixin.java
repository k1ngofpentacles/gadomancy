package dev.movingcastle.gadomancy.mixin.client;

import com.leclowndu93150.thaumaturge.api.research.IResearchCategory;
import com.leclowndu93150.thaumaturge.client.screen.research.ThaumonomiconBrowserScreen;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.client.ResearchBackdrop;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Research background as one copy, the Thaumcraft 4 way. The bug: the host's {@code blitLegacyBackground} wraps a 256 GUI px window, so our
 * non-seamless {@code researchback.png} showed as a quilt. TC4 ({@code GuiResearchBrowser.genResearchBackground} 264-270) showed one window and
 * mapped the pan range over the rest of the texture; {@link ResearchBackdrop} holds that maths.
 *
 * <p>Shape shared by five mods (so they compose): {@code renderBackgroundLayers} HEAD stores the pan state of our tab into static fields;
 * {@code blitLegacyBackground} HEAD draws one clamped copy and cancels only for our namespace (the overlay is {@code thaumaturge:}, untouched).
 *
 * <p>Watch item: on every Thaumaturge update re-check {@code ThaumonomiconBrowserScreen.renderBackgroundLayers(GuiGraphics,int,int)} and the
 * static {@code blitLegacyBackground(GuiGraphics,ResourceLocation,int,int,int,int,float,float,int)} and the fields {@code activeCategory},
 * {@code screenZoom}, {@code guiBounds*}.
 */
@Mixin(value = ThaumonomiconBrowserScreen.class, remap = false)
public abstract class GadomancyResearchBackgroundMixin {
    /** Virtual texture size for the blit: big enough that the window's rounding error is under a texel. */
    private static final int S = 4096;

    private static boolean gadomancy$ours;
    private static int gadomancy$locX;
    private static int gadomancy$locY;
    private static float gadomancy$zoom = 1.0F;
    private static int gadomancy$left;
    private static int gadomancy$right;
    private static int gadomancy$top;
    private static int gadomancy$bottom;

    @Shadow
    private Holder.Reference<IResearchCategory> activeCategory;
    @Shadow
    private float screenZoom;
    @Shadow
    private int guiBoundsLeft;
    @Shadow
    private int guiBoundsTop;
    @Shadow
    private int guiBoundsRight;
    @Shadow
    private int guiBoundsBottom;

    @Inject(method = "renderBackgroundLayers", at = @At("HEAD"), require = 0)
    private void gadomancy$store(GuiGraphics g, int locX, int locY, CallbackInfo ci) {
        gadomancy$ours = false;
        if (this.activeCategory == null) {
            return;
        }
        ResourceLocation bg = this.activeCategory.value().background();
        if (bg == null || !Gadomancy.MODID.equals(bg.getNamespace())) {
            return;
        }
        gadomancy$ours = true;
        gadomancy$locX = locX;
        gadomancy$locY = locY;
        gadomancy$zoom = this.screenZoom;
        gadomancy$left = this.guiBoundsLeft;
        gadomancy$right = this.guiBoundsRight;
        gadomancy$top = this.guiBoundsTop;
        gadomancy$bottom = this.guiBoundsBottom;
    }

    @Inject(method = "blitLegacyBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private static void gadomancy$one_copy(GuiGraphics g, ResourceLocation texture, int x, int y, int w, int h, float offU, float offV,
                                           int size, CallbackInfo ci) {
        if (!Gadomancy.MODID.equals(texture.getNamespace()) || !gadomancy$ours) {
            return;
        }
        float fw = ResearchBackdrop.span(w, w, h);
        float fh = ResearchBackdrop.span(h, w, h);
        float tx = ResearchBackdrop.pan(gadomancy$locX, gadomancy$left, gadomancy$right, gadomancy$zoom);
        float ty = ResearchBackdrop.pan(gadomancy$locY, gadomancy$top, gadomancy$bottom, gadomancy$zoom);
        int uW = Math.round(fw * S);
        int vH = Math.round(fh * S);
        float u = tx * (S - uW);
        float v = ty * (S - vH);
        RenderSystem.enableBlend();
        g.blit(texture, x, y, w, h, u, v, uW, vH, S, S);
        ci.cancel();
    }
}
