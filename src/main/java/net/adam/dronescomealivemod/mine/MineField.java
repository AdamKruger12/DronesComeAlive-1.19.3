package net.adam.dronescomealivemod.mine;

import net.adam.dronescomealivemod.block.custom.DroneHubBlock;
import net.adam.dronescomealivemod.block.custom.HubModuleBlock;
import net.adam.dronescomealivemod.block.custom.LandmarkBlock;
import net.adam.dronescomealivemod.block.custom.TransportPipeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads a landmark area as a quarry. Miners clear the interior down to bedrock and the marker lines at and above
 * their height, leaving the columns beneath the marker lines intact.
 */
public final class MineField {
    private MineField() {
    }

    /**
     * Whether a miner should clear this block: anything breakable, and any water or lava inside the area (vaporised, so
     * the pit drains). Unbreakable blocks such as bedrock are left alone, as are blocks a drone couldn't get above,
     * blocks a landmark is standing on or mounted against (so the markers stay put), and marker-line blocks holding back
     * water or lava outside the area (they stay as a dam so the pit can't flood).
     */
    public static boolean isMinable(Level level, BlockPos pos, BlockPos areaMin, BlockPos areaMax, int markerY) {
        boolean onBorder = pos.getX() == areaMin.getX() || pos.getX() == areaMax.getX()
                || pos.getZ() == areaMin.getZ() || pos.getZ() == areaMax.getZ();
        if (onBorder && pos.getY() < markerY) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        Block block = state.getBlock();
        if (block instanceof LiquidBlock) {
            return true;
        }
        if (state.getDestroySpeed(level, pos) < 0.0F || block instanceof LandmarkBlock || block instanceof DroneHubBlock
                || block instanceof HubModuleBlock || block instanceof TransportPipeBlock || supportsLandmark(level, pos)
                || holdsBackLiquid(level, pos, areaMin, areaMax)) {
            return false;
        }
        BlockPos above = pos.above();
        return level.getBlockState(above).getCollisionShape(level, above).isEmpty();
    }

    private static boolean supportsLandmark(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockState neighbour = level.getBlockState(pos.relative(direction));
            if (neighbour.getBlock() instanceof LandmarkBlock && neighbour.getValue(LandmarkBlock.FACING) == direction) {
                return true;
            }
        }
        return false;
    }

    private static boolean holdsBackLiquid(Level level, BlockPos pos, BlockPos areaMin, BlockPos areaMax) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos neighbour = pos.relative(direction);
            boolean outside = neighbour.getX() < areaMin.getX() || neighbour.getX() > areaMax.getX()
                    || neighbour.getZ() < areaMin.getZ() || neighbour.getZ() > areaMax.getZ();
            if (outside && !level.getFluidState(neighbour).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** The blocks still to mine in one layer of the area, marker lines included. */
    public static List<BlockPos> scanLayer(Level level, BlockPos areaMin, BlockPos areaMax, int y, int markerY) {
        List<BlockPos> found = new ArrayList<>();
        for (int x = areaMin.getX(); x <= areaMax.getX(); x++) {
            for (int z = areaMin.getZ(); z <= areaMax.getZ(); z++) {
                BlockPos pos = new BlockPos(x, y, z);
                if (isMinable(level, pos, areaMin, areaMax, markerY)) {
                    found.add(pos);
                }
            }
        }
        return found;
    }

    /** A height from which drones can fly over the pit's edge (the marker line and the ground around it) without hitting anything. */
    public static double safeHeight(Level level, BlockPos areaMin, BlockPos areaMax, BlockPos hub) {
        int top = hub.getY() + 1;
        for (int ring = 0; ring <= 1; ring++) {
            int minX = areaMin.getX() - ring, maxX = areaMax.getX() + ring;
            int minZ = areaMin.getZ() - ring, maxZ = areaMax.getZ() + ring;
            for (int x = minX; x <= maxX; x++) {
                top = Math.max(top, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, minZ));
                top = Math.max(top, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, maxZ));
            }
            for (int z = minZ; z <= maxZ; z++) {
                top = Math.max(top, level.getHeight(Heightmap.Types.MOTION_BLOCKING, minX, z));
                top = Math.max(top, level.getHeight(Heightmap.Types.MOTION_BLOCKING, maxX, z));
            }
        }
        return top + 1.5D;
    }
}
