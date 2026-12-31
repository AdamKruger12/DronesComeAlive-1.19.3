package net.adam.dronescomealivemod.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A landmark that may be part of a linked area. Every landmark in the area stores the area and the positions of the
 * other landmarks; the one that was clicked to link them also draws the red outline.
 */
public class LandmarkBlockEntity extends BlockEntity {
    @Nullable
    private BlockPos areaMin;
    @Nullable
    private BlockPos areaMax;
    private List<BlockPos> linked = List.of();
    private boolean drawsArea;
    /** The Drone Hub powering this landmark's area, if any. A powered area is drawn as a blue hologram. */
    @Nullable
    private BlockPos hubPos;

    public LandmarkBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LANDMARK.get(), pos, state);
    }

    public boolean isLinked() {
        return this.areaMin != null && this.areaMax != null;
    }

    /** Positions of all landmarks in this landmark's area, including itself. */
    public List<BlockPos> getLinked() {
        return this.linked;
    }

    public boolean isPowered() {
        return this.hubPos != null;
    }

    @Nullable
    public BlockPos getHub() {
        return this.hubPos;
    }

    public void setHub(@Nullable BlockPos hub) {
        if (!java.util.Objects.equals(hub, this.hubPos)) {
            this.hubPos = hub;
            this.changed();
        }
    }

    public boolean drawsArea() {
        return this.drawsArea;
    }

    /** The landmark positions at the minimum and maximum corners of the area (both inclusive). */
    @Nullable
    public BlockPos getAreaMin() {
        return this.areaMin;
    }

    @Nullable
    public BlockPos getAreaMax() {
        return this.areaMax;
    }

    /** The block volume enclosed by the area's landmarks, for drones to work in. */
    @Nullable
    public AABB getAreaBounds() {
        return this.isLinked() ? new AABB(this.areaMin, this.areaMax.offset(1, 1, 1)) : null;
    }

    public void link(BlockPos min, BlockPos max, List<BlockPos> linked, boolean drawsArea) {
        this.areaMin = min;
        this.areaMax = max;
        this.linked = List.copyOf(linked);
        this.drawsArea = drawsArea;
        this.hubPos = null;
        this.changed();
    }

    public void unlink() {
        this.areaMin = null;
        this.areaMax = null;
        this.linked = List.of();
        this.drawsArea = false;
        this.hubPos = null;
        this.changed();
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
        this.areaMin = tag.contains("AreaMin") ? BlockPos.of(tag.getLong("AreaMin")) : null;
        this.areaMax = tag.contains("AreaMax") ? BlockPos.of(tag.getLong("AreaMax")) : null;
        this.linked = new ArrayList<>(Arrays.stream(tag.getLongArray("Linked")).mapToObj(BlockPos::of).toList());
        this.drawsArea = tag.getBoolean("DrawsArea");
        this.hubPos = tag.contains("Hub") ? BlockPos.of(tag.getLong("Hub")) : null;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        if (this.isLinked()) {
            tag.putLong("AreaMin", this.areaMin.asLong());
            tag.putLong("AreaMax", this.areaMax.asLong());
        }
        // Always written so the update packet is never empty and clients also hear about unlinking.
        tag.putLongArray("Linked", this.linked.stream().mapToLong(BlockPos::asLong).toArray());
        tag.putBoolean("DrawsArea", this.drawsArea);
        if (this.hubPos != null) {
            tag.putLong("Hub", this.hubPos.asLong());
        }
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
    public AABB getRenderBoundingBox() {
        // The outline can stretch far beyond this block, so keep rendering while any part of it is on screen.
        if (this.drawsArea && this.isLinked()) {
            return new AABB(this.areaMin, this.areaMax.offset(1, 1, 1));
        }
        return super.getRenderBoundingBox();
    }
}
