package net.adam.dronescomealivemod.power;

import net.adam.dronescomealivemod.block.ModBlocks;
import net.adam.dronescomealivemod.block.custom.CopperWireBlock;
import net.adam.dronescomealivemod.block.custom.RedstoneCrusherBlock;
import net.adam.dronescomealivemod.block.custom.RedstoneGeneratorBlock;
import net.adam.dronescomealivemod.block.entity.RedstoneCrusherBlockEntity;
import net.adam.dronescomealivemod.block.entity.RedstoneBatteryBlockEntity;
import net.adam.dronescomealivemod.block.entity.RedstoneGeneratorBlockEntity;
import net.adam.dronescomealivemod.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public class RedstoneCrusherGameTests {
    @GameTest(template = "dronescomealive/test_area")
    public static void twoGeneratorsPowerCrusherThroughWire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos crusherPos = helper.absolutePos(new BlockPos(5, 5, 5));
        BlockState state = ModBlocks.REDSTONE_CRUSHER.get().defaultBlockState()
                .setValue(RedstoneCrusherBlock.FACING, Direction.WEST);
        level.setBlockAndUpdate(crusherPos, state);
        RedstoneCrusherBlockEntity crusher = (RedstoneCrusherBlockEntity) level.getBlockEntity(crusherPos);
        crusher.getInventory().setItem(0, new ItemStack(Items.COPPER_ORE));
        BlockPos wire = crusherPos.east();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(crusherPos).add(0.5, 0, 0),
                Direction.EAST, crusherPos, false);
        BlockState wireState = ModBlocks.COPPER_WIRE.get().getStateForPlacement(new BlockPlaceContext(
                helper.makeMockPlayer(), InteractionHand.MAIN_HAND, new ItemStack(ModItems.COPPER_WIRE.get()), hit));
        level.setBlockAndUpdate(wire, wireState);
        if (!level.getBlockState(wire).getValue(CopperWireBlock.WEST)) {
            helper.fail("Wire did not connect to the crusher's rear socket");
        }
        BlockPos first = wire.east();
        BlockPos second = wire.north();
        level.setBlockAndUpdate(first, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState()
                .setValue(RedstoneGeneratorBlock.FACING, Direction.WEST));
        level.setBlockAndUpdate(second, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState()
                .setValue(RedstoneGeneratorBlock.FACING, Direction.SOUTH));
        RedstoneGeneratorBlockEntity a = (RedstoneGeneratorBlockEntity) level.getBlockEntity(first);
        RedstoneGeneratorBlockEntity b = (RedstoneGeneratorBlockEntity) level.getBlockEntity(second);
        a.getFuel().setItem(0, new ItemStack(Items.COAL));
        b.getFuel().setItem(0, new ItemStack(Items.COAL));
        RedstoneGeneratorBlockEntity.serverTick(level, first, level.getBlockState(first), a);
        RedstoneCrusherBlockEntity.serverTick(level, crusherPos, level.getBlockState(crusherPos), crusher);
        if (crusher.getData().get(0) != 0 || crusher.getData().get(1) != 10) {
            helper.fail("One generator should provide half the energy required for a working tick");
        }
        RedstoneGeneratorBlockEntity.serverTick(level, second, level.getBlockState(second), b);
        RedstoneCrusherBlockEntity.serverTick(level, crusherPos, level.getBlockState(crusherPos), crusher);
        if (crusher.getData().get(0) != 1 || crusher.getData().get(1) != 0) {
            helper.fail("Two generators did not power a full 20 FE crusher tick");
        }
        for (Direction side : Direction.values()) {
            boolean expected = side == Direction.EAST || side == Direction.DOWN;
            if (RedstoneCrusherBlock.acceptsWireFrom(state, side) != expected) {
                helper.fail("Incorrect crusher socket at " + side);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void crushingRequiresPowerAndPreservesProgress(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(5, 5, 5));
        level.setBlockAndUpdate(pos, ModBlocks.REDSTONE_CRUSHER.get().defaultBlockState());
        RedstoneCrusherBlockEntity crusher = (RedstoneCrusherBlockEntity) level.getBlockEntity(pos);
        crusher.getInventory().setItem(0, new ItemStack(Items.COPPER_ORE));
        for (int i = 0; i < 399; i++) {
            crusher.receiveEnergy(20, false);
            RedstoneCrusherBlockEntity.serverTick(level, pos, level.getBlockState(pos), crusher);
        }
        if (crusher.getData().get(0) != 399 || !crusher.getInventory().getItem(1).isEmpty()) {
            helper.fail("The crusher completed before 400 powered ticks");
        }
        RedstoneCrusherBlockEntity.serverTick(level, pos, level.getBlockState(pos), crusher);
        if (crusher.getData().get(0) != 399) {
            helper.fail("Progress changed without power");
        }
        CompoundTag saved = crusher.saveWithoutMetadata();
        RedstoneCrusherBlockEntity restored = new RedstoneCrusherBlockEntity(pos, level.getBlockState(pos));
        restored.load(saved);
        if (restored.getData().get(0) != 399 || !restored.getInventory().getItem(0).is(Items.COPPER_ORE)) {
            helper.fail("Crusher did not persist its inventory and progress");
        }
        crusher.receiveEnergy(20, false);
        RedstoneCrusherBlockEntity.serverTick(level, pos, level.getBlockState(pos), crusher);
        ItemStack output = crusher.getInventory().getItem(1);
        if (!output.is(ModItems.COPPER_DUST.get()) || output.getCount() < 2 || output.getCount() > 3
                || !crusher.getInventory().getItem(0).isEmpty()) {
            helper.fail("A copper ore did not produce two or three copper dust");
        }
        crusher.getInventory().setItem(0, new ItemStack(Items.IRON_ORE));
        crusher.getInventory().setItem(1, new ItemStack(ModItems.IRON_DUST.get(), 62));
        if (crusher.receiveEnergy(20, false) != 0) {
            helper.fail("A crusher with insufficient output space accepted energy");
        }
        if (RedstoneCrusherBlockEntity.dustFor(new ItemStack(Items.DIAMOND_ORE)) != null) {
            helper.fail("A non-metal ore was accepted");
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void crusherDrawsFromBatteryWithoutItemAutomation(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(5, 5, 5));
        level.setBlockAndUpdate(pos, ModBlocks.REDSTONE_CRUSHER.get().defaultBlockState());
        RedstoneCrusherBlockEntity crusher = (RedstoneCrusherBlockEntity) level.getBlockEntity(pos);
        crusher.getInventory().setItem(0, new ItemStack(Items.RAW_IRON));
        BlockPos wire = pos.below();
        BlockPos batteryPos = wire.east();
        level.setBlockAndUpdate(wire, ModBlocks.COPPER_WIRE.get().defaultBlockState());
        level.setBlockAndUpdate(batteryPos, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        RedstoneBatteryBlockEntity battery = (RedstoneBatteryBlockEntity) level.getBlockEntity(batteryPos);
        battery.receiveEnergy(20, false);
        RedstoneCrusherBlockEntity.serverTick(level, pos, level.getBlockState(pos), crusher);
        if (battery.getEnergyStored() != 0 || crusher.getData().get(0) != 1) {
            helper.fail("A wired battery did not power the crusher through its bottom socket");
        }
        for (Direction side : Direction.values()) {
            if (crusher.getCapability(ForgeCapabilities.ITEM_HANDLER, side).isPresent()) {
                helper.fail("The manual crusher exposed an item automation capability");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void generatorAndAttachedBatterySharePowerWithCrusher(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos generatorPos = helper.absolutePos(new BlockPos(2, 4, 4));
        BlockPos wirePos = generatorPos.east();
        BlockPos crusherPos = wirePos.east();
        BlockPos directBatteryPos = generatorPos.north();
        BlockPos wiredBatteryPos = wirePos.south();
        level.setBlockAndUpdate(generatorPos, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState()
                .setValue(RedstoneGeneratorBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(wirePos, ModBlocks.COPPER_WIRE.get().defaultBlockState());
        level.setBlockAndUpdate(crusherPos, ModBlocks.REDSTONE_CRUSHER.get().defaultBlockState()
                .setValue(RedstoneCrusherBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(directBatteryPos, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        level.setBlockAndUpdate(wiredBatteryPos, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        RedstoneGeneratorBlockEntity generator = (RedstoneGeneratorBlockEntity) level.getBlockEntity(generatorPos);
        RedstoneCrusherBlockEntity crusher = (RedstoneCrusherBlockEntity) level.getBlockEntity(crusherPos);
        RedstoneBatteryBlockEntity direct = (RedstoneBatteryBlockEntity) level.getBlockEntity(directBatteryPos);
        RedstoneBatteryBlockEntity wired = (RedstoneBatteryBlockEntity) level.getBlockEntity(wiredBatteryPos);
        crusher.getInventory().setItem(0, new ItemStack(Items.COPPER_ORE));
        direct.receiveEnergy(100, false);
        generator.getFuel().setItem(0, new ItemStack(Items.COAL));

        RedstoneGeneratorBlockEntity.serverTick(level, generatorPos, level.getBlockState(generatorPos), generator);
        RedstoneCrusherBlockEntity.serverTick(level, crusherPos, level.getBlockState(crusherPos), crusher);
        if (crusher.getData().get(0) != 1 || direct.getEnergyStored() != 90 || generator.getData().get(4) != 10) {
            helper.fail("The crusher did not combine generator power with its attached battery");
        }

        wired.receiveEnergy(200, false);
        level.setBlockAndUpdate(generatorPos, Blocks.AIR.defaultBlockState());
        RedstoneCrusherBlockEntity.serverTick(level, crusherPos, level.getBlockState(crusherPos), crusher);
        if (crusher.getData().get(0) != 2 || wired.getEnergyStored() != 180 || direct.getEnergyStored() != 90) {
            helper.fail("The crusher did not use the still-wired battery after the generator was removed");
        }
        level.setBlockAndUpdate(wirePos, Blocks.AIR.defaultBlockState());
        RedstoneCrusherBlockEntity.serverTick(level, crusherPos, level.getBlockState(crusherPos), crusher);
        if (crusher.getData().get(0) != 2 || wired.getEnergyStored() != 180) {
            helper.fail("A disconnected battery continued powering the crusher");
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void generatorPrioritizesCrusherThenStoresExcess(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos generatorPos = helper.absolutePos(new BlockPos(2, 4, 4));
        BlockPos wirePos = generatorPos.east();
        BlockPos crusherPos = wirePos.east();
        BlockPos batteryPos = wirePos.south();
        level.setBlockAndUpdate(crusherPos, ModBlocks.REDSTONE_CRUSHER.get().defaultBlockState()
                .setValue(RedstoneCrusherBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(wirePos, ModBlocks.COPPER_WIRE.get().defaultBlockState());
        level.setBlockAndUpdate(batteryPos, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        level.setBlockAndUpdate(generatorPos, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState()
                .setValue(RedstoneGeneratorBlock.FACING, Direction.EAST));
        RedstoneGeneratorBlockEntity generator = (RedstoneGeneratorBlockEntity) level.getBlockEntity(generatorPos);
        RedstoneCrusherBlockEntity crusher = (RedstoneCrusherBlockEntity) level.getBlockEntity(crusherPos);
        RedstoneBatteryBlockEntity battery = (RedstoneBatteryBlockEntity) level.getBlockEntity(batteryPos);
        generator.getFuel().setItem(0, new ItemStack(Items.COAL));

        RedstoneGeneratorBlockEntity.serverTick(level, generatorPos, level.getBlockState(generatorPos), generator);
        if (battery.getEnergyStored() != 10) {
            helper.fail("The generator did not store excess energy in the wired battery");
        }
        crusher.getInventory().setItem(0, new ItemStack(Items.IRON_ORE));
        RedstoneGeneratorBlockEntity.serverTick(level, generatorPos, level.getBlockState(generatorPos), generator);
        RedstoneCrusherBlockEntity.serverTick(level, crusherPos, level.getBlockState(crusherPos), crusher);
        if (crusher.getData().get(0) != 1 || battery.getEnergyStored() != 0
                || !level.getBlockState(wirePos).is(ModBlocks.COPPER_WIRE.get())) {
            helper.fail("The crusher did not use 10 FE from each source without overloading the wire");
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area", timeoutTicks = 40)
    public static void steadyPartialPowerDoesNotFlicker(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(5, 5, 5));
        level.setBlockAndUpdate(pos, ModBlocks.REDSTONE_CRUSHER.get().defaultBlockState());
        RedstoneCrusherBlockEntity crusher = (RedstoneCrusherBlockEntity) level.getBlockEntity(pos);
        crusher.getInventory().setItem(0, new ItemStack(Items.COPPER_ORE));
        for (int tick = 1; tick <= 9; tick++) {
            int currentTick = tick;
            helper.runAfterDelay(tick, () -> {
                if (currentTick >= 3 && !level.getBlockState(pos).getValue(RedstoneCrusherBlock.ACTIVE)) {
                    helper.fail("The crusher flickered while it was steadily receiving partial power");
                }
                if (crusher.receiveEnergy(10, false) != 10) {
                    helper.fail("The crusher could not accept its regular 10 FE supply");
                }
            });
        }
        helper.runAfterDelay(13, () -> {
            if (crusher.getData().get(0) != 4 || crusher.getData().get(1) != 10
                    || level.getBlockState(pos).getValue(RedstoneCrusherBlock.ACTIVE)) {
                helper.fail("The crusher did not stop after power ended with an incomplete charge buffered");
            }
            helper.succeed();
        });
    }

    @GameTest(template = "dronescomealive/test_area", timeoutTicks = 60)
    public static void generatorAndBatterySustainCrusherInRealTicks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos generatorPos = helper.absolutePos(new BlockPos(2, 4, 4));
        BlockPos wirePos = generatorPos.east();
        BlockPos crusherPos = wirePos.east();
        BlockPos batteryPos = generatorPos.north();
        level.setBlockAndUpdate(crusherPos, ModBlocks.REDSTONE_CRUSHER.get().defaultBlockState()
                .setValue(RedstoneCrusherBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(wirePos, ModBlocks.COPPER_WIRE.get().defaultBlockState());
        level.setBlockAndUpdate(batteryPos, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        level.setBlockAndUpdate(generatorPos, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState()
                .setValue(RedstoneGeneratorBlock.FACING, Direction.EAST));
        RedstoneGeneratorBlockEntity generator = (RedstoneGeneratorBlockEntity) level.getBlockEntity(generatorPos);
        RedstoneCrusherBlockEntity crusher = (RedstoneCrusherBlockEntity) level.getBlockEntity(crusherPos);
        RedstoneBatteryBlockEntity battery = (RedstoneBatteryBlockEntity) level.getBlockEntity(batteryPos);
        battery.receiveEnergy(1000, false);
        crusher.getInventory().setItem(0, new ItemStack(Items.COPPER_ORE));
        generator.getFuel().setItem(0, new ItemStack(Items.COAL));
        for (int tick = 4; tick <= 20; tick++) {
            helper.runAfterDelay(tick, () -> {
                if (!level.getBlockState(crusherPos).getValue(RedstoneCrusherBlock.ACTIVE)) {
                    helper.fail("A crusher with a charged generator battery did not stay active");
                }
            });
        }
        helper.runAfterDelay(21, () -> {
            int progress = crusher.getData().get(0);
            int generated = (RedstoneGeneratorBlockEntity.COAL_BURN_TICKS - generator.getData().get(5)) * 10;
            if (progress < 18 || battery.getEnergyStored() + crusher.getData().get(1) + progress * 20 != 1000 + generated
                    || !level.getBlockState(wirePos).is(ModBlocks.COPPER_WIRE.get())) {
                helper.fail("The running grid did not conserve energy or continuously power the crusher");
            }
            helper.succeed();
        });
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void generatorChargesBatteryOnAnotherGenerator(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos firstPos = helper.absolutePos(new BlockPos(2, 4, 4));
        BlockPos wirePos = firstPos.east();
        BlockPos secondPos = wirePos.east();
        BlockPos batteryPos = secondPos.north();
        level.setBlockAndUpdate(firstPos, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState()
                .setValue(RedstoneGeneratorBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(secondPos, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState()
                .setValue(RedstoneGeneratorBlock.FACING, Direction.WEST));
        level.setBlockAndUpdate(wirePos, ModBlocks.COPPER_WIRE.get().defaultBlockState());
        level.setBlockAndUpdate(batteryPos, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        RedstoneGeneratorBlockEntity first = (RedstoneGeneratorBlockEntity) level.getBlockEntity(firstPos);
        RedstoneBatteryBlockEntity battery = (RedstoneBatteryBlockEntity) level.getBlockEntity(batteryPos);
        first.getFuel().setItem(0, new ItemStack(Items.COAL));
        RedstoneGeneratorBlockEntity.serverTick(level, firstPos, level.getBlockState(firstPos), first);
        if (battery.getEnergyStored() != 10 || first.getStoredEnergy() != 10 || first.getCapacity() != 5000) {
            helper.fail("A generator did not charge or report a battery attached to another generator on the grid");
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area", timeoutTicks = 60)
    public static void twoGeneratorsSustainCrusherWithoutBattery(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos firstPos = helper.absolutePos(new BlockPos(2, 4, 4));
        BlockPos wirePos = firstPos.east();
        BlockPos crusherPos = wirePos.east();
        BlockPos secondPos = wirePos.north();
        level.setBlockAndUpdate(crusherPos, ModBlocks.REDSTONE_CRUSHER.get().defaultBlockState()
                .setValue(RedstoneCrusherBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(firstPos, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState()
                .setValue(RedstoneGeneratorBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(wirePos, ModBlocks.COPPER_WIRE.get().defaultBlockState());
        level.setBlockAndUpdate(secondPos, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState()
                .setValue(RedstoneGeneratorBlock.FACING, Direction.SOUTH));
        RedstoneGeneratorBlockEntity first = (RedstoneGeneratorBlockEntity) level.getBlockEntity(firstPos);
        RedstoneGeneratorBlockEntity second = (RedstoneGeneratorBlockEntity) level.getBlockEntity(secondPos);
        RedstoneCrusherBlockEntity crusher = (RedstoneCrusherBlockEntity) level.getBlockEntity(crusherPos);
        crusher.getInventory().setItem(0, new ItemStack(Items.COPPER_ORE));
        first.getFuel().setItem(0, new ItemStack(Items.COAL));
        second.getFuel().setItem(0, new ItemStack(Items.COAL));
        helper.runAfterDelay(21, () -> {
            int progress = crusher.getData().get(0);
            int generated = (2 * RedstoneGeneratorBlockEntity.COAL_BURN_TICKS
                    - first.getData().get(5) - second.getData().get(5)) * 10;
            if (progress < 18 || crusher.getData().get(1) + progress * 20 != generated
                    || !level.getBlockState(wirePos).is(ModBlocks.COPPER_WIRE.get())) {
                helper.fail("Two generators did not continuously power the crusher without a battery");
            }
            helper.succeed();
        });
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void crusherCoreConsumesOnlyAnUndamagedHammer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AbstractContainerMenu menu = new AbstractContainerMenu(null, -1) {
            @Override
            public boolean stillValid(Player player) {
                return true;
            }

            @Override
            public ItemStack quickMoveStack(Player player, int index) {
                return ItemStack.EMPTY;
            }
        };
        CraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int slot : new int[]{0, 2, 3, 5, 6, 8}) {
            grid.setItem(slot, new ItemStack(Items.OAK_PLANKS));
        }
        ItemStack hammer = new ItemStack(ModItems.ENGINEERING_HAMMER.get());
        grid.setItem(1, hammer);
        grid.setItem(4, new ItemStack(Items.REDSTONE));
        grid.setItem(7, new ItemStack(Items.COBBLESTONE_SLAB));
        Recipe<?> recipe = level.getRecipeManager().byKey(
                new ResourceLocation("dronescomealivemod", "crusher_core")).orElseThrow();
        if (!(recipe instanceof net.minecraft.world.item.crafting.CraftingRecipe shaped)
                || !shaped.matches(grid, level) || !shaped.getRemainingItems(grid).get(1).isEmpty()
                || !shaped.assemble(grid, level.registryAccess()).is(ModItems.CRUSHER_CORE.get())) {
            helper.fail("Crusher core recipe did not produce the core or consume the undamaged hammer");
        }
        hammer.setDamageValue(1);
        if (((net.minecraft.world.item.crafting.CraftingRecipe) recipe).matches(grid, level)) {
            helper.fail("Crusher core recipe accepted a damaged hammer");
        }
        grid.setItem(1, new ItemStack(Items.REDSTONE));
        grid.setItem(7, new ItemStack(Items.REDSTONE));
        grid.setItem(3, new ItemStack(ModItems.COPPER_SHEET.get()));
        grid.setItem(5, new ItemStack(ModItems.COPPER_SHEET.get()));
        grid.setItem(4, new ItemStack(ModItems.CRUSHER_CORE.get()));
        Recipe<?> crusher = level.getRecipeManager().byKey(
                new ResourceLocation("dronescomealivemod", "redstone_crusher")).orElseThrow();
        if (!(crusher instanceof net.minecraft.world.item.crafting.CraftingRecipe shapedCrusher)
                || !shapedCrusher.matches(grid, level)
                || !shapedCrusher.assemble(grid, level.registryAccess()).is(ModBlocks.REDSTONE_CRUSHER.get().asItem())) {
            helper.fail("Crusher recipe did not accept the crusher core");
        }
        grid.setItem(4, new ItemStack(ModItems.ENGINEERING_HAMMER.get()));
        if (((net.minecraft.world.item.crafting.CraftingRecipe) crusher).matches(grid, level)) {
            helper.fail("Crusher recipe still accepted a hammer instead of a core");
        }
        helper.succeed();
    }
}
