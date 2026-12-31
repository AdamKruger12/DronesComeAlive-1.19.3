package net.adam.dronescomealivemod.menu;

import net.adam.dronescomealivemod.block.ModBlocks;
import net.adam.dronescomealivemod.block.entity.DroneProgrammingBenchBlockEntity;
import net.adam.dronescomealivemod.entity.DroneProgram;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Slot-less menu behind the programming screen. The screen's Confirm button sends the chosen program's id through the
 * vanilla container-button packet, which arrives in {@link #clickMenuButton}.
 */
public class DroneProgrammingMenu extends AbstractContainerMenu {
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
    }

    @Nullable
    public DroneProgrammingBenchBlockEntity getBench() {
        return this.level.getBlockEntity(this.pos) instanceof DroneProgrammingBenchBlockEntity bench ? bench : null;
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int id) {
        DroneProgram program = DroneProgram.byId(id);
        DroneProgrammingBenchBlockEntity bench = this.getBench();
        if (program == DroneProgram.NONE || bench == null || !bench.hasDrone()) {
            return false;
        }
        bench.program(program);
        return true;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        DroneProgrammingBenchBlockEntity bench = this.getBench();
        return stillValid(this.access, player, ModBlocks.DRONE_PROGRAMMING_BENCH.get()) && bench != null && bench.hasDrone();
    }
}
