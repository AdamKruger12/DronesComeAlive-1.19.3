package net.adam.dronescomealivemod.client.screen;

import net.adam.dronescomealivemod.block.entity.RedstoneFurnaceBlockEntity;
import net.adam.dronescomealivemod.menu.RedstoneFurnaceMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class RedstoneFurnaceScreen extends AbstractContainerScreen<RedstoneFurnaceMenu> {
    public RedstoneFurnaceScreen(RedstoneFurnaceMenu menu, Inventory inventory, Component title) {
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
        RedstoneScreenStyle.drawPanel(graphics, x, y, this.imageWidth, this.imageHeight, this.menu.slots, 2);
        graphics.fill(x + 72, y + 50, x + 136, y + 57, RedstoneScreenStyle.INSET);
        int width = 64 * this.menu.getProgress() / RedstoneFurnaceBlockEntity.SMELT_TICKS;
        graphics.fill(x + 72, y + 50, x + 72 + width, y + 57, RedstoneScreenStyle.PROGRESS);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 8, 6, RedstoneScreenStyle.TEXT, false);
        String status = this.menu.getPowerUsage() > 0
                ? "screen.dronescomealivemod.furnace.smelting"
                : "screen.dronescomealivemod.furnace.idle";
        graphics.drawString(this.font, Component.translatable(status, this.menu.getPowerUsage()),
                46, 72, RedstoneScreenStyle.MUTED, false);
        graphics.drawString(this.font, this.playerInventoryTitle, RedstoneFurnaceMenu.INVENTORY_X,
                RedstoneFurnaceMenu.INVENTORY_Y - 10, RedstoneScreenStyle.MUTED, false);
    }
}
