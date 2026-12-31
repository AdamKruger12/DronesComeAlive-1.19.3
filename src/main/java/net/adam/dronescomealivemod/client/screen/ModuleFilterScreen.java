package net.adam.dronescomealivemod.client.screen;

import net.adam.dronescomealivemod.menu.ModuleFilterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

/**
 * Filter screen of an export/import module, in the same flat style as the programming bench. Blueprint items are drawn
 * under a blue wash so they read as plans rather than real items.
 */
public class ModuleFilterScreen extends AbstractContainerScreen<ModuleFilterMenu> {
    private static final int PANEL = 0xF0101820;
    private static final int PANEL_INNER = 0xFF0B1116;
    private static final int PANEL_BORDER = 0xFF22404D;
    private static final int SLOT_BG = 0xFF060A0D;
    private static final int BLUEPRINT_BG = 0xFF0A2238;
    private static final int BLUEPRINT_GRID = 0xFF16405F;
    private static final int BLUEPRINT_WASH = 0x803A8DDE;
    private static final int ACCENT = 0xFF33E0FF;
    private static final int TEXT = 0xE0F4FF;
    private static final int MUTED_TEXT = 0x8FA3B0;
    private static final int ALLOW_COLOR = 0x55FF88;
    private static final int BLOCK_COLOR = 0xFF5555;

    private static final int INFO_X = 84;
    private static final int INFO_Y = 20;

    private Button modeButton;

    public ModuleFilterScreen(ModuleFilterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 194;
        this.inventoryLabelY = ModuleFilterMenu.INVENTORY_Y - 10;
    }

    @Override
    protected void init() {
        super.init();
        this.modeButton = this.addRenderableWidget(Button.builder(this.modeLabel(), b -> this.press(ModuleFilterMenu.BUTTON_TOGGLE_MODE))
                .bounds(this.leftPos + INFO_X, this.topPos + INFO_Y + 2, 84, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.dronescomealivemod.filter.clear"),
                        b -> this.press(ModuleFilterMenu.BUTTON_CLEAR))
                .bounds(this.leftPos + INFO_X, this.topPos + INFO_Y + 70, 84, 18).build());
    }

    private void press(int button) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
        }
    }

    private Component modeLabel() {
        return this.menu.isAllowList()
                ? Component.translatable("screen.dronescomealivemod.filter.allow").withStyle(s -> s.withColor(ALLOW_COLOR))
                : Component.translatable("screen.dronescomealivemod.filter.block").withStyle(s -> s.withColor(BLOCK_COLOR));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.modeButton.setMessage(this.modeLabel());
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
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, PANEL);
        graphics.renderOutline(x, y, this.imageWidth, this.imageHeight, ACCENT);
        graphics.fill(x + 1, y + 16, x + this.imageWidth - 1, y + 17, ACCENT);

        // Blueprint sheet behind the filter grid.
        int gridX = x + ModuleFilterMenu.FILTER_X - 3;
        int gridY = y + ModuleFilterMenu.FILTER_Y - 3;
        int gridSize = ModuleFilterMenu.FILTER_COLUMNS * 18 + 4;
        graphics.fill(gridX, gridY, gridX + gridSize, gridY + gridSize, BLUEPRINT_BG);
        graphics.renderOutline(gridX, gridY, gridSize, gridSize, ACCENT);

        graphics.fill(x + INFO_X - 2, y + INFO_Y + 26, x + this.imageWidth - 6, y + INFO_Y + 66, PANEL_INNER);
        graphics.renderOutline(x + INFO_X - 2, y + INFO_Y + 26, this.imageWidth - 4 - INFO_X, 40, PANEL_BORDER);

        for (Slot slot : this.menu.slots) {
            int slotX = x + slot.x - 1;
            int slotY = y + slot.y - 1;
            if (ModuleFilterMenu.isBlueprintSlot(slot.index)) {
                graphics.fill(slotX, slotY, slotX + 18, slotY + 18, BLUEPRINT_BG);
                graphics.renderOutline(slotX, slotY, 18, 18, BLUEPRINT_GRID);
            } else {
                graphics.fill(slotX, slotY, slotX + 18, slotY + 18, SLOT_BG);
                graphics.renderOutline(slotX, slotY, 18, 18, PANEL_BORDER);
            }
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 8, 5, TEXT, false);
        // Blue wash over blueprint items (drawn after the items, before tooltips).
        for (Slot slot : this.menu.slots) {
            if (ModuleFilterMenu.isBlueprintSlot(slot.index) && slot.hasItem()) {
                graphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 200, BLUEPRINT_WASH);
            }
        }
        Component hint = Component.translatable(this.menu.isAllowList()
                ? "screen.dronescomealivemod.filter.allow_hint" : "screen.dronescomealivemod.filter.block_hint");
        graphics.drawWordWrap(this.font, hint, INFO_X + 2, INFO_Y + 29, this.imageWidth - INFO_X - 10, MUTED_TEXT);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, MUTED_TEXT, false);
    }
}
