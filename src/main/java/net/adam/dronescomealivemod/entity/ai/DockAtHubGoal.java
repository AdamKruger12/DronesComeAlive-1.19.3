package net.adam.dronescomealivemod.entity.ai;

import net.adam.dronescomealivemod.block.custom.DroneHubBlock;
import net.adam.dronescomealivemod.block.entity.DroneHubBlockEntity;
import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Drones programmed with a work area (Miner/Harvester) fly to the Drone Hub powering that area and land on its pad.
 * Each drone takes a free pad (the hub's own or a connected dock module's); if all are taken, it hovers beside the hub
 * until one is free.
 */
public class DockAtHubGoal extends Goal {
    // The drone model's underside sits a few pixels above its feet, so sink the feet a little to rest on the pad.
    private static final double MODEL_FOOT_OFFSET = 3.0D / 16.0D;
    private static final double APPROACH_HEIGHT = 1.5D;
    private static final double CRUISE_SPEED = 0.35D;
    private static final double DESCENT_SPEED = 0.04D;
    private static final double WAIT_HEIGHT = 2.5D;
    private static final double WAIT_SIDE_OFFSET = 1.8D;
    private static final int SEARCH_INTERVAL_TICKS = 40;
    private static final int STUCK_CHECK_TICKS = 20;
    private static final double STUCK_DISTANCE = 0.1D;
    private static final int PHASE_THROUGH_TICKS = 40;

    private enum Phase { APPROACH, DESCEND, DOCKED, WAITING }

    private final CreateDroneEntity drone;
    @Nullable
    private DroneHubBlockEntity hub;
    private Phase phase = Phase.APPROACH;
    /** The dock (hub or dock module) this drone was given, if any. */
    @Nullable
    private BlockPos dock;
    private int searchCooldown;
    private Vec3 lastProgressPos = Vec3.ZERO;
    private int stuckCheckTicks;
    private int phaseThroughTicks;

    public DockAtHubGoal(CreateDroneEntity drone) {
        this.drone = drone;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean wantsToDock() {
        return this.drone.isActive() && this.drone.getProgram().usesWorkArea() && this.drone.getWorkArea() != null;
    }

    @Override
    public boolean canUse() {
        if (!this.wantsToDock() || --this.searchCooldown > 0) {
            return false;
        }
        this.searchCooldown = SEARCH_INTERVAL_TICKS;
        this.hub = DroneHubBlockEntity.findFor(this.drone.level(), this.drone.getWorkArea(), this.drone.position());
        return this.hub != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.wantsToDock() && this.hub != null && !this.hub.isRemoved() && this.hub.isOnline()
                && this.hub.serves(this.drone.getWorkArea());
    }

    @Override
    public void start() {
        this.phase = Phase.APPROACH;
        this.dock = null;
        this.stuckCheckTicks = 0;
        this.phaseThroughTicks = 0;
    }

    @Override
    public void stop() {
        if (this.hub != null) {
            this.hub.release(this.drone);
        }
        this.hub = null;
        this.dock = null;
        this.drone.setDocked(false);
        this.drone.noPhysics = false;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (this.hub == null) {
            return;
        }
        if (this.dock != null && (!this.hub.isDock(this.dock) || !this.hub.holdsDock(this.drone, this.dock))) {
            // Our dock module was removed, or a drone with cargo needed the pad: take off and find another dock.
            this.dock = null;
            this.phase = Phase.APPROACH;
            this.drone.setDocked(false);
        }
        if (this.phase != Phase.DOCKED && this.phase != Phase.DESCEND) {
            this.dock = this.hub.claimDock(this.drone);
            if (this.dock == null) {
                this.phase = Phase.WAITING;
            } else if (this.phase == Phase.WAITING) {
                this.phase = Phase.APPROACH;
            }
        }
        if (this.dock == null) {
            this.hold();
            return;
        }
        Vec3 pad = DroneHubBlockEntity.padPosition(this.dock).subtract(0.0D, MODEL_FOOT_OFFSET, 0.0D);
        Vec3 above = pad.add(0.0D, APPROACH_HEIGHT, 0.0D);
        switch (this.phase) {
            case WAITING -> this.hold();
            case APPROACH -> {
                this.drone.noPhysics = this.isStuck(above);
                this.drone.flyTowards(above, CRUISE_SPEED);
                this.lookAhead(above);
                if (this.drone.position().distanceTo(above) < 0.25D) {
                    this.phase = Phase.DESCEND;
                }
            }
            case DESCEND -> {
                // Pass through the pad's collision box; the drone is positioned exactly once it touches down.
                this.drone.noPhysics = true;
                Vec3 target = new Vec3(pad.x, Math.max(pad.y, this.drone.getY() - DESCENT_SPEED), pad.z);
                this.drone.steerTowards(target, DESCENT_SPEED + 0.05D, 0.25D, 1.0D);
                this.faceHubFront();
                if (this.drone.getY() - pad.y < 0.03D) {
                    this.phase = Phase.DOCKED;
                    this.drone.setDocked(true);
                    this.drone.serviceAtHub(this.hub);
                    this.drone.playSound(net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, 0.4F, 1.6F);
                }
            }
            case DOCKED -> {
                if (this.drone.tickCount % 20 == 0) {
                    this.drone.serviceAtHub(this.hub);
                }
                this.drone.noPhysics = true;
                this.drone.setPos(pad.x, pad.y, pad.z);
                this.drone.setDeltaMovement(Vec3.ZERO);
                this.faceHubFront();
            }
        }
    }

    /** Hover beside the hub, bobbing gently and watching the dock, until it is free. */
    private void hold() {
        // Still inside the pad's collision box after giving up the dock: pass through it on the way out.
        this.drone.noPhysics = !this.drone.level().noCollision(this.drone, this.drone.getBoundingBox());
        Direction facing = this.hub.getBlockState().getValue(DroneHubBlock.FACING);
        Vec3 side = Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
        double bob = Mth.sin((this.drone.tickCount + this.drone.getId() * 13) * 0.08F) * 0.15D;
        Vec3 spot = this.hub.dockPosition().add(side.scale(WAIT_SIDE_OFFSET)).add(0.0D, WAIT_HEIGHT + bob, 0.0D);
        this.drone.steerTowards(spot, CRUISE_SPEED, 0.15D, 0.4D);
        Vec3 dock = this.hub.dockPosition();
        this.drone.getLookControl().setLookAt(dock.x, dock.y, dock.z, 6.0F, 6.0F);
    }

    private void lookAhead(Vec3 destination) {
        Vec3 eye = this.drone.getEyePosition();
        Vec3 flat = new Vec3(destination.x - eye.x, 0.0D, destination.z - eye.z);
        if (flat.lengthSqr() > 0.25D) {
            this.drone.getLookControl().setLookAt(destination.x, eye.y, destination.z,
                    CreateDroneEntity.TURN_SPEED_DEGREES_PER_TICK, CreateDroneEntity.TURN_SPEED_DEGREES_PER_TICK);
        }
    }

    // Turn slowly to face the same way as the hub's front panel.
    private void faceHubFront() {
        Direction facing = this.hub.getBlockState().getValue(DroneHubBlock.FACING);
        if (this.dock != null) {
            BlockState dockState = this.drone.level().getBlockState(this.dock);
            if (dockState.hasProperty(HorizontalDirectionalBlock.FACING)) {
                facing = dockState.getValue(HorizontalDirectionalBlock.FACING);
            }
        }
        Vec3 eye = this.drone.getEyePosition();
        Vec3 front = eye.add(Vec3.atLowerCornerOf(facing.getNormal()).scale(4.0D));
        this.drone.getLookControl().setLookAt(front.x, eye.y, front.z, 4.0F, 4.0F);
    }

    /**
     * A drone can snag on a block edge (e.g. leaves overhanging the hub) and hang there with nothing steering it free.
     * If it makes no progress towards {@code destination} for a second, let it pass through blocks for a moment.
     */
    private boolean isStuck(Vec3 destination) {
        if (++this.stuckCheckTicks >= STUCK_CHECK_TICKS) {
            this.stuckCheckTicks = 0;
            Vec3 now = this.drone.position();
            if (now.distanceTo(destination) > 0.3D && now.distanceTo(this.lastProgressPos) < STUCK_DISTANCE) {
                this.phaseThroughTicks = PHASE_THROUGH_TICKS;
            }
            this.lastProgressPos = now;
        }
        if (this.phaseThroughTicks > 0) {
            this.phaseThroughTicks--;
            return true;
        }
        return false;
    }
}
