package net.adam.dronescomealivemod.client.screen;

import net.adam.dronescomealivemod.block.entity.DroneProgrammingBenchBlockEntity;
import net.adam.dronescomealivemod.entity.DroneProgram;
import net.adam.dronescomealivemod.menu.DroneProgrammingMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** Lets the player pick a program for the docked drone and confirm it. Drawn entirely with fills, no texture needed. */
public class DroneProgrammingScreen extends AbstractContainerScreen<DroneProgrammingMenu> {
    private static final int PANEL = 0xF0101820;
    private static final int PANEL_INNER = 0xFF0B1116;
    private static final int ACCENT = 0xFF33E0FF;
    private static final int TEXT = 0xE0F4FF;
    private static final int MUTED_TEXT = 0x8FA3B0;
    private static final int WARNING_TEXT = 0xFFB347;
    private static final int SUCCESS_TEXT = 0x55FF88;
    private static final int CONFIRM_FLASH_TICKS = 40;

    private static final int BUTTON_WIDTH = 92;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_SPACING = 24;

    private final List<Button> programButtons = new ArrayList<>();
    private DroneProgram selected;
    private int confirmFlashTicks;

    public DroneProgrammingScreen(DroneProgrammingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 248;
        this.imageHeight = 170;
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
                    .bounds(this.leftPos + 10, this.topPos + 26 + i * BUTTON_SPACING, BUTTON_WIDTH, BUTTON_HEIGHT)
                    .build();
            this.programButtons.add(this.addRenderableWidget(button));
        }
        this.addRenderableWidget(Button.builder(Component.translatable("screen.dronescomealivemod.confirm"), b -> this.confirm())
                .bounds(this.leftPos + this.imageWidth - 100, this.topPos + this.imageHeight - 28, 90, BUTTON_HEIGHT)
                .build());
    }

    private void confirm() {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, this.selected.ordinal());
            this.confirmFlashTicks = CONFIRM_FLASH_TICKS;
        }
    }

    private DroneProgram installedProgram() {
        DroneProgrammingBenchBlockEntity bench = this.menu.getBench();
        return bench != null ? DroneProgram.fromStack(bench.getDrone()) : DroneProgram.NONE;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.confirmFlashTicks > 0) {
            this.confirmFlashTicks--;
        }
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        Button selectedButton = this.programButtons.get(indexOf(this.selected));
        graphics.renderOutline(selectedButton.getX() - 1, selectedButton.getY() - 1,
                selectedButton.getWidth() + 2, selectedButton.getHeight() + 2, ACCENT);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, PANEL);
        graphics.renderOutline(x, y, this.imageWidth, this.imageHeight, ACCENT);
        graphics.fill(x + 1, y + 18, x + this.imageWidth - 1, y + 19, ACCENT);

        // Right-hand panel: drone preview and details of the selected program.
        int panelX = x + 112;
        int panelY = y + 26;
        int panelWidth = this.imageWidth - 122;
        graphics.fill(panelX, panelY, panelX + panelWidth, y + 136, PANEL_INNER);
        graphics.renderOutline(panelX, panelY, panelWidth, 136 - 26, 0xFF22404D);

        DroneProgrammingBenchBlockEntity bench = this.menu.getBench();
        ItemStack drone = bench != null ? bench.getDrone() : ItemStack.EMPTY;
        if (!drone.isEmpty()) {
            graphics.pose().pushPose();
            graphics.pose().translate(panelX + panelWidth / 2.0F - 16.0F, panelY + 4.0F, 0.0F);
            graphics.pose().scale(2.0F, 2.0F, 1.0F);
            graphics.renderItem(drone, 0, 0);
            graphics.pose().popPose();
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 8, 6, TEXT, false);

        int panelX = 112 + 6;
        int panelWidth = this.imageWidth - 122 - 12;
        graphics.drawString(this.font, this.selected.displayName().copy().withStyle(ChatFormatting.BOLD), panelX, 66, ACCENT & 0xFFFFFF, false);
        graphics.drawWordWrap(this.font, this.selected.description(), panelX, 78, panelWidth, MUTED_TEXT);
        if (!this.selected.isImplemented()) {
            graphics.drawWordWrap(this.font, Component.translatable("screen.dronescomealivemod.not_implemented"), panelX, 112, panelWidth, WARNING_TEXT);
        }

        DroneProgram installed = this.installedProgram();
        Component status = this.confirmFlashTicks > 0 && installed == this.selected
                ? Component.translatable("screen.dronescomealivemod.programmed")
                : Component.translatable("screen.dronescomealivemod.installed",
                installed == DroneProgram.NONE ? Component.translatable("screen.dronescomealivemod.none") : installed.displayName());
        graphics.drawString(this.font, status, 10, this.imageHeight - 22,
                this.confirmFlashTicks > 0 && installed == this.selected ? SUCCESS_TEXT : TEXT, false);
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
