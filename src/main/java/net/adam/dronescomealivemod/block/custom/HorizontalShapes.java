package net.adam.dronescomealivemod.block.custom;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/** Builds per-facing shapes for blocks whose model is authored facing north and rotated by the blockstate. */
final class HorizontalShapes {
    private HorizontalShapes() {
    }

    /** @param northBoxes boxes in pixels, {minX, minY, minZ, maxX, maxY, maxZ}, for the north-facing model */
    static Map<Direction, VoxelShape> fromNorth(double[][] northBoxes) {
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (double[] box : northBoxes) {
                shape = Shapes.or(shape, rotatedBox(box, direction));
            }
            shapes.put(direction, shape.optimize());
        }
        return shapes;
    }

    // Rotates a north-facing box clockwise (seen from above) to match the blockstate's y rotation for the given facing.
    private static VoxelShape rotatedBox(double[] b, Direction facing) {
        double x0 = b[0], z0 = b[2], x1 = b[3], z1 = b[5];
        int quarterTurns = (facing.get2DDataValue() + 2) % 4; // north 0, east 1, south 2, west 3
        for (int i = 0; i < quarterTurns; i++) {
            double nx0 = 16 - z1, nx1 = 16 - z0, nz0 = x0, nz1 = x1;
            x0 = nx0; x1 = nx1; z0 = nz0; z1 = nz1;
        }
        return Block.box(x0, b[1], z0, x1, b[4], z1);
    }
}
