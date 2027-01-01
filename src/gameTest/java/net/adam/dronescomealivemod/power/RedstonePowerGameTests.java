package net.adam.dronescomealivemod.power;

import net.adam.dronescomealivemod.block.ModBlocks;
import net.adam.dronescomealivemod.block.custom.RedstoneGeneratorBlock;
import net.adam.dronescomealivemod.block.entity.RedstoneBatteryBlockEntity;
import net.adam.dronescomealivemod.block.entity.RedstoneGeneratorBlockEntity;
import net.adam.dronescomealivemod.item.ModItems;
import net.adam.dronescomealivemod.menu.RedstoneGeneratorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public class RedstonePowerGameTests {
    @GameTest(template = "dronescomealive/test_area")
    public static void generatorChargesOnlyDirectBatteries(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 4, 2));
        BlockState generatorState = ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState()
                .setValue(RedstoneGeneratorBlock.FACING, Direction.EAST);
        level.setBlockAndUpdate(pos, generatorState);
        RedstoneGeneratorBlockEntity generator = (RedstoneGeneratorBlockEntity) level.getBlockEntity(pos);
        BlockPos front = pos.east();
        BlockPos back = pos.west();
        BlockPos left = pos.north();
        BlockPos right = pos.south();
        BlockPos chain = back.west();
        for (BlockPos battery : List.of(front, chain)) {
            level.setBlockAndUpdate(battery, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        }
        generator.getFuel().setItem(0, new ItemStack(Items.COAL));
        RedstoneGeneratorBlockEntity.serverTick(level, pos, level.getBlockState(pos), generator);
        if (generator.getFuel().getItem(0).getCount() != 1 || generator.getData().get(5) != 0) {
            helper.fail("The generator consumed fuel without a directly connected battery");
        }
        for (BlockPos battery : List.of(back, left, right)) {
            level.setBlockAndUpdate(battery, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        }
        RedstoneGeneratorBlockEntity.serverTick(level, pos, level.getBlockState(pos), generator);
        if (!level.getBlockState(pos).getValue(RedstoneGeneratorBlock.ACTIVE) || generator.getData().get(4) != 10) {
            helper.fail("The generator did not become active while generating power");
        }
        for (int i = 1; i < RedstoneGeneratorBlockEntity.COAL_BURN_TICKS; i++) {
            RedstoneGeneratorBlockEntity.serverTick(level, pos, level.getBlockState(pos), generator);
        }
        if (generator.getStoredEnergy() != 15_000 || generator.getCapacity() != 15_000
                || !generator.getFuel().getItem(0).isEmpty() || generator.getData().get(5) != 100
                || level.getBlockState(pos).getValue(RedstoneGeneratorBlock.ACTIVE)) {
            helper.fail("The generator did not pause the remaining burn time when all three batteries filled");
        }
        if (battery(level, front).getEnergyStored() != 0 || battery(level, chain).getEnergyStored() != 0) {
            helper.fail("The front or chained battery received energy");
        }
        for (BlockPos batteryPos : List.of(back, left, right)) {
            battery(level, batteryPos).receiveEnergy(RedstoneBatteryBlockEntity.CAPACITY, false);
        }
        Player player = helper.makeMockPlayer();
        RedstoneGeneratorMenu menu = new RedstoneGeneratorMenu(1, player.getInventory(), pos, generator);
        if (menu.getStoredEnergy() != 15_000 || menu.getCapacity() != 15_000) {
            helper.fail("The menu did not synchronize the full 15,000 FE capacity");
        }
        generator.getFuel().setItem(0, new ItemStack(Items.COAL));
        RedstoneGeneratorBlockEntity.serverTick(level, pos, level.getBlockState(pos), generator);
        if (generator.getFuel().getItem(0).getCount() != 1 || generator.getData().get(5) != 100
                || generator.getData().get(4) != 0) {
            helper.fail("The generator consumed fuel while all batteries were full");
        }
        CompoundTag oldEnergy = new CompoundTag();
        oldEnergy.putInt("Energy", 40_000);
        battery(level, front).load(oldEnergy);
        if (battery(level, front).getEnergyStored() != 5_000) {
            helper.fail("An existing over-capacity battery was not clamped to 5,000 FE");
        }

        RedstoneBatteryBlockEntity charged = battery(level, back);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(back), level, back, charged, null,
                new ItemStack(Items.IRON_PICKAXE));
        ItemStack drop = drops.stream().filter(stack -> stack.is(ModBlocks.REDSTONE_BATTERY.get().asItem()))
                .findFirst().orElse(ItemStack.EMPTY);
        if (drop.isEmpty() || BlockItem.getBlockEntityData(drop) == null
                || BlockItem.getBlockEntityData(drop).getInt("Energy") != 5_000) {
            helper.fail("The battery drop did not retain its stored energy");
        }
        BlockPos restoredPos = pos.above();
        level.setBlockAndUpdate(restoredPos, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        BlockItem.updateCustomBlockEntityTag(level, player, restoredPos, drop);
        if (battery(level, restoredPos).getEnergyStored() != 5_000) {
            helper.fail("A replaced battery did not restore its energy");
        }
        level.setBlockAndUpdate(back, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(back, ModBlocks.REDSTONE_BATTERY.get().defaultBlockState());
        for (int i = 0; i < 100; i++) {
            RedstoneGeneratorBlockEntity.serverTick(level, pos, level.getBlockState(pos), generator);
        }
        if (battery(level, back).getEnergyStored() != 1_000 || generator.getData().get(5) != 0
                || generator.getFuel().getItem(0).getCount() != 1) {
            helper.fail("The generator did not resume the remaining burn time when capacity became available");
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void pistonMovesOnlyWhileActive(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 4, 2));
        BlockState idle = ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState();
        BlockState active = idle.setValue(RedstoneGeneratorBlock.ACTIVE, true);
        level.setBlockAndUpdate(pos, idle);
        RedstoneGeneratorBlockEntity generator = (RedstoneGeneratorBlockEntity) level.getBlockEntity(pos);
        float min = Float.MAX_VALUE;
        float max = Float.MIN_VALUE;
        for (int i = 0; i < 10; i++) {
            RedstoneGeneratorBlockEntity.clientTick(level, pos, active, generator);
            float lift = generator.getPistonLift(1.0F);
            min = Math.min(min, lift);
            max = Math.max(max, lift);
        }
        if (min < 0 || max <= min || max > 0.125F) {
            helper.fail("The active piston did not move within its inset");
        }
        float stopped = generator.getPistonLift(1.0F);
        RedstoneGeneratorBlockEntity restored = new RedstoneGeneratorBlockEntity(pos, idle);
        restored.load(generator.saveWithoutMetadata());
        if (restored.getPistonLift(1.0F) != stopped) {
            helper.fail("The stopped piston position did not survive a save and reload");
        }
        RedstoneGeneratorBlockEntity synced = new RedstoneGeneratorBlockEntity(pos, idle);
        synced.handleUpdateTag(generator.getUpdateTag());
        if (synced.getPistonLift(1.0F) != stopped) {
            helper.fail("The piston position did not synchronize to a newly tracking client");
        }
        for (int i = 0; i < 10; i++) {
            RedstoneGeneratorBlockEntity.clientTick(level, pos, idle, generator);
            if (generator.getPistonLift(0.0F) != stopped || generator.getPistonLift(1.0F) != stopped) {
                helper.fail("The piston did not freeze at its current position while idle");
            }
        }
        RedstoneGeneratorBlockEntity.clientTick(level, pos, active, generator);
        if (generator.getPistonLift(0.0F) != stopped || generator.getPistonLift(1.0F) == stopped) {
            helper.fail("The piston did not resume smoothly from its stopped position");
        }
        for (int i = 0; i < 80; i++) {
            RedstoneGeneratorBlockEntity.clientTick(level, pos, active, generator);
            float lift = generator.getPistonLift(1.0F);
            if (lift < 0 || lift > 0.125F) {
                helper.fail("The piston left its block space during a cycle");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area")
    public static void toolsRemainInCrafting(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AbstractContainerMenu menu = new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player player, int index) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        };
        CraftingContainer grid = new TransientCraftingContainer(menu, 2, 2);
        grid.setItem(0, new ItemStack(ModItems.ENGINEERING_HAMMER.get()));
        grid.setItem(1, new ItemStack(Items.COPPER_INGOT));
        CraftingRecipe sheet = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .orElseThrow(() -> new IllegalStateException("Copper sheet recipe not found"));
        if (!sheet.assemble(grid, level.registryAccess()).is(ModItems.COPPER_SHEET.get())
                || sheet.getRemainingItems(grid).get(0).getDamageValue() != 1) {
            helper.fail("The hammer recipe did not produce a sheet and return a damaged hammer");
        }
        ItemStack wornHammer = new ItemStack(ModItems.ENGINEERING_HAMMER.get());
        wornHammer.setDamageValue(wornHammer.getMaxDamage() - 1);
        grid.setItem(0, wornHammer);
        if (!sheet.getRemainingItems(grid).get(0).isEmpty()) {
            helper.fail("The hammer did not break after its final use");
        }
        grid.setItem(0, new ItemStack(ModItems.ENGINEERING_SCISSORS.get()));
        grid.setItem(1, new ItemStack(ModItems.COPPER_SHEET.get()));
        CraftingRecipe wire = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .orElseThrow(() -> new IllegalStateException("Copper wire recipe not found"));
        ItemStack result = wire.assemble(grid, level.registryAccess());
        if (!result.is(ModItems.COPPER_WIRE.get()) || result.getCount() != 4
                || wire.getRemainingItems(grid).get(0).getDamageValue() != 1) {
            helper.fail("The scissors recipe did not produce four wires and return damaged scissors");
        }
        CraftingContainer table = new TransientCraftingContainer(menu, 3, 3);
        assertRecipe(helper, table, ModItems.ENGINEERING_HAMMER.get().getDefaultInstance(),
                new ItemStack(Items.IRON_INGOT), ItemStack.EMPTY, ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(Items.STICK));
        assertRecipe(helper, table, ModItems.ENGINEERING_SCISSORS.get().getDefaultInstance(),
                new ItemStack(Items.IRON_NUGGET), ItemStack.EMPTY, new ItemStack(Items.IRON_NUGGET),
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                new ItemStack(Items.STICK), ItemStack.EMPTY, new ItemStack(Items.STICK));
        assertRecipe(helper, table, ModItems.COPPER_COIL.get().getDefaultInstance(),
                new ItemStack(ModItems.COPPER_WIRE.get()), new ItemStack(Items.IRON_INGOT), new ItemStack(ModItems.COPPER_WIRE.get()),
                new ItemStack(ModItems.COPPER_WIRE.get()), new ItemStack(Items.REDSTONE), new ItemStack(ModItems.COPPER_WIRE.get()),
                new ItemStack(ModItems.COPPER_WIRE.get()), new ItemStack(Items.IRON_INGOT), new ItemStack(ModItems.COPPER_WIRE.get()));
        assertRecipe(helper, table, ModBlocks.REDSTONE_GENERATOR.get().asItem().getDefaultInstance(),
                new ItemStack(Blocks.BIRCH_PLANKS), new ItemStack(Blocks.COBBLESTONE), new ItemStack(Blocks.OAK_PLANKS),
                new ItemStack(ModItems.COPPER_COIL.get()), new ItemStack(Items.REDSTONE), new ItemStack(ModItems.COPPER_COIL.get()),
                new ItemStack(Blocks.SPRUCE_PLANKS), new ItemStack(Blocks.COBBLESTONE), new ItemStack(Blocks.JUNGLE_PLANKS));
        assertRecipe(helper, table, ModBlocks.REDSTONE_BATTERY.get().asItem().getDefaultInstance(),
                new ItemStack(Blocks.COBBLESTONE), new ItemStack(Blocks.BIRCH_PLANKS), new ItemStack(Blocks.COBBLESTONE),
                new ItemStack(Blocks.OAK_PLANKS), new ItemStack(Items.REDSTONE), new ItemStack(Blocks.SPRUCE_PLANKS),
                new ItemStack(Blocks.COBBLESTONE), new ItemStack(Blocks.JUNGLE_PLANKS), new ItemStack(Blocks.COBBLESTONE));
        helper.succeed();
    }

    private static void assertRecipe(GameTestHelper helper, CraftingContainer grid, ItemStack expected, ItemStack... ingredients) {
        for (int i = 0; i < ingredients.length; i++) {
            grid.setItem(i, ingredients[i]);
        }
        CraftingRecipe recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel())
                .orElseThrow(() -> new IllegalStateException("Recipe not found for " + expected));
        if (!recipe.assemble(grid, helper.getLevel().registryAccess()).is(expected.getItem())) {
            helper.fail("Incorrect crafting result for " + expected);
        }
    }

    private static RedstoneBatteryBlockEntity battery(ServerLevel level, BlockPos pos) {
        return (RedstoneBatteryBlockEntity) level.getBlockEntity(pos);
    }
}
