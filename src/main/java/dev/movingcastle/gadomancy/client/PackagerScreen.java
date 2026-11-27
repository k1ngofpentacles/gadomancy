package dev.movingcastle.gadomancy.client;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.packager.PackagerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * The packager's screen (original {@code ArcanePackagerGui}, 190 x 234 on a 256 x 256 sheet): the progress bar, three checkboxes with their
 * half-size labels; a click on a box sends the menu button of the new state (essentia 0/1, auto-start 2/3, disguise 4/5).
 */
public final class PackagerScreen extends AbstractContainerScreen<PackagerMenu> {
    private static final ResourceLocation TEXTURE = Gadomancy.id("textures/gui/gui_packager.png");
    private static final int[] BOX_Y = {97, 110, 123};
    private static final int BOX_X = 90;
    private static final String[] LABELS = {"gadomancy.info.ArcanePackager.useEssentia", "gadomancy.info.ArcanePackager.autoStart",
            "gadomancy.info.ArcanePackager.disguisePackage"};

    public PackagerScreen(PackagerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 190;
        this.imageHeight = 234;
    }

    private boolean state(int box) {
        return switch (box) {
            case 0 -> this.menu.useEssentia();
            case 1 -> this.menu.autoStart();
            default -> this.menu.disguise();
        };
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
        if (this.menu.progress() > 0) {
            graphics.blit(TEXTURE, this.leftPos + 89, this.topPos + 67, 210, 0, Math.min(this.menu.progress(), 47), 9, 256, 256);
        }
        for (int box = 0; box < 3; box++) {
            if (this.state(box)) {
                graphics.blit(TEXTURE, this.leftPos + 91, this.topPos + BOX_Y[box], 249, 10, 8, 8, 256, 256);
            }
            int color = this.state(box) ? 0xFFFFFFFF : 0xFF808080;
            graphics.pose().pushPose();
            graphics.pose().translate(this.leftPos + 100, this.topPos + BOX_Y[box] + 1, 0);
            graphics.pose().scale(0.5F, 0.5F, 1.0F);
            graphics.drawString(this.font, Component.translatable(LABELS[box]), 0, 0, color, false);
            graphics.pose().popPose();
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
            for (int box = 0; box < 3; box++) {
                int y = (int) mouseY - this.topPos - BOX_Y[box];
                if (x >= 0 && x < 8 && y >= 0 && y < 8) {
                    // essentia: ids 0 (on) / 1 (off); auto-start: 2 / 3; disguise: 4 / 5
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, box * 2 + (this.state(box) ? 1 : 0));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
