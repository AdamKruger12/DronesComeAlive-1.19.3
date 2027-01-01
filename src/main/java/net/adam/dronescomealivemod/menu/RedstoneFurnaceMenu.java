package net.adam.dronescomealivemod.menu;

import net.adam.dronescomealivemod.block.ModBlocks;
import net.adam.dronescomealivemod.block.entity.RedstoneFurnaceBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.NotNull;

public class RedstoneFurnaceMenu extends AbstractContainerMenu {
    public static final int INVENTORY_X = 23;
    public static final int INVENTORY_Y = 105;
    private final ContainerData data;
    private final ContainerLevelAccess access;

    public RedstoneFurnaceMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos(), new SimpleContainer(2), new SimpleContainerData(3));
    }

    public RedstoneFurnaceMenu(int id, Inventory inventory, BlockPos pos, RedstoneFurnaceBlockEntity furnace) {
        this(id, inventory, pos, furnace.getInventory(), furnace.getData());
    }

    private RedstoneFurnaceMenu(int id, Inventory inventory, BlockPos pos, Container machine, ContainerData data) {
        super(ModMenuTypes.REDSTONE_FURNACE.get(), id);
        this.data = data;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        this.addDataSlots(data);
        this.addSlot(new Slot(machine, 0, 46, 45));
        this.addSlot(new Slot(machine, 1, 145, 45) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(inventory, column + row * 9 + 9,
                        INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58));
        }
    }

    public int getProgress() {
        return this.data.get(0);
    }

    public int getPowerUsage() {
        return this.data.get(2);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 2) {
            if (!this.moveItemStackTo(stack, 2, 38, true)) {
                return ItemStack.EMPTY;
            }
        } else if (player.level().getRecipeManager().getRecipeFor(RecipeType.SMELTING,
                new SimpleContainer(stack), player.level()).isPresent()) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (index < 29) {
            if (!this.moveItemStackTo(stack, 29, 38, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 2, 29, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return stillValid(this.access, player, ModBlocks.REDSTONE_FURNACE.get());
    }
}
