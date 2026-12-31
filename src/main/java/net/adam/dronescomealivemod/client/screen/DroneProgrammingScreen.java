package net.adam.dronescomealivemod.client.screen;

import net.adam.dronescomealivemod.block.entity.DroneProgrammingBenchBlockEntity;
import net.adam.dronescomealivemod.entity.DroneProgram;
import net.adam.dronescomealivemod.item.SurveyTabletItem;
import net.adam.dronescomealivemod.item.SurveyTabletItem.SurveyArea;
import net.adam.dronescomealivemod.menu.DroneProgrammingMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Lets the player pick a program for the docked drone and confirm it. Miner and Harvester take their work area from the
 * Survey Tablet in the tablet slot. Drawn entirely with fills, no texture needed.
 */
public class DroneProgrammingScreen extends AbstractContainerScreen<DroneProgrammingMenu> {
    private static final int PANEL = 0xF0101820;
    private static final int PANEL_INNER = 0xFF0B1116;
    private static final int PANEL_BORDER = 0xFF22404D;
    private static final int SLOT_BG = 0xFF060A0D;
    private static final int ACCENT = 0xFF33E0FF;
    private static final int TEXT = 0xE0F4FF;
    private static final int MUTED_TEXT = 0x8FA3B0;
    private static final int WARNING_TEXT = 0xFFB347;
    private static final int ERROR_TEXT = 0xFF5555;
    private static final int SUCCESS_TEXT = 0x55FF88;
    private static final int CONFIRM_FLASH_TICKS = 40;

    private static final int BUTTON_WIDTH = 92;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_SPACING = 24;
    private static final int PANEL_X = 112;
    private static final int PANEL_Y = 24;
    private static final int PANEL_BOTTOM = 144;

    private final List<Button> programButtons = new ArrayList<>();
    private Button confirmButton;
    private DroneProgram selected;
    private int confirmFlashTicks;

    public DroneProgrammingScreen(DroneProgrammingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 276;
        this.imageHeight = 260;
    }

    @Override
    protected void init() {
        super.init();
        if (this.selected == null) {
            DroneProgram installed = this.installedProgram();
            this.selected = installed != DroneProgram.NONE ? installed : DroneProgram.COMBAT;
        }
        this.programButtons.clear();
        for (int i = 0; i < DroneProgram.SELECTABLE.length; i++) {
            DroneProgram program = DroneProgram.SELECTABLE[i];
            Button button = Button.builder(program.displayName(), b -> this.selected = program)
                    .bounds(this.leftPos + 10, this.topPos + PANEL_Y + 2 + i * BUTTON_SPACING, BUTTON_WIDTH, BUTTON_HEIGHT)
                    .build();
            this.programButtons.add(this.addRenderableWidget(button));
        }
        this.confirmButton = this.addRenderableWidget(Button.builder(Component.translatable("screen.dronescomealivemod.confirm"), b -> this.confirm())
                .bounds(this.leftPos + this.imageWidth - 96, this.topPos + 150, 86, BUTTON_HEIGHT)
                .build());
    }

    private void confirm() {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, this.selected.ordinal());
            this.confirmFlashTicks = CONFIRM_FLASH_TICKS;
        }
    }

    private ItemStack dockedDrone() {
        DroneProgrammingBenchBlockEntity bench = this.menu.getBench();
        return bench != null ? bench.getDrone() : ItemStack.EMPTY;
    }

    private DroneProgram installedProgram() {
        return DroneProgram.fromStack(this.dockedDrone());
    }

    @Nullable
    private SurveyArea tabletArea() {
        return SurveyTabletItem.getArea(this.menu.getTablet());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.confirmFlashTicks > 0) {
            this.confirmFlashTicks--;
        }
        this.confirmButton.active = !this.dockedDrone().isEmpty() && (!this.selected.usesWorkArea() || this.tabletArea() != null);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        Button selectedButton = this.programButtons.get(indexOf(this.selected));
        graphics.renderOutline(selectedButton.getX() - 1, selectedButton.getY() - 1,
                selectedButton.getWidth() + 2, selectedButton.getHeight() + 2, ACCENT);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, PANEL);
        graphics.renderOutline(x, y, this.imageWidth, this.imageHeight, ACCENT);
        graphics.fill(x + 1, y + 18, x + this.imageWidth - 1, y + 19, ACCENT);

        // Right-hand panel: drone preview and details of the selected program.
        int panelX = x + PANEL_X;
        int panelWidth = this.imageWidth - PANEL_X - 10;
        graphics.fill(panelX, y + PANEL_Y, panelX + panelWidth, y + PANEL_BOTTOM, PANEL_INNER);
        graphics.renderOutline(panelX, y + PANEL_Y, panelWidth, PANEL_BOTTOM - PANEL_Y, PANEL_BORDER);

        ItemStack drone = this.dockedDrone();
        if (!drone.isEmpty()) {
            graphics.pose().pushPose();
            graphics.pose().translate(panelX + panelWidth / 2.0F - 12.0F, y + PANEL_Y + 4.0F, 0.0F);
            graphics.pose().scale(1.5F, 1.5F, 1.0F);
            graphics.renderItem(drone, 0, 0);
            graphics.pose().popPose();
        }

        for (Slot slot : this.menu.slots) {
            int slotX = x + slot.x - 1;
            int slotY = y + slot.y - 1;
            graphics.fill(slotX, slotY, slotX + 18, slotY + 18, SLOT_BG);
            graphics.renderOutline(slotX, slotY, 18, 18, slot.index == 0 ? ACCENT : PANEL_BORDER);
        }
        if (!this.menu.getSlot(0).hasItem()) {
            // Faint tablet silhouette as a hint for what goes in the slot.
            int sx = x + this.menu.getSlot(0).x;
            int sy = y + this.menu.getSlot(0).y;
            graphics.fill(sx + 2, sy + 4, sx + 14, sy + 12, 0xFF1A2A33);
            graphics.fill(sx + 4, sy + 6, sx + 12, sy + 10, 0xFF0E171C);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 8, 6, TEXT, false);

        ItemStack drone = this.dockedDrone();
        DroneProgram installed = this.installedProgram();
        boolean justProgrammed = this.confirmFlashTicks > 0 && installed == this.selected;
        Component status;
        int statusColor = TEXT;
        if (drone.isEmpty()) {
            status = Component.translatable("screen.dronescomealivemod.no_drone");
            statusColor = WARNING_TEXT;
        } else if (justProgrammed) {
            status = Component.translatable("screen.dronescomealivemod.programmed");
            statusColor = SUCCESS_TEXT;
        } else {
            status = Component.translatable("screen.dronescomealivemod.installed",
                    installed == DroneProgram.NONE ? Component.translatable("screen.dronescomealivemod.none") : installed.displayName());
        }
        graphics.drawString(this.font, status, this.imageWidth - 8 - this.font.width(status), 6, statusColor, false);

        int textX = PANEL_X + 6;
        int textWidth = this.imageWidth - PANEL_X - 10 - 12;
        int lineY = PANEL_Y + 32;
        graphics.drawString(this.font, this.selected.displayName().copy().withStyle(ChatFormatting.BOLD), textX, lineY, ACCENT & 0xFFFFFF, false);
        lineY += 12;
        graphics.drawWordWrap(this.font, this.selected.description(), textX, lineY, textWidth, MUTED_TEXT);
        lineY += this.font.wordWrapHeight(this.selected.description(), textWidth) + 4;

        if (this.selected.usesWorkArea()) {
            SurveyArea area = this.tabletArea();
            if (area == null) {
                Component missing = Component.translatable(this.menu.getTablet().isEmpty()
                        ? "screen.dronescomealivemod.insert_tablet" : "screen.dronescomealivemod.tablet_empty");
                graphics.drawWordWrap(this.font, missing, textX, lineY, textWidth, ERROR_TEXT);
                lineY += this.font.wordWrapHeight(missing, textWidth) + 4;
            } else {
                graphics.drawString(this.font, Component.translatable("screen.dronescomealivemod.work_area",
                        area.width(), area.height(), area.depth()), textX, lineY, TEXT, false);
                graphics.drawString(this.font, Component.translatable("tooltip.dronescomealivemod.survey_from",
                        area.min().getX(), area.min().getY(), area.min().getZ()), textX, lineY + 10, MUTED_TEXT, false);
                graphics.drawString(this.font, Component.translatable("tooltip.dronescomealivemod.survey_to",
                        area.max().getX(), area.max().getY(), area.max().getZ()), textX, lineY + 20, MUTED_TEXT, false);
                lineY += 32;
            }
        }
        if (!this.selected.isImplemented()) {
            graphics.drawWordWrap(this.font, Component.translatable("screen.dronescomealivemod.not_implemented"), textX, lineY, textWidth, WARNING_TEXT);
        }

        int slotX = this.menu.getSlot(0).x;
        int slotY = this.menu.getSlot(0).y;
        graphics.drawString(this.font, Component.translatable("screen.dronescomealivemod.tablet_slot"), slotX + 22, slotY + 4, MUTED_TEXT, false);
        graphics.drawString(this.font, this.playerInventoryTitle, DroneProgrammingMenu.INVENTORY_X, DroneProgrammingMenu.INVENTORY_Y - 10, MUTED_TEXT, false);
    }

    private static int indexOf(DroneProgram program) {
        for (int i = 0; i < DroneProgram.SELECTABLE.length; i++) {
            if (DroneProgram.SELECTABLE[i] == program) {
                return i;
            }
        }
        return 0;
    }
}
