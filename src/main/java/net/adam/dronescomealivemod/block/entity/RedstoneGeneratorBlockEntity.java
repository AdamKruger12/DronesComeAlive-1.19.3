package net.adam.dronescomealivemod.block.entity;

import net.adam.dronescomealivemod.block.custom.RedstoneGeneratorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RedstoneGeneratorBlockEntity extends BlockEntity {
    public static final int ENERGY_PER_TICK = 10;
    public static final int COAL_BURN_TICKS = 1600;
    public static final int DATA_COUNT = 6;
    private static final int PISTON_CYCLE_TICKS = 40;

    private final SimpleContainer fuel = new SimpleContainer(1) {
        @Override
        public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
            return stack.is(Items.COAL);
        }
    };
    private int burnTicks;
    private int generationRate;
    private int pistonTick;
    private float pistonLift;
    private float previousPistonLift;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> getStoredEnergy() & 0xFFFF;
                case 1 -> getStoredEnergy() >>> 16;
                case 2 -> getCapacity() & 0xFFFF;
                case 3 -> getCapacity() >>> 16;
                case 4 -> generationRate;
                case 5 -> burnTicks;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public RedstoneGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.REDSTONE_GENERATOR.get(), pos, state);
        this.fuel.addListener(container -> this.setChanged());
    }

    public SimpleContainer getFuel() {
        return this.fuel;
    }

    public ContainerData getData() {
        return this.data;
    }

    public float getPistonLift(float partialTick) {
        return Mth.lerp(partialTick, this.previousPistonLift, this.pistonLift);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, RedstoneGeneratorBlockEntity generator) {
        generator.previousPistonLift = generator.pistonLift;
        if (!state.getValue(RedstoneGeneratorBlock.ACTIVE)) {
            return;
        }
        generator.pistonTick = (generator.pistonTick + 1) % PISTON_CYCLE_TICKS;
        generator.pistonLift = pistonLiftAt(generator.pistonTick);
        if (level.isClientSide) {
            if (generator.pistonTick % (PISTON_CYCLE_TICKS / 2) == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 0.22F,
                        generator.pistonTick == 0 ? 0.8F : 1.1F, false);
            }
            if (level.random.nextInt(50) == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.3F, 0.9F, false);
            }
        }
    }

    private static float pistonLiftAt(int tick) {
        return (1.0F - Mth.cos(tick * Mth.TWO_PI / PISTON_CYCLE_TICKS)) / 16.0F;
    }

    private void readPistonPosition(CompoundTag tag) {
        this.pistonTick = Math.floorMod(tag.getInt("PistonTick"), PISTON_CYCLE_TICKS);
        this.pistonLift = pistonLiftAt(this.pistonTick);
        this.previousPistonLift = this.pistonLift;
    }

    @Override
    public @NotNull CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("PistonTick", this.pistonTick);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        this.readPistonPosition(tag);
    }

    @Override
    public @NotNull ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        CompoundTag tag = packet.getTag();
        if (tag != null) {
            this.readPistonPosition(tag);
        }
    }

    List<RedstoneBatteryBlockEntity> batteries() {
        List<RedstoneBatteryBlockEntity> result = new ArrayList<>(3);
        if (this.level == null) {
            return result;
        }
        Direction facing = this.getBlockState().getValue(RedstoneGeneratorBlock.FACING);
        for (Direction side : new Direction[]{facing.getOpposite(), facing.getClockWise(), facing.getCounterClockWise()}) {
            BlockPos pos = this.worldPosition.relative(side);
            if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof RedstoneBatteryBlockEntity battery) {
                result.add(battery);
            }
        }
        return result;
    }

    private List<CopperWireNetwork.Route> wireRoutes() {
        if (this.level == null) {
            return List.of();
        }
        Direction facing = this.getBlockState().getValue(RedstoneGeneratorBlock.FACING);
        return CopperWireNetwork.findBatteries(this.level, this.worldPosition.relative(facing));
    }

    private List<RedstoneBatteryBlockEntity> connectedBatteries() {
        List<RedstoneBatteryBlockEntity> result = this.batteries();
        Set<BlockPos> seen = new HashSet<>();
        result.forEach(battery -> seen.add(battery.getBlockPos()));
        for (CopperWireNetwork.Route route : this.wireRoutes()) {
            if (seen.add(route.battery().getBlockPos())) {
                result.add(route.battery());
            }
        }
        return result;
    }

    public int getStoredEnergy() {
        return this.connectedBatteries().stream().mapToInt(RedstoneBatteryBlockEntity::getEnergyStored).sum();
    }

    public int getCapacity() {
        return this.connectedBatteries().size() * RedstoneBatteryBlockEntity.CAPACITY;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RedstoneGeneratorBlockEntity generator) {
        List<RedstoneBatteryBlockEntity> batteries = generator.batteries();
        List<CopperWireNetwork.Route> routes = generator.wireRoutes();
        Direction facing = state.getValue(RedstoneGeneratorBlock.FACING);
        List<CopperWireNetwork.ConsumerRoute> consumers =
                CopperWireNetwork.findConsumers(level, pos.relative(facing));
        Set<BlockPos> directPositions = new HashSet<>();
        batteries.forEach(battery -> directPositions.add(battery.getBlockPos()));
        int room = batteries.stream().mapToInt(battery -> battery.receiveEnergy(ENERGY_PER_TICK, true)).sum()
                + routes.stream().filter(route -> !directPositions.contains(route.battery().getBlockPos()))
                .mapToInt(route -> route.battery().receiveEnergy(ENERGY_PER_TICK, true)).sum()
                + consumers.stream().mapToInt(route -> route.consumer().receiveEnergy(ENERGY_PER_TICK, true)).sum();
        int produced = 0;
        if (room > 0) {
            if (generator.burnTicks == 0 && generator.fuel.getItem(0).is(Items.COAL)) {
                generator.fuel.removeItem(0, 1);
                generator.burnTicks = COAL_BURN_TICKS;
            }
            if (generator.burnTicks > 0) {
                int remaining = ENERGY_PER_TICK;
                for (CopperWireNetwork.ConsumerRoute route : consumers) {
                    if (remaining == 0) {
                        break;
                    }
                    remaining -= CopperWireNetwork.transfer(level, route, remaining);
                }
                for (RedstoneBatteryBlockEntity battery : batteries) {
                    remaining -= battery.receiveEnergy(remaining, false);
                    if (remaining == 0) {
                        break;
                    }
                }
                for (CopperWireNetwork.Route route : routes) {
                    if (remaining == 0) {
                        break;
                    }
                    if (!directPositions.contains(route.battery().getBlockPos())) {
                        remaining -= CopperWireNetwork.transfer(level, route, remaining);
                    }
                }
                produced = ENERGY_PER_TICK - remaining;
                generator.burnTicks--;
                generator.setChanged();
            }
        }
        generator.generationRate = produced;
        boolean active = produced > 0;
        if (active) {
            generator.pistonTick = (generator.pistonTick + 1) % PISTON_CYCLE_TICKS;
        }
        if (state.getValue(RedstoneGeneratorBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(RedstoneGeneratorBlock.ACTIVE, active), Block.UPDATE_ALL);
        }
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        this.fuel.setItem(0, ItemStack.of(tag.getCompound("Fuel")));
        this.burnTicks = Mth.clamp(tag.getInt("BurnTicks"), 0, COAL_BURN_TICKS);
        this.generationRate = 0;
        this.readPistonPosition(tag);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Fuel", this.fuel.getItem(0).save(new CompoundTag()));
        tag.putInt("BurnTicks", this.burnTicks);
        tag.putInt("PistonTick", this.pistonTick);
    }
}
