package net.adam.dronescomealivemod.item.drones;

import net.adam.dronescomealivemod.EntityInit;
import net.adam.dronescomealivemod.client.renderer.CreativeDroneItemRenderer;
import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;
import net.adam.dronescomealivemod.block.custom.DroneProgrammingBenchBlock;
import net.adam.dronescomealivemod.entity.DroneProgram;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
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
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        Level level = context.getLevel();
        if (level.getBlockState(context.getClickedPos()).getBlock() instanceof DroneProgrammingBenchBlock) {
            // Docking/undocking is handled by the bench itself.
            return InteractionResult.PASS;
        }
        BlockPos placePos = context.getClickedPos().relative(context.getClickedFace());
        EntityType<CreateDroneEntity> type = EntityInit.CREATE_DRONE_ENTITY.get();
        double x = placePos.getX() + 0.5D;
        double y = placePos.getY();
        double z = placePos.getZ() + 0.5D;
        if (!level.noCollision(type.getAABB(x, y, z))) {
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel) {
            CreateDroneEntity drone = type.create(level);
            if (drone == null) {
                return InteractionResult.FAIL;
            }
            ItemStack stack = context.getItemInHand();
            Player player = context.getPlayer();
            DroneProgram program = DroneProgram.fromStack(stack);
            float yaw = player != null ? player.getYRot() : 0.0F;
            drone.moveTo(x, y, z, yaw, 0.0F);
            drone.setYHeadRot(yaw);
            drone.setOwner(player != null ? player.getUUID() : null);
            drone.setProgram(program);
            drone.setWorkArea(DroneProgram.workAreaFrom(stack));
            // Unprogrammed drones stay switched off on the ground until they've been programmed at a bench.
            drone.setActive(program != DroneProgram.NONE);
            if (stack.hasCustomHoverName()) {
                drone.setCustomName(stack.getHoverName());
            }
            level.addFreshEntity(drone);
            if (drone.isActive()) {
                drone.playSound(SoundEvents.BEACON_ACTIVATE, 0.6F, 1.6F);
            }
            stack.shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
        // Lets players sneak-right-click the programming bench to undock a drone, even while holding another drone.
        return level.getBlockState(pos).getBlock() instanceof DroneProgrammingBenchBlock;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        DroneProgram program = DroneProgram.fromStack(stack);
        tooltip.add(program == DroneProgram.NONE
                ? Component.translatable("tooltip.dronescomealivemod.unprogrammed").withStyle(ChatFormatting.GRAY)
                : Component.translatable("tooltip.dronescomealivemod.program", program.displayName()).withStyle(ChatFormatting.AQUA));
        var area = DroneProgram.workAreaFrom(stack);
        if (area != null) {
            tooltip.add(Component.translatable("tooltip.dronescomealivemod.survey_size", area.width(), area.height(), area.depth())
                    .withStyle(ChatFormatting.YELLOW));
            tooltip.add(Component.translatable("tooltip.dronescomealivemod.survey_from",
                    area.min().getX(), area.min().getY(), area.min().getZ()).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.dronescomealivemod.survey_to",
                    area.max().getX(), area.max().getY(), area.max().getZ()).withStyle(ChatFormatting.GRAY));
        }
    }
}
