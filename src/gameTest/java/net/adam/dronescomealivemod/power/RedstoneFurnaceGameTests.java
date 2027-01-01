package net.adam.dronescomealivemod.power;

import net.adam.dronescomealivemod.block.ModBlocks;
import net.adam.dronescomealivemod.block.custom.CopperWireBlock;
import net.adam.dronescomealivemod.block.custom.RedstoneFurnaceBlock;
import net.adam.dronescomealivemod.block.custom.RedstoneGeneratorBlock;
import net.adam.dronescomealivemod.block.entity.RedstoneBatteryBlockEntity;
import net.adam.dronescomealivemod.block.entity.RedstoneFurnaceBlockEntity;
import net.adam.dronescomealivemod.block.entity.RedstoneGeneratorBlockEntity;
import net.adam.dronescomealivemod.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public class RedstoneFurnaceGameTests {
    @GameTest(template = "dronescomealive/test_area")
    public static void smeltingConsumesPowerAndPersists(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(5, 5, 5));
        level.setBlockAndUpdate(pos, ModBlocks.REDSTONE_FURNACE.get().defaultBlockState());
        RedstoneFurnaceBlockEntity furnace = (RedstoneFurnaceBlockEntity) level.getBlockEntity(pos);
        furnace.getInventory().setItem(0, new ItemStack(Items.RAW_IRON));
        for (int tick = 0; tick < 399; tick++) {
            if (furnace.receiveEnergy(10, false) != 10) {
                helper.fail("Furnace did not accept the required power");
            }
            RedstoneFurnaceBlockEntity.serverTick(level, pos, level.getBlockState(pos), furnace);
        }
        if (furnace.getData().get(0) != 399 || furnace.getData().get(2) != 10
                || !furnace.getInventory().getItem(1).isEmpty()) {
            helper.fail("Furnace completed before 400 powered ticks");
        }
        RedstoneFurnaceBlockEntity.serverTick(level, pos, level.getBlockState(pos), furnace);
        if (furnace.getData().get(0) != 399 || furnace.getData().get(2) != 0) {
            helper.fail("Furnace progressed or reported power usage without power");
        }
        CompoundTag saved = furnace.saveWithoutMetadata();
        RedstoneFurnaceBlockEntity restored = new RedstoneFurnaceBlockEntity(pos, level.getBlockState(pos));
        restored.load(saved);
        if (restored.getData().get(0) != 399 || !restored.getInventory().getItem(0).is(Items.RAW_IRON)) {
            helper.fail("Furnace did not save its progress and inventory");
        }
        furnace.receiveEnergy(10, false);
        RedstoneFurnaceBlockEntity.serverTick(level, pos, level.getBlockState(pos), furnace);
        if (!furnace.getInventory().getItem(1).is(Items.IRON_INGOT)
                || !furnace.getInventory().getItem(0).isEmpty()) {
            helper.fail("Furnace did not complete the vanilla smelting recipe");
        }
        furnace.getInventory().setItem(0, new ItemStack(ModItems.COPPER_DUST.get()));
        furnace.getInventory().setItem(1, new ItemStack(Items.COPPER_INGOT, 64));
        if (furnace.receiveEnergy(10, false) != 0) {
            helper.fail("Furnace accepted power with a full output");
        }
        furnace.getInventory().setItem(1, ItemStack.EMPTY);
        if (furnace.receiveEnergy(10, false) != 10) {
            helper.fail("Furnace rejected a modded smelting recipe");
        }
        RedstoneFurnaceBlockEntity.serverTick(level, pos, level.getBlockState(pos), furnace);
        if (furnace.getData().get(0) != 1) {
            helper.fail("Furnace failed to start the modded recipe");
        }
        furnace.getInventory().setItem(0, new ItemStack(Items.SAND));
        furnace.receiveEnergy(10, false);
        RedstoneFurnaceBlockEntity.serverTick(level, pos, level.getBlockState(pos), furnace);
        if (furnace.getData().get(0) != 1) {
            helper.fail("Changing the input did not reset the recipe progress");
        }
        furnace.getInventory().setItem(0, new ItemStack(ModItems.COPPER_DUST.get()));
        for (int tick = 0; tick < 400; tick++) {
            furnace.receiveEnergy(10, false);
            RedstoneFurnaceBlockEntity.serverTick(level, pos, level.getBlockState(pos), furnace);
        }
        if (!furnace.getInventory().getItem(1).is(Items.COPPER_INGOT)) {
            helper.fail("Furnace did not complete the modded dust recipe");
        }
        for (Direction side : Direction.values()) {
            if (furnace.getCapability(ForgeCapabilities.ITEM_HANDLER, side).isPresent()) {
                helper.fail("Manual furnace exposed an item handler");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void furnaceCraftingRecipe(GameTestHelper helper) {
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
            grid.setItem(slot, new ItemStack(Items.SPRUCE_PLANKS));
        }
        grid.setItem(1, new ItemStack(Items.REDSTONE));
        grid.setItem(7, new ItemStack(Items.REDSTONE));
        grid.setItem(4, new ItemStack(Items.FURNACE));
        var recipe = level.getRecipeManager().byKey(
                new ResourceLocation("dronescomealivemod", "redstone_furnace")).orElseThrow();
        if (!(recipe instanceof CraftingRecipe shaped) || !shaped.matches(grid, level)
                || !shaped.assemble(grid, level.registryAccess()).is(ModBlocks.REDSTONE_FURNACE.get().asItem())) {
            helper.fail("The furnace recipe did not match the requested ingredients");
        }
        grid.setItem(0, ItemStack.EMPTY);
        if (((CraftingRecipe) recipe).matches(grid, level)) {
            helper.fail("The furnace recipe accepted a missing plank");
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void furnaceConnectsToGeneratorAndBattery(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos furnacePos = helper.absolutePos(new BlockPos(5, 5, 5));
        BlockState state = ModBlocks.REDSTONE_FURNACE.get().defaultBlockState()
                .setValue(RedstoneFurnaceBlock.FACING, Direction.WEST);
        level.setBlockAndUpdate(furnacePos, state);
        RedstoneFurnaceBlockEntity furnace = (RedstoneFurnaceBlockEntity) level.getBlockEntity(furnacePos);
        furnace.getInventory().setItem(0, new ItemStack(Items.SAND));
        BlockPos wirePos = furnacePos.east();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(furnacePos).add(0.5, 0, 0),
                Direction.EAST, furnacePos, false);
        BlockState wireState = ModBlocks.COPPER_WIRE.get().getStateForPlacement(new BlockPlaceContext(
                helper.makeMockPlayer(), InteractionHand.MAIN_HAND, new ItemStack(ModItems.COPPER_WIRE.get()), hit));
        level.setBlockAndUpdate(wirePos, wireState);
        BlockPos generatorPos = wirePos.east();
        level.setBlockAndUpdate(generatorPos, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState()
                .setValue(RedstoneGeneratorBlock.FACING, Direction.WEST));
        RedstoneGeneratorBlockEntity generator = (RedstoneGeneratorBlockEntity) level.getBlockEntity(generatorPos);
        generator.getFuel().setItem(0, new ItemStack(Items.COAL));
        RedstoneGeneratorBlockEntity.serverTick(level, generatorPos, level.getBlockState(generatorPos), generator);
        RedstoneFurnaceBlockEntity.serverTick(level, furnacePos, level.getBlockState(furnacePos), furnace);
        if (furnace.getData().get(0) != 1 || generator.getData().get(4) != 10) {
            helper.fail("Generator did not power the furnace through its rear socket");
        }
        for (Direction side : Direction.values()) {
            if (RedstoneFurnaceBlock.acceptsWireFrom(state, side) != (side == Direction.EAST || side == Direction.DOWN)) {
                helper.fail("Incorrect furnace socket at " + side);
            }
        }
        BlockPos bottomWire = furnacePos.below();
        BlockPos batteryPos = bottomWire.west();
        level.setBlockAndUpdate(bottomWire, ModBlocks.COPPER_WIRE.get().defaultBlockState());
        level.setBlockAndUpdate(batteryPos, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        RedstoneBatteryBlockEntity battery = (RedstoneBatteryBlockEntity) level.getBlockEntity(batteryPos);
        battery.receiveEnergy(10, false);
        RedstoneFurnaceBlockEntity.serverTick(level, furnacePos, level.getBlockState(furnacePos), furnace);
        if (battery.getEnergyStored() != 0 || furnace.getData().get(0) != 2) {
            helper.fail("Battery did not power the furnace through its bottom socket");
        }
        if (!level.getBlockState(wirePos).getValue(CopperWireBlock.WEST)) {
            helper.fail("Rear wire did not connect visually");
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area", timeoutTicks = 60)
    public static void generatorSustainsFurnaceInRealTicks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos generatorPos = helper.absolutePos(new BlockPos(2, 4, 4));
        BlockPos wirePos = generatorPos.east();
        BlockPos furnacePos = wirePos.east();
        level.setBlockAndUpdate(furnacePos, ModBlocks.REDSTONE_FURNACE.get().defaultBlockState()
                .setValue(RedstoneFurnaceBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(wirePos, ModBlocks.COPPER_WIRE.get().defaultBlockState());
        level.setBlockAndUpdate(generatorPos, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState()
                .setValue(RedstoneGeneratorBlock.FACING, Direction.EAST));
        RedstoneGeneratorBlockEntity generator = (RedstoneGeneratorBlockEntity) level.getBlockEntity(generatorPos);
        RedstoneFurnaceBlockEntity furnace = (RedstoneFurnaceBlockEntity) level.getBlockEntity(furnacePos);
        generator.getFuel().setItem(0, new ItemStack(Items.COAL));
        furnace.getInventory().setItem(0, new ItemStack(Items.SAND));
        helper.runAfterDelay(21, () -> {
            int progress = furnace.getData().get(0);
            int generated = (RedstoneGeneratorBlockEntity.COAL_BURN_TICKS - generator.getData().get(5)) * 10;
            if (progress < 18 || progress * 10 + furnace.getData().get(1) != generated
                    || !level.getBlockState(furnacePos).getValue(RedstoneFurnaceBlock.ACTIVE)) {
                helper.fail("A generator did not continuously power the furnace or conserve energy");
            }
            helper.succeed();
        });
    }
}
