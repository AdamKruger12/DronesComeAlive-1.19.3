package net.adam.dronescomealivemod.farm;

import net.adam.dronescomealivemod.block.custom.LandmarkBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.PlantType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads a landmark area as a farm: which blocks need plowing, watering, planting or harvesting. Works with any crop
 * that is planted on farmland (Forge's CROP plant type), so seeds and crops from other mods are handled too.
 */
public final class FarmField {
    /** Farmland drier than this gets watered. */
    public static final int WATER_BELOW_MOISTURE = 3;

    public enum TaskType { PLOW, WATER, PLANT, HARVEST }

    /** One job in the field. {@code pos} is the ground block for PLOW/WATER/PLANT and the crop block for HARVEST. */
    public record Task(TaskType type, BlockPos pos) {
    }

    /** Every open job in the area, grouped by type. */
    public record Plan(List<Task> plow, List<Task> water, List<Task> plant, List<Task> harvest) {
        public static final Plan EMPTY = new Plan(List.of(), List.of(), List.of(), List.of());

        /** The task lists in the order a drone works through them. */
        public List<List<Task>> byPriority() {
            return List.of(this.plow, this.water, this.plant, this.harvest);
        }
    }

    private FarmField() {
    }

    /**
     * Scans the field: the layer of blocks the landmarks stand on (one below the area's floor), plus whatever grows on
     * top of it. The border under the marker lines is left alone; only the inside is farmed.
     */
    public static Plan scan(Level level, BlockPos areaMin, BlockPos areaMax) {
        List<Task> plow = new ArrayList<>();
        List<Task> water = new ArrayList<>();
        List<Task> plant = new ArrayList<>();
        List<Task> harvest = new ArrayList<>();
        int groundY = areaMin.getY() - 1;
        for (int x = areaMin.getX() + 1; x < areaMax.getX(); x++) {
            for (int z = areaMin.getZ() + 1; z < areaMax.getZ(); z++) {
                BlockPos ground = new BlockPos(x, groundY, z);
                if (!level.isLoaded(ground)) {
                    continue;
                }
                BlockState state = level.getBlockState(ground);
                BlockPos above = ground.above();
                BlockState aboveState = level.getBlockState(above);
                if (state.getBlock() instanceof FarmBlock) {
                    if (needsWater(state)) {
                        water.add(new Task(TaskType.WATER, ground));
                    }
                    if (aboveState.isAir()) {
                        plant.add(new Task(TaskType.PLANT, ground));
                    } else if (isHarvestable(aboveState)) {
                        harvest.add(new Task(TaskType.HARVEST, above));
                    }
                } else if (isTillable(state) && canClearAbove(level, ground)) {
                    plow.add(new Task(TaskType.PLOW, ground));
                }
            }
        }
        return new Plan(plow, water, plant, harvest);
    }

    /** Whether a task in a (possibly stale) plan still needs doing. */
    public static boolean isStillNeeded(Level level, Task task) {
        BlockState state = level.getBlockState(task.pos());
        return switch (task.type()) {
            case PLOW -> isTillable(state) && canClearAbove(level, task.pos());
            case WATER -> state.getBlock() instanceof FarmBlock && needsWater(state);
            case PLANT -> state.getBlock() instanceof FarmBlock && level.getBlockState(task.pos().above()).isAir();
            case HARVEST -> isHarvestable(state);
        };
    }

    public static boolean needsWater(BlockState farmland) {
        return farmland.getValue(FarmBlock.MOISTURE) < WATER_BELOW_MOISTURE;
    }

    public static boolean isTillable(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.DIRT_PATH);
    }

    private static boolean canClearAbove(BlockGetter level, BlockPos ground) {
        BlockState above = level.getBlockState(ground.above());
        return above.isAir() || isClearablePlant(above);
    }

    /** Grass, ferns, flowers and the like that a plow simply clears. */
    public static boolean isClearablePlant(BlockState state) {
        return state.canBeReplaced() && state.getFluidState().isEmpty() && !(state.getBlock() instanceof LandmarkBlock);
    }

    /** A fully grown crop. Stems are skipped: their fruit grows beside them and the stem keeps producing. */
    public static boolean isHarvestable(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof StemBlock || block instanceof AttachedStemBlock) {
            return false;
        }
        if (block instanceof CropBlock crop) {
            return crop.isMaxAge(state);
        }
        if (!(block instanceof IPlantable)) {
            return false;
        }
        // Other mods' crops usually expose an "age" property; treat its maximum as ripe.
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty age && "age".equals(property.getName())) {
                int max = age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
                return state.getValue(age) >= max;
            }
        }
        return false;
    }

    /** Whether the item plants a crop on farmland: vanilla seeds, carrots, potatoes, and modded seeds alike. */
    public static boolean isSeed(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof IPlantable plantable
                && plantable.getPlantType(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) == PlantType.CROP;
    }

    /** The crop the seed would plant at {@code cropPos}, or null if it can't grow on the farmland below. */
    @Nullable
    public static BlockState plantFor(Level level, ItemStack seed, BlockPos cropPos) {
        if (!isSeed(seed)) {
            return null;
        }
        IPlantable plantable = (IPlantable) ((BlockItem) seed.getItem()).getBlock();
        BlockState farmland = level.getBlockState(cropPos.below());
        if (!farmland.canSustainPlant(level, cropPos.below(), Direction.UP, plantable)) {
            return null;
        }
        BlockState crop = plantable.getPlant(level, cropPos);
        return crop.canSurvive(level, cropPos) ? crop : null;
    }
}
