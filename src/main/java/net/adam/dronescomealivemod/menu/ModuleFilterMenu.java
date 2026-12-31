package net.adam.dronescomealivemod.menu;

import net.adam.dronescomealivemod.block.custom.HubModuleBlock;
import net.adam.dronescomealivemod.block.entity.HubModuleBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Filter settings of an export/import module: 16 blueprint slots and an allow/block switch. Placing an item on a
 * blueprint slot (click, drag or shift-click) only records a ghost copy; the real item stays with the player.
 */
public class ModuleFilterMenu extends AbstractContainerMenu {
    public static final int FILTER_X = 8;
    public static final int FILTER_Y = 22;
    public static final int FILTER_COLUMNS = 4;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 112;
    public static final int HOTBAR_Y = INVENTORY_Y + 58;
    public static final int BUTTON_TOGGLE_MODE = 0;
    public static final int BUTTON_CLEAR = 1;

    private static final int FILTER_END = HubModuleBlockEntity.FILTER_SLOTS;
    private static final int PLAYER_SLOTS_END = FILTER_END + 36;

    private final BlockPos pos;
    private final Level level;
    private final Container filter;
    private final DataSlot allowList;

    public ModuleFilterMenu(int containerId, Inventory inventory, FriendlyByteBuf extraData) {
        this(containerId, inventory, extraData.readBlockPos());
    }

    public ModuleFilterMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(ModMenuTypes.MODULE_FILTER.get(), containerId);
        this.pos = pos;
        this.level = inventory.player.level();

        // The server edits the module itself; the client works on a copy kept in sync by the menu.
        HubModuleBlockEntity module = this.getModule();
        boolean server = !this.level.isClientSide && module != null;
        this.filter = server ? module.getFilter() : new SimpleContainer(HubModuleBlockEntity.FILTER_SLOTS);
        this.allowList = server ? new DataSlot() {
            @Override
            public int get() {
                return module.isAllowList() ? 1 : 0;
            }

            @Override
            public void set(int value) {
                module.setAllowList(value != 0);
            }
        } : DataSlot.standalone();
        this.addDataSlot(this.allowList);

        for (int slot = 0; slot < HubModuleBlockEntity.FILTER_SLOTS; slot++) {
            this.addSlot(new BlueprintSlot(this.filter, slot,
                    FILTER_X + (slot % FILTER_COLUMNS) * 18, FILTER_Y + (slot / FILTER_COLUMNS) * 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(inventory, column + row * 9 + 9, INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, HOTBAR_Y));
        }
    }

    @Nullable
    private HubModuleBlockEntity getModule() {
        return this.level.getBlockEntity(this.pos) instanceof HubModuleBlockEntity module ? module : null;
    }

    public boolean isAllowList() {
        return this.allowList.get() != 0;
    }

    public static boolean isBlueprintSlot(int index) {
        return index >= 0 && index < FILTER_END;
    }

    @Override
    public void clicked(int slotId, int button, @NotNull ClickType clickType, @NotNull Player player) {
        if (!isBlueprintSlot(slotId) || clickType == ClickType.QUICK_CRAFT) {
            super.clicked(slotId, button, clickType, player);
            return;
        }
        Slot slot = this.slots.get(slotId);
        ItemStack carried = this.getCarried();
        if (clickType == ClickType.PICKUP && !carried.isEmpty()) {
            slot.set(carried.copyWithCount(1)); // Leave a blueprint; the player keeps the item.
        } else if (clickType == ClickType.SWAP && !player.getInventory().getItem(button).isEmpty()) {
            slot.set(player.getInventory().getItem(button).copyWithCount(1));
        } else if (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE || clickType == ClickType.THROW
                || clickType == ClickType.SWAP) {
            slot.set(ItemStack.EMPTY); // Clicking a blueprint with an empty hand erases it.
        }
    }

    // Spreading a stack by dragging skips blueprint slots; they're set by clicking.
    @Override
    public boolean canDragTo(@NotNull Slot slot) {
        return !(slot instanceof BlueprintSlot);
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int id) {
        HubModuleBlockEntity module = this.getModule();
        if (module == null) {
            return false;
        }
        if (id == BUTTON_TOGGLE_MODE) {
            module.setAllowList(!module.isAllowList());
            return true;
        }
        if (id == BUTTON_CLEAR) {
            this.filter.clearContent();
            return true;
        }
        return false;
    }

    /** Shift-clicking an inventory item stamps its blueprint into the first free filter slot (once per item type). */
    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        if (isBlueprintSlot(index) || index >= PLAYER_SLOTS_END) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = this.slots.get(index).getItem();
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int free = -1;
        for (int slot = 0; slot < FILTER_END; slot++) {
            ItemStack blueprint = this.filter.getItem(slot);
            if (ItemStack.isSameItem(blueprint, stack)) {
                return ItemStack.EMPTY;
            }
            if (blueprint.isEmpty() && free < 0) {
                free = slot;
            }
        }
        if (free >= 0) {
            this.slots.get(free).set(stack.copyWithCount(1));
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return this.level.getBlockState(this.pos).getBlock() instanceof HubModuleBlock
                && player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) <= 64.0D;
    }

    /** Holds a ghost copy of an item. Vanilla interactions can't take from or put into it; {@link #clicked} does. */
    public static class BlueprintSlot extends Slot {
        public BlueprintSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(@NotNull ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(@NotNull Player player) {
            return false;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
