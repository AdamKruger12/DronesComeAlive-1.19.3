package net.adam.dronescomealivemod.entity.ai;

import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Relaxed follow: the drone drifts along just above head height somewhere between {@link CreateDroneEntity#MIN_FOLLOW_DISTANCE_BLOCKS}
 * and {@link CreateDroneEntity#COMFORT_DISTANCE_BLOCKS} from the player, cruises at walking pace, and speeds up the further
 * it falls behind. When the player stands still for a while it lazily patrols around them.
 */
public class FollowPlayerGoal extends Goal {
    // Where the drone settles when it has to catch up: just inside the comfort zone.
    private static final double FOLLOW_DISTANCE = (CreateDroneEntity.MIN_FOLLOW_DISTANCE_BLOCKS + CreateDroneEntity.COMFORT_DISTANCE_BLOCKS) / 2.0D;
    private static final double BOB_HEIGHT = 0.15D;
    // How far above the player's eyes the centre of the drone hovers.
    private static final double HOVER_ABOVE_PLAYER_EYES = 0.3D;
    // Velocity blending: calm when close, snappier when racing to catch up.
    private static final double CALM_ACCELERATION = 0.05D;
    private static final double ACCELERATION_PER_BLOCK_BEHIND = 0.02D;
    private static final double MAX_ACCELERATION = 0.3D;
    private static final double ARRIVAL_SLOWDOWN = 0.2D;
    // When this far from the player, the drone flies through blocks so it can't get stuck while catching up.
    private static final double PHASE_THROUGH_BLOCKS_DISTANCE = 16.0D;

    // Idle patrol.
    private static final int IDLE_AFTER_TICKS = 60;
    private static final double PLAYER_MOVED_THRESHOLD = 0.3D;
    private static final double IDLE_SPEED = 0.07D;
    private static final double IDLE_ACCELERATION = 0.04D;
    private static final double IDLE_RADIUS_EXTRA = 2.5D;
    private static final int MIN_IDLE_PAUSE_TICKS = 30;
    private static final int MAX_IDLE_PAUSE_TICKS = 90;

    private final CreateDroneEntity drone;
    private final double maxFollowDistance;
    private Player player;
    private Vec3 playerAnchor;
    private int playerStillTicks;
    private Vec3 wanderTarget;
    private int wanderPauseTicks;

    public FollowPlayerGoal(CreateDroneEntity drone, double maxFollowDistance) {
        this.drone = drone;
        this.maxFollowDistance = maxFollowDistance;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!this.drone.isCombatActive()) {
            return false;
        }
        this.player = this.drone.findLeader(this.maxFollowDistance);
        return this.player != null && !this.player.isSpectator();
    }

    @Override
    public boolean canContinueToUse() {
        return this.drone.isCombatActive()
                && this.player != null
                && this.player.isAlive()
                && !this.player.isSpectator()
                && this.drone.distanceToSqr(this.player) <= this.maxFollowDistance * this.maxFollowDistance;
    }

    @Override
    public void start() {
        this.playerAnchor = this.player.position();
        this.playerStillTicks = 0;
        this.wanderTarget = null;
    }

    @Override
    public void stop() {
        this.player = null;
        this.wanderTarget = null;
        this.drone.noPhysics = false;
        this.drone.setIdling(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        this.trackPlayerMovement();

        Vec3 dronePos = this.drone.position();
        Vec3 flatOffset = new Vec3(dronePos.x - this.player.getX(), 0.0D, dronePos.z - this.player.getZ());
        double horizontalDistance = flatOffset.length();

        this.drone.noPhysics = this.drone.distanceTo(this.player) > PHASE_THROUGH_BLOCKS_DISTANCE || this.drone.isInWall();

        boolean idle = this.playerStillTicks >= IDLE_AFTER_TICKS && horizontalDistance <= CreateDroneEntity.COMFORT_DISTANCE_BLOCKS + 1.0D;
        this.drone.setIdling(idle);
        if (idle) {
            this.idlePatrol();
            return;
        }
        this.wanderTarget = null;

        Vec3 direction = horizontalDistance > 1.0E-3D ? flatOffset.scale(1.0D / horizontalDistance) : this.behindPlayer();
        double targetRadius;
        if (horizontalDistance < CreateDroneEntity.MIN_FOLLOW_DISTANCE_BLOCKS) {
            targetRadius = CreateDroneEntity.MIN_FOLLOW_DISTANCE_BLOCKS + 0.5D;
        } else if (horizontalDistance > CreateDroneEntity.COMFORT_DISTANCE_BLOCKS) {
            targetRadius = FOLLOW_DISTANCE;
        } else {
            // Inside the comfort zone: stay put horizontally and just settle at hover height.
            targetRadius = horizontalDistance;
        }
        Vec3 target = new Vec3(
                this.player.getX() + direction.x * targetRadius,
                this.hoverHeight(),
                this.player.getZ() + direction.z * targetRadius);

        double blocksBehind = Math.max(0.0D, this.drone.position().distanceTo(target) - 1.0D);
        double speed = Math.min(CreateDroneEntity.MAX_FLY_SPEED, CreateDroneEntity.FOLLOW_WALK_SPEED + CreateDroneEntity.CATCH_UP_SPEED_PER_BLOCK * blocksBehind);
        double acceleration = Math.min(MAX_ACCELERATION, CALM_ACCELERATION + ACCELERATION_PER_BLOCK_BEHIND * blocksBehind);
        this.drone.steerTowards(target, speed, acceleration, ARRIVAL_SLOWDOWN);
    }

    private void trackPlayerMovement() {
        if (this.player.position().distanceTo(this.playerAnchor) > PLAYER_MOVED_THRESHOLD) {
            this.playerAnchor = this.player.position();
            this.playerStillTicks = 0;
        } else {
            this.playerStillTicks++;
        }
    }

    private void idlePatrol() {
        boolean reached = this.wanderTarget != null && this.drone.position().distanceTo(this.wanderTarget) < 0.4D;
        if (reached && this.wanderPauseTicks > 0) {
            this.wanderPauseTicks--;
        } else if (this.wanderTarget == null || reached) {
            this.wanderTarget = this.pickWanderTarget();
            this.wanderPauseTicks = MIN_IDLE_PAUSE_TICKS + this.drone.getRandom().nextInt(MAX_IDLE_PAUSE_TICKS - MIN_IDLE_PAUSE_TICKS + 1);
        }
        this.drone.steerTowards(this.wanderTarget, IDLE_SPEED, IDLE_ACCELERATION, ARRIVAL_SLOWDOWN);
    }

    private Vec3 pickWanderTarget() {
        for (int attempt = 0; attempt < 10; attempt++) {
            double angle = this.drone.getRandom().nextDouble() * Math.PI * 2.0D;
            double radius = CreateDroneEntity.MIN_FOLLOW_DISTANCE_BLOCKS + this.drone.getRandom().nextDouble() * IDLE_RADIUS_EXTRA;
            double height = this.hoverHeight() - 0.5D + this.drone.getRandom().nextDouble() * 2.0D;
            Vec3 candidate = new Vec3(this.player.getX() + Math.cos(angle) * radius, height, this.player.getZ() + Math.sin(angle) * radius);
            if (this.drone.level().noCollision(this.drone, this.drone.getBoundingBox().move(candidate.subtract(this.drone.position())))) {
                return candidate;
            }
        }
        return this.drone.position();
    }

    /** Drone feet Y that puts the drone's centre HOVER_ABOVE_PLAYER_EYES above the player's eyes, plus a gentle bob. */
    private double hoverHeight() {
        return this.player.getEyeY() + HOVER_ABOVE_PLAYER_EYES - this.drone.getEyeHeight() + BOB_HEIGHT * Math.sin(this.drone.tickCount * 0.05D);
    }

    private Vec3 behindPlayer() {
        float yawRadians = this.player.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(Mth.sin(yawRadians), 0.0D, -Mth.cos(yawRadians));
    }
}
