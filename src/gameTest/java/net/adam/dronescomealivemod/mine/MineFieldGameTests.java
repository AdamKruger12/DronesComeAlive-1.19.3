package net.adam.dronescomealivemod.mine;

import net.adam.dronescomealivemod.block.ModBlocks;
import net.adam.dronescomealivemod.block.custom.LandmarkBlock;
import net.adam.dronescomealivemod.block.entity.DroneHubBlockEntity;
import net.adam.dronescomealivemod.block.entity.LandmarkBlockEntity;
import net.adam.dronescomealivemod.EntityInit;
import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.adam.dronescomealivemod.entity.DroneProgram;
import net.adam.dronescomealivemod.item.SurveyTabletItem.SurveyArea;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public class MineFieldGameTests {
    @GameTest(template = "dronescomealive/test_area")
    public static void minesInteriorAndRescansPlacedBlocks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos(origin.getX() + 3, level.getSeaLevel() + 10, origin.getZ() + 3);
        BlockPos hubPos = center.offset(-3, 0, -3);
        BlockPos aboveBorder = center.offset(2, 1, 0);
        BlockPos border = center.offset(2, 0, 1);
        BlockPos belowBorder = center.offset(2, -1, 0);
        BlockPos belowInterior = center.offset(-1, -3, 0);
        BlockPos areaMin = center.offset(-2, -3, -2);
        BlockPos areaMax = center.offset(2, 3, 2);

        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                for (int y = center.getY() - 5; y <= center.getY() + 3; y++) {
                    level.setBlock(new BlockPos(center.getX() + x, y, center.getZ() + z),
                            Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        level.setBlockAndUpdate(hubPos, ModBlocks.DRONE_HUB.get().defaultBlockState());
        DroneHubBlockEntity hub = (DroneHubBlockEntity) level.getBlockEntity(hubPos);
        CompoundTag tag = hub.saveWithoutMetadata();
        tag.putLong("AreaMin", areaMin.asLong());
        tag.putLong("AreaMax", areaMax.asLong());
        tag.putLongArray("Landmarks", new long[]{
                center.offset(-2, 0, -2).asLong(), center.offset(2, 0, -2).asLong(),
                center.offset(-2, 0, 2).asLong(), center.offset(-2, -3, -2).asLong()
        });
        hub.load(tag);
        hub.onLoad();

        level.setBlockAndUpdate(aboveBorder, Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(border, Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(center, Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(belowBorder, Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(belowInterior, Blocks.DIRT.defaultBlockState());

        int markerY = hub.getMineMarkerY();
        if (markerY != center.getY()) {
            helper.fail("A lower height marker changed the horizontal mining floor");
        }
        if (MineField.isMinable(level, belowBorder, areaMin, areaMax, markerY)) {
            helper.fail("A block below the marker border was considered minable");
        }
        level.setBlockAndUpdate(belowBorder, Blocks.WATER.defaultBlockState());
        if (MineField.isMinable(level, belowBorder, areaMin, areaMax, markerY)) {
            helper.fail("Liquid below the marker border was considered minable");
        }
        level.setBlockAndUpdate(belowBorder, Blocks.DIRT.defaultBlockState());
        if (!MineField.isMinable(level, belowInterior, areaMin, areaMax, markerY)) {
            helper.fail("A block inside the quarry below the markers was not minable");
        }
        List<BlockPos> targets = findTargets(hub);
        if (!targets.contains(aboveBorder)) {
            helper.fail("The block above the marker border was not targeted: " + targets);
        }
        level.setBlockAndUpdate(aboveBorder, Blocks.AIR.defaultBlockState());
        targets = findTargets(hub);
        if (!targets.contains(border) || !targets.contains(center)) {
            helper.fail("Blocks at marker level were not targeted: " + targets);
        }
        level.setBlockAndUpdate(border, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(center, Blocks.AIR.defaultBlockState());
        targets = findTargets(hub);
        if (!targets.contains(belowInterior) || targets.contains(belowBorder)) {
            helper.fail("The interior below the markers was not targeted correctly: " + targets);
        }

        placeBlock(level, border);
        if (!findTargets(hub).contains(border)) {
            helper.fail("A block placed above the current layer was not targeted");
        }
        level.setBlockAndUpdate(border, Blocks.AIR.defaultBlockState());
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = level.getMinBuildHeight(); y < center.getY(); y++) {
                    level.setBlock(new BlockPos(center.getX() + x, y, center.getZ() + z),
                            Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        if (!findTargets(hub).isEmpty()) {
            helper.fail("The quarry was not considered clear");
        }
        placeBlock(level, border);
        if (!findTargets(hub).contains(border)) {
            helper.fail("A block placed after the quarry was cleared was not targeted");
        }
        helper.succeed();
    }

    @GameTest(template = "dronescomealive/test_area", timeoutTicks = 1200)
    public static void droneMinesAndResumes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos(origin.getX() + 3, level.getSeaLevel() + 10, origin.getZ() + 3);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                int bottom = Math.abs(x) < 2 && Math.abs(z) < 2
                        ? level.getMinBuildHeight() : center.getY() - 5;
                for (int y = bottom; y <= center.getY() + 5; y++) {
                    level.setBlock(new BlockPos(center.getX() + x, y, center.getZ() + z),
                            Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        BlockPos[] markers = {
                center.offset(-2, 0, -2), center.offset(2, 0, -2), center.offset(-2, 0, 2)
        };
        for (BlockPos marker : markers) {
            level.setBlockAndUpdate(marker.below(), Blocks.DIRT.defaultBlockState());
            level.setBlockAndUpdate(marker, ModBlocks.LANDMARK.get().defaultBlockState());
        }
        LandmarkBlockEntity landmark = LandmarkBlock.linkArea(level, markers[0]);
        if (landmark == null) {
            helper.fail("Could not link the test landmarks");
            return;
        }
        BlockPos hubPos = center.offset(-3, 0, 0);
        level.setBlockAndUpdate(hubPos, ModBlocks.DRONE_HUB.get().defaultBlockState());
        BlockPos border = center.offset(2, 0, 0);
        BlockPos belowBorder = border.below();
        BlockPos interior = center.below(3);
        level.setBlockAndUpdate(border, Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(belowBorder, Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(interior, Blocks.DIRT.defaultBlockState());

        CreateDroneEntity drone = EntityInit.CREATE_DRONE_ENTITY.get().create(level);
        drone.setPos(center.getX() + 0.5D, center.getY() + 3.0D, center.getZ() + 0.5D);
        drone.setWorkArea(new SurveyArea(landmark.getAreaMin(), landmark.getAreaMax(),
                level.dimension().location().toString()));
        drone.setProgram(DroneProgram.MINER);
        drone.setActive(true);
        level.addFreshEntity(drone);

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (!level.isEmptyBlock(border) || !level.isEmptyBlock(interior)) {
                        throw new GameTestAssertException("Drone has not cleared the border and interior");
                    }
                    if (!level.getBlockState(belowBorder).is(Blocks.DIRT)) {
                        throw new GameTestAssertException("Drone mined below the marker border");
                    }
                })
                .thenIdle(160)
                .thenExecute(() -> placeBlock(level, border))
                .thenWaitUntil(() -> {
                    if (!level.isEmptyBlock(border)) {
                        throw new GameTestAssertException("Drone did not resume for a newly placed block");
                    }
                    if (!level.getBlockState(belowBorder).is(Blocks.DIRT)) {
                        throw new GameTestAssertException("Drone mined below the marker border");
                    }
                })
                .thenSucceed();
    }

    private static void placeBlock(ServerLevel level, BlockPos pos) {
        BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
        level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
        MinecraftForge.EVENT_BUS.post(new BlockEvent.EntityPlaceEvent(snapshot, Blocks.AIR.defaultBlockState(), null));
    }

    private static List<BlockPos> findTargets(DroneHubBlockEntity hub) {
        for (int i = 0; i < 10; i++) {
            hub.invalidateMinePlan();
            List<BlockPos> targets = hub.getMineTargets();
            if (!targets.isEmpty()) {
                return targets;
            }
        }
        return List.of();
    }
}
