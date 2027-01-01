package net.adam.dronescomealivemod.client.screen;

import net.adam.dronescomealivemod.block.entity.RedstoneGeneratorBlockEntity;
import net.adam.dronescomealivemod.menu.RedstoneGeneratorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class RedstoneGeneratorScreen extends AbstractContainerScreen<RedstoneGeneratorMenu> {
    private static final ResourceLocation FURNACE_TEXTURE = new ResourceLocation("textures/gui/container/furnace.png");
    public RedstoneGeneratorScreen(RedstoneGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 208;
        this.imageHeight = 188;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        RedstoneScreenStyle.drawPanel(graphics, x, y, this.imageWidth, this.imageHeight, this.menu.slots, 1);
        int capacity = this.menu.getCapacity();
        int width = capacity == 0 ? 0 : (int) (140L * this.menu.getStoredEnergy() / capacity);
        graphics.fill(x + 49, y + 75, x + 189, y + 81, RedstoneScreenStyle.INSET);
        graphics.fill(x + 49, y + 75, x + 49 + width, y + 81, RedstoneScreenStyle.PROGRESS);
        int flame = (13 * this.menu.getBurnTicks() + RedstoneGeneratorBlockEntity.COAL_BURN_TICKS - 1)
                / RedstoneGeneratorBlockEntity.COAL_BURN_TICKS;
        if (flame > 0) {
            graphics.blit(FURNACE_TEXTURE, x + 16, y + 65 + 13 - flame, 176, 13 - flame, 14, flame);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 8, 6, RedstoneScreenStyle.TEXT, false);
        graphics.drawString(this.font, Component.translatable("screen.dronescomealivemod.generator.energy",
                this.menu.getStoredEnergy(), this.menu.getCapacity()), 49, 28, RedstoneScreenStyle.TEXT, false);
        graphics.drawString(this.font, Component.translatable("screen.dronescomealivemod.generator.rate",
                this.menu.getGenerationRate()), 49, 42, RedstoneScreenStyle.TEXT, false);
        graphics.drawString(this.font, Component.translatable("screen.dronescomealivemod.generator.fuel",
                this.menu.getBurnTicks()), 49, 56, RedstoneScreenStyle.MUTED, false);
        if (this.menu.getBurnTicks() > 0 && this.menu.getGenerationRate() == 0) {
            graphics.drawString(this.font, Component.translatable("screen.dronescomealivemod.generator.paused"),
                    49, 86, RedstoneScreenStyle.MUTED, false);
        }
        graphics.drawString(this.font, this.playerInventoryTitle, RedstoneGeneratorMenu.INVENTORY_X,
                RedstoneGeneratorMenu.INVENTORY_Y - 10, RedstoneScreenStyle.MUTED, false);
    }
}
