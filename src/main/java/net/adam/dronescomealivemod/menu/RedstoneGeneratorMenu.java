package net.adam.dronescomealivemod.menu;

import net.adam.dronescomealivemod.block.ModBlocks;
import net.adam.dronescomealivemod.block.entity.RedstoneGeneratorBlockEntity;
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
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

public class RedstoneGeneratorMenu extends AbstractContainerMenu {
    public static final int FUEL_X = 15;
    public static final int FUEL_Y = 39;
    public static final int INVENTORY_X = 23;
    public static final int INVENTORY_Y = 105;
    public static final int HOTBAR_Y = INVENTORY_Y + 58;
    private final ContainerData data;
    private final ContainerLevelAccess access;

    public RedstoneGeneratorMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos(), new SimpleContainer(1),
                new SimpleContainerData(RedstoneGeneratorBlockEntity.DATA_COUNT));
    }

    public RedstoneGeneratorMenu(int id, Inventory inventory, BlockPos pos, RedstoneGeneratorBlockEntity generator) {
        this(id, inventory, pos, generator.getFuel(), generator.getData());
    }

    private RedstoneGeneratorMenu(int id, Inventory inventory, BlockPos pos, Container fuel, ContainerData data) {
        super(ModMenuTypes.REDSTONE_GENERATOR.get(), id);
        this.data = data;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        this.addDataSlots(data);
        this.addSlot(new Slot(fuel, 0, FUEL_X, FUEL_Y) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.is(Items.COAL);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(inventory, column + row * 9 + 9,
                        INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, HOTBAR_Y));
        }
    }

    public int getStoredEnergy() {
        return (this.data.get(0) & 0xFFFF) | ((this.data.get(1) & 0xFFFF) << 16);
    }

    public int getCapacity() {
        return (this.data.get(2) & 0xFFFF) | ((this.data.get(3) & 0xFFFF) << 16);
    }

    public int getGenerationRate() {
        return this.data.get(4);
    }

    public int getBurnTicks() {
        return this.data.get(5);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == 0) {
            if (!this.moveItemStackTo(stack, 1, 37, true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.is(Items.COAL)) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) {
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
        return stillValid(this.access, player, ModBlocks.REDSTONE_GENERATOR.get());
    }
}
