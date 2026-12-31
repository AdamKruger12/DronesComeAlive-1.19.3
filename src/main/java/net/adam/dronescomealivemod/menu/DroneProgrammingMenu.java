package net.adam.dronescomealivemod.menu;

import net.adam.dronescomealivemod.block.ModBlocks;
import net.adam.dronescomealivemod.block.entity.DroneProgrammingBenchBlockEntity;
import net.adam.dronescomealivemod.entity.DroneProgram;
import net.adam.dronescomealivemod.item.SurveyTabletItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Menu behind the programming screen: a Survey Tablet slot plus the player's inventory. The screen's Confirm button
 * sends the chosen program's id through the vanilla container-button packet, which arrives in {@link #clickMenuButton}.
 */
public class DroneProgrammingMenu extends AbstractContainerMenu {
    public static final int TABLET_SLOT_X = 11;
    public static final int TABLET_SLOT_Y = 153;
    public static final int INVENTORY_X = 57;
    public static final int INVENTORY_Y = 180;
    public static final int HOTBAR_Y = INVENTORY_Y + 58;

    private static final int TABLET_SLOT = 0;
    private static final int PLAYER_SLOTS_START = 1;
    private static final int PLAYER_SLOTS_END = PLAYER_SLOTS_START + 36;

    private final BlockPos pos;
    private final ContainerLevelAccess access;
    private final Level level;

    public DroneProgrammingMenu(int containerId, Inventory inventory, FriendlyByteBuf extraData) {
        this(containerId, inventory, extraData.readBlockPos());
    }

    public DroneProgrammingMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(ModMenuTypes.DRONE_PROGRAMMING.get(), containerId);
        this.pos = pos;
        this.level = inventory.player.level();
        this.access = ContainerLevelAccess.create(this.level, pos);

        // The server edits the bench's own container; the client works on a copy kept in sync by the menu.
        DroneProgrammingBenchBlockEntity bench = this.getBench();
        Container tablet = !this.level.isClientSide && bench != null ? bench.getTabletContainer() : new SimpleContainer(1);
        this.addSlot(new Slot(tablet, 0, TABLET_SLOT_X, TABLET_SLOT_Y) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.getItem() instanceof SurveyTabletItem;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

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
    public DroneProgrammingBenchBlockEntity getBench() {
        return this.level.getBlockEntity(this.pos) instanceof DroneProgrammingBenchBlockEntity bench ? bench : null;
    }

    public ItemStack getTablet() {
        return this.getSlot(TABLET_SLOT).getItem();
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int id) {
        DroneProgram program = DroneProgram.byId(id);
        DroneProgrammingBenchBlockEntity bench = this.getBench();
        return program != DroneProgram.NONE && bench != null && bench.program(program);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == TABLET_SLOT) {
            if (!this.moveItemStackTo(stack, PLAYER_SLOTS_START, PLAYER_SLOTS_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof SurveyTabletItem) {
            if (!this.moveItemStackTo(stack, TABLET_SLOT, TABLET_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return stillValid(this.access, player, ModBlocks.DRONE_PROGRAMMING_BENCH.get());
    }
}
