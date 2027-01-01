package net.adam.dronescomealivemod.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;

import java.util.List;

final class RedstoneScreenStyle {
    static final int TEXT = 0xFFFFE1BC;
    static final int MUTED = 0xFFCBA985;
    static final int PROGRESS = 0xFFC9432D;
    static final int INSET = 0xFF100D0B;
    private static final int BACKGROUND = 0xFF2C211B;
    private static final int ACCENT = 0xFFD58D53;

    private RedstoneScreenStyle() {
    }

    static void drawPanel(GuiGraphics graphics, int x, int y, int width, int height,
                          List<Slot> slots, int machineSlots) {
        graphics.fill(x, y, x + width, y + height, BACKGROUND);
        graphics.renderOutline(x, y, width, height, ACCENT);
        graphics.fill(x + 1, y + 18, x + width - 1, y + 19, 0xFFB63F2D);
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            int sx = x + slot.x - 1;
            int sy = y + slot.y - 1;
            graphics.fill(sx, sy, sx + 18, sy + 18, INSET);
            graphics.renderOutline(sx, sy, 18, 18, i < machineSlots ? ACCENT : 0xFF655344);
        }
    }
}
