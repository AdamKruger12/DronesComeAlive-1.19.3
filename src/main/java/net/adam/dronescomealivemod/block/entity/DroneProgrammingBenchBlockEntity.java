package net.adam.dronescomealivemod.block.entity;

import net.adam.dronescomealivemod.entity.DroneProgram;
import net.adam.dronescomealivemod.item.SurveyTabletItem;
import net.adam.dronescomealivemod.item.SurveyTabletItem.SurveyArea;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * Holds the drone docked in a Drone Programming Bench and the Survey Tablet in its slot; synced to clients so the
 * renderer can show both.
 */
public class DroneProgrammingBenchBlockEntity extends BlockEntity {
    private ItemStack drone = ItemStack.EMPTY;
    private final SimpleContainer tablet = new SimpleContainer(1) {
        @Override
        public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
            return stack.getItem() instanceof SurveyTabletItem;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    };
    private boolean loading;

    // Client-only game times used by the renderer to animate docking and the post-programming rotor spin.
    private long dockedAt = Long.MIN_VALUE;
    private long programmedAt = Long.MIN_VALUE;

    public DroneProgrammingBenchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRONE_PROGRAMMING_BENCH.get(), pos, state);
        this.tablet.addListener(container -> {
            if (!this.loading) {
                this.changed();
            }
        });
    }

    public SimpleContainer getTabletContainer() {
        return this.tablet;
    }

    public ItemStack getTablet() {
        return this.tablet.getItem(0);
    }

    public boolean hasDrone() {
        return !this.drone.isEmpty();
    }

    public ItemStack getDrone() {
        return this.drone;
    }

    public void insertDrone(ItemStack stack) {
        this.drone = stack.copyWithCount(1);
        this.changed();
    }

    public ItemStack takeDrone() {
        ItemStack taken = this.drone;
        this.drone = ItemStack.EMPTY;
        this.changed();
        return taken;
    }

    /**
     * Server side: writes the program onto the docked drone. Area programs also copy the tablet's scanned area onto the
     * drone and can't be installed without one. Returns whether the drone was programmed.
     */
    public boolean program(DroneProgram program) {
        if (!this.hasDrone() || !(this.level instanceof ServerLevel serverLevel)) {
            return false;
        }
        SurveyArea area = null;
        if (program.usesWorkArea()) {
            area = SurveyTabletItem.getArea(this.getTablet());
            if (area == null) {
                return false;
            }
        }
        program.writeTo(this.drone);
        DroneProgram.writeWorkArea(this.drone, area);
        this.changed();
        BlockPos pos = this.getBlockPos();
        serverLevel.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.7F, 1.5F);
        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5D, pos.getY() + 0.95D, pos.getZ() + 0.5D,
                20, 0.3D, 0.1D, 0.3D, 0.05D);
        return true;
    }

    public long getDockedAt() {
        return this.dockedAt;
    }

    public long getProgrammedAt() {
        return this.programmedAt;
    }

    private void changed() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        this.drone = ItemStack.of(tag.getCompound("Drone"));
        this.loading = true;
        this.tablet.setItem(0, ItemStack.of(tag.getCompound("Tablet")));
        this.loading = false;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        // Always written (an empty stack saves as air) so clients also learn when the drone has been removed.
        tag.put("Drone", this.drone.save(new CompoundTag()));
        tag.put("Tablet", this.getTablet().save(new CompoundTag()));
    }

    @Override
    public @NotNull CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        boolean hadDrone = this.hasDrone();
        DroneProgram previousProgram = DroneProgram.fromStack(this.drone);
        super.onDataPacket(connection, packet);
        if (this.level == null) {
            return;
        }
        long now = this.level.getGameTime();
        if (!hadDrone && this.hasDrone()) {
            this.dockedAt = now;
        } else if (hadDrone && this.hasDrone() && previousProgram != DroneProgram.fromStack(this.drone)) {
            this.programmedAt = now;
        }
    }
}
