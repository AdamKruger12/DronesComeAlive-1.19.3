package net.adam.dronescomealivemod.entity.ai;

import net.adam.dronescomealivemod.block.entity.DroneHubBlockEntity;
import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.adam.dronescomealivemod.entity.DroneProgram;
import net.adam.dronescomealivemod.mine.MineField;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

/**
 * Miner drones clear their hub's area one layer at a time down to bedrock, preserving the columns below the marker lines.
 * Creative drones carry everything they mine, so a drone keeps digging until the whole area is done, then climbs out of the pit
 * and lets {@link DockAtHubGoal} take it home, where it unloads into the hub.
 * <p>
 * Outside the pit drones fly at a safe height over its wall and then drop straight down into it; inside the pit, which
 * is open above the layer being dug, they fly straight to their next block.
 */
public class MineGoal extends Goal {
    private static final double CRUISE_SPEED = 0.45D;
    private static final double WORK_SPEED = 0.08D;
    // Height of the drone's feet above the block being mined.
    private static final double HOVER = 1.05D;
    // How far inside the pit's edge the drone's centre must be to count as over the pit.
    private static final double PIT_MARGIN = 0.2D;
    // A travelling drone that moves less than this in STUCK_CHECK_TICKS phases through whatever holds it for a moment.
    private static final double STUCK_DISTANCE = 0.1D;
    private static final int STUCK_CHECK_TICKS = 20;
    private static final int PHASE_THROUGH_TICKS = 40;
    private static final int CHECK_INTERVAL_TICKS = 10;
    private static final int TAKEOFF_TICKS = 15;
    // Breaks blocks like a netherite pickaxe would, so ores drop their ore items.
    private static final ItemStack TOOL = new ItemStack(Items.NETHERITE_PICKAXE);

    private enum Phase { TAKEOFF, TRAVEL, WORK }

    private final CreateDroneEntity drone;
    @Nullable
    private DroneHubBlockEntity hub;
    @Nullable
    private BlockPos target;
    private Phase phase = Phase.TRAVEL;
    private int phaseTicks;
    private int checkCooldown;
    private boolean finished;
    private Vec3 lastProgressPos = Vec3.ZERO;
    private int phaseThroughTicks;

    public MineGoal(CreateDroneEntity drone) {
        this.drone = drone;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean isMiner() {
        return this.drone.isActive() && this.drone.getProgram() == DroneProgram.MINER && this.drone.getWorkArea() != null;
    }

    @Override
    public boolean canUse() {
        if (!this.isMiner() || --this.checkCooldown > 0) {
            return false;
        }
        this.checkCooldown = CHECK_INTERVAL_TICKS;
        this.hub = DroneHubBlockEntity.findFor(this.drone.level(), this.drone.getWorkArea(), this.drone.position());
        if (this.hub == null || this.hub.isRecalling()) {
            return false;
        }
        this.target = this.pickTarget();
        return this.target != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.isMiner() && !this.finished && this.hub != null && !this.hub.isRemoved() && this.hub.isOnline()
                && !this.hub.isRecalling();
    }

    @Override
    public void start() {
        this.finished = false;
        // Leaving a dock: rise straight up out of the pad before flying off.
        boolean boxedIn = !this.drone.level().noCollision(this.drone, this.drone.getBoundingBox());
        this.setPhase(boxedIn ? Phase.TAKEOFF : Phase.TRAVEL);
    }

    @Override
    public void stop() {
        if (this.hub != null) {
            this.hub.releaseTasks(this.drone);
        }
        this.target = null;
        this.hub = null;
        this.drone.noPhysics = false;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private void setPhase(Phase phase) {
        this.phase = phase;
        this.phaseTicks = 0;
        this.lastProgressPos = this.drone.position();
    }

    @Override
    public void tick() {
        if (this.hub == null) {
            return;
        }
        this.phaseTicks++;
        if (this.phase == Phase.TAKEOFF) {
            this.drone.noPhysics = true;
            this.drone.steerTowards(this.drone.position().add(0.0D, 1.0D, 0.0D), 0.12D, 0.3D, 1.0D);
            if (this.phaseTicks >= TAKEOFF_TICKS) {
                this.drone.noPhysics = false;
                this.setPhase(Phase.TRAVEL);
            }
            return;
        }
        double safeHeight = this.hub.getMineSafeHeight();
        boolean inPit = this.isOverPit() && this.drone.getY() < safeHeight;
        // The pit is open above the layer being dug, but bedrock bumps and the odd leftover can still be in the way.
        this.drone.noPhysics = inPit || this.isStuck();
        if (this.target != null && (!this.hub.isOnline()
                || !MineField.isMinable(this.drone.level(), this.target, this.hub.getAreaMin(), this.hub.getAreaMax(),
                        this.hub.getMineMarkerY()))) {
            this.nextTarget(); // Someone else (or a falling block, or flowing water) got there first.
        }
        if (this.target == null) {
            this.waitOrLeave(inPit, safeHeight);
            return;
        }
        Vec3 hover = Vec3.atBottomCenterOf(this.target).add(0.0D, HOVER, 0.0D);
        if (this.phase == Phase.TRAVEL) {
            this.drone.flyTowards(this.waypoint(hover, safeHeight), CRUISE_SPEED);
            this.lookAt(new Vec3(hover.x, this.drone.getEyeY(), hover.z));
            if (this.drone.position().distanceTo(hover) < 0.35D) {
                this.setPhase(Phase.WORK);
            }
            return;
        }
        // WORK: hold position over the block, look down at it, and chip away at it.
        this.drone.steerTowards(hover, WORK_SPEED, 0.3D, 0.5D);
        this.lookAt(Vec3.atCenterOf(this.target));
        this.workEffects(this.target);
        if (this.phaseTicks >= this.workDuration(this.target)) {
            this.mine(this.target);
            this.hub.invalidateMinePlan();
            this.nextTarget();
            this.setPhase(Phase.TRAVEL);
        }
    }

    // Creative drones may pass through blocks: if something (say, leaves over the hub) holds the drone up, phase through.
    private boolean isStuck() {
        if (this.phaseTicks % STUCK_CHECK_TICKS == 0) {
            Vec3 now = this.drone.position();
            boolean moving = this.phase == Phase.TRAVEL || this.target == null;
            if (moving && now.distanceTo(this.lastProgressPos) < STUCK_DISTANCE) {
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

    /**
     * Where to fly next on the way to {@code hover}. Over the pit the drone flies straight there; outside it, it first
     * climbs to the safe height, crosses over the wall, and only then drops into the pit.
     */
    private Vec3 waypoint(Vec3 hover, double safeHeight) {
        if (this.isOverPit()) {
            return hover;
        }
        if (this.drone.getY() < safeHeight - 0.3D) {
            return new Vec3(this.drone.getX(), safeHeight, this.drone.getZ());
        }
        return new Vec3(hover.x, safeHeight, hover.z);
    }

    /**
     * No free block right now. While other drones finish off the layer the drone waits where it is; once the whole
     * area is mined it climbs out of the pit and the goal ends, so the drone flies home.
     */
    private void waitOrLeave(boolean inPit, double safeHeight) {
        if (--this.checkCooldown <= 0) {
            this.checkCooldown = CHECK_INTERVAL_TICKS;
            this.target = this.pickTarget();
            if (this.target != null) {
                this.setPhase(Phase.TRAVEL);
                return;
            }
        }
        if (!this.hub.getMineTargets().isEmpty()) {
            this.drone.steerTowards(this.drone.position(), WORK_SPEED, 0.2D, 0.5D);
        } else if (inPit) {
            this.drone.flyTowards(new Vec3(this.drone.getX(), safeHeight + 0.5D, this.drone.getZ()), CRUISE_SPEED);
        } else {
            this.finished = true;
        }
    }

    private void nextTarget() {
        this.hub.releaseTasks(this.drone);
        this.target = this.pickTarget();
    }

    /** The nearest free block in the layer being dug, preferring ones away from other drones. */
    @Nullable
    private BlockPos pickTarget() {
        List<BlockPos> targets = this.hub.getMineTargets();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos candidate : targets) {
            double distance = Vec3.atCenterOf(candidate).distanceToSqr(this.drone.position());
            if (this.hub.isNextToOtherClaim(candidate, this.drone)) {
                distance += 10_000.0D; // Rather spread out than work elbow to elbow, unless nothing else is left.
            }
            if (distance < bestDistance && this.hub.isTaskFree(candidate, this.drone)) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best != null && this.hub.claimTask(best, this.drone) ? best : null;
    }

    /** Whether the drone is above the area (the pit), clear of the ground around it. */
    private boolean isOverPit() {
        BlockPos min = this.hub.getAreaMin();
        BlockPos max = this.hub.getAreaMax();
        if (min == null || max == null) {
            return false;
        }
        return this.drone.getX() >= min.getX() + PIT_MARGIN && this.drone.getX() <= max.getX() + 1 - PIT_MARGIN
                && this.drone.getZ() >= min.getZ() + PIT_MARGIN && this.drone.getZ() <= max.getZ() + 1 - PIT_MARGIN;
    }

    private void lookAt(Vec3 point) {
        this.drone.getLookControl().setLookAt(point.x, point.y, point.z,
                CreateDroneEntity.TURN_SPEED_DEGREES_PER_TICK, CreateDroneEntity.TURN_SPEED_DEGREES_PER_TICK);
    }

    // Creative drones dig fast: a few ticks for soft blocks, a second at most for the hardest ones.
    private int workDuration(BlockPos pos) {
        float hardness = this.drone.level().getBlockState(pos).getDestroySpeed(this.drone.level(), pos);
        return 4 + Math.min(16, Math.round(hardness * 3.0F));
    }

    private void workEffects(BlockPos pos) {
        if (this.phaseTicks % 4 == 0 && this.drone.level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pos)),
                    pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 4, 0.25D, 0.05D, 0.25D, 0.05D);
        }
    }

    private void mine(BlockPos pos) {
        if (!(this.drone.level() instanceof ServerLevel level)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof LiquidBlock) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL); // Creative drones simply vaporise it.
            return;
        }
        List<ItemStack> drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos), this.drone, TOOL);
        level.destroyBlock(pos, false, this.drone);
        drops.forEach(this.drone::addCargo);
    }
}
