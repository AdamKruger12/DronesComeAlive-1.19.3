package net.adam.dronescomealivemod.entity.ai;

import net.adam.dronescomealivemod.block.entity.DroneHubBlockEntity;
import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.adam.dronescomealivemod.entity.DroneProgram;
import net.adam.dronescomealivemod.farm.FarmField;
import net.adam.dronescomealivemod.farm.FarmField.Task;
import net.adam.dronescomealivemod.farm.FarmField.TaskType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

/**
 * Harvester drones farm the area of the hub they belong to. In order of priority they plow tillable ground, water dry
 * farmland, plant seeds and harvest ripe crops. Jobs are claimed through the hub so several drones never work the same
 * block, and they keep a little distance from each other while flying.
 * <p>
 * A drone does one kind of job per trip. Planting and harvesting trips end back at the dock, where the drone stores
 * everything it carries before starting a different job. The goal steps aside (letting {@link DockAtHubGoal} take the
 * drone home) when the drone must load seeds, unload, or has nothing to do.
 */
public class FarmGoal extends Goal {
    private static final double CRUISE_SPEED = 0.45D;
    private static final double WORK_SPEED = 0.08D;
    // Height of the drone's feet above the ground block's position while plowing, watering and planting.
    private static final double GROUND_HOVER = 1.8D;
    // Height of the drone's feet above the crop block's position while harvesting.
    private static final double CROP_HOVER = 0.9D;
    // A drone this close ahead of us (horizontally) is flown over.
    private static final double AVOID_DISTANCE = 2.0D;
    // How far above the other drone we climb to pass it.
    private static final double CLIMB_HEIGHT = 1.6D;
    // Travelling drones that move less than this in STUCK_CHECK_TICKS climb for a while to get unstuck.
    private static final double STUCK_DISTANCE = 0.3D;
    private static final int STUCK_CHECK_TICKS = 20;
    private static final int UNSTICK_TICKS = 30;
    private static final int CHECK_INTERVAL_TICKS = 10;
    private static final int TAKEOFF_TICKS = 15;

    private enum Phase { TAKEOFF, TRAVEL, WORK }

    private final CreateDroneEntity drone;
    @Nullable
    private DroneHubBlockEntity hub;
    @Nullable
    private Task task;
    private Phase phase = Phase.TRAVEL;
    private int phaseTicks;
    private int checkCooldown;
    private Vec3 lastProgressPos = Vec3.ZERO;
    private int unstickTicks;

    public FarmGoal(CreateDroneEntity drone) {
        this.drone = drone;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean isFarmer() {
        return this.drone.isActive() && this.drone.getProgram() == DroneProgram.HARVESTER && this.drone.getWorkArea() != null;
    }

    @Override
    public boolean canUse() {
        if (!this.isFarmer() || --this.checkCooldown > 0) {
            return false;
        }
        this.checkCooldown = CHECK_INTERVAL_TICKS;
        this.hub = DroneHubBlockEntity.findFor(this.drone.level(), this.drone.getWorkArea(), this.drone.position());
        if (this.hub == null || this.hub.isRecalling()) {
            return false;
        }
        this.task = this.pickTask();
        return this.task != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.isFarmer() && this.task != null && this.hub != null && !this.hub.isRemoved() && this.hub.isOnline()
                && !this.hub.isRecalling();
    }

    @Override
    public void start() {
        // Leaving a dock: rise straight up out of the pad before flying off.
        boolean boxedIn = !this.drone.level().noCollision(this.drone, this.drone.getBoundingBox());
        this.setPhase(boxedIn ? Phase.TAKEOFF : Phase.TRAVEL);
    }

    @Override
    public void stop() {
        if (this.hub != null) {
            this.hub.releaseTasks(this.drone);
        }
        this.task = null;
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
        this.unstickTicks = 0;
    }

    @Override
    public void tick() {
        if (this.task == null || this.hub == null) {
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
        if (!FarmField.isStillNeeded(this.drone.level(), this.task)) {
            this.nextTask(); // Someone else (or nature) already did it.
            return;
        }
        Vec3 hover = this.hoverPoint(this.task);
        Vec3 target = Vec3.atCenterOf(this.task.pos());
        if (this.phase == Phase.TRAVEL) {
            this.drone.flyTowards(hover.add(0.0D, this.climbOffset(hover), 0.0D), CRUISE_SPEED);
            this.lookAt(new Vec3(hover.x, this.drone.getEyeY(), hover.z));
            if (this.drone.position().distanceTo(hover) < 0.35D) {
                this.setPhase(Phase.WORK);
                if (this.task.type() == TaskType.PLANT) {
                    this.drone.showCargo(FarmField::isSeed);
                }
            }
            return;
        }
        // WORK: hold position over the block, look down at it, and show what's happening.
        this.drone.steerTowards(hover, WORK_SPEED, 0.3D, 0.5D);
        this.lookAt(target);
        this.workEffects(this.task);
        if (this.phaseTicks >= workDuration(this.task.type())) {
            this.perform(this.task);
            this.hub.invalidateFarmPlan();
            this.nextTask();
        }
    }

    private void nextTask() {
        this.hub.releaseTasks(this.drone);
        this.task = this.pickTask();
        if (this.phase != Phase.TAKEOFF) {
            this.setPhase(Phase.TRAVEL);
        }
    }

    /**
     * The next job for the drone. A drone does one kind of job at a time: once it carries something (seeds for planting,
     * or a harvest) it only keeps doing that job, and when none is left it returns null so it flies home, docks and
     * stores everything before starting anything else. An empty drone takes the nearest free job of the most important
     * kind; for planting it first loads seeds at the dock.
     */
    @Nullable
    private Task pickTask() {
        FarmField.Plan plan = this.hub.getFarmPlan();
        if (this.drone.hasCargo(stack -> true)) {
            TaskType trip = this.drone.getFarmTrip();
            if (trip == TaskType.PLANT) {
                return this.claimNearest(plan.plant());
            }
            if (trip == TaskType.HARVEST) {
                return this.claimNearest(plan.harvest());
            }
            return null;
        }
        for (List<Task> tasks : plan.byPriority()) {
            if (tasks == plan.plant()) {
                if (!this.hasFreeTask(tasks) || !this.hub.hasSeeds()) {
                    continue;
                }
                if (!this.drone.isDocked() || !this.drone.loadSeeds(this.hub)) {
                    return null; // Fly home and load seeds first.
                }
                return this.claimNearest(tasks);
            }
            Task best = this.claimNearest(tasks);
            if (best != null) {
                this.drone.setFarmTrip(best.type());
                return best;
            }
        }
        this.drone.setFarmTrip(null);
        return null;
    }

    private boolean hasFreeTask(List<Task> tasks) {
        return tasks.stream().anyMatch(task -> this.hub.isTaskFree(task.pos(), this.drone)
                && FarmField.isStillNeeded(this.drone.level(), task));
    }

    /** Claims the nearest free job in the list, preferring ones away from other drones. */
    @Nullable
    private Task claimNearest(List<Task> tasks) {
        Task best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Task candidate : tasks) {
            double distance = Vec3.atCenterOf(candidate.pos()).distanceToSqr(this.drone.position());
            if (this.hub.isNextToOtherClaim(candidate.pos(), this.drone)) {
                distance += 10_000.0D; // Rather spread out than work elbow to elbow, unless nothing else is left.
            }
            if (distance < bestDistance && this.hub.isTaskFree(candidate.pos(), this.drone)
                    && FarmField.isStillNeeded(this.drone.level(), candidate)
                    && (candidate.type() != TaskType.PLANT || this.hasSeedFor(candidate.pos()))) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best != null && this.hub.claimTask(best.pos(), this.drone) ? best : null;
    }

    private boolean hasSeedFor(BlockPos farmland) {
        return this.drone.hasCargo(stack -> FarmField.plantFor(this.drone.level(), stack, farmland.above()) != null);
    }

    private Vec3 hoverPoint(Task task) {
        BlockPos pos = task.pos();
        double height = task.type() == TaskType.HARVEST ? CROP_HOVER : GROUND_HOVER;
        return new Vec3(pos.getX() + 0.5D, pos.getY() + height, pos.getZ() + 0.5D);
    }

    /**
     * How far above its hover point the drone should fly right now. It climbs over another drone that sits between it
     * and its destination, and climbs for a moment if it stops making progress (e.g. wedged against another drone),
     * then drops back down once the way is clear.
     */
    private double climbOffset(Vec3 hover) {
        if (this.phaseTicks % STUCK_CHECK_TICKS == 0) {
            Vec3 now = this.drone.position();
            if (now.distanceTo(this.lastProgressPos) < STUCK_DISTANCE && now.distanceTo(hover) > 0.5D) {
                this.unstickTicks = UNSTICK_TICKS;
            }
            this.lastProgressPos = now;
        }
        if (this.unstickTicks > 0) {
            this.unstickTicks--;
            return CLIMB_HEIGHT + 1.0D;
        }
        Vec3 toHover = new Vec3(hover.x - this.drone.getX(), 0.0D, hover.z - this.drone.getZ());
        double remaining = toHover.length();
        if (remaining < 1.0D) {
            return 0.0D; // Over the spot: settle down onto it.
        }
        Vec3 heading = toHover.scale(1.0D / remaining);
        double climb = 0.0D;
        for (CreateDroneEntity other : this.drone.level().getEntitiesOfClass(CreateDroneEntity.class,
                this.drone.getBoundingBox().inflate(AVOID_DISTANCE, CLIMB_HEIGHT + 1.0D, AVOID_DISTANCE),
                // Only one of two drones in each other's way yields, otherwise they'd both keep climbing.
                other -> other != this.drone && other.isActive() && other.getId() < this.drone.getId())) {
            Vec3 toOther = new Vec3(other.getX() - this.drone.getX(), 0.0D, other.getZ() - this.drone.getZ());
            double along = toOther.dot(heading);
            double sideways = toOther.subtract(heading.scale(along)).length();
            // In our way: ahead of us, before our spot, and close to our line of flight.
            if (along > -0.3D && along < remaining + 0.5D && sideways < 1.1D) {
                climb = Math.max(climb, other.getY() + CLIMB_HEIGHT - hover.y);
            }
        }
        return Math.max(0.0D, climb);
    }

    private void lookAt(Vec3 point) {
        this.drone.getLookControl().setLookAt(point.x, point.y, point.z,
                CreateDroneEntity.TURN_SPEED_DEGREES_PER_TICK, CreateDroneEntity.TURN_SPEED_DEGREES_PER_TICK);
    }

    private static int workDuration(TaskType type) {
        return switch (type) {
            case PLOW -> 20;
            case WATER -> 25;
            case PLANT -> 10;
            case HARVEST -> 15;
        };
    }

    private void workEffects(Task task) {
        if (!(this.drone.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = task.pos();
        switch (task.type()) {
            case PLOW -> {
                if (this.phaseTicks % 4 == 0) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pos)),
                            pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 6, 0.25D, 0.05D, 0.25D, 0.1D);
                }
            }
            case WATER -> {
                // A gentle sprinkle falling from the drone onto the farmland.
                level.sendParticles(ParticleTypes.FALLING_WATER, this.drone.getX(), this.drone.getY(), this.drone.getZ(),
                        3, 0.2D, 0.0D, 0.2D, 0.0D);
                if (this.phaseTicks % 8 == 0) {
                    level.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                            6, 0.3D, 0.0D, 0.3D, 0.0D);
                }
            }
            case HARVEST -> {
                if (this.phaseTicks % 5 == 0) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pos)),
                            pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 4, 0.2D, 0.2D, 0.2D, 0.05D);
                }
            }
            case PLANT -> {
            }
        }
    }

    private void perform(Task task) {
        if (!(this.drone.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = task.pos();
        switch (task.type()) {
            case PLOW -> {
                BlockPos above = pos.above();
                if (!level.getBlockState(above).isAir()) {
                    level.destroyBlock(above, false, this.drone);
                }
                level.setBlock(pos, Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.HOE_TILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            case WATER -> {
                BlockState farmland = level.getBlockState(pos);
                level.setBlock(pos, farmland.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.4F, 1.4F);
            }
            case PLANT -> {
                BlockPos cropPos = pos.above();
                ItemStack seed = this.drone.takeOneCargo(stack -> FarmField.plantFor(level, stack, cropPos) != null);
                BlockState crop = FarmField.plantFor(level, seed, cropPos);
                if (crop != null) {
                    level.setBlock(cropPos, crop, Block.UPDATE_ALL);
                    level.playSound(null, cropPos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, cropPos.getX() + 0.5D, cropPos.getY() + 0.3D,
                            cropPos.getZ() + 0.5D, 4, 0.2D, 0.1D, 0.2D, 0.0D);
                }
            }
            case HARVEST -> {
                BlockState crop = level.getBlockState(pos);
                List<ItemStack> drops = Block.getDrops(crop, level, pos, level.getBlockEntity(pos), this.drone, ItemStack.EMPTY);
                level.destroyBlock(pos, false, this.drone);
                drops.forEach(this.drone::addCargo);
                this.drone.playSound(SoundEvents.ITEM_PICKUP, 0.4F, 1.2F);
            }
        }
    }
}
