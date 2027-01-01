package net.adam.dronescomealivemod.power;

import net.adam.dronescomealivemod.block.ModBlocks;
import net.adam.dronescomealivemod.block.custom.CopperWireBlock;
import net.adam.dronescomealivemod.block.custom.RedstoneGeneratorBlock;
import net.adam.dronescomealivemod.block.entity.CopperWireBlockEntity;
import net.adam.dronescomealivemod.block.entity.RedstoneBatteryBlockEntity;
import net.adam.dronescomealivemod.block.entity.RedstoneGeneratorBlockEntity;
import net.adam.dronescomealivemod.item.ModItems;
import net.adam.dronescomealivemod.events.WorldEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.event.TickEvent;

@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public class CopperWireGameTests {
    @GameTest(template = "dronescomealive/test_area")
    public static void wireConnectsAndChargesBatteries(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos generatorPos = helper.absolutePos(new BlockPos(2, 4, 2));
        RedstoneGeneratorBlockEntity generator = generator(level, generatorPos, Direction.EAST);
        BlockPos first = generatorPos.east();
        BlockPos second = first.east();
        BlockPos batteryPos = second.east();
        Player player = helper.makeMockPlayer();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(generatorPos).add(0.5, 0, 0),
                Direction.EAST, generatorPos, false);
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                new ItemStack(ModItems.COPPER_WIRE.get()), hit);
        BlockState placed = ModBlocks.COPPER_WIRE.get().getStateForPlacement(context);
        if (placed == null || !placed.getValue(PipeBlock.WEST)) {
            helper.fail("A wire placed at the generator front did not connect");
        }
        BlockHitResult sideHit = new BlockHitResult(Vec3.atCenterOf(generatorPos).add(0, 0, -0.5),
                Direction.NORTH, generatorPos, false);
        BlockState side = ModBlocks.COPPER_WIRE.get().getStateForPlacement(new BlockPlaceContext(
                player, InteractionHand.MAIN_HAND, new ItemStack(ModItems.COPPER_WIRE.get()), sideHit));
        if (side == null || side.getValue(PipeBlock.SOUTH)) {
            helper.fail("A wire connected to a generator side instead of its front");
        }
        level.setBlockAndUpdate(first, placed);
        level.setBlockAndUpdate(second, ModBlocks.COPPER_WIRE.get().defaultBlockState());
        level.setBlockAndUpdate(batteryPos, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        if (!level.getBlockState(first).getValue(PipeBlock.EAST)
                || !level.getBlockState(second).getValue(PipeBlock.EAST)) {
            helper.fail("Wire connections did not update for neighboring wires and batteries");
        }
        generator.getFuel().setItem(0, new ItemStack(Items.COAL));
        RedstoneGeneratorBlockEntity.serverTick(level, generatorPos, level.getBlockState(generatorPos), generator);
        RedstoneBatteryBlockEntity battery = (RedstoneBatteryBlockEntity) level.getBlockEntity(batteryPos);
        CopperWireBlockEntity wire = (CopperWireBlockEntity) level.getBlockEntity(first);
        if (battery.getEnergyStored() != 10 || wire.currentTransfer(level.getGameTime()) != 10
                || generator.getStoredEnergy() != 10 || generator.getCapacity() != 5_000) {
            helper.fail("A wired battery did not receive and report 10 FE: battery=" + battery.getEnergyStored()
                    + ", wire=" + wire.currentTransfer(level.getGameTime()) + ", reported=" + generator.getStoredEnergy()
                    + ", capacity=" + generator.getCapacity() + ", fuel=" + generator.getData().get(5));
        }
        if (Block.getDrops(level.getBlockState(first), level, first, wire, null, ItemStack.EMPTY).stream()
                .noneMatch(stack -> stack.is(ModItems.COPPER_WIRE.get()))) {
            helper.fail("A wire did not drop as an item when broken by hand");
        }
        level.setBlockAndUpdate(first, Blocks.AIR.defaultBlockState());
        RedstoneGeneratorBlockEntity.serverTick(level, generatorPos, level.getBlockState(generatorPos), generator);
        if (battery.getEnergyStored() != 10 || generator.getData().get(4) != 0
                || generator.getData().get(5) != 1599 || generator.getCapacity() != 0) {
            helper.fail("A disconnected wire continued transferring or consumed fuel");
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void batteryConnectsOnlyOnItsSides(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos batteryPos = helper.absolutePos(new BlockPos(5, 5, 5));
        for (Direction direction : Direction.values()) {
            level.setBlockAndUpdate(batteryPos.relative(direction), ModBlocks.COPPER_WIRE.get().defaultBlockState());
        }
        level.setBlockAndUpdate(batteryPos, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        Player player = helper.makeMockPlayer();
        for (Direction direction : Direction.values()) {
            boolean expected = direction.getAxis().isHorizontal();
            BlockPos wirePos = batteryPos.relative(direction);
            if (level.getBlockState(wirePos).getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(direction.getOpposite())) != expected) {
                helper.fail("Existing wire has incorrect battery connection on " + direction);
            }
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(batteryPos).add(
                    direction.getStepX() * 0.5, direction.getStepY() * 0.5, direction.getStepZ() * 0.5),
                    direction, batteryPos, false);
            BlockState placed = ModBlocks.COPPER_WIRE.get().getStateForPlacement(new BlockPlaceContext(
                    player, InteractionHand.MAIN_HAND, new ItemStack(ModItems.COPPER_WIRE.get()), hit));
            if (placed == null || placed.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(direction.getOpposite())) != expected) {
                helper.fail("Wire placement has incorrect battery connection on " + direction);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void batteryRejectsVerticalWirePower(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos generatorPos = helper.absolutePos(new BlockPos(3, 5, 3));
        RedstoneGeneratorBlockEntity generator = generator(level, generatorPos, Direction.EAST);
        BlockPos wirePos = generatorPos.east();
        BlockPos above = wirePos.above();
        BlockPos below = wirePos.below();
        BlockPos side = wirePos.east();
        level.setBlockAndUpdate(wirePos, ModBlocks.COPPER_WIRE.get().defaultBlockState());
        level.setBlockAndUpdate(above, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        level.setBlockAndUpdate(below, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        generator.getFuel().setItem(0, new ItemStack(Items.COAL));
        RedstoneGeneratorBlockEntity.serverTick(level, generatorPos, level.getBlockState(generatorPos), generator);
        if (generator.getCapacity() != 0 || generator.getFuel().getItem(0).getCount() != 1
                || ((RedstoneBatteryBlockEntity) level.getBlockEntity(above)).getEnergyStored() != 0
                || ((RedstoneBatteryBlockEntity) level.getBlockEntity(below)).getEnergyStored() != 0) {
            helper.fail("A wire transferred power to a battery above or below it");
        }
        level.setBlockAndUpdate(side, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        RedstoneGeneratorBlockEntity.serverTick(level, generatorPos, level.getBlockState(generatorPos), generator);
        if (generator.getCapacity() != 5_000
                || ((RedstoneBatteryBlockEntity) level.getBlockEntity(side)).getEnergyStored() != 10
                || ((RedstoneBatteryBlockEntity) level.getBlockEntity(above)).getEnergyStored() != 0
                || ((RedstoneBatteryBlockEntity) level.getBlockEntity(below)).getEnergyStored() != 0) {
            helper.fail("A side-connected battery did not receive power independently of vertical batteries");
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void loadedWiresClearOldVerticalBatteryConnections(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos batteryPos = helper.absolutePos(new BlockPos(5, 5, 5));
        level.setBlockAndUpdate(batteryPos, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        BlockPos above = batteryPos.above();
        BlockPos below = batteryPos.below();
        level.setBlockAndUpdate(above, ModBlocks.COPPER_WIRE.get().defaultBlockState().setValue(PipeBlock.DOWN, true));
        level.setBlockAndUpdate(below, ModBlocks.COPPER_WIRE.get().defaultBlockState().setValue(PipeBlock.UP, true));
        ((CopperWireBlockEntity) level.getBlockEntity(above)).onLoad();
        ((CopperWireBlockEntity) level.getBlockEntity(below)).onLoad();
        helper.runAfterDelay(3, () -> {
            if (level.getBlockState(above).getValue(PipeBlock.DOWN)
                    || level.getBlockState(below).getValue(PipeBlock.UP)) {
                helper.fail("Previously saved wire connections to battery top or bottom were not refreshed");
            }
            helper.succeed();
        });
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void branchedLoopsDoNotDuplicateBatteries(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 4, 2));
        RedstoneGeneratorBlockEntity generator = generator(level, pos, Direction.EAST);
        BlockPos first = pos.east();
        BlockPos second = first.east();
        BlockPos third = second.east();
        BlockPos direct = pos.north();
        BlockPos branch = second.south();
        BlockPos end = third.east();
        for (BlockPos wire : new BlockPos[]{ first, second, third, first.north(), second.north(), third.north() }) {
            level.setBlockAndUpdate(wire, ModBlocks.COPPER_WIRE.get().defaultBlockState());
        }
        for (BlockPos battery : new BlockPos[]{ direct, branch, end }) {
            level.setBlockAndUpdate(battery, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        }
        ((RedstoneBatteryBlockEntity) level.getBlockEntity(direct)).receiveEnergy(5_000, false);
        ((RedstoneBatteryBlockEntity) level.getBlockEntity(branch)).receiveEnergy(4_995, false);
        generator.getFuel().setItem(0, new ItemStack(Items.COAL));
        RedstoneGeneratorBlockEntity.serverTick(level, pos, level.getBlockState(pos), generator);
        if (generator.getCapacity() != 15_000 || generator.getStoredEnergy() != 10_005
                || ((RedstoneBatteryBlockEntity) level.getBlockEntity(branch)).getEnergyStored() != 5_000
                || ((RedstoneBatteryBlockEntity) level.getBlockEntity(end)).getEnergyStored() != 5
                || ((CopperWireBlockEntity) level.getBlockEntity(first)).currentTransfer(level.getGameTime()) != 10
                || ((CopperWireBlockEntity) level.getBlockEntity(third)).currentTransfer(level.getGameTime()) != 5) {
            helper.fail("A branched or looped network duplicated batteries or miscounted wire flow");
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void sharedWireOverloadsAboveForty(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(3, 5, 3));
        BlockPos batteryPos = center.east();
        level.setBlockAndUpdate(center, ModBlocks.COPPER_WIRE.get().defaultBlockState());
        level.setBlockAndUpdate(center.below(), ModBlocks.COPPER_WIRE.get().defaultBlockState());
        level.setBlockAndUpdate(center.above(), ModBlocks.COPPER_WIRE.get().defaultBlockState());
        level.setBlockAndUpdate(batteryPos, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        level.setBlockAndUpdate(center.above(2), Blocks.STONE.defaultBlockState());
        BlockPos[] positions = { center.west(), center.north(), center.south(), center.below().west(), center.above().west() };
        Direction[] directions = { Direction.EAST, Direction.SOUTH, Direction.NORTH, Direction.EAST, Direction.EAST };
        for (int i = 0; i < positions.length; i++) {
            RedstoneGeneratorBlockEntity generator = generator(level, positions[i], directions[i]);
            generator.getFuel().setItem(0, new ItemStack(Items.COAL));
            RedstoneGeneratorBlockEntity.serverTick(level, positions[i], level.getBlockState(positions[i]), generator);
            if (i == 3 && (!(level.getBlockEntity(center) instanceof CopperWireBlockEntity wire)
                    || wire.currentTransfer(level.getGameTime()) != 40)) {
                helper.fail("A wire did not safely carry exactly 40 FE/t: center=" + level.getBlockEntity(center)
                        + ", battery=" + ((RedstoneBatteryBlockEntity) level.getBlockEntity(batteryPos)).getEnergyStored()
                        + ", current generator capacity=" + generator.getCapacity());
            }
        }
        RedstoneBatteryBlockEntity battery = (RedstoneBatteryBlockEntity) level.getBlockEntity(batteryPos);
        if (!level.isEmptyBlock(center) || battery.getEnergyStored() != 40
                || !level.getBlockState(center.above(2)).is(Blocks.STONE)) {
            helper.fail("Overload did not destroy only the wire before transferring excess energy");
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void energizedWireShocksOnContact(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 4, 2));
        level.setBlockAndUpdate(pos, ModBlocks.COPPER_WIRE.get().defaultBlockState());
        CopperWireBlockEntity wire = (CopperWireBlockEntity) level.getBlockEntity(pos);
        Player player = helper.makeMockPlayer();
        player.setPos(pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5);
        float initial = player.getHealth();
        CopperWireBlock block = (CopperWireBlock) ModBlocks.COPPER_WIRE.get();
        block.entityInside(level.getBlockState(pos), level, pos, player);
        if (player.getHealth() != initial) {
            helper.fail("Unpowered wire hurt a player");
        }
        wire.addTransfer(level.getGameTime(), 10);
        block.entityInside(level.getBlockState(pos), level, pos, player);
        if (player.getHealth() != initial - 1.0F) {
            helper.fail("10 FE/t did not deal half a heart");
        }
        player.invulnerableTime = 0;
        block.entityInside(level.getBlockState(pos), level, pos, player);
        if (player.getHealth() != initial - 1.0F) {
            helper.fail("A wire shocked the same player more than once in a second");
        }
        player.getPersistentData().remove("dronescomealivemod:last_wire_shock");
        player.invulnerableTime = 0;
        wire.addTransfer(level.getGameTime(), 30);
        block.entityInside(level.getBlockState(pos), level, pos, player);
        if (player.getHealth() != initial - 5.0F) {
            helper.fail("Shock damage did not scale with the wire's 40 FE/t load");
        }
        helper.runAfterDelay(20, () -> {
            player.invulnerableTime = 0;
            wire.addTransfer(level.getGameTime(), 10);
            block.entityInside(level.getBlockState(pos), level, pos, player);
            if (player.getHealth() != initial - 6.0F) {
                helper.fail("A player was not shocked again after one second");
            }
            helper.succeed();
        });
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void solidWireShocksOnTopAndSideContact(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(4, 5, 4));
        level.setBlockAndUpdate(pos, ModBlocks.COPPER_WIRE.get().defaultBlockState());
        CopperWireBlockEntity wire = (CopperWireBlockEntity) level.getBlockEntity(pos);
        AABB center = new AABB(pos.getX() + 0.4, pos.getY() + 0.4, pos.getZ() + 0.4,
                pos.getX() + 0.6, pos.getY() + 0.6, pos.getZ() + 0.6);
        if (level.noCollision(center)) {
            helper.fail("A player can pass through the wire's visible center");
        }
        level.setBlockAndUpdate(pos.east(), ModBlocks.COPPER_WIRE.get().defaultBlockState());
        AABB arm = new AABB(pos.getX() + 0.8, pos.getY() + 0.4, pos.getZ() + 0.4,
                pos.getX() + 0.95, pos.getY() + 0.6, pos.getZ() + 0.6);
        if (level.noCollision(arm)) {
            helper.fail("A player can pass through the wire's connected arm");
        }
        Player player = helper.makeMockPlayer();
        player.setPos(pos.getX() + 0.5, pos.getY() + 0.625, pos.getZ() + 0.5);
        float initial = player.getHealth();
        WorldEvents.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        if (player.getHealth() != initial) {
            helper.fail("An unpowered solid wire shocked a player");
        }
        wire.addTransfer(level.getGameTime(), 10);
        WorldEvents.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        if (player.getHealth() != initial - 1.0F) {
            helper.fail("Standing on an energized wire did not shock the player");
        }
        player.getPersistentData().remove("dronescomealivemod:last_wire_shock");
        player.invulnerableTime = 0;
        player.setPos(pos.getX() + 0.375 - player.getBbWidth() / 2.0, pos.getY() + 0.3, pos.getZ() + 0.5);
        WorldEvents.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        if (player.getHealth() != initial - 2.0F) {
            helper.fail("Touching the side of an energized wire did not shock the player");
        }
        helper.succeed();
    }

    private static RedstoneGeneratorBlockEntity generator(ServerLevel level, BlockPos pos, Direction facing) {
        level.setBlockAndUpdate(pos, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState()
                .setValue(RedstoneGeneratorBlock.FACING, facing));
        return (RedstoneGeneratorBlockEntity) level.getBlockEntity(pos);
    }
}
