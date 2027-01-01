package net.adam.dronescomealivemod.block.entity;

import net.adam.dronescomealivemod.block.custom.RedstoneBatteryBlock;
import net.adam.dronescomealivemod.block.custom.RedstoneGeneratorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CopperWireNetwork {
    public record Route(RedstoneBatteryBlockEntity battery, List<BlockPos> wires) {
    }

    public record ConsumerRoute(RedstonePowerConsumer consumer, List<BlockPos> wires) {
    }

    private CopperWireNetwork() {
    }

    public static List<Route> findBatteries(Level level, BlockPos start) {
        List<Route> routes = new ArrayList<>();
        if (!level.hasChunkAt(start) || !(level.getBlockEntity(start) instanceof CopperWireBlockEntity)) {
            return routes;
        }
        Map<BlockPos, BlockPos> previous = new HashMap<>();
        Set<BlockPos> batteries = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        previous.put(start, null);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos wirePos = queue.removeFirst();
            for (Direction direction : Direction.values()) {
                BlockPos next = wirePos.relative(direction);
                if (!level.hasChunkAt(next)) {
                    continue;
                }
                if (level.getBlockEntity(next) instanceof CopperWireBlockEntity) {
                    if (!previous.containsKey(next)) {
                        previous.put(next, wirePos);
                        queue.addLast(next);
                    }
                } else if (RedstoneBatteryBlock.acceptsWireFrom(direction.getOpposite())
                        && level.getBlockEntity(next) instanceof RedstoneBatteryBlockEntity battery && batteries.add(next)) {
                    List<BlockPos> path = new ArrayList<>();
                    for (BlockPos step = wirePos; step != null; step = previous.get(step)) {
                        path.add(step);
                    }
                    routes.add(new Route(battery, path));
                } else if (level.getBlockEntity(next) instanceof RedstoneGeneratorBlockEntity generator
                        && level.getBlockState(next).getValue(RedstoneGeneratorBlock.FACING) == direction.getOpposite()) {
                    for (RedstoneBatteryBlockEntity battery : generator.batteries()) {
                        if (batteries.add(battery.getBlockPos())) {
                            List<BlockPos> path = new ArrayList<>();
                            for (BlockPos step = wirePos; step != null; step = previous.get(step)) {
                                path.add(step);
                            }
                            routes.add(new Route(battery, path));
                        }
                    }
                }
            }
        }
        return routes;
    }

    public static int transfer(Level level, Route route, int requested) {
        int amount = route.battery().receiveEnergy(requested, true);
        if (!reserveWires(level, route.wires(), amount)) {
            return 0;
        }
        int received = route.battery().receiveEnergy(amount, false);
        markWires(level, route.wires(), received);
        return received;
    }

    public static List<ConsumerRoute> findConsumers(Level level, BlockPos start) {
        List<ConsumerRoute> result = new ArrayList<>();
        if (!level.hasChunkAt(start) || !(level.getBlockEntity(start) instanceof CopperWireBlockEntity)) {
            return result;
        }
        Map<BlockPos, BlockPos> previous = new HashMap<>();
        Set<BlockPos> found = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        previous.put(start, null);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos wirePos = queue.removeFirst();
            for (Direction direction : Direction.values()) {
                BlockPos next = wirePos.relative(direction);
                if (!level.hasChunkAt(next)) {
                    continue;
                }
                if (level.getBlockEntity(next) instanceof CopperWireBlockEntity) {
                    if (!previous.containsKey(next)) {
                        previous.put(next, wirePos);
                        queue.addLast(next);
                    }
                } else if (level.getBlockEntity(next) instanceof RedstonePowerConsumer consumer
                        && consumer.acceptsWireFrom(direction.getOpposite())
                        && found.add(next)) {
                    List<BlockPos> path = new ArrayList<>();
                    for (BlockPos step = wirePos; step != null; step = previous.get(step)) {
                        path.add(step);
                    }
                    result.add(new ConsumerRoute(consumer, path));
                }
            }
        }
        return result;
    }

    public static int transfer(Level level, ConsumerRoute route, int requested) {
        int amount = route.consumer().receiveEnergy(requested, true);
        if (!reserveWires(level, route.wires(), amount)) {
            return 0;
        }
        int received = route.consumer().receiveEnergy(amount, false);
        markWires(level, route.wires(), received);
        return received;
    }

    public static int extract(Level level, Route route, int requested) {
        int amount = route.battery().extractEnergy(requested, true);
        if (!reserveWires(level, route.wires(), amount)) {
            return 0;
        }
        int extracted = route.battery().extractEnergy(amount, false);
        markWires(level, route.wires(), extracted);
        return extracted;
    }

    private static boolean reserveWires(Level level, List<BlockPos> path, int amount) {
        if (amount <= 0) {
            return false;
        }
        long tick = level.getGameTime();
        for (BlockPos pos : path) {
            if (!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof CopperWireBlockEntity wire)) {
                return false;
            }
            if (wire.currentTransfer(tick) + amount > CopperWireBlockEntity.MAX_FE_PER_TICK) {
                level.removeBlock(pos, false);
                level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.0F, 1.0F);
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.EXPLOSION, pos.getX() + 0.5, pos.getY() + 0.5,
                            pos.getZ() + 0.5, 1, 0, 0, 0, 0);
                }
                return false;
            }
        }
        return true;
    }

    private static void markWires(Level level, List<BlockPos> path, int amount) {
        for (BlockPos pos : path) {
            if (level.getBlockEntity(pos) instanceof CopperWireBlockEntity wire) {
                wire.addTransfer(level.getGameTime(), amount);
            }
        }
    }
}
