package dev.movingcastle.gadomancy.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.claw.ClawMenu;
import dev.movingcastle.gadomancy.claw.InfusionClawEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The claw's screen (original {@code InfusionClawGui}, 176 x 166 on a 256 x 256 sheet): the slot, the "Keep useable wand" checkbox with
 * its half-size label, and a translucent patch over the slot while a run is on or the held item does not fit it. A click on the box sends
 * the menu button of the new state (1 locks, 0 unlocks).
 */
public final class ClawScreen extends AbstractContainerScreen<ClawMenu> {
    private static final ResourceLocation TEXTURE = Gadomancy.id("textures/gui/gui_infusion_claw.png");
    private static final int BOX_X = 114;
    private static final int BOX_Y = 36;

    public ClawScreen(ClawMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
        graphics.blit(TEXTURE, this.leftPos + BOX_X, this.topPos + BOX_Y, 244, 19, 8, 8, 256, 256);
        boolean locked = this.menu.locked();
        if (locked) {
            graphics.blit(TEXTURE, this.leftPos + BOX_X, this.topPos + BOX_Y, 244, 27, 8, 8, 256, 256);
        }
        graphics.pose().pushPose();
        graphics.pose().translate(this.leftPos + 124, this.topPos + 38, 0);
        graphics.pose().scale(0.5F, 0.5F, 1.0F);
        graphics.drawString(this.font, Component.translatable("gadomancy.info.InfusionClaw.lock"), 0, 0, locked ? 0xFFFFFFFF : 0xFF808080, false);
        graphics.pose().popPose();
        ItemStack cursor = this.menu.getCarried();
        if (this.menu.running() || !cursor.isEmpty() && !InfusionClawEntity.validWand(cursor)) {
            RenderSystem.enableBlend();
            graphics.setColor(1.0F, 1.0F, 1.0F, 0.5F);
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            graphics.blit(TEXTURE, this.leftPos + 80, this.topPos + 32, 240, 0, 16, 16, 256, 256);
            graphics.pose().popPose();
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int x = (int) mouseX - this.leftPos - BOX_X;
            int y = (int) mouseY - this.topPos - BOX_Y;
            if (x >= 0 && x < 8 && y >= 0 && y < 8) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, this.menu.locked() ? 0 : 1);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
