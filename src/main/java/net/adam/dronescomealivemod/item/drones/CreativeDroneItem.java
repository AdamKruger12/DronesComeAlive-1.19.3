package net.adam.dronescomealivemod.item.drones;

import net.adam.dronescomealivemod.EntityInit;
import net.adam.dronescomealivemod.client.renderer.CreativeDroneItemRenderer;
import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

public class CreativeDroneItem extends Item {
    public CreativeDroneItem(Properties properties) {
        super(properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        // Render the item as a miniature of the 3D drone model (see models/item/creative_drone_item.json).
        consumer.accept(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new CreativeDroneItemRenderer();
                }
                return this.renderer;
            }
        });
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        BlockPos placePos = pos.above();  // Place the drone entity above the clicked block

        // Check if the place position is valid
        BlockState blockState = world.getBlockState(placePos);
        if (blockState.canBeReplaced()) {
            if (!world.isClientSide()) {
                CreateDroneEntity droneEntity = EntityInit.CREATE_DRONE_ENTITY.get().create(world);
                if (droneEntity != null) {
                    droneEntity.setPos(placePos.getX() + 0.5, placePos.getY(), placePos.getZ() + 0.5);
                    world.addFreshEntity(droneEntity);
                }
            }
            context.getItemInHand().shrink(1); // Decrease item count in player's inventory
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.FAIL;
    }
}
