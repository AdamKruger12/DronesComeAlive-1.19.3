package net.adam.dronescomealivemod.block.custom;

import net.adam.dronescomealivemod.block.entity.ModBlockEntities;
import net.adam.dronescomealivemod.block.entity.RedstoneBatteryBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class RedstoneBatteryBlock extends BaseEntityBlock {
    public RedstoneBatteryBlock(Properties properties) {
        super(properties);
    }

    public static boolean acceptsWireFrom(Direction side) {
        return side.getAxis().isHorizontal();
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new RedstoneBatteryBlockEntity(pos, state);
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull List<ItemStack> getDrops(@NotNull BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = super.getDrops(state, builder);
        if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof RedstoneBatteryBlockEntity battery) {
            for (ItemStack drop : drops) {
                if (drop.is(this.asItem())) {
                    CompoundTag tag = new CompoundTag();
                    tag.putInt("Energy", battery.getEnergyStored());
                    BlockItem.setBlockEntityData(drop, ModBlockEntities.REDSTONE_BATTERY.get(), tag);
                }
            }
        }
        return drops;
    }
}
